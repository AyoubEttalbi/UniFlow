package com.uniflow.backend.identity.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.uniflow.backend.config.RateLimitProperties;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;

class AuthRateLimitFilterTest {

    private final Clock clock = Clock.fixed(Instant.parse("2026-11-29T12:00:00Z"), ZoneOffset.UTC);

    @Test
    void blocksRequestsOverTheConfiguredLimit() throws Exception {
        AuthRateLimitFilter filter = new AuthRateLimitFilter(
                new RateLimitProperties(true, 2, 2), clock, new ObjectMapper().registerModule(new JavaTimeModule()));
        MockHttpServletResponse first = new MockHttpServletResponse();
        filter.doFilter(request("/api/v1/auth/login"), first, new MockFilterChain());
        MockHttpServletResponse second = new MockHttpServletResponse();
        filter.doFilter(request("/api/v1/auth/login"), second, new MockFilterChain());
        assertThat(first.getStatus()).isEqualTo(200);
        assertThat(second.getStatus()).isEqualTo(200);
        MockHttpServletResponse rejected = new MockHttpServletResponse();
        filter.doFilter(request("/api/v1/auth/login"), rejected, new MockFilterChain());
        assertThat(rejected.getStatus()).isEqualTo(429);
        assertThat(rejected.getHeader("Retry-After")).isNotBlank();
    }

    @Test
    void refreshHasItsOwnBucketAndOtherPathsAreIgnoredWhenEnabled() throws Exception {
        AuthRateLimitFilter filter = new AuthRateLimitFilter(
                new RateLimitProperties(true, 2, 1), clock, new ObjectMapper().registerModule(new JavaTimeModule()));
        MockHttpServletResponse ping = new MockHttpServletResponse();
        filter.doFilter(request("/api/v1/ping"), ping, new MockFilterChain());
        assertThat(ping.getStatus()).isEqualTo(200);
        filter.doFilter(request("/api/v1/auth/refresh"), new MockHttpServletResponse(), new MockFilterChain());
        MockHttpServletResponse rejected = new MockHttpServletResponse();
        filter.doFilter(request("/api/v1/auth/refresh"), rejected, new MockFilterChain());
        assertThat(rejected.getStatus()).isEqualTo(429);
    }

    @Test
    void ignoresOtherPathsWhenDisabled() throws Exception {
        AuthRateLimitFilter disabled = new AuthRateLimitFilter(
                new RateLimitProperties(false, 1, 1), clock, new ObjectMapper().registerModule(new JavaTimeModule()));
        MockHttpServletResponse response = new MockHttpServletResponse();
        disabled.doFilter(request("/api/v1/ping"), response, new MockFilterChain());
        assertThat(response.getStatus()).isEqualTo(200);
    }

    private MockHttpServletRequest request(String path) {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", path);
        request.setRemoteAddr("203.0.113.7");
        return request;
    }
}
