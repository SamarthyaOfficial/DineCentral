package com.dinecentral.live;

import java.io.IOException;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

/** Adapts Spring's SseEmitter (one open browser connection) to the broadcaster's Subscriber. */
class SseSubscriber implements OrderEventBroadcaster.Subscriber {

    private final SseEmitter emitter;

    SseSubscriber(SseEmitter emitter) {
        this.emitter = emitter;
    }

    @Override
    public boolean send(String eventName, String data) {
        try {
            emitter.send(SseEmitter.event().name(eventName).data(data));
            return true;
        } catch (IOException | IllegalStateException e) {
            return false; // the browser went away
        }
    }

    @Override
    public boolean heartbeat() {
        try {
            emitter.send(SseEmitter.event().comment("keepalive"));
            return true;
        } catch (IOException | IllegalStateException e) {
            return false;
        }
    }

    @Override
    public void close() {
        emitter.complete();
    }
}
