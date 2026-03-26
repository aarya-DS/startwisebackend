package com.startwise.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record EvaluateStartupRequest(
        @NotBlank(message = "Title is required")
        @Size(max = 180, message = "Title must be at most 180 characters")
        String title,

        @NotBlank(message = "Description is required")
        @Size(min = 30, max = 5000, message = "Description must be between 30 and 5000 characters")
        String description
) {
}
