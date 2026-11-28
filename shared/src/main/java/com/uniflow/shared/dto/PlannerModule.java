package com.uniflow.shared.dto;

import java.util.UUID;

public record PlannerModule(
        UUID id,
        String code,
        String name
) {
}
