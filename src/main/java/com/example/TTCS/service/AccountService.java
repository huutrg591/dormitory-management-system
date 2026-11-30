package com.example.TTCS.service;

import com.example.TTCS.model.Account;
import com.example.TTCS.model.Student;
import com.example.TTCS.repository.AccountRepository;
import com.example.TTCS.repository.StudentRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class AccountService implements UserDetailsService, ApplicationRunner {

    private static final String BCRYPT_PATTERN = "\\$2[aby]\\$\\d{2}\\$.{53}";
    private static final int BCRYPT_LENGTH = 60;

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private StudentRepository studentRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private DataSource dataSource;

    @Value("${app.admin.password:}")
    private String adminPassword;

    @Override
    public void run(ApplicationArguments args) throws SQLException {
        hashPlainPasswords();
        createAdminIfMissing(adminPassword);
        createStudentAccounts();
    }

    @Override
    public UserDetails loadUserByUsername(String username) {
        Account account = accountRepository.findByUsernameIgnoreCase(username)
                .orElseThrow(() -> new UsernameNotFoundException(username));
        String role = account.getRole() == null ? "" : account.getRole().toUpperCase(Locale.ROOT);
        return User.withUsername(account.getUsername())
                .password(account.getPassword())
                .roles(role)
                .build();
    }

    public void hashPlainPasswords() throws SQLException {
        List<Account> plain = accountRepository.findAll().stream()
                .filter(a -> a.getPassword() != null && !a.getPassword().matches(BCRYPT_PATTERN))
                .toList();
        if (plain.isEmpty()) {
            return;
        }
        requireRoomForHash();
        plain.forEach(a -> a.setPassword(passwordEncoder.encode(a.getPassword())));
        accountRepository.saveAll(plain);
    }

    public void createAdminIfMissing(String password) {
        boolean hasAdmin = accountRepository.findAll().stream()
                .anyMatch(a -> "admin".equalsIgnoreCase(a.getRole()));
        if (password.isBlank() || hasAdmin || accountRepository.existsById("admin")) {
            return;
        }
        Account admin = new Account();
        admin.setUsername("admin");
        admin.setPassword(passwordEncoder.encode(password));
        admin.setRole("admin");
        accountRepository.save(admin);
    }

    /** Tạo tài khoản còn thiếu cho sinh viên đã có hồ sơ; mật khẩu ban đầu là MSV, phải đổi khi đăng nhập. */
    public void createStudentAccounts() throws SQLException {
        Set<String> existing = accountRepository.findAll().stream()
                .map(a -> a.getUsername().toLowerCase(Locale.ROOT))
                .collect(Collectors.toSet());
        List<String> missing = studentRepository.findAll().stream()
                .map(Student::getMsv)
                .filter(msv -> !existing.contains(msv.toLowerCase(Locale.ROOT)))
                .toList();
        if (missing.isEmpty()) {
            return;
        }
        requireRoomForHash();
        accountRepository.saveAll(missing.stream().map(this::newStudentAccount).toList());
    }

    public void createStudentAccount(String msv) {
        if (!accountRepository.existsById(msv)) {
            accountRepository.save(newStudentAccount(msv));
        }
    }

    private Account newStudentAccount(String msv) {
        Account account = new Account();
        account.setUsername(msv);
        account.setPassword(passwordEncoder.encode(msv));
        account.setRole("student");
        return account;
    }

    // MySQL không bật strict mode sẽ cắt cụt chuỗi băm và làm mất mật khẩu, nên kiểm tra trước khi ghi.
    private void requireRoomForHash() throws SQLException {
        if (passwordColumnSize() < BCRYPT_LENGTH) {
            throw new IllegalStateException(
                    "Cột tai_khoan.password quá ngắn cho BCrypt. Hãy chạy db/upgrade-password.sql rồi khởi động lại.");
        }
    }

    private int passwordColumnSize() throws SQLException {
        try (Connection connection = dataSource.getConnection();
             ResultSet column = connection.getMetaData()
                     .getColumns(connection.getCatalog(), null, "tai_khoan", "password")) {
            return column.next() ? column.getInt("COLUMN_SIZE") : 0;
        }
    }
}
