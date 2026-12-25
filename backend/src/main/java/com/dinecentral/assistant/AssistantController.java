package com.dinecentral.assistant;

import com.dinecentral.assistant.AssistantDtos.ChatRequest;
import com.dinecentral.assistant.AssistantDtos.ChatResponse;
import com.dinecentral.assistant.AssistantDtos.ConditionDto;
import com.dinecentral.auth.AuthUser;
import jakarta.validation.Valid;
import java.util.Arrays;
import java.util.List;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** The food assistant. Needs a login (the default for everything not explicitly public): AI calls cost money. */
@RestController
@RequestMapping("/api/assistant")
public class AssistantController {

    private final AssistantService assistant;

    public AssistantController(AssistantService assistant) {
        this.assistant = assistant;
    }

    @GetMapping("/conditions")
    public List<ConditionDto> conditions() {
        return Arrays.stream(Condition.values()).map(c -> new ConditionDto(c.name(), c.label(), c.description())).toList();
    }

    @PostMapping("/chat")
    public ChatResponse chat(@AuthenticationPrincipal AuthUser me, @Valid @RequestBody ChatRequest request) {
        return assistant.chat(me, request);
    }
}
