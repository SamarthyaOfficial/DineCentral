package com.dinecentral.delivery;

import com.dinecentral.auth.AuthUser;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** The rider's screen (locked to riders in SecurityConfig). */
@RestController
@RequestMapping("/api/rider/orders")
public class RiderController {

    private final RiderService riders;

    public RiderController(RiderService riders) {
        this.riders = riders;
    }

    @GetMapping
    public RiderService.Board board(@AuthenticationPrincipal AuthUser me) {
        return riders.board(me);
    }

    @PostMapping("/{id}/accept")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void accept(@AuthenticationPrincipal AuthUser me, @PathVariable Long id) {
        riders.accept(me, id);
    }

    @PostMapping("/{id}/picked-up")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void pickedUp(@AuthenticationPrincipal AuthUser me, @PathVariable Long id) {
        riders.pickedUp(me, id);
    }

    @PostMapping("/{id}/delivered")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delivered(@AuthenticationPrincipal AuthUser me, @PathVariable Long id) {
        riders.delivered(me, id);
    }
}
