package com.dinecentral.assistant;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Reads the model's reply, which we asked to be a small JSON object {"reply": "...", "dishIds": [1, 2]}. */
final class AnswerParser {

    private static final ObjectMapper JSON = new ObjectMapper();
    static final int MAX_REPLY_CHARS = 1200;

    private AnswerParser() {
    }

    static Optional<AssistantLlm.LlmAnswer> parse(String text) {
        if (text == null) {
            return Optional.empty();
        }
        int start = text.indexOf('{');
        int end = text.lastIndexOf('}');
        if (start < 0 || end <= start) {
            return Optional.empty();
        }
        try {
            JsonNode node = JSON.readTree(text.substring(start, end + 1));
            String reply = node.path("reply").asText("").strip();
            if (reply.isEmpty()) {
                return Optional.empty();
            }
            if (reply.length() > MAX_REPLY_CHARS) {
                reply = reply.substring(0, MAX_REPLY_CHARS).strip() + "…";
            }
            List<Long> ids = new ArrayList<>();
            for (JsonNode id : node.path("dishIds")) {
                if (id.canConvertToLong()) {
                    ids.add(id.asLong());
                }
            }
            return Optional.of(new AssistantLlm.LlmAnswer(reply, ids));
        } catch (Exception e) {
            return Optional.empty();
        }
    }
}
