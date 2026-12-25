package com.dinecentral.order;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** The whole restaurant's order history. Managers only (everything under /api/manager is locked to them). */
@RestController
public class ManagerOrderController {

    public record Item(String name, int quantity) {
    }

    public record Row(Long id, String status, BigDecimal total, String branchName, String customerName,
                      Instant createdAt, Instant paidAt, List<Item> items) {
    }

    public record History(List<Row> orders, int page, int totalPages, long totalOrders) {
    }

    static final int PAGE_SIZE = 20;

    private final OrderRepository orders;

    public ManagerOrderController(OrderRepository orders) {
        this.orders = orders;
    }

    @GetMapping("/api/manager/orders")
    @Transactional(readOnly = true)
    public History history(@RequestParam(required = false) Long branchId,
                           @RequestParam(required = false) OrderStatus status,
                           @RequestParam(defaultValue = "0") int page) {
        Page<Order> result = orders.history(branchId, status, PageRequest.of(Math.max(0, page), PAGE_SIZE));
        List<Row> rows = result.getContent().stream()
                .map(o -> new Row(o.getId(), o.getStatus().name(), o.getTotal(), o.getBranch().getName(), o.getUser().getFullName(),
                        o.getCreatedAt(), o.getPaidAt(),
                        o.getItems().stream().map(i -> new Item(i.getItemName(), i.getQuantity())).toList()))
                .toList();
        return new History(rows, result.getNumber(), result.getTotalPages(), result.getTotalElements());
    }
}
