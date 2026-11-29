package com.uniflow.shared.dto;

import java.time.Instant;

public record GroupRequest(String name, Instant inviteCodeExpiresAt) {
}
