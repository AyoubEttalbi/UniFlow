package com.uniflow.backend.identity.application;

import com.uniflow.backend.common.error.ApiException;
import com.uniflow.backend.common.security.SecurityPrincipal;
import com.uniflow.backend.identity.domain.RefreshToken;
import com.uniflow.backend.identity.domain.User;
import com.uniflow.backend.identity.domain.UserStatus;
import com.uniflow.backend.identity.infrastructure.RefreshTokenRepository;
import com.uniflow.backend.identity.infrastructure.UserRepository;
import com.uniflow.shared.dto.TokenResponse;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Instant;
import java.util.Base64;
import java.util.Date;
import java.util.HexFormat;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class TokenService {

    private final SecretKey signingKey;
    private final long accessTokenExpirationSeconds;
    private final long refreshTokenExpirationSeconds;
    private final RefreshTokenRepository refreshTokenRepository;
    private final UserRepository userRepository;
    private final Clock clock;
    private final SecureRandom secureRandom = new SecureRandom();

    public TokenService(
            @Value("${app.security.jwt.secret}") String secret,
            @Value("${app.security.jwt.access-token-expiration-seconds:900}") long accessTokenExpirationSeconds,
            @Value("${app.security.jwt.refresh-token-expiration-seconds:604800}") long refreshTokenExpirationSeconds,
            RefreshTokenRepository refreshTokenRepository,
            UserRepository userRepository,
            Clock clock
    ) {
        byte[] keyBytes = secret.getBytes(StandardCharsets.UTF_8);
        if (keyBytes.length < 32) {
            throw new IllegalStateException("JWT_SECRET must be at least 32 bytes");
        }
        this.signingKey = Keys.hmacShaKeyFor(keyBytes);
        this.accessTokenExpirationSeconds = accessTokenExpirationSeconds;
        this.refreshTokenExpirationSeconds = refreshTokenExpirationSeconds;
        this.refreshTokenRepository = refreshTokenRepository;
        this.userRepository = userRepository;
        this.clock = clock;
    }

    public String generateAccessToken(User user) {
        Instant now = clock.instant();
        Instant exp = now.plusSeconds(accessTokenExpirationSeconds);

        List<String> roleCodes = user.getRoles().stream()
                .map(r -> r.getCode())
                .sorted()
                .toList();

        return Jwts.builder()
                .subject(user.getId().toString())
                .claim("school", user.getSchoolId().toString())
                .claim("email", user.getEmail())
                .claim("roles", roleCodes)
                .id(UUID.randomUUID().toString())
                .issuedAt(Date.from(now))
                .expiration(Date.from(exp))
                .signWith(signingKey)
                .compact();
    }

    public Optional<SecurityPrincipal> parseAccessToken(String token) {
        try {
            Claims claims = Jwts.parser()
                    .verifyWith(signingKey)
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();

            UUID userId = UUID.fromString(claims.getSubject());
            UUID schoolId = UUID.fromString(claims.get("school", String.class));
            String email = claims.get("email", String.class);

            @SuppressWarnings("unchecked")
            List<String> roleList = claims.get("roles", List.class);
            Set<String> roles = roleList == null ? Set.of() : Set.copyOf(roleList);

            return Optional.of(new SecurityPrincipal(userId, schoolId, email, roles));
        } catch (JwtException | IllegalArgumentException e) {
            return Optional.empty();
        }
    }

    @Transactional
    public TokenResponse createTokens(User user) {
        String accessToken = generateAccessToken(user);
        String rawRefreshToken = generateSecureOpaqueToken();
        String tokenHash = hashToken(rawRefreshToken);

        UUID familyId = UUID.randomUUID();
        Instant expiresAt = clock.instant().plusSeconds(refreshTokenExpirationSeconds);

        RefreshToken tokenEntity = new RefreshToken(user.getId(), familyId, tokenHash, expiresAt);
        refreshTokenRepository.save(tokenEntity);

        return new TokenResponse(accessToken, rawRefreshToken, accessTokenExpirationSeconds);
    }

    @Transactional(noRollbackFor = ApiException.class)
    public TokenResponse rotateRefreshToken(String rawRefreshToken) {
        Instant now = clock.instant();
        String tokenHash = hashToken(rawRefreshToken);

        RefreshToken existing = refreshTokenRepository.findByTokenHashForUpdate(tokenHash)
                .orElseThrow(() -> ApiException.unauthorized("INVALID_REFRESH_TOKEN", "Invalid refresh token"));

        // Reuse detection: if already revoked, revoke the entire family!
        if (existing.isRevoked()) {
            refreshTokenRepository.revokeFamily(existing.getFamilyId(), now);
            throw ApiException.unauthorized("REVOKED_REFRESH_TOKEN", "Refresh token was revoked; family invalidated");
        }

        if (existing.isExpired(now)) {
            existing.setRevokedAt(now);
            refreshTokenRepository.save(existing);
            throw ApiException.unauthorized("EXPIRED_REFRESH_TOKEN", "Refresh token has expired");
        }

        User user = userRepository.findById(existing.getUserId())
                .orElseThrow(() -> ApiException.unauthorized("USER_NOT_FOUND", "User not found"));

        if (user.getStatus() != UserStatus.ACTIVE) {
            refreshTokenRepository.revokeFamily(existing.getFamilyId(), now);
            throw ApiException.unauthorized("ACCOUNT_INACTIVE", "Your account is not active");
        }

        // Create new token in the same family
        String newRaw = generateSecureOpaqueToken();
        String newHash = hashToken(newRaw);
        Instant newExpiresAt = now.plusSeconds(refreshTokenExpirationSeconds);

        RefreshToken nextToken = new RefreshToken(user.getId(), existing.getFamilyId(), newHash, newExpiresAt);
        nextToken = refreshTokenRepository.save(nextToken);

        // Mark existing as revoked and replaced
        existing.setRevokedAt(now);
        existing.setReplacedById(nextToken.getId());
        refreshTokenRepository.save(existing);

        String newAccess = generateAccessToken(user);
        return new TokenResponse(newAccess, newRaw, accessTokenExpirationSeconds);
    }

    @Transactional
    public void revokeRefreshToken(String rawRefreshToken) {
        String tokenHash = hashToken(rawRefreshToken);
        refreshTokenRepository.findByTokenHash(tokenHash)
                .ifPresent(token -> {
                    token.setRevokedAt(clock.instant());
                    refreshTokenRepository.save(token);
                });
    }

    private String generateSecureOpaqueToken() {
        byte[] bytes = new byte[32];
        secureRandom.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    public static String hashToken(String rawToken) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(rawToken.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 not supported", e);
        }
    }
}
