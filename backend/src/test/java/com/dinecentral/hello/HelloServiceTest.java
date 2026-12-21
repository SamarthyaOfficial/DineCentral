package com.dinecentral.hello;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/**
 * UNIT TEST: tests one class in isolation, with no Spring and no database.
 * The repository is a Mockito "mock" (a fake we control) and the clock is frozen.
 * Fast (milliseconds) and precise, ideal for business rules.
 */
class HelloServiceTest {

    private final Clock fixedClock =
            Clock.fixed(Instant.parse("2026-01-01T12:00:00Z"), ZoneOffset.UTC);

    @Test
    void returnsMessageFromDatabaseAndStampsTime() {
        GreetingRepository repo = mock(GreetingRepository.class);
        when(repo.findFirstByOrderByIdAsc()).thenReturn(Optional.of(new Greeting("Hi!")));

        HelloResponse response = new HelloService(repo, fixedClock).hello();

        assertThat(response.message()).isEqualTo("Hi!");
        assertThat(response.servedAt()).isEqualTo(Instant.parse("2026-01-01T12:00:00Z"));
    }

    @Test
    void fallsBackWhenTableIsEmpty() {
        GreetingRepository repo = mock(GreetingRepository.class);
        when(repo.findFirstByOrderByIdAsc()).thenReturn(Optional.empty());

        HelloResponse response = new HelloService(repo, fixedClock).hello();

        assertThat(response.message()).contains("no greeting found");
    }
}
