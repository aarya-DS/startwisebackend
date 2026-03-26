package com.startwise.util;

import org.springframework.stereotype.Component;

import java.security.SecureRandom;

@Component
public class OtpGenerator {

    private static final SecureRandom RANDOM = new SecureRandom();

    public String generate() {
        int value = 100000 + RANDOM.nextInt(900000);
        return String.valueOf(value);
    }
}
