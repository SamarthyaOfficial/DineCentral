package com.dinecentral.assistant;

import java.util.List;
import java.util.Optional;

/** Used when no ANTHROPIC_API_KEY is set: the assistant then runs on its built-in rules only. */
public class DisabledAssistantLlm implements AssistantLlm {

    @Override
    public boolean enabled() {
        return false;
    }

    @Override
    public Optional<LlmAnswer> answer(String systemPrompt, List<AssistantTurn> turns) {
        return Optional.empty();
    }
}
