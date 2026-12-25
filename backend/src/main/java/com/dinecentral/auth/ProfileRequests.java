package com.dinecentral.auth;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** What a signed-in person may change about their own account. (Never their role or branch.) */
public final class ProfileRequests {

    private ProfileRequests() {
    }

    public record Rename(@NotBlank @Size(max = 100) String fullName) {
    }

    public record NewPassword(@NotBlank String currentPassword,
                              @NotBlank @Size(min = 8, max = 72, message = "Use 8 to 72 characters") String newPassword) {
    }
}
