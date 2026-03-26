package com.startwise.service;

import com.startwise.dto.ChatbotResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class ChatbotService {

    private final OpenRouterTextService openRouterTextService;

    public ChatbotResponse answer(String message) {
        String fallback = fallbackAnswer(message);
        String answer = openRouterTextService.answerAppQuestion(message).orElse(fallback);
        return new ChatbotResponse(answer);
    }

    private String fallbackAnswer(String message) {
        String normalized = message == null ? "" : message.toLowerCase();

        if (normalized.contains("otp") || normalized.contains("login") || normalized.contains("sign in")) {
            return "Use your email and password to request a 6-digit OTP, then enter that OTP to complete login.";
        }
        if (normalized.contains("register") || normalized.contains("sign up") || normalized.contains("account")) {
            return "Create an account with your name, email, and password. After that, log in and verify the OTP sent to your email.";
        }
        if (normalized.contains("score") || normalized.contains("evaluation")) {
            return "StartWise scores your idea using explainable rule-based signals across problem, market, uniqueness, scalability, revenue, competition, and risk.";
        }
        if (normalized.contains("strength") || normalized.contains("weakness") || normalized.contains("suggestion")) {
            return "Strengths, weaknesses, and suggestions are generated from your idea details and scoring reasons to help you improve the concept.";
        }
        if (normalized.contains("dashboard") || normalized.contains("idea")) {
            return "On the dashboard, enter a startup title and description, then click Evaluate Idea to see the score breakdown and recommendations.";
        }

        return "I can help with StartWise app questions like registration, OTP login, dashboard usage, evaluation scores, and how to interpret the results.";
    }
}
