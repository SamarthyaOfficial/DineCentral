package com.dinecentral.assistant;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class AssistantConfig {

    /** The AI is optional: with no ANTHROPIC_API_KEY the assistant still works from its built-in rules. */
    @Bean
    public AssistantLlm assistantLlm(@Value("${app.assistant.api-key:}") String apiKey,
                                     @Value("${app.assistant.model:claude-opus-5-5}") String model) {
        return apiKey == null || apiKey.isBlank() ? new DisabledAssistantLlm() : new AnthropicAssistantLlm(apiKey.trim(), model);
    }
}
