package com.dinecentral.menu;

import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.dinecentral.AbstractIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.MockMvc;

/**
 * INTEGRATION TEST: boots the whole Spring app against a REAL Postgres (a disposable Docker
 * container). Flyway runs our real migrations + seed, then MockMvc fires HTTP-like requests
 * through controller -> service -> repository -> database. Slower than a unit test, but it
 * catches what unit tests can't: wrong SQL, broken mappings, missing migrations.
 * Requires Docker to be running.
 */
class MenuApiIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    MockMvc mvc;

    @Test
    void seedHasSixCategories() throws Exception {
        mvc.perform(get("/api/categories"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(6)))
                .andExpect(jsonPath("$[0].slug", is("starters")));
    }

    @Test
    void menuHasAtLeastThirtyItems() throws Exception {
        mvc.perform(get("/api/menu-items"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()", greaterThanOrEqualTo(30)));
    }

    @Test
    void filtersByCategory() throws Exception {
        mvc.perform(get("/api/menu-items").param("category", "pizza"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(6)))
                .andExpect(jsonPath("$[*].categorySlug", org.hamcrest.Matchers.everyItem(is("pizza"))));
    }

    @Test
    void searchIsCaseInsensitive() throws Exception {
        mvc.perform(get("/api/menu-items").param("q", "TIRAMISU"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].name", is("Tiramisu")));
    }

    @Test
    void dietFilterSplitsTheMenuIntoVegAndNonVeg() throws Exception {
        mvc.perform(get("/api/menu-items").param("diet", "veg"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].vegetarian", org.hamcrest.Matchers.everyItem(is(true))));
        mvc.perform(get("/api/menu-items").param("diet", "nonveg"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].vegetarian", org.hamcrest.Matchers.everyItem(is(false))));
    }

    @Test
    void dietFilterCombinesWithCategoryAndSearch() throws Exception {
        mvc.perform(get("/api/menu-items").param("category", "pizza").param("diet", "nonveg").param("q", "chicken"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].name", is("BBQ Chicken")));
    }

    @Test
    void unknownDietValueGives400() throws Exception {
        mvc.perform(get("/api/menu-items").param("diet", "banana")).andExpect(status().isBadRequest());
    }

    @Test
    void everyDishHasAnEmojiAndADetailsParagraphForTheDishPage() throws Exception {
        mvc.perform(get("/api/menu-items"))
                .andExpect(jsonPath("$[*].emoji", org.hamcrest.Matchers.everyItem(org.hamcrest.Matchers.notNullValue())))
                .andExpect(jsonPath("$[*].details", org.hamcrest.Matchers.everyItem(org.hamcrest.Matchers.notNullValue())));
    }

    @Test
    void everyPhotoLinkPointsAtARealFileAndMostDishesHaveOne() throws Exception {
        String body = mvc.perform(get("/api/menu-items")).andReturn().getResponse().getContentAsString();
        int withPhoto = 0;
        for (com.fasterxml.jackson.databind.JsonNode dish : new com.fasterxml.jackson.databind.ObjectMapper().readTree(body)) {
            if (dish.get("imageUrl").isNull()) continue;
            withPhoto++;
            // a link to a missing file would show a broken image (404), so check the file really exists
            java.nio.file.Path file = java.nio.file.Path.of("..", "frontend", "public", dish.get("imageUrl").asText().substring(1));
            org.assertj.core.api.Assertions.assertThat(file).as("photo file for " + dish.get("name").asText()).exists();
        }
        org.assertj.core.api.Assertions.assertThat(withPhoto).isGreaterThanOrEqualTo(30);
    }

    @Test
    void unknownItemReturns404() throws Exception {
        mvc.perform(get("/api/menu-items/999999"))
                .andExpect(status().isNotFound());
    }

    @Test
    void twoBranchesAreSeeded() throws Exception {
        mvc.perform(get("/api/branches"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)));
    }
}
