package com.dinecentral.assistant;

import com.anthropic.client.AnthropicClient;
import com.anthropic.client.okhttp.AnthropicOkHttpClient;
import com.anthropic.models.messages.ContentBlock;
import com.anthropic.models.messages.Message;
import com.anthropic.models.messages.MessageCreateParams;
import com.anthropic.models.messages.OutputConfig;
import com.anthropic.models.messages.StopReason;
import java.time.Duration;
import java.util.List;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Claude, through Anthropic's official Java SDK. Created only when ANTHROPIC_API_KEY is set.
 *
 * Nothing about the user (name, email, account) is sent, only what they typed in the assistant, the
 * condition labels they chose and the already-filtered dish list. Failures of any kind (network, quota,
 * refusal, unreadable answer) are logged WITHOUT the conversation text and turned into "no answer", which
 * makes the assistant use its built-in rules.
 */
public class AnthropicAssistantLlm implements AssistantLlm {

    private static final Logger log = LoggerFactory.getLogger(AnthropicAssistantLlm.class);

    private final AnthropicClient client;
    private final String model;

    public AnthropicAssistantLlm(String apiKey, String model) {
        this.client = AnthropicOkHttpClient.builder()
                .apiKey(apiKey)
                .timeout(Duration.ofSeconds(40))
                .maxRetries(1) // the SDK already retries transient errors; one retry keeps the wait bounded
                .build();
        this.model = model;
    }

    @Override
    public boolean enabled() {
        return true;
    }

    @Override
    public Optional<LlmAnswer> answer(String systemPrompt, List<AssistantTurn> turns) {
        try {
            MessageCreateParams.Builder params = MessageCreateParams.builder()
                    .model(model)
                    .maxTokens(4000L) // room for the model's own reasoning plus a short JSON answer
                    .system(systemPrompt)
                    // A short menu answer needs little thinking: low effort keeps it fast and cheap.
                    .outputConfig(OutputConfig.builder().effort(OutputConfig.Effort.LOW).build());
            for (AssistantTurn t : turns) {
                if ("assistant".equals(t.role())) {
                    params.addAssistantMessage(t.content());
                } else {
                    params.addUserMessage(t.content());
                }
            }
            Message response = client.messages().create(params.build());
            if (response.stopReason().filter(r -> r.equals(StopReason.REFUSAL)).isPresent()) {
                log.info("Assistant: the model declined to answer; using built-in suggestions");
                return Optional.empty();
            }
            StringBuilder text = new StringBuilder();
            for (ContentBlock block : response.content()) {
                block.text().ifPresent(t -> text.append(t.text()));
            }
            return AnswerParser.parse(text.toString());
        } catch (RuntimeException e) {
            log.warn("Assistant: AI call failed ({}); using built-in suggestions", e.getClass().getSimpleName());
            return Optional.empty();
        }
    }
}
