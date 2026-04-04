package com.financeapp.finance_dashboard.config;

import com.financeapp.finance_dashboard.entity.User;
import com.financeapp.finance_dashboard.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) throws Exception {
        // Check if any admin exists to avoid duplicates
        if (userRepository.findByEmail("admin@test.com").isEmpty()) {
            User admin = new User();
            admin.setEmail("admin@test.com");
            admin.setPassword(passwordEncoder.encode("admin123"));

            admin.setRole(User.Role.ADMIN);

            admin.setStatus(User.UserStatus.ACTIVE);

            userRepository.save(admin);
            System.out.println("----------------------------------------------");
            System.out.println("SYSTEM: Default Admin created (admin/admin123)");
            System.out.println("----------------------------------------------");
        }
    }
}
