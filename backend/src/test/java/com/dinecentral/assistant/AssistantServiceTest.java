package com.dinecentral.assistant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.dinecentral.assistant.AssistantCatalog.Candidate;
import com.dinecentral.assistant.AssistantDtos.ChatRequest;
import com.dinecentral.assistant.AssistantDtos.TurnRequest;
import com.dinecentral.auth.AuthUser;
import com.dinecentral.common.BadRequestException;
import com.dinecentral.common.TooManyRequestsException;
import com.dinecentral.menu.MenuItemDto;
import com.dinecentral.search.MoodSearchService;
import com.dinecentral.user.Role;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;

class AssistantServiceTest {

    private static Candidate dish(long id, String name, String category, boolean veg, int sugar, int salt) {
        MenuItemDto item = new MenuItemDto(id, name, name + " description", new BigDecimal("9.50"), veg, category, category, null, null, null, List.of());
        return new Candidate(item, new DishDiet(id, 0, sugar, salt, 1, false, false, false, false, false, false, false, false));
    }

    private final Candidate soup = dish(1, "Soup", "starters", true, 0, 1);
    private final Candidate salad = dish(2, "Salad", "starters", true, 0, 1);
    private final Candidate bread = dish(3, "Bread", "starters", true, 0, 1);
    private final Candidate cake = dish(4, "Cake", "desserts", true, 3, 0);
    private final Candidate steak = dish(5, "Steak", "mains", false, 0, 1);

    private final AuthUser me = new AuthUser(7L, Role.CUSTOMER);

    private static ChatRequest ask(String text, String... conditions) {
        return new ChatRequest(List.of(new TurnRequest("user", text)), List.of(conditions));
    }

    private AssistantService service(AssistantLlm llm, Candidate... menu) {
        AssistantCatalog catalog = mock(AssistantCatalog.class);
        when(catalog.load()).thenReturn(List.of(menu));
        MoodSearchService mood = mock(MoodSearchService.class);
        when(mood.search(anyString(), any(), anyInt())).thenThrow(new RuntimeException("no smart search in this test"));
        return new AssistantService(catalog, mood, llm, new AssistantRateLimiter());
    }

    private static AssistantLlm llmAnswering(String reply, Long... ids) {
        return new AssistantLlm() {
            public boolean enabled() { return true; }
            public Optional<LlmAnswer> answer(String system, List<AssistantTurn> turns) {
                return Optional.of(new LlmAnswer(reply, List.of(ids)));
            }
        };
    }

    @Test
    void withoutTheAiItAnswersFromTheRulesAndNeverShowsAForbiddenDish() {
        var res = service(new DisabledAssistantLlm(), soup, cake, steak).chat(me, ask("what can I eat?", "DIABETES"));
        assertThat(res.aiPowered()).isFalse();
        assertThat(res.dishes()).extracting(d -> d.name()).containsExactly("Soup", "Steak");
        assertThat(res.dishes().get(0).reasons()).containsExactly("Low in sugar");
        assertThat(res.reply()).contains("Diabetes").contains("sugar only");
        assertThat(res.disclaimer()).contains("Not medical advice");
    }

    @Test
    void conditionsWrittenInTheMessageAreAppliedToo() {
        var res = service(new DisabledAssistantLlm(), soup, cake).chat(me, ask("I have diabetes, what do you suggest?"));
        assertThat(res.conditions()).extracting(c -> c.code()).containsExactly("DIABETES");
        assertThat(res.dishes()).extracting(d -> d.name()).containsExactly("Soup");
    }

    @Test
    void theAiMayOnlyPickFromTheApprovedList() {
        // The model names the cake (not allowed for diabetes), an id that does not exist, and the soup (allowed).
        var res = service(llmAnswering("Try the soup!", cake.item().id(), 999L, soup.item().id()), soup, cake, steak)
                .chat(me, ask("what can I eat?", "DIABETES"));
        assertThat(res.aiPowered()).isTrue();
        assertThat(res.reply()).isEqualTo("Try the soup!");
        assertThat(res.dishes()).extracting(d -> d.name()).containsExactly("Soup");
    }

    @Test
    void theAiCanSimplyAnswerAQuestionWithoutRecommendingAnything() {
        var res = service(llmAnswering("It is a slow-cooked soup."), soup, cake).chat(me, ask("what is in the soup?"));
        assertThat(res.aiPowered()).isTrue();
        assertThat(res.reply()).isEqualTo("It is a slow-cooked soup.");
        assertThat(res.dishes()).isEmpty();
    }

    @Test
    void ifTheAiNamesNothingUsableWeFallBackToTheRules() {
        var res = service(llmAnswering("Have the cake!", cake.item().id()), soup, cake)
                .chat(me, ask("sweet please", "DIABETES"));
        assertThat(res.aiPowered()).isFalse();
        assertThat(res.dishes()).extracting(d -> d.name()).containsExactly("Soup");
    }

    @Test
    void ifTheAiFailsWeFallBackToTheRules() {
        AssistantLlm broken = new AssistantLlm() {
            public boolean enabled() { return true; }
            public Optional<LlmAnswer> answer(String system, List<AssistantTurn> turns) { return Optional.empty(); }
        };
        var res = service(broken, soup, cake).chat(me, ask("hi", "DIABETES"));
        assertThat(res.aiPowered()).isFalse();
        assertThat(res.dishes()).hasSize(1);
    }

    @Test
    void whenNothingFitsItSaysSoInsteadOfGuessing() {
        var res = service(new DisabledAssistantLlm(), cake).chat(me, ask("anything", "DIABETES"));
        assertThat(res.dishes()).isEmpty();
        assertThat(res.reply()).contains("no dish on our menu meets all");
    }

    @Test
    void withNoConditionsItInvitesThemToSayAndStillShowsIdeas() {
        var res = service(new DisabledAssistantLlm(), soup, steak).chat(me, ask("hello"));
        assertThat(res.reply()).contains("Tick any health conditions");
        assertThat(res.dishes()).hasSize(2);
    }

    @Test
    void answersHaveVarietyAcrossCategories() {
        var shown = AssistantService.diverse(List.of(soup, salad, bread, cake, steak), 4);
        assertThat(shown).extracting(c -> c.item().name()).containsExactly("Soup", "Salad", "Cake", "Steak"); // max two starters
    }

    @Test
    void theModelSeesOurRulesAndOnlyTheApprovedDishes() {
        String prompt = AssistantService.systemPrompt(Set.of(Condition.DIABETES), List.of(soup), List.of(cake));
        assertThat(prompt).contains("1 | Soup").doesNotContain("4 | Cake").contains("NOT SUITABLE: Cake")
                .contains("not a doctor").contains("Diabetes").contains("dishIds");
    }

    @Test
    void conversationsAreTidiedForTheModel() {
        var turns = AssistantService.normalize(List.of(
                new TurnRequest("assistant", "stray"), new TurnRequest("user", "a"), new TurnRequest("user", "b"),
                new TurnRequest("assistant", "c"), new TurnRequest("user", "d")));
        assertThat(turns).extracting(AssistantTurn::role).containsExactly("user", "assistant", "user");
        assertThat(turns.get(0).content()).isEqualTo("a\nb");
        assertThatThrownBy(() -> AssistantService.normalize(List.of(new TurnRequest("user", "x"), new TurnRequest("assistant", "y"))))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void unknownConditionCodesAreRefused() {
        assertThatThrownBy(() -> service(new DisabledAssistantLlm(), soup).chat(me, ask("hi", "MADE_UP")))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void askingTooOftenIsSlowedDown() {
        var s = service(new DisabledAssistantLlm(), soup);
        for (int i = 0; i < AssistantRateLimiter.LIMIT; i++) {
            s.chat(me, ask("hi"));
        }
        assertThatThrownBy(() -> s.chat(me, ask("hi"))).isInstanceOf(TooManyRequestsException.class);
        s.chat(new AuthUser(8L, Role.CUSTOMER), ask("hi")); // someone else is unaffected
    }

    @Test
    void readsTheModelsJsonEvenWithExtraTextAroundIt() {
        var ok = AnswerParser.parse("Sure! ```json\n{\"reply\": \"Try these\", \"dishIds\": [3, 4, \"x\"]}\n```");
        assertThat(ok).isPresent();
        assertThat(ok.get().reply()).isEqualTo("Try these");
        assertThat(ok.get().dishIds()).containsExactly(3L, 4L);
        assertThat(AnswerParser.parse("no json here")).isEmpty();
        assertThat(AnswerParser.parse("{\"reply\": \"\"}")).isEmpty();
        assertThat(AnswerParser.parse("{ broken")).isEmpty();
        assertThat(AnswerParser.parse(null)).isEmpty();
        assertThat(AnswerParser.parse("{\"reply\":\"" + "x".repeat(2000) + "\"}").get().reply().length()).isLessThanOrEqualTo(AnswerParser.MAX_REPLY_CHARS + 1);
    }
}
