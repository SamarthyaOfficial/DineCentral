package com.dinecentral.fulfilment;

import com.dinecentral.auth.AuthUser;
import com.dinecentral.order.OrderStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.util.EnumSet;
import java.util.List;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Kitchen and counter APIs. WHO may call each address is set in SecurityConfig
 * (/api/kitchen/** = kitchen + manager, /api/counter/** = counter staff + manager).
 */
@RestController
@RequestMapping("/api")
public class FulfilmentController {

    public record StatusChange(@NotNull OrderStatus status) {
    }

    private final FulfilmentService service;

    public FulfilmentController(FulfilmentService service) {
        this.service = service;
    }

    /** The kitchen queue: paid orders waiting, being prepared, or ready for pick-up. */
    @GetMapping("/kitchen/orders")
    public List<KitchenOrderDto> kitchenQueue(@AuthenticationPrincipal AuthUser me, @RequestParam(required = false) Long branchId) {
        return service.queue(me, branchId, EnumSet.of(OrderStatus.PAID, OrderStatus.PREPARING, OrderStatus.READY));
    }

    @PostMapping("/kitchen/orders/{id}/status")
    public KitchenOrderDto kitchenMove(@AuthenticationPrincipal AuthUser me, @PathVariable Long id, @Valid @RequestBody StatusChange body) {
        return service.advance(me, id, body.status());
    }

    /** The counter only cares about food that is ready to hand over. */
    @GetMapping("/counter/orders")
    public List<KitchenOrderDto> counterQueue(@AuthenticationPrincipal AuthUser me, @RequestParam(required = false) Long branchId) {
        return service.queue(me, branchId, EnumSet.of(OrderStatus.READY));
    }

    @PostMapping("/counter/orders/{id}/complete")
    public KitchenOrderDto counterComplete(@AuthenticationPrincipal AuthUser me, @PathVariable Long id) {
        return service.advance(me, id, OrderStatus.COMPLETED);
    }
}
