package com.dinecentral.assistant;

import static org.assertj.core.api.Assertions.assertThat;

import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/** A tiny local server plays the AI provider, so no network or key is needed. */
class OpenAiCompatibleAssistantLlmTest {

    private HttpServer server;
    private final AtomicReference<String> seenAuth = new AtomicReference<>();
    private final AtomicReference<String> seenBody = new AtomicReference<>();

    private AssistantLlm providerAnswering(int status, String body) throws Exception {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/v1/chat/completions", ex -> {
            seenAuth.set(ex.getRequestHeaders().getFirst("Authorization"));
            seenBody.set(new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            byte[] out = body.getBytes(StandardCharsets.UTF_8);
            ex.sendResponseHeaders(status, out.length);
            ex.getResponseBody().write(out);
            ex.close();
        });
        server.start();
        return new OpenAiCompatibleAssistantLlm("http://127.0.0.1:" + server.getAddress().getPort() + "/v1/", "test-key", "some-model");
    }

    @AfterEach
    void stop() {
        if (server != null) {
            server.stop(0);
        }
    }

    private final List<AssistantTurn> turns = List.of(new AssistantTurn("user", "hello"));

    @Test
    void sendsTheConversationAndReadsTheAnswer() throws Exception {
        var llm = providerAnswering(200, "{\"choices\":[{\"message\":{\"content\":\"{\\\"reply\\\":\\\"Hi!\\\",\\\"dishIds\\\":[3]}\"}}]}");
        var answer = llm.answer("the rules", turns);
        assertThat(answer).isPresent();
        assertThat(answer.get().reply()).isEqualTo("Hi!");
        assertThat(answer.get().dishIds()).containsExactly(3L);
        assertThat(seenAuth.get()).isEqualTo("Bearer test-key");
        assertThat(seenBody.get()).contains("some-model").contains("the rules").contains("hello");
    }

    @Test
    void aRateLimitOrErrorMeansNoAnswer() throws Exception {
        assertThat(providerAnswering(429, "{\"error\":\"slow down\"}").answer("s", turns)).isEmpty();
    }

    @Test
    void anUnreadableReplyMeansNoAnswer() throws Exception {
        assertThat(providerAnswering(200, "not json at all").answer("s", turns)).isEmpty();
    }
}
