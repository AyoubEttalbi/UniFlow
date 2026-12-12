package com.uniflow.shared.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CreateUserRequest(
        @NotBlank(message = "email must not be blank")
        @Email(message = "email must be a valid address")
        @Size(max = 255, message = "email must be at most 255 characters")
        String email,
        @NotBlank(message = "firstName must not be blank")
        @Size(max = 80, message = "firstName must be at most 80 characters")
        String firstName,
        @NotBlank(message = "lastName must not be blank")
        @Size(max = 80, message = "lastName must be at most 80 characters")
        String lastName,
        @NotBlank(message = "role must not be blank")
        @Pattern(regexp = "STUDENT|TEACHER|ADMIN", message = "role must be STUDENT, TEACHER or ADMIN")
        String role,
        @NotBlank(message = "password must not be blank")
        @Size(min = 8, max = 128, message = "password must be between 8 and 128 characters")
        String password
) {
}
