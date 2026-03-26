package com.startwise.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class EmailService {

    private final JavaMailSender mailSender;

    @Value("${spring.mail.username:}")
    private String sender;

    @Value("${app.security.otp-expiration-minutes}")
    private long otpExpirationMinutes;

    public void sendOtpEmail(String recipient, String otp) {
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setTo(recipient);
            if (sender != null && !sender.isBlank()) {
                message.setFrom(sender);
            }
            message.setSubject("StartWise Login OTP");
            message.setText("Your StartWise OTP is " + otp + ". It will expire in " + otpExpirationMinutes + " minutes.");
            mailSender.send(message);
        } catch (MailException ex) {
            log.error("Failed to send OTP email to {}", recipient, ex);
            throw new IllegalStateException("Unable to send OTP email at the moment. Please try again.");
        }
    }
}
