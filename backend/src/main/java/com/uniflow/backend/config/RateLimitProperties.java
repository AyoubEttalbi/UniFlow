package com.uniflow.backend.config;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "app.rate-limit")
public record RateLimitProperties(
        boolean enabled,
        @Min(1) @Max(10000) int loginPerMinute,
        @Min(1) @Max(10000) int refreshPerMinute
) {
    public RateLimitProperties {
    }

    public RateLimitProperties() {
        this(true, 100, 200);
    }
}
