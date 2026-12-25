package com.dinecentral.assistant;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Any non-Claude provider that speaks the common "chat completions" format, such as Groq or Google Gemini
 * (both have free tiers, useful for testing). Which one is chosen by configuration only: base URL, key, model.
 *
 * The same guarantees as for Claude apply: it only sees the approved dishes, its answer is validated by
 * AssistantService, and any failure (including "rate limit reached") means the built-in answer is used.
 */
public class OpenAiCompatibleAssistantLlm implements AssistantLlm {

    private static final Logger log = LoggerFactory.getLogger(OpenAiCompatibleAssistantLlm.class);
    private static final ObjectMapper JSON = new ObjectMapper();

    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
    private final URI endpoint;
    private final String apiKey;
    private final String model;

    public OpenAiCompatibleAssistantLlm(String baseUrl, String apiKey, String model) {
        this.endpoint = URI.create(baseUrl.replaceAll("/+$", "") + "/chat/completions");
        this.apiKey = apiKey;
        this.model = model;
    }

    @Override
    public boolean enabled() {
        return true;
    }

    @Override
    public Optional<LlmAnswer> answer(String systemPrompt, List<AssistantTurn> turns) {
        try {
            ObjectNode body = JSON.createObjectNode().put("model", model).put("max_tokens", 2000);
            ArrayNode messages = body.putArray("messages");
            messages.addObject().put("role", "system").put("content", systemPrompt);
            turns.forEach(t -> messages.addObject().put("role", t.role()).put("content", t.content()));

            HttpRequest request = HttpRequest.newBuilder(endpoint)
                    .timeout(Duration.ofSeconds(40))
                    .header("Authorization", "Bearer " + apiKey)
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(JSON.writeValueAsString(body)))
                    .build();
            HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                // The status is enough to diagnose (401 bad key, 404 wrong model, 429 limit); never log the body or the chat.
                log.warn("Assistant: AI provider answered HTTP {}; using built-in suggestions", response.statusCode());
                return Optional.empty();
            }
            JsonNode content = JSON.readTree(response.body()).path("choices").path(0).path("message").path("content");
            return AnswerParser.parse(content.asText(null));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return Optional.empty();
        } catch (Exception e) {
            log.warn("Assistant: AI call failed ({}); using built-in suggestions", e.getClass().getSimpleName());
            return Optional.empty();
        }
    }
}
