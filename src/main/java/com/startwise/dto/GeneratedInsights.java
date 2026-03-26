package com.startwise.dto;

import java.util.List;

public record GeneratedInsights(
        List<String> strengths,
        List<String> weaknesses,
        List<String> suggestions
) {
}
