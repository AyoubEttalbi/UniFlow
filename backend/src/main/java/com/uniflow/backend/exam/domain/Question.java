package com.uniflow.backend.exam.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "questions")
public class Question {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "quiz_id", nullable = false)
    private UUID quizId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private QuestionType type;

    @Column(columnDefinition = "text", nullable = false)
    private String prompt;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb")
    private String options;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "correct_answer", columnDefinition = "jsonb", nullable = false)
    private String correctAnswer;

    @Column(columnDefinition = "text")
    private String explanation;

    @Column(nullable = false, length = 120)
    private String concept;

    @Column(nullable = false, precision = 4, scale = 2)
    private BigDecimal points;

    @Column(name = "source_material_version_id")
    private UUID sourceMaterialVersionId;

    @Column(name = "source_page")
    private Integer sourcePage;

    @Column(nullable = false)
    private int position;

    protected Question() {
    }

    public Question(UUID quizId, QuestionType type, String prompt, String options, String correctAnswer,
                    String explanation, String concept, BigDecimal points, UUID sourceMaterialVersionId,
                    Integer sourcePage, int position) {
        this.quizId = quizId;
        this.type = type;
        this.prompt = prompt;
        this.options = options;
        this.correctAnswer = correctAnswer;
        this.explanation = explanation;
        this.concept = concept;
        this.points = points;
        this.sourceMaterialVersionId = sourceMaterialVersionId;
        this.sourcePage = sourcePage;
        this.position = position;
    }

    public UUID getId() {
        return id;
    }

    public UUID getQuizId() {
        return quizId;
    }

    public QuestionType getType() {
        return type;
    }

    public String getPrompt() {
        return prompt;
    }

    public String getOptions() {
        return options;
    }

    public String getCorrectAnswer() {
        return correctAnswer;
    }

    public String getExplanation() {
        return explanation;
    }

    public String getConcept() {
        return concept;
    }

    public BigDecimal getPoints() {
        return points;
    }

    public UUID getSourceMaterialVersionId() {
        return sourceMaterialVersionId;
    }

    public Integer getSourcePage() {
        return sourcePage;
    }

    public int getPosition() {
        return position;
    }
}
