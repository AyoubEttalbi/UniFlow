package com.uniflow.backend.identity.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.uniflow.backend.config.RateLimitProperties;
import com.uniflow.shared.dto.ApiError;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Clock;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

@Component
public class AuthRateLimitFilter extends OncePerRequestFilter {

    private final RateLimitProperties properties;
    private final Clock clock;
    private final ObjectMapper objectMapper;
    private final Map<String, Window> windows = new ConcurrentHashMap<>();

    public AuthRateLimitFilter(RateLimitProperties properties, Clock clock, ObjectMapper objectMapper) {
        this.properties = properties;
        this.clock = clock;
        this.objectMapper = objectMapper;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        if (!properties.enabled()) {
            return true;
        }
        String path = request.getRequestURI();
        return !"/api/v1/auth/login".equals(path) && !"/api/v1/auth/refresh".equals(path);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String path = request.getRequestURI();
        int limit = "/api/v1/auth/login".equals(path)
                ? properties.loginPerMinute()
                : properties.refreshPerMinute();
        String key = path + "|" + clientIp(request);
        long epochSecond = clock.instant().getEpochSecond();
        long minute = epochSecond / 60;
        Window window = windows.compute(key, (ignored, existing) -> {
            if (existing == null || existing.minute() != minute) {
                return new Window(minute, new AtomicInteger(1));
            }
            existing.count().incrementAndGet();
            return existing;
        });
        if (window.count().get() > limit) {
            response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            response.setHeader("Retry-After", String.valueOf(60 - (epochSecond % 60)));
            objectMapper.writeValue(response.getOutputStream(), ApiError.of(
                    "RATE_LIMITED", "Too many requests. Please try again shortly.", clock.instant()));
            return;
        }
        if (windows.size() > 10000) {
            windows.entrySet().removeIf(entry -> entry.getValue().minute() < minute - 1);
        }
        filterChain.doFilter(request, response);
    }

    private String clientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }

    private record Window(long minute, AtomicInteger count) {
    }
}
