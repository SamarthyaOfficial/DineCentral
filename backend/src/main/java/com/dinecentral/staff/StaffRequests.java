package com.dinecentral.staff;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;

public final class StaffRequests {

    private StaffRequests() {
    }

    /** The manager chooses the first password and tells the employee. (A real product would email an invite link instead.) */
    public record CreateEmployee(
            @NotBlank @Email @Size(max = 255) String email,
            @NotBlank @Size(max = 100) String fullName,
            @NotBlank String role,
            @NotNull Long branchId,
            @NotBlank @Size(min = 8, max = 72, message = "must be 8 to 72 characters") String password,
            @Size(max = 30) String phone,
            @Size(max = 80) String jobTitle) {
    }

    /** Every field is optional; null means "leave unchanged". */
    public record UpdateEmployee(@Size(max = 30) String phone, @Size(max = 80) String jobTitle, Long branchId, Boolean active) {
    }

    public record CreateShift(@NotNull Long userId, @NotNull Instant startsAt, @NotNull Instant endsAt, @Size(max = 200) String note) {
    }
}
