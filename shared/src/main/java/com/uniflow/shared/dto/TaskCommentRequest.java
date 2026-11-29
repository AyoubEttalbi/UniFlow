package com.uniflow.shared.dto;

import java.util.UUID;

public record TaskCommentRequest(String body, UUID parentCommentId) {
}
