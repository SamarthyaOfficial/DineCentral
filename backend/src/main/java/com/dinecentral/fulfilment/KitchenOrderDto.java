package com.dinecentral.fulfilment;

import com.dinecentral.order.Order;
import java.time.Instant;
import java.util.List;

/** What the kitchen and counter screens need: no prices and no customer details (they don't need them). */
public record KitchenOrderDto(Long id, String status, Instant paidAt, Long branchId, List<Line> items, String fulfilmentType) {

    public record Line(String name, int quantity) {
    }

    static KitchenOrderDto from(Order o) {
        return new KitchenOrderDto(
                o.getId(), o.getStatus().name(), o.getPaidAt(), o.getBranch().getId(),
                o.getItems().stream().map(i -> new Line(i.getItemName(), i.getQuantity())).toList(),
                o.getFulfilmentType());
    }
}
