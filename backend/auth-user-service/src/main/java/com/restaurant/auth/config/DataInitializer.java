package com.restaurant.auth.config;

import com.restaurant.auth.entity.User;
import com.restaurant.auth.entity.UserRole;
import com.restaurant.auth.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Component
@RequiredArgsConstructor
@Slf4j
public class DataInitializer implements CommandLineRunner {

    private final UserRepository users;
    private final PasswordEncoder passwords;

    @Value("${APP_BOOTSTRAP_ADMIN_USERNAME:}")
    private String bootstrapUsername;

    @Value("${APP_BOOTSTRAP_ADMIN_EMAIL:}")
    private String bootstrapEmail;

    @Value("${APP_BOOTSTRAP_ADMIN_PASSWORD:}")
    private String bootstrapPassword;

    @Override
    @Transactional
    public void run(String... args) {
        provisionAdministrator();
        // Thu hồi mật khẩu mẫu từng được công khai, kể cả trên cơ sở dữ liệu đã triển khai.
        for (String username : List.of("admin", "staff", "staff01", "customer", "khachhang")) {
            users.findByUsername(username)
                    .filter(user -> "LOCAL".equals(user.getAuthProvider()))
                    .filter(user -> passwords.matches("123456", user.getPassword()))
                    .ifPresent(user -> {
                        user.setPassword(passwords.encode(UUID.randomUUID().toString()));
                        user.setActive(false);
                        log.info("Đã khóa tài khoản dùng mật khẩu mẫu cũ: {}", username);
                    });
        }
    }

    private void provisionAdministrator() {
        if (bootstrapUsername.isBlank() && bootstrapEmail.isBlank() && bootstrapPassword.isBlank()) {
            return;
        }
        if (bootstrapUsername.length() < 3 || bootstrapEmail.isBlank() || bootstrapPassword.length() < 12) {
            throw new IllegalStateException("Cần cấu hình đủ tên đăng nhập, email và mật khẩu quản trị tối thiểu 12 ký tự.");
        }
        if (users.findByUsername(bootstrapUsername).isPresent()) {
            return;
        }
        users.save(User.builder()
                .username(bootstrapUsername)
                .email(bootstrapEmail)
                .password(passwords.encode(bootstrapPassword))
                .fullName("Quản trị hệ thống")
                .role(UserRole.ADMIN)
                .build());
    }
}
