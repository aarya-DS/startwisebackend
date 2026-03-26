package com.startwise.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "evaluation_results")
public class EvaluationResult {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "startup_idea_id", nullable = false, unique = true)
    private StartupIdea startupIdea;

    @Column(name = "overall_score", nullable = false)
    private Integer overallScore;

    @Column(name = "problem_score", nullable = false)
    private Integer problemScore;

    @Column(name = "market_score", nullable = false)
    private Integer marketScore;

    @Column(name = "uniqueness_score", nullable = false)
    private Integer uniquenessScore;

    @Column(name = "scalability_score", nullable = false)
    private Integer scalabilityScore;

    @Column(name = "revenue_score", nullable = false)
    private Integer revenueScore;

    @Column(name = "competition_score", nullable = false)
    private Integer competitionScore;

    @Column(name = "risk_score", nullable = false)
    private Integer riskScore;

    @Column(columnDefinition = "TEXT", nullable = false)
    private String strengths;

    @Column(columnDefinition = "TEXT", nullable = false)
    private String weaknesses;

    @Column(columnDefinition = "TEXT", nullable = false)
    private String suggestions;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    public void prePersist() {
        createdAt = LocalDateTime.now();
    }
}
