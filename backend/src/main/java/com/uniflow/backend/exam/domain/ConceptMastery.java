package com.uniflow.backend.exam.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "concept_mastery")
public class ConceptMastery {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "student_id", nullable = false)
    private UUID studentId;

    @Column(name = "module_id", nullable = false)
    private UUID moduleId;

    @Column(nullable = false, length = 120)
    private String concept;

    @Column(nullable = false, precision = 5, scale = 2)
    private BigDecimal mastery = BigDecimal.ZERO;

    @Column(nullable = false)
    private int attempts;

    @Column(name = "correct_answers", nullable = false)
    private int correctAnswers;

    @Column(name = "last_evaluated_at")
    private Instant lastEvaluatedAt;

    protected ConceptMastery() {
    }

    public ConceptMastery(UUID studentId, UUID moduleId, String concept) {
        this.studentId = studentId;
        this.moduleId = moduleId;
        this.concept = concept;
    }

    public void recordResult(boolean correct, Instant now) {
        attempts++;
        if (correct) {
            correctAnswers++;
        }
        mastery = BigDecimal.valueOf(correctAnswers)
                .multiply(BigDecimal.valueOf(100))
                .divide(BigDecimal.valueOf(attempts), 2, RoundingMode.HALF_UP);
        lastEvaluatedAt = now;
    }

    public UUID getId() {
        return id;
    }

    public UUID getStudentId() {
        return studentId;
    }

    public UUID getModuleId() {
        return moduleId;
    }

    public String getConcept() {
        return concept;
    }

    public BigDecimal getMastery() {
        return mastery;
    }

    public int getAttempts() {
        return attempts;
    }

    public int getCorrectAnswers() {
        return correctAnswers;
    }

    public Instant getLastEvaluatedAt() {
        return lastEvaluatedAt;
    }
}
