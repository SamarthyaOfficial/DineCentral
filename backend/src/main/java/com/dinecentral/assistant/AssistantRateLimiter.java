package com.dinecentral.assistant;

import com.dinecentral.common.TooManyRequestsException;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Component;

/** Each person may ask the assistant at most LIMIT times per WINDOW. Protects cost (AI calls are billed) and abuse. */
@Component
public class AssistantRateLimiter {

    static final int LIMIT = 20;
    static final long WINDOW_MS = 10 * 60 * 1000L;

    private final Map<Long, Deque<Long>> recent = new ConcurrentHashMap<>();

    public void check(Long userId) {
        check(userId, System.currentTimeMillis());
    }

    void check(Long userId, long now) {
        Deque<Long> times = recent.computeIfAbsent(userId, id -> new ArrayDeque<>());
        synchronized (times) {
            while (!times.isEmpty() && now - times.peekFirst() > WINDOW_MS) {
                times.pollFirst();
            }
            if (times.size() >= LIMIT) {
                throw new TooManyRequestsException("You have asked a lot of questions in a short time. Please wait a few minutes and try again.");
            }
            times.addLast(now);
        }
    }
}
