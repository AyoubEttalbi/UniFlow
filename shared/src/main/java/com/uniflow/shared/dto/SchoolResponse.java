package com.uniflow.shared.dto;

import java.util.UUID;

public record SchoolResponse(
        UUID id,
        String code,
        String name,
        String timezone
) {
}
