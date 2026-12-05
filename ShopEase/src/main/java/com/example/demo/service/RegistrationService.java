package com.example.demo.service;

import com.example.demo.dto.RegistrationForm;
import com.example.demo.entity.AppUser;
import com.example.demo.entity.Role;
import com.example.demo.repository.AppUserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RegistrationService {
    private final AppUserRepository users;
    private final PasswordEncoder passwordEncoder;

    public RegistrationService(AppUserRepository users, PasswordEncoder passwordEncoder) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public void register(RegistrationForm form) {
        String email = form.getEmail().trim().toLowerCase();
        if (users.existsByEmailIgnoreCase(email)) throw new IllegalArgumentException("An account with that email already exists.");
        if (!form.getPassword().equals(form.getConfirmPassword())) throw new IllegalArgumentException("Passwords do not match.");
        users.save(new AppUser(form.getName().trim(), email, passwordEncoder.encode(form.getPassword()), Role.CUSTOMER));
    }
}
