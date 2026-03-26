package com.startwise.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.startwise.dto.GeneratedInsights;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Slf4j
@Service
public class OpenRouterTextService {

    private final RestClient restClient;
    private final ObjectMapper objectMapper;
    private final String apiKey;
    private final String model;

    public OpenRouterTextService(
            RestClient.Builder restClientBuilder,
            ObjectMapper objectMapper,
            @Value("${app.openrouter.base-url}") String baseUrl,
            @Value("${app.openrouter.api-key:}") String apiKey,
            @Value("${app.openrouter.model}") String model
    ) {
        this.restClient = restClientBuilder.baseUrl(baseUrl).build();
        this.objectMapper = objectMapper;
        this.apiKey = apiKey;
        this.model = model;
    }

    public Optional<GeneratedInsights> generateInsights(
            String title,
            String description,
            int overallScore,
            Map<String, Integer> parameterScores,
            Map<String, String> scoreExplanations
    ) {
        if (apiKey == null || apiKey.isBlank()) {
            return Optional.empty();
        }

        try {
            String prompt = buildPrompt(title, description, overallScore, parameterScores, scoreExplanations);
            Map<String, Object> requestBody = new LinkedHashMap<>();
            requestBody.put("model", model);
            requestBody.put("temperature", 0.5);
            requestBody.put("messages", List.of(
                    Map.of("role", "system", "content", systemPrompt()),
                    Map.of("role", "user", "content", prompt)
            ));

            JsonNode response = restClient.post()
                    .uri("/chat/completions")
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + apiKey)
                    .header("HTTP-Referer", "https://startwise.local")
                    .header("X-Title", "StartWise")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(requestBody)
                    .retrieve()
                    .body(JsonNode.class);

            if (response == null) {
                return Optional.empty();
            }

            JsonNode contentNode = response.path("choices").path(0).path("message").path("content");
            if (contentNode.isMissingNode() || contentNode.asText().isBlank()) {
                return Optional.empty();
            }

            JsonNode parsed = objectMapper.readTree(contentNode.asText());
            return Optional.of(new GeneratedInsights(
                    readList(parsed, "strengths"),
                    readList(parsed, "weaknesses"),
                    readList(parsed, "suggestions")
            ));
        } catch (Exception ex) {
            log.warn("OpenRouter text generation failed. Falling back to local insights.", ex);
            return Optional.empty();
        }
    }

    public Optional<String> answerAppQuestion(String message) {
        if (apiKey == null || apiKey.isBlank()) {
            return Optional.empty();
        }

        try {
            Map<String, Object> requestBody = new LinkedHashMap<>();
            requestBody.put("model", model);
            requestBody.put("temperature", 0.3);
            requestBody.put("messages", List.of(
                    Map.of("role", "system", "content", chatbotSystemPrompt()),
                    Map.of("role", "user", "content", message)
            ));

            JsonNode response = restClient.post()
                    .uri("/chat/completions")
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + apiKey)
                    .header("HTTP-Referer", "https://startwise.local")
                    .header("X-Title", "StartWise")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(requestBody)
                    .retrieve()
                    .body(JsonNode.class);

            if (response == null) {
                return Optional.empty();
            }

            JsonNode contentNode = response.path("choices").path(0).path("message").path("content");
            if (contentNode.isMissingNode()) {
                return Optional.empty();
            }

            String answer = sanitizeChatAnswer(contentNode.asText());
            return answer.isBlank() ? Optional.empty() : Optional.of(answer);
        } catch (Exception ex) {
            log.warn("OpenRouter chatbot response failed. Falling back to local app help.", ex);
            return Optional.empty();
        }
    }

    private String systemPrompt() {
        return """
                You are helping an idea evaluation platform generate concise, actionable startup feedback.
                Return valid JSON only with exactly these keys:
                strengths, weaknesses, suggestions.
                Each value must be an array of short strings.
                Do not predict success or failure.
                Keep the wording practical and specific.
                """;
    }

    private String chatbotSystemPrompt() {
        return """
                You are the StartWise in-app assistant.
                Answer only general questions about the StartWise application.
                You may help with registration, login with OTP, dashboard usage, startup evaluation scores, strengths, weaknesses, suggestions, and how to use the interface.
                If a question is outside StartWise app usage, politely redirect the user back to StartWise-related help.
                Reply in plain text only.
                Do not use markdown, bold text, numbered lists, bullet lists, headings, or asterisks.
                Keep the answer short, clean, and practical in 2 to 4 sentences max.
                """;
    }

    private String buildPrompt(
            String title,
            String description,
            int overallScore,
            Map<String, Integer> parameterScores,
            Map<String, String> scoreExplanations
    ) {
        return """
                Startup title: %s

                Description:
                %s

                Overall score: %d

                Parameter scores:
                %s

                Explainable score reasons:
                %s

                Generate:
                - 3 to 5 strengths
                - 2 to 4 weaknesses
                - 3 to 5 suggestions

                Keep each point short, clear, and grounded in the provided scores and reasons.
                Return JSON only.
                """.formatted(title, description, overallScore, parameterScores, scoreExplanations);
    }

    private List<String> readList(JsonNode node, String key) {
        List<String> values = new ArrayList<>();
        JsonNode listNode = node.path(key);
        if (listNode.isArray()) {
            listNode.forEach(item -> {
                String value = item.asText().trim();
                if (!value.isBlank()) {
                    values.add(value);
                }
            });
        }
        return values;
    }

    private String sanitizeChatAnswer(String answer) {
        return answer
                .replace("**", "")
                .replace("*", "")
                .replaceAll("(?m)^\\s*[-]\\s*", "")
                .replaceAll("(?m)^\\s*\\d+[.)]\\s*", "")
                .replaceAll("\\n{2,}", "\n")
                .trim();
    }
}
