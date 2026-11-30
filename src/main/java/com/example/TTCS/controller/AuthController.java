package com.example.TTCS.controller;

import com.example.TTCS.model.Account;
import com.example.TTCS.model.Student;
import com.example.TTCS.repository.AccountRepository;
import com.example.TTCS.repository.StudentRepository;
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
    private StudentRepository studentRepository;

    @Autowired
    private AuthenticationManager authenticationManager;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private final HttpSessionSecurityContextRepository contextRepository = new HttpSessionSecurityContextRepository();

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody Account loginRequest,
                                   HttpServletRequest request,
                                   HttpServletResponse response) {
        Authentication user;
        try {
            user = authenticationManager.authenticate(UsernamePasswordAuthenticationToken
                    .unauthenticated(loginRequest.getUsername(), loginRequest.getPassword()));
        } catch (AuthenticationException e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Sai tài khoản hoặc mật khẩu!");
        }

        // Đổi session id sau đăng nhập để chống session fixation.
        request.getSession();
        request.changeSessionId();
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(user);
        contextRepository.saveContext(context, request, response);

        String role = user.getAuthorities().iterator().next().getAuthority()
                .replace("ROLE_", "").toLowerCase(Locale.ROOT);
        return ResponseEntity.ok(Map.of("username", user.getName(), "role", role));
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

    // shortcut: xác minh bằng ngày sinh và chưa giới hạn số lần thử; khi chạy thật cần mã mời hoặc OTP.
    @PostMapping("/register")
    public ResponseEntity<?> register(@RequestBody Map<String, String> payload) {
        String msv = payload.getOrDefault("msv", "").trim();
        String ngaySinh = payload.getOrDefault("ngaySinh", "").trim();
        String password = payload.getOrDefault("password", "");

        if (msv.isBlank() || ngaySinh.isBlank()) {
            return badRequest("MSV và ngày sinh không được để trống.");
        }
        if (password.length() < 6) {
            return badRequest("Mật khẩu phải có ít nhất 6 ký tự.");
        }
        // BCrypt chỉ dùng 72 byte đầu.
        if (password.getBytes(StandardCharsets.UTF_8).length > 72) {
            return badRequest("Mật khẩu quá dài (tối đa 72 byte).");
        }
        if (!password.equals(payload.getOrDefault("confirmPassword", ""))) {
            return badRequest("Mật khẩu xác nhận không khớp.");
        }

        Student student = studentRepository.findById(msv)
                .filter(s -> ngaySinh.equals(s.getNgaySinh()))
                .orElse(null);
        if (student == null) {
            return badRequest("MSV hoặc ngày sinh không khớp hồ sơ. Vui lòng liên hệ quản lý ký túc xá.");
        }
        if (accountRepository.existsById(student.getMsv())) {
            return badRequest("Tài khoản đã tồn tại, vui lòng đăng nhập.");
        }

        Account account = new Account();
        account.setUsername(student.getMsv());
        account.setPassword(passwordEncoder.encode(password));
        account.setRole("student");
        accountRepository.save(account);

        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of(
                "message", "Đăng ký tài khoản thành công.",
                "username", account.getUsername(),
                "role", "student"
        ));
    }

    private ResponseEntity<?> badRequest(String message) {
        return ResponseEntity.badRequest().body(Map.of("message", message));
    }
}
