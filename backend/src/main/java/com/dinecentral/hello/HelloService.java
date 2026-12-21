package com.dinecentral.hello;

import java.time.Clock;
import java.time.Instant;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * SERVICE: where business logic lives. Here it is tiny (load a greeting, stamp the time),
 * but the same layer will later calculate order totals and enforce status rules.
 *
 * Dependencies (repository, clock) come in through the constructor. That is
 * "dependency injection": Spring builds the objects and hands them to us, and in tests
 * we can hand in fakes instead. A Clock is injected (instead of calling Instant.now())
 * so tests can freeze time.
 */
@Service
public class HelloService {

    private static final String FALLBACK = "Hello from DineCentral (no greeting found in the database)";

    private final GreetingRepository repository;
    private final Clock clock;

    public HelloService(GreetingRepository repository, Clock clock) {
        this.repository = repository;
        this.clock = clock;
    }

    // readOnly = true: tells Spring/Hibernate this method only reads, which allows optimizations.
    @Transactional(readOnly = true)
    public HelloResponse hello() {
        String message = repository.findFirstByOrderByIdAsc()
                .map(Greeting::getMessage)
                .orElse(FALLBACK);
        return new HelloResponse(message, Instant.now(clock));
    }
}
