package com.startwise.service;

import com.startwise.dto.EvaluateStartupRequest;
import com.startwise.dto.EvaluationResponse;
import com.startwise.dto.GeneratedInsights;
import com.startwise.entity.EvaluationResult;
import com.startwise.entity.StartupIdea;
import com.startwise.entity.User;
import com.startwise.repository.EvaluationResultRepository;
import com.startwise.repository.StartupIdeaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
public class StartupEvaluationService {

    private static final Pattern NUMBER_PATTERN = Pattern.compile("\\b\\d+(%|k|m|b|x)?\\b");

    private final StartupIdeaRepository startupIdeaRepository;
    private final EvaluationResultRepository evaluationResultRepository;
    private final OpenRouterTextService openRouterTextService;

    @Transactional
    public EvaluationResponse evaluate(EvaluateStartupRequest request) {
        User user = extractAuthenticatedUser();
        String title = request.title().trim();
        String description = request.description().trim();
        String combined = (title + " " + description).toLowerCase(Locale.ROOT);

        ScoreOutcome problem = scoreProblem(description, combined);
        ScoreOutcome market = scoreMarket(description, combined);
        ScoreOutcome uniqueness = scoreUniqueness(description, combined);
        ScoreOutcome scalability = scoreScalability(description, combined);
        ScoreOutcome revenue = scoreRevenue(description, combined);
        ScoreOutcome competition = scoreCompetition(description, combined);
        ScoreOutcome risk = scoreRisk(description, combined);

        Map<String, Integer> parameterScores = new LinkedHashMap<>();
        parameterScores.put("problem", problem.score());
        parameterScores.put("market", market.score());
        parameterScores.put("uniqueness", uniqueness.score());
        parameterScores.put("scalability", scalability.score());
        parameterScores.put("revenue", revenue.score());
        parameterScores.put("competition", competition.score());
        parameterScores.put("risk", risk.score());

        Map<String, String> explanations = new LinkedHashMap<>();
        explanations.put("problem", problem.reason());
        explanations.put("market", market.reason());
        explanations.put("uniqueness", uniqueness.reason());
        explanations.put("scalability", scalability.reason());
        explanations.put("revenue", revenue.reason());
        explanations.put("competition", competition.reason());
        explanations.put("risk", risk.reason());

        int overallScore = (int) Math.round(parameterScores.values().stream().mapToInt(Integer::intValue).average().orElse(0));

        List<String> fallbackStrengths = buildStrengths(parameterScores, title, description);
        List<String> fallbackWeaknesses = buildWeaknesses(parameterScores, description, combined);
        List<String> fallbackSuggestions = buildSuggestions(parameterScores, combined);

        GeneratedInsights generatedInsights = openRouterTextService.generateInsights(
                title,
                description,
                overallScore,
                parameterScores,
                explanations
        ).orElse(null);

        List<String> strengths = generatedInsights != null && !generatedInsights.strengths().isEmpty()
                ? deduplicate(generatedInsights.strengths())
                : fallbackStrengths;
        List<String> weaknesses = generatedInsights != null && !generatedInsights.weaknesses().isEmpty()
                ? deduplicate(generatedInsights.weaknesses())
                : fallbackWeaknesses;
        List<String> suggestions = generatedInsights != null && !generatedInsights.suggestions().isEmpty()
                ? deduplicate(generatedInsights.suggestions())
                : fallbackSuggestions;

        StartupIdea startupIdea = startupIdeaRepository.save(StartupIdea.builder()
                .title(title)
                .description(description)
                .user(user)
                .build());

        EvaluationResult evaluationResult = evaluationResultRepository.save(EvaluationResult.builder()
                .startupIdea(startupIdea)
                .overallScore(overallScore)
                .problemScore(problem.score())
                .marketScore(market.score())
                .uniquenessScore(uniqueness.score())
                .scalabilityScore(scalability.score())
                .revenueScore(revenue.score())
                .competitionScore(competition.score())
                .riskScore(risk.score())
                .strengths(String.join("\n", strengths))
                .weaknesses(String.join("\n", weaknesses))
                .suggestions(String.join("\n", suggestions))
                .build());

        startupIdea.setEvaluationResult(evaluationResult);

        return new EvaluationResponse(
                startupIdea.getId(),
                startupIdea.getTitle(),
                startupIdea.getDescription(),
                overallScore,
                parameterScores,
                explanations,
                strengths,
                weaknesses,
                suggestions,
                LocalDateTime.now()
        );
    }

    private User extractAuthenticatedUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || authentication.getPrincipal() == null || !(authentication.getPrincipal() instanceof User user)) {
            throw new IllegalStateException("Authenticated user could not be resolved.");
        }
        return user;
    }

    private ScoreOutcome scoreProblem(String description, String combined) {
        int score = 40;
        List<String> reasons = new ArrayList<>();

        if (containsAny(combined, "problem", "pain point", "issue", "challenge", "frustration", "inefficiency")) {
            score += 18;
            reasons.add("The idea clearly states a user problem or pain point.");
        }
        if (containsAny(combined, "save time", "reduce cost", "faster", "better", "simplify", "streamline")) {
            score += 10;
            reasons.add("The description explains the practical value of solving the problem.");
        }
        if (description.length() >= 180) {
            score += 8;
            reasons.add("The description provides enough detail to understand the need.");
        } else {
            score -= 10;
            reasons.add("The description is brief, so the problem framing is less clear.");
        }

        return new ScoreOutcome(clamp(score), combineReasons(reasons));
    }

    private ScoreOutcome scoreMarket(String description, String combined) {
        int score = 38;
        List<String> reasons = new ArrayList<>();

        if (containsAny(combined, "users", "customers", "market", "audience", "businesses", "teams", "students", "patients")) {
            score += 18;
            reasons.add("The target audience or market is identified.");
        }
        if (NUMBER_PATTERN.matcher(combined).find() || containsAny(combined, "tam", "sam", "growing market", "industry", "segment")) {
            score += 10;
            reasons.add("There is some market sizing or segment context.");
        }
        if (!containsAny(combined, "users", "customers", "market", "audience")) {
            score -= 8;
            reasons.add("The market definition is still generic.");
        }
        if (description.length() < 120) {
            score -= 8;
            reasons.add("More detail would help clarify who will use this product.");
        }

        return new ScoreOutcome(clamp(score), combineReasons(reasons));
    }

    private ScoreOutcome scoreUniqueness(String description, String combined) {
        int score = 42;
        List<String> reasons = new ArrayList<>();

        if (containsAny(combined, "ai", "automation", "personalized", "predictive", "intelligent", "workflow")) {
            score += 15;
            reasons.add("The concept includes innovation-oriented keywords such as AI or automation.");
        }
        if (containsAny(combined, "different", "unique", "unlike", "compared to", "instead of", "differentiated")) {
            score += 12;
            reasons.add("The description hints at differentiation from alternatives.");
        }
        if (!containsAny(combined, "different", "unique", "unlike", "advantage", "moat")) {
            score -= 8;
            reasons.add("The unique edge is not described very explicitly.");
        }

        return new ScoreOutcome(clamp(score), combineReasons(reasons));
    }

    private ScoreOutcome scoreScalability(String description, String combined) {
        int score = 45;
        List<String> reasons = new ArrayList<>();

        if (containsAny(combined, "platform", "software", "saas", "app", "cloud", "api", "automation", "marketplace")) {
            score += 15;
            reasons.add("The delivery model suggests it could scale digitally.");
        }
        if (containsAny(combined, "manual", "agency", "consulting", "local service", "custom service", "on-site")) {
            score -= 15;
            reasons.add("The concept appears to rely on manual or service-heavy execution.");
        }
        if (containsAny(combined, "subscription", "self-serve", "integrations", "multi-tenant")) {
            score += 8;
            reasons.add("The model includes signals that support repeatable growth.");
        }

        return new ScoreOutcome(clamp(score), combineReasons(reasons));
    }

    private ScoreOutcome scoreRevenue(String description, String combined) {
        int score = 34;
        List<String> reasons = new ArrayList<>();

        if (containsAny(combined, "subscription", "pricing", "revenue", "commission", "fee", "paid", "plan", "freemium", "b2b")) {
            score += 22;
            reasons.add("The idea includes monetization language or a revenue model.");
        } else {
            score -= 12;
            reasons.add("No clear monetization model is described yet.");
        }
        if (containsAny(combined, "enterprise", "monthly", "annual", "upsell", "license")) {
            score += 8;
            reasons.add("There are signs of recurring or structured revenue potential.");
        }

        return new ScoreOutcome(clamp(score), combineReasons(reasons));
    }

    private ScoreOutcome scoreCompetition(String description, String combined) {
        int score = 40;
        List<String> reasons = new ArrayList<>();

        if (containsAny(combined, "competitor", "competition", "alternative", "existing tools", "currently", "today users")) {
            score += 15;
            reasons.add("The idea acknowledges the competitive landscape.");
        }
        if (containsAny(combined, "better", "faster", "cheaper", "more accurate", "simpler")) {
            score += 10;
            reasons.add("The pitch includes competitive positioning language.");
        }
        if (!containsAny(combined, "competitor", "alternative", "different", "advantage", "better")) {
            score -= 10;
            reasons.add("The competitive angle still needs clearer positioning.");
        }

        return new ScoreOutcome(clamp(score), combineReasons(reasons));
    }

    private ScoreOutcome scoreRisk(String description, String combined) {
        int score = 55;
        List<String> reasons = new ArrayList<>();

        if (description.length() < 100) {
            score -= 15;
            reasons.add("Short descriptions leave more execution risk unresolved.");
        }
        if (containsAny(combined, "regulation", "compliance", "hardware", "manufacturing", "medical", "financial")) {
            score -= 10;
            reasons.add("The idea may face operational or regulatory complexity.");
        }
        if (containsAny(combined, "mvp", "pilot", "validate", "traction", "prototype", "early adopters")) {
            score += 10;
            reasons.add("Validation-oriented language reduces uncertainty.");
        }
        if (containsAny(combined, "vague", "anything", "everyone", "all users")) {
            score -= 8;
            reasons.add("Very broad wording makes the execution path less focused.");
        }

        return new ScoreOutcome(clamp(score), combineReasons(reasons));
    }

    private List<String> buildStrengths(Map<String, Integer> scores, String title, String description) {
        List<String> strengths = new ArrayList<>();
        scores.forEach((key, value) -> {
            if (value >= 65) {
                strengths.add(formatLabel(key) + " is relatively strong based on the current description.");
            }
        });

        if (description.length() >= 180) {
            strengths.add("The idea description is detailed enough to support a more explainable evaluation.");
        }
        if (title.split("\\s+").length >= 3) {
            strengths.add("The title is specific enough to communicate the concept quickly.");
        }
        if (strengths.isEmpty()) {
            strengths.add("The idea has a usable starting point, but it needs sharper detail to reveal stronger signals.");
        }
        return deduplicate(strengths);
    }

    private List<String> buildWeaknesses(Map<String, Integer> scores, String description, String combined) {
        List<String> weaknesses = new ArrayList<>();
        scores.forEach((key, value) -> {
            if (value < 50) {
                weaknesses.add(formatLabel(key) + " is underdeveloped in the current write-up.");
            }
        });

        if (!containsAny(combined, "subscription", "pricing", "revenue", "commission", "fee", "paid")) {
            weaknesses.add("The revenue model is not explicit yet.");
        }
        if (description.length() < 140) {
            weaknesses.add("The description is still too short to fully justify the concept.");
        }
        return deduplicate(weaknesses);
    }

    private List<String> buildSuggestions(Map<String, Integer> scores, String combined) {
        List<String> suggestions = new ArrayList<>();

        if (scores.getOrDefault("market", 0) < 60) {
            suggestions.add("Define the primary user segment more precisely and mention who will buy or use the product first.");
        }
        if (scores.getOrDefault("revenue", 0) < 60) {
            suggestions.add("Add a simple monetization plan such as subscription, transaction fee, or enterprise pricing.");
        }
        if (scores.getOrDefault("competition", 0) < 60) {
            suggestions.add("State how this idea differs from current alternatives in one or two concrete ways.");
        }
        if (scores.getOrDefault("risk", 0) < 60) {
            suggestions.add("Outline an MVP or pilot plan to reduce execution uncertainty.");
        }
        if (!containsAny(combined, "customers", "users", "audience", "businesses")) {
            suggestions.add("Mention the exact customer group so the evaluation has clearer market context.");
        }
        if (suggestions.isEmpty()) {
            suggestions.add("Strengthen the pitch with evidence such as target users, pricing, and differentiation examples.");
        }
        return deduplicate(suggestions);
    }

    private boolean containsAny(String text, String... keywords) {
        for (String keyword : keywords) {
            if (text.contains(keyword)) {
                return true;
            }
        }
        return false;
    }

    private int clamp(int value) {
        return Math.max(0, Math.min(100, value));
    }

    private String combineReasons(List<String> reasons) {
        return String.join(" ", deduplicate(reasons));
    }

    private List<String> deduplicate(List<String> values) {
        return values.stream()
                .map(String::trim)
                .filter(value -> !value.isBlank())
                .distinct()
                .toList();
    }

    private String formatLabel(String key) {
        return key.substring(0, 1).toUpperCase(Locale.ROOT) + key.substring(1);
    }

    private record ScoreOutcome(int score, String reason) {
    }
}
