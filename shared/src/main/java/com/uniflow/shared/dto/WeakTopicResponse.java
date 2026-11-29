package com.uniflow.shared.dto;

import java.math.BigDecimal;

public record WeakTopicResponse(String concept, BigDecimal mastery, int attempts) {
}
