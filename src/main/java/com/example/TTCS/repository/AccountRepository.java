package com.example.TTCS.repository;

import com.example.TTCS.model.Account;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface AccountRepository extends JpaRepository<Account, String> {
    // Trả về tên đăng nhập đúng như đang lưu; findById sẽ giữ nguyên kiểu chữ người dùng gõ.
    Optional<Account> findByUsernameIgnoreCase(String username);
}