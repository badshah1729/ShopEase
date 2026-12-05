package com.example.demo.service;

import com.example.demo.entity.AppUser;
import com.example.demo.entity.PasswordResetToken;
import com.example.demo.repository.AppUserRepository;
import com.example.demo.repository.PasswordResetTokenRepository;
import jakarta.mail.internet.MimeMessage;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.util.UriComponentsBuilder;

@Service
public class PasswordResetService {
    private static final Logger log = LoggerFactory.getLogger(PasswordResetService.class);
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final int TOKEN_MINUTES = 30;

    private final AppUserRepository users;
    private final PasswordResetTokenRepository tokens;
    private final PasswordEncoder passwordEncoder;
    private final JavaMailSender mailSender;
    private final String baseUrl;
    private final String fromAddress;

    public PasswordResetService(AppUserRepository users, PasswordResetTokenRepository tokens,
                                PasswordEncoder passwordEncoder, JavaMailSender mailSender,
                                @Value("${shopease.app-base-url:http://localhost:8080}") String baseUrl,
                                @Value("${spring.mail.username:}") String fromAddress) {
        this.users = users;
        this.tokens = tokens;
        this.passwordEncoder = passwordEncoder;
        this.mailSender = mailSender;
        this.baseUrl = baseUrl;
        this.fromAddress = fromAddress;
    }

    @Transactional
    public void requestReset(String email) {
        if (email == null || email.isBlank()) return;
        AppUser user = users.findByEmailIgnoreCase(email.trim()).orElse(null);
        if (user == null || !user.isEnabled()) return;

        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        String rawToken = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        tokens.deleteByUser_Id(user.getId());
        tokens.save(new PasswordResetToken(user, hash(rawToken), LocalDateTime.now().plusMinutes(TOKEN_MINUTES)));

        String link = UriComponentsBuilder.fromUriString(baseUrl)
                .path("/reset-password").queryParam("token", rawToken).build().toUriString();
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, StandardCharsets.UTF_8.name());
            helper.setTo(user.getEmail());
            if (!fromAddress.isBlank()) helper.setFrom(fromAddress);
            helper.setSubject("ShopEase password reset");
            helper.setText("Hello " + user.getName() + ",\n\nUse this one-time link within 30 minutes to reset your ShopEase password:\n"
                    + link + "\n\nIf you did not request this, you can ignore this email.");
            mailSender.send(message);
        } catch (MailException | jakarta.mail.MessagingException ex) {
            // Do not reveal whether the account exists; log only delivery failure, never the token or link.
            log.error("Could not send password-reset email.", ex);
        }
    }

    @Transactional
    public void resetPassword(String rawToken, String newPassword) {
        if (rawToken == null || rawToken.isBlank()) throw new IllegalArgumentException("This reset link is invalid or expired.");
        if (newPassword == null || newPassword.length() < 8 || newPassword.length() > 72) {
            throw new IllegalArgumentException("Password must be between 8 and 72 characters.");
        }
        PasswordResetToken token = tokens.findByTokenHashAndExpiresAtAfter(hash(rawToken), LocalDateTime.now())
                .orElseThrow(() -> new IllegalArgumentException("This reset link is invalid or expired."));
        AppUser user = token.getUser();
        user.setPassword(passwordEncoder.encode(newPassword));
        users.save(user);
        tokens.deleteByUser_Id(user.getId());
    }

    private String hash(String token) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));
            return java.util.HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 is unavailable.", ex);
        }
    }
}
