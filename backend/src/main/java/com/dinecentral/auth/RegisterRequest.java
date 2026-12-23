package com.dinecentral.auth;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Incoming JSON for sign-up, validated by Bean Validation when the controller uses @Valid.
 * Notice there is NO role field: self-registration always creates a CUSTOMER. If clients
 * could send a role, anyone could make themselves a manager ("mass assignment" bug).
 * Password max 72: BCrypt only uses the first 72 bytes.
 */
public record RegisterRequest(
        @NotBlank @Email @Size(max = 255) String email,
        @NotBlank @Size(min = 8, max = 72, message = "must be 8 to 72 characters") String password,
        @NotBlank @Size(max = 100) String fullName) {
}
