package com.dinecentral.order;

import com.dinecentral.auth.AuthUser;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Customer-facing order API. SecurityConfig already requires login for /api/orders/**, and
 * the user id ALWAYS comes from the verified token (@AuthenticationPrincipal), never from the
 * URL or body, so one user cannot act as another.
 */
@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public OrderDto create(@AuthenticationPrincipal AuthUser user, @Valid @RequestBody CreateOrderRequest request) {
        return orderService.create(user.id(), request);
    }

    @GetMapping
    public List<OrderDto> mine(@AuthenticationPrincipal AuthUser user) {
        return orderService.listMine(user.id());
    }

    @GetMapping("/{id}")
    public OrderDto one(@AuthenticationPrincipal AuthUser user, @PathVariable Long id) {
        return orderService.getMine(user.id(), id);
    }

    @PostMapping("/{id}/checkout")
    public CheckoutResponse checkout(@AuthenticationPrincipal AuthUser user, @PathVariable Long id) {
        return orderService.startCheckout(user.id(), id);
    }

    @PostMapping("/{id}/collected")
    public OrderDto collected(@AuthenticationPrincipal AuthUser user, @PathVariable Long id) {
        return orderService.markCollected(user.id(), id);
    }

    @PostMapping("/{id}/confirm-payment")
    public OrderDto confirm(@AuthenticationPrincipal AuthUser user, @PathVariable Long id,
                            @Valid @RequestBody ConfirmPaymentRequest request) {
        return orderService.confirmPayment(user.id(), id, request.reference());
    }
}
