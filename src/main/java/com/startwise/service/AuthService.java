package com.startwise.service;

import com.startwise.dto.AuthResponse;
import com.startwise.dto.LoginRequest;
import com.startwise.dto.MessageResponse;
import com.startwise.dto.RegisterRequest;
import com.startwise.dto.VerifyOtpRequest;
import com.startwise.entity.User;
import com.startwise.repository.UserRepository;
import com.startwise.util.OtpGenerator;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Locale;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final EmailService emailService;
    private final OtpGenerator otpGenerator;

    @Value("${app.security.otp-expiration-minutes}")
    private long otpExpirationMinutes;

    public MessageResponse register(RegisterRequest request) {
        String normalizedEmail = normalizeEmail(request.email());
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new IllegalArgumentException("An account with this email already exists.");
        }

        User user = User.builder()
                .name(request.name().trim())
                .email(normalizedEmail)
                .password(passwordEncoder.encode(request.password()))
                .otpVerified(false)
                .build();
        userRepository.save(user);

        return new MessageResponse("Registration successful.");
    }

    public MessageResponse login(LoginRequest request) {
        User user = userRepository.findByEmailIgnoreCase(normalizeEmail(request.email()))
                .orElseThrow(() -> new IllegalArgumentException("Invalid email or password."));

        if (!passwordEncoder.matches(request.password(), user.getPassword())) {
            throw new IllegalArgumentException("Invalid email or password.");
        }

        String otp = otpGenerator.generate();
        user.setOtpCode(otp);
        user.setOtpExpiresAt(LocalDateTime.now().plusMinutes(otpExpirationMinutes));
        user.setOtpVerified(false);
        user.setSessionToken(null);
        user.setSessionExpiresAt(null);
        userRepository.save(user);

        emailService.sendOtpEmail(user.getEmail(), otp);
        return new MessageResponse("OTP sent to your email.");
    }

    public AuthResponse verifyOtp(VerifyOtpRequest request) {
        User user = userRepository.findByEmailIgnoreCase(normalizeEmail(request.email()))
                .orElseThrow(() -> new IllegalArgumentException("Invalid email or OTP."));

        if (user.getOtpCode() == null || user.getOtpExpiresAt() == null || user.getOtpExpiresAt().isBefore(LocalDateTime.now())) {
            throw new IllegalArgumentException("OTP has expired. Please login again.");
        }

        if (!user.getOtpCode().equals(request.otp())) {
            throw new IllegalArgumentException("Invalid email or OTP.");
        }

        user.setOtpCode(null);
        user.setOtpExpiresAt(null);
        user.setOtpVerified(true);
        user.setSessionToken(UUID.randomUUID().toString());
        user.setSessionExpiresAt(LocalDateTime.now().plusDays(7));
        userRepository.save(user);

        return new AuthResponse("OTP verified successfully.", user.getSessionToken(), user.getName(), user.getEmail());
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
