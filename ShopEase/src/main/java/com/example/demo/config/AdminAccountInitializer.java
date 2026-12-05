package com.example.demo.config;

import com.example.demo.entity.AppUser;
import com.example.demo.entity.Role;
import com.example.demo.repository.AppUserRepository;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.env.Environment;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class AdminAccountInitializer implements ApplicationRunner {
    private final AppUserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final Environment environment;

    public AdminAccountInitializer(AppUserRepository users, PasswordEncoder passwordEncoder,
                                   Environment environment) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.environment = environment;
    }

    @Override
    public void run(ApplicationArguments args) {
        String email = environment.getProperty("shopease.admin.email", "").trim();
        String password = environment.getProperty("shopease.admin.password", "");
        if (email.isBlank() || password.isBlank()) {
            return;
        }
        if (password.length() < 12) {
            throw new IllegalStateException("SHOPEASE_ADMIN_PASSWORD must contain at least 12 characters.");
        }
        if (!users.existsByEmailIgnoreCase(email)) {
            String name = environment.getProperty("shopease.admin.name", "ShopEase Admin").trim();
            users.save(new AppUser(name.isBlank() ? "ShopEase Admin" : name, email,
                    passwordEncoder.encode(password), Role.ADMIN));
        }
    }
}
