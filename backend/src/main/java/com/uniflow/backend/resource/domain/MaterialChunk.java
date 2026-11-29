package com.uniflow.backend.resource.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "material_chunks")
public class MaterialChunk {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "material_version_id", nullable = false)
    private UUID materialVersionId;

    @Column(name = "page_number", nullable = false)
    private int pageNumber;

    @Column(nullable = false)
    private int ordinal;

    @Column(columnDefinition = "text", nullable = false)
    private String content;

    @Column(name = "token_count", nullable = false)
    private int tokenCount;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    protected MaterialChunk() {
    }

    public MaterialChunk(UUID materialVersionId, int pageNumber, int ordinal, String content,
                         int tokenCount, Instant now) {
        this.materialVersionId = materialVersionId;
        this.pageNumber = pageNumber;
        this.ordinal = ordinal;
        this.content = content;
        this.tokenCount = tokenCount;
        this.createdAt = now;
    }

    public UUID getId() {
        return id;
    }

    public UUID getMaterialVersionId() {
        return materialVersionId;
    }

    public int getPageNumber() {
        return pageNumber;
    }

    public int getOrdinal() {
        return ordinal;
    }

    public String getContent() {
        return content;
    }

    public int getTokenCount() {
        return tokenCount;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
