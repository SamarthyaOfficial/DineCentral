package com.dinecentral.live;

import com.dinecentral.auth.AuthUser;
import com.dinecentral.common.SearchUnavailableException;
import com.dinecentral.fulfilment.FulfilmentService;
import com.dinecentral.order.OrderService;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

/**
 * Live streams (Server-Sent Events). A stream is just a normal HTTP request that the server keeps
 * open and writes to whenever something happens. Access rules are the same as the normal APIs:
 *  - kitchen / counter streams: only your own branch (managers pick one)
 *  - an order stream: only the customer who owns that order
 */
@RestController
@RequestMapping("/api")
public class LiveController {

    /** After this the connection ends and the browser reconnects (and refetches). */
    private static final long TIMEOUT_MS = 30L * 60 * 1000;

    private final OrderEventBroadcaster broadcaster;
    private final FulfilmentService fulfilment;
    private final OrderService orderService;

    public LiveController(OrderEventBroadcaster broadcaster, FulfilmentService fulfilment, OrderService orderService) {
        this.broadcaster = broadcaster;
        this.fulfilment = fulfilment;
        this.orderService = orderService;
    }

    @GetMapping(path = "/kitchen/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter kitchenStream(@AuthenticationPrincipal AuthUser me, @RequestParam(required = false) Long branchId) {
        return open(OrderEventBroadcaster.branchTopic(fulfilment.resolveBranch(me, branchId)));
    }

    @GetMapping(path = "/counter/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter counterStream(@AuthenticationPrincipal AuthUser me, @RequestParam(required = false) Long branchId) {
        return open(OrderEventBroadcaster.branchTopic(fulfilment.resolveBranch(me, branchId)));
    }

    @GetMapping(path = "/rider/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter riderStream(@AuthenticationPrincipal AuthUser me) {
        return open(OrderEventBroadcaster.branchTopic(fulfilment.resolveBranch(me, null)));
    }

    @GetMapping(path = "/orders/{id}/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter orderStream(@AuthenticationPrincipal AuthUser me, @PathVariable Long id) {
        orderService.getMine(me.id(), id); // 404 unless it is YOUR order
        return open(OrderEventBroadcaster.orderTopic(id));
    }

    private SseEmitter open(String topic) {
        SseEmitter emitter = new SseEmitter(TIMEOUT_MS);
        SseSubscriber subscriber = new SseSubscriber(emitter);
        Runnable unsubscribe = broadcaster.subscribe(topic, subscriber);
        if (unsubscribe == null) {
            throw new SearchUnavailableException("Too many live connections", null);
        }
        emitter.onCompletion(unsubscribe);
        emitter.onTimeout(emitter::complete);
        emitter.onError(e -> unsubscribe.run());
        subscriber.send("ready", "{}"); // tells the client the stream is established
        return emitter;
    }
}
