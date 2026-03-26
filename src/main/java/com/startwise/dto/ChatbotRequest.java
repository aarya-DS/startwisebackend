package com.startwise.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ChatbotRequest(
        @NotBlank(message = "Message is required")
        @Size(max = 600, message = "Message must be at most 600 characters")
        String message
) {
}
