package com.example.TTCS.controller;

import com.example.TTCS.model.Account;
import com.example.TTCS.repository.AccountRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private AuthenticationManager authenticationManager;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private static final String CHANGE_ROLE = "ROLE_PASSWORD_CHANGE";

    private final HttpSessionSecurityContextRepository contextRepository = new HttpSessionSecurityContextRepository();

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody Account loginRequest,
                                   HttpServletRequest request,
                                   HttpServletResponse response) {
        String username = loginRequest.getUsername();
        String password = loginRequest.getPassword();
        Authentication user = authenticate(username, password);
        if (user == null) {
            // Mật khẩu ban đầu là MSV nên được gõ hoa hay thường đều được.
            String stored = accountRepository.findByUsernameIgnoreCase(username)
                    .map(Account::getUsername)
                    .filter(name -> name.equalsIgnoreCase(password))
                    .orElse(null);
            user = stored == null ? null : authenticate(stored, stored);
        }
        if (user == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Sai tài khoản hoặc mật khẩu!");
        }

        // Mật khẩu còn trùng MSV: chỉ cấp quyền đổi mật khẩu, chưa xem được dữ liệu.
        boolean mustChange = "student".equals(roleOf(user))
                && user.getName().equalsIgnoreCase(password);
        startSession(mustChange ? withRole(user.getName(), CHANGE_ROLE) : user, request, response);

        return ResponseEntity.ok(Map.of(
                "username", user.getName(),
                "role", roleOf(user),
                "mustChangePassword", mustChange));
    }

    @PostMapping("/logout")
    public ResponseEntity<?> logout(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        SecurityContextHolder.clearContext();
        return ResponseEntity.ok(Map.of("message", "Đã đăng xuất."));
    }

    @PostMapping("/change-password")
    public ResponseEntity<?> changePassword(@RequestBody Map<String, String> payload,
                                            Authentication user,
                                            HttpServletRequest request,
                                            HttpServletResponse response) {
        if (user == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("message", "Bạn cần đăng nhập."));
        }
        Account account = accountRepository.findById(user.getName()).orElseThrow();
        String password = payload.getOrDefault("newPassword", "");

        String oldPassword = payload.getOrDefault("oldPassword", "");
        if (oldPassword.equalsIgnoreCase(account.getUsername())
                && passwordEncoder.matches(account.getUsername(), account.getPassword())) {
            oldPassword = account.getUsername();
        }
        if (!passwordEncoder.matches(oldPassword, account.getPassword())) {
            return badRequest("Mật khẩu hiện tại không đúng.");
        }
        if (password.length() < 6) {
            return badRequest("Mật khẩu phải có ít nhất 6 ký tự.");
        }
        // BCrypt chỉ dùng 72 byte đầu.
        if (password.getBytes(StandardCharsets.UTF_8).length > 72) {
            return badRequest("Mật khẩu quá dài (tối đa 72 byte).");
        }
        if (password.equalsIgnoreCase(account.getUsername())) {
            return badRequest("Mật khẩu mới không được trùng tên đăng nhập.");
        }
        if (!password.equals(payload.getOrDefault("confirmPassword", ""))) {
            return badRequest("Mật khẩu xác nhận không khớp.");
        }

        account.setPassword(passwordEncoder.encode(password));
        accountRepository.save(account);

        String role = account.getRole().toUpperCase(Locale.ROOT);
        startSession(withRole(user.getName(), "ROLE_" + role), request, response);
        return ResponseEntity.ok(Map.of("username", user.getName(), "role", role.toLowerCase(Locale.ROOT)));
    }

    private Authentication authenticate(String username, String password) {
        try {
            return authenticationManager.authenticate(
                    UsernamePasswordAuthenticationToken.unauthenticated(username, password));
        } catch (AuthenticationException e) {
            return null;
        }
    }

    private Authentication withRole(String username, String role) {
        return UsernamePasswordAuthenticationToken.authenticated(
                username, null, AuthorityUtils.createAuthorityList(role));
    }

    private String roleOf(Authentication user) {
        return user.getAuthorities().iterator().next().getAuthority()
                .replace("ROLE_", "").toLowerCase(Locale.ROOT);
    }

    // Đổi session id mỗi khi quyền thay đổi để chống session fixation.
    private void startSession(Authentication user, HttpServletRequest request, HttpServletResponse response) {
        request.getSession();
        request.changeSessionId();
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(user);
        contextRepository.saveContext(context, request, response);
    }

    private ResponseEntity<?> badRequest(String message) {
        return ResponseEntity.badRequest().body(Map.of("message", message));
    }
}
