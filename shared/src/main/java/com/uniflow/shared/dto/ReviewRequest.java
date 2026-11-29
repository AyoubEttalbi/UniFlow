package com.uniflow.shared.dto;

import java.math.BigDecimal;

public record ReviewRequest(String decision, String feedback, BigDecimal score, BigDecimal maxScore) {
}
