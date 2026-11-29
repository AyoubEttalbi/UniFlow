package com.uniflow.backend.resource.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "generated_questions")
public class GeneratedQuestion {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "material_version_id", nullable = false)
    private UUID materialVersionId;

    @Column(name = "module_id", nullable = false)
    private UUID moduleId;

    @Column(nullable = false, length = 120)
    private String concept;

    @Column(nullable = false, length = 16)
    private String type;

    @Column(columnDefinition = "text", nullable = false)
    private String prompt;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb", nullable = false)
    private String payload;

    @Column(name = "source_page")
    private Integer sourcePage;

    @Column(nullable = false, length = 16)
    private String status;

    @Column(name = "reviewed_by")
    private UUID reviewedBy;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    protected GeneratedQuestion() {
    }

    public GeneratedQuestion(UUID materialVersionId, UUID moduleId, String concept, String type,
                             String prompt, String payload, Integer sourcePage, String status,
                             UUID reviewedBy, Instant now) {
        this.materialVersionId = materialVersionId;
        this.moduleId = moduleId;
        this.concept = concept;
        this.type = type;
        this.prompt = prompt;
        this.payload = payload;
        this.sourcePage = sourcePage;
        this.status = status;
        this.reviewedBy = reviewedBy;
        this.createdAt = now;
    }

    public UUID getId() {
        return id;
    }

    public UUID getMaterialVersionId() {
        return materialVersionId;
    }

    public UUID getModuleId() {
        return moduleId;
    }

    public String getConcept() {
        return concept;
    }

    public String getType() {
        return type;
    }

    public String getPrompt() {
        return prompt;
    }

    public String getPayload() {
        return payload;
    }

    public Integer getSourcePage() {
        return sourcePage;
    }

    public String getStatus() {
        return status;
    }

    public UUID getReviewedBy() {
        return reviewedBy;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
