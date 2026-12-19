package com.example.webback.common.config;

import com.example.webback.user.User;
import com.example.webback.user.UserRepository;
import com.example.webback.user.UserRole;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public void run(String... args) {
        seedUserIfMissing("admin", "admin@example.com", "Admin@123", "Quản trị viên", UserRole.ADMIN);

        for (int i = 1; i <= 10; i++) {
            seedUserIfMissing(
                    "buyer" + i,
                    "buyer" + i + "@example.com",
                    "Buyer@123",
                    "Người mua " + i,
                    UserRole.BUYER
            );
            seedUserIfMissing(
                    "seller" + i,
                    "seller" + i + "@example.com",
                    "Seller@123",
                    "Người bán " + i,
                    UserRole.SELLER
            );
        }
    }

    private void seedUserIfMissing(String username, String email, String rawPassword, String fullName, UserRole role) {
        if (userRepository.existsByUsername(username) || userRepository.existsByEmail(email)) {
            return;
        }
        User user = User.builder()
                .username(username)
                .email(email)
                .passwordHash(passwordEncoder.encode(rawPassword))
                .fullName(fullName)
                .role(role)
                .isActive(true)
                .build();
        userRepository.save(user);
    }
}
