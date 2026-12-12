package com.uniflow.shared.dto;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Partial admin update: change the account status, reset the password, or both. */
public record UpdateUserRequest(
        @Pattern(regexp = "ACTIVE|INACTIVE|SUSPENDED", message = "status must be ACTIVE, INACTIVE or SUSPENDED")
        String status,
        @Size(min = 8, max = 128, message = "password must be between 8 and 128 characters")
        String password
) {
}
