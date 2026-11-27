package com.uniflow.shared.dto;

import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record EnrollStudentRequest(
        @NotNull(message = "studentId must not be null")
        UUID studentId
) {
}
