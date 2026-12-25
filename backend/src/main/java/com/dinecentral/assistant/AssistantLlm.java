package com.dinecentral.assistant;

import java.util.List;
import java.util.Optional;

/**
 * The optional AI model behind the assistant. It sees ONLY dishes that already passed the safety rules and may
 * only answer with ids from that list. If it is off, fails or says something we cannot use, the assistant falls
 * back to its built-in answer, so the feature never depends on the AI being available.
 */
public interface AssistantLlm {

    /** False when no API key is configured. */
    boolean enabled();

    /** @return the model's answer, or empty if it could not be used (error, refusal, unreadable reply) */
    Optional<LlmAnswer> answer(String systemPrompt, List<AssistantTurn> turns);

    record LlmAnswer(String reply, List<Long> dishIds) {
    }
}
