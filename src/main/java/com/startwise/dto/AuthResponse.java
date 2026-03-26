package com.startwise.dto;

public record AuthResponse(
        String message,
        String token,
        String name,
        String email
) {
}
