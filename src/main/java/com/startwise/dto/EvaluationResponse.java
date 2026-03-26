package com.startwise.dto;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

public record EvaluationResponse(
        Long ideaId,
        String title,
        String description,
        int overallScore,
        Map<String, Integer> parameterScores,
        Map<String, String> scoreExplanations,
        List<String> strengths,
        List<String> weaknesses,
        List<String> suggestions,
        LocalDateTime createdAt
) {
}
