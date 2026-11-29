package com.uniflow.shared.dto;

public record TaskProgressRequest(String status, Integer progressPercent, Long version) {
}
