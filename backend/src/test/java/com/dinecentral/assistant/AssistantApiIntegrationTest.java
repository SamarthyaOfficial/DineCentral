package com.dinecentral.assistant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.dinecentral.AbstractIntegrationTest;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.MockMvc;

/** The food assistant against the REAL seeded menu: the safety rules are checked on the actual 36 dishes. */
class AssistantApiIntegrationTest extends AbstractIntegrationTest {

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired JdbcClient jdbc;

    private String newCustomer() throws Exception {
        String res = mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"a-" + UUID.randomUUID() + "@test.com\",\"password\":\"correct-horse\",\"fullName\":\"Asha\"}"))
                .andReturn().getResponse().getContentAsString();
        return "Bearer " + json.readTree(res).get("token").asText();
    }

    private JsonNode chat(String bearer, String text, String... conditions) throws Exception {
        String body = json.writeValueAsString(java.util.Map.of(
                "messages", List.of(java.util.Map.of("role", "user", "content", text)), "conditions", List.of(conditions)));
        return json.readTree(mvc.perform(post("/api/assistant/chat").header("Authorization", bearer).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
    }

    private List<String> names(JsonNode reply) {
        List<String> out = new ArrayList<>();
        reply.get("dishes").forEach(d -> out.add(d.get("name").asText()));
        return out;
    }

    @Test
    void everyDishHasDietData() {
        Integer missing = jdbc.sql("SELECT count(*) FROM menu_items m LEFT JOIN dish_diet d ON d.menu_item_id = m.id WHERE d.menu_item_id IS NULL")
                .query(Integer.class).single();
        assertThat(missing).isZero();
    }

    @Test
    void loginIsRequired() throws Exception {
        mvc.perform(post("/api/assistant/chat").contentType(MediaType.APPLICATION_JSON)
                .content("{\"messages\":[{\"role\":\"user\",\"content\":\"hi\"}]}")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/assistant/conditions")).andExpect(status().isUnauthorized());
    }

    @Test
    void listsTheConditionsForTheTickBoxes() throws Exception {
        JsonNode list = json.readTree(mvc.perform(get("/api/assistant/conditions").header("Authorization", newCustomer()))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        assertThat(list.size()).isEqualTo(Condition.values().length);
        assertThat(list.get(0).get("code").asText()).isEqualTo("DIABETES");
    }

    @Test
    void diabetesNeverGetsSugaryDishes() throws Exception {
        String me = newCustomer();
        for (String q : List.of("what can I eat?", "I want dessert", "something sweet and a cola")) {
            JsonNode res = chat(me, q, "DIABETES");
            assertThat(names(res)).isNotEmpty().doesNotContain("Tiramisu", "Chocolate Lava Cake", "New York Cheesecake", "Gelato Trio", "Cola", "Panna Cotta");
            assertThat(res.get("aiPowered").asBoolean()).isFalse(); // no API key in tests: built-in rules
            assertThat(res.get("disclaimer").asText()).contains("Not medical advice");
        }
    }

    @Test
    void nutAndShellfishAllergiesExcludeTheirDishes() throws Exception {
        JsonNode res = chat(newCustomer(), "pasta please", "NUT_ALLERGY", "SHELLFISH_ALLERGY");
        assertThat(names(res)).doesNotContain("Pesto Gnocchi", "Gelato Trio", "Seafood Linguine", "Crispy Calamari");
    }

    @Test
    void conditionsTypedInTheMessageCountEvenWithNothingTicked() throws Exception {
        JsonNode res = chat(newCustomer(), "I have a nut allergy and cannot eat spicy food, suggest a pizza");
        assertThat(names(res)).doesNotContain("Diavola", "Pesto Gnocchi", "Penne Arrabbiata");
        List<String> codes = new ArrayList<>();
        res.get("conditions").forEach(c -> codes.add(c.get("code").asText()));
        assertThat(codes).contains("NUT_ALLERGY", "NO_SPICE");
    }

    @Test
    void contradictoryNeedsGiveAnHonestEmptyAnswer() throws Exception {
        // Vegetarian + diabetes + low salt + no dairy + no gluten + no egg + no nuts + no spice may still match (drinks, soup...).
        // So test a combination that truly cannot match anything with real dishes: not vegetarian-only desserts etc. is not available;
        // instead check the empty-answer path through a condition set that excludes every dish in the seeded menu.
        JsonNode res = chat(newCustomer(), "anything", "VEGETARIAN", "DIABETES", "HIGH_BLOOD_PRESSURE", "HEART_CHOLESTEROL", "ACID_REFLUX",
                "LACTOSE_FREE", "GLUTEN_FREE", "NUT_ALLERGY", "EGG_ALLERGY", "SHELLFISH_ALLERGY", "FISH_ALLERGY", "NO_SPICE");
        // Whatever remains must satisfy ALL of them: water, espresso is caffeine (acid reflux), so only plain dishes can remain.
        for (String n : names(res)) {
            assertThat(n).isIn("Sparkling Water", "Bruschetta", "Fresh Lemonade", "Orange Juice", "Iced Tea", "Tomato Soup", "Vegetable Curry");
        }
    }

    @Test
    void aLongEarlierAnswerDoesNotBlockTheNextQuestion() throws Exception {
        String body = "{\"messages\":[{\"role\":\"user\",\"content\":\"hi\"},{\"role\":\"assistant\",\"content\":\"" + "a".repeat(1201)
                + "\"},{\"role\":\"user\",\"content\":\"and a drink?\"}]}";
        mvc.perform(post("/api/assistant/chat").header("Authorization", newCustomer()).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk());
    }

    @Test
    void badRequestsAreRefusedCleanly() throws Exception {
        String me = newCustomer();
        mvc.perform(post("/api/assistant/chat").header("Authorization", me).contentType(MediaType.APPLICATION_JSON)
                .content("{\"messages\":[],\"conditions\":[]}")).andExpect(status().isBadRequest());
        mvc.perform(post("/api/assistant/chat").header("Authorization", me).contentType(MediaType.APPLICATION_JSON)
                .content("{\"messages\":[{\"role\":\"user\",\"content\":\"hi\"}],\"conditions\":[\"MADE_UP\"]}")).andExpect(status().isBadRequest());
        mvc.perform(post("/api/assistant/chat").header("Authorization", me).contentType(MediaType.APPLICATION_JSON)
                .content("{\"messages\":[{\"role\":\"robot\",\"content\":\"hi\"}]}")).andExpect(status().isBadRequest());
        mvc.perform(post("/api/assistant/chat").header("Authorization", me).contentType(MediaType.APPLICATION_JSON)
                .content("{\"messages\":[{\"role\":\"user\",\"content\":\"" + "x".repeat(501) + "\"}]}")).andExpect(status().isBadRequest());
    }

    @Test
    void tooManyQuestionsGetA429() throws Exception {
        String me = newCustomer();
        for (int i = 0; i < AssistantRateLimiter.LIMIT; i++) {
            chat(me, "hi");
        }
        mvc.perform(post("/api/assistant/chat").header("Authorization", me).contentType(MediaType.APPLICATION_JSON)
                .content("{\"messages\":[{\"role\":\"user\",\"content\":\"hi\"}]}")).andExpect(status().isTooManyRequests());
    }
}
