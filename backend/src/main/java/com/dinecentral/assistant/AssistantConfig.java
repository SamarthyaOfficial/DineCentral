package com.dinecentral.assistant;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class AssistantConfig {

    /**
     * The AI is optional. An Anthropic key wins (Claude); otherwise a key for an OpenAI-compatible provider
     * (ASSISTANT_API_KEY with ASSISTANT_BASE_URL and ASSISTANT_MODEL); otherwise the built-in rules only.
     */
    @Bean
    public AssistantLlm assistantLlm(@Value("${app.assistant.api-key:}") String anthropicKey,
                                     @Value("${app.assistant.model:claude-opus-5-5}") String anthropicModel,
                                     @Value("${app.assistant.compatible.base-url:}") String baseUrl,
                                     @Value("${app.assistant.compatible.api-key:}") String key,
                                     @Value("${app.assistant.compatible.model:}") String model) {
        if (!anthropicKey.isBlank()) {
            return new AnthropicAssistantLlm(anthropicKey.trim(), anthropicModel);
        }
        if (!baseUrl.isBlank() && !key.isBlank() && !model.isBlank()) {
            return new OpenAiCompatibleAssistantLlm(baseUrl.trim(), key.trim(), model.trim());
        }
        return new DisabledAssistantLlm();
    }
}
