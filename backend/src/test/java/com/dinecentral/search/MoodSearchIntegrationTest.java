package com.dinecentral.search;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.dinecentral.AbstractIntegrationTest;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Mood search end to end with the REAL embedding model and a real Postgres + pgvector.
 * Assertions are deliberately about "clearly right dishes appear", not exact scores, so they stay
 * stable across machines.
 */
class MoodSearchIntegrationTest extends AbstractIntegrationTest {

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired JdbcClient jdbc;
    @Autowired DishEmbeddingIndexer indexer;

    private List<String> names(String query, String... extraParams) throws Exception {
        var req = get("/api/search/mood").param("q", query);
        for (int i = 0; i < extraParams.length; i += 2) req = req.param(extraParams[i], extraParams[i + 1]);
        String body = mvc.perform(req).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        List<String> result = new ArrayList<>();
        for (JsonNode n : json.readTree(body)) result.add(n.get("item").get("name").asText());
        return result;
    }

    @Test
    void everyDishGetsAnEmbeddingAtStartupAndReindexingIsIdempotent() {
        Integer missing = jdbc.sql("SELECT count(*) FROM menu_items WHERE embedding IS NULL OR embedded_text_hash IS NULL")
                .query(Integer.class).single();
        assertThat(missing).isZero();
        assertThat(indexer.indexMissing()).isZero(); // nothing changed, so nothing is re-embedded
    }

    @Test
    void changedTextTriggersAReEmbeddingOfJustThatDish() {
        jdbc.sql("UPDATE menu_items SET taste_tags = taste_tags || ',zingy' WHERE name = 'Cola'").update();
        assertThat(indexer.indexMissing()).isEqualTo(1);
        assertThat(indexer.indexMissing()).isZero();
    }

    @Test
    void sugarRushFindsDessertsAndSweetDrinks() throws Exception {
        List<String> top = names("sugar rush").subList(0, 4);
        assertThat(top).contains("Chocolate Lava Cake");
        assertThat(top).containsAnyOf("Gelato Trio", "Cola", "New York Cheesecake", "Tiramisu");
    }

    @Test
    void spicyFindsTheSpicyDishes() throws Exception {
        assertThat(names("spicy")).contains("Diavola", "Penne Arrabbiata", "Vegetable Curry");
    }

    @Test
    void hindiSlangChatpataWorksThroughTheDictionaryAndExplainsWhy() throws Exception {
        String body = mvc.perform(get("/api/search/mood").param("q", "something chatpata"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.item.name == 'Penne Arrabbiata')].matchedTags[0]").isNotEmpty())
                .andReturn().getResponse().getContentAsString();
        JsonNode arrabbiata = null;
        for (JsonNode n : json.readTree(body)) if (n.get("item").get("name").asText().equals("Penne Arrabbiata")) arrabbiata = n;
        assertThat(arrabbiata).isNotNull();
        List<String> tags = new ArrayList<>();
        arrabbiata.get("matchedTags").forEach(t -> tags.add(t.asText()));
        assertThat(tags).contains("spicy", "tangy");
    }

    @Test
    void hybridRetrievalNeverMissesAnObviousTagMatch() throws Exception {
        // Regression: Quattro Formaggi (creamy + cheesy) fell outside the "nearest 20" and vanished.
        assertThat(names("creamy and cheesy")).contains("Quattro Formaggi");
    }

    @Test
    void moodPhrasesMapToTheRightKindOfDish() throws Exception {
        assertThat(names("refreshing cold drink").subList(0, 3)).allMatch(n ->
                List.of("Fresh Lemonade", "Iced Tea", "Orange Juice", "Cola", "Sparkling Water").contains(n));
        assertThat(names("wake me up").subList(0, 2)).containsExactlyInAnyOrder("Espresso", "Cappuccino");
        assertThat(names("fish")).contains("Grilled Salmon", "Seafood Linguine");
        assertThat(names("something to cool me down")).isNotEmpty();
    }

    @Test
    void searchingByDishNameStillFindsIt() throws Exception {
        assertThat(names("tiramisu")).first().isEqualTo("Tiramisu");
    }

    @Test
    void gibberishGivesAnEmptyListNotAnError() throws Exception {
        mvc.perform(get("/api/search/mood").param("q", "xqzv blorp")).andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void dietFilterIsRespected() throws Exception {
        mvc.perform(get("/api/search/mood").param("q", "spicy").param("diet", "veg"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].item.vegetarian", org.hamcrest.Matchers.everyItem(is(true))));
        assertThat(names("spicy", "diet", "veg")).contains("Penne Arrabbiata").doesNotContain("Diavola", "Pepperoni");
        assertThat(names("spicy", "diet", "nonveg")).contains("Diavola").doesNotContain("Penne Arrabbiata");
    }

    @Test
    void limitIsHonouredAndCapped() throws Exception {
        assertThat(names("sweet", "limit", "2")).hasSize(2);
        mvc.perform(get("/api/search/mood").param("q", "sweet").param("limit", "999"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()", org.hamcrest.Matchers.lessThanOrEqualTo(20)));
    }

    @Test
    void badInputGets400() throws Exception {
        mvc.perform(get("/api/search/mood")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/search/mood").param("q", "   ")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/search/mood").param("q", "x".repeat(201))).andExpect(status().isBadRequest());
        mvc.perform(get("/api/search/mood").param("q", "spicy").param("diet", "banana")).andExpect(status().isBadRequest());
    }

    @Test
    void isPublicNoLoginNeeded() throws Exception {
        mvc.perform(get("/api/search/mood").param("q", "sweet")).andExpect(status().isOk());
    }
}
