package com.dinecentral.order;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

/**
 * What the client may send: WHICH items and HOW MANY, never prices or totals.
 * Unknown JSON fields (like a sneaky "price") are simply ignored by Jackson.
 */
public record CreateOrderRequest(
        @NotNull Long branchId,
        @NotEmpty @Size(max = 50) List<@Valid Line> items,
        @Valid Delivery delivery) { // leave out for pick-up

    public CreateOrderRequest(Long branchId, List<Line> items) {
        this(branchId, items, null);
    }

    /** Where to take it. The fee is decided by the server. */
    public record Delivery(
            @NotBlank(message = "Enter the delivery address") @Size(min = 10, max = 250, message = "Enter the full address") String address,
            @NotBlank @Pattern(regexp = "\\+?[0-9 ()-]{7,20}", message = "Enter a valid phone number") String phone) {
    }

    public record Line(
            @NotNull Long menuItemId,
            @Min(1) @Max(20) int quantity) {
    }
}
