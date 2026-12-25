package com.dinecentral.order;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/** API shape for an order. Money fields are computed server-side from snapshotted prices. */
public record OrderDto(
        Long id,
        String status,
        BigDecimal total,
        Long branchId,
        String branchName,
        Instant createdAt,
        Instant paidAt,
        List<Line> items,
        String fulfilmentType,
        BigDecimal deliveryFee,
        String deliveryAddress,
        String deliveryPhone,
        String riderName,
        String trackingUrl,
        Instant outForDeliveryAt,
        Instant deliveredAt) {

    public record Line(Long menuItemId, String name, BigDecimal unitPrice, int quantity, BigDecimal lineTotal) {
    }

    static OrderDto from(Order o) {
        return new OrderDto(
                o.getId(), o.getStatus().name(), o.getTotal(),
                o.getBranch().getId(), o.getBranch().getName(),
                o.getCreatedAt(), o.getPaidAt(),
                o.getItems().stream()
                        .map(i -> new Line(i.getMenuItemId(), i.getItemName(), i.getUnitPrice(),
                                i.getQuantity(), i.lineTotal()))
                        .toList(),
                o.getFulfilmentType(), o.getDeliveryFee(), o.getDeliveryAddress(), o.getDeliveryPhone(),
                o.getRider() == null ? null : o.getRider().getFullName(), o.getDeliveryTrackingUrl(),
                o.getOutForDeliveryAt(), o.getDeliveredAt());
    }
}
