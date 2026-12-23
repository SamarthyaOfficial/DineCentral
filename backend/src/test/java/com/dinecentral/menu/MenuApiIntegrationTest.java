package com.dinecentral.menu;

import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/**
 * INTEGRATION TEST: boots the whole Spring app against a REAL Postgres (a disposable Docker
 * container). Flyway runs our real migrations + seed, then MockMvc fires HTTP-like requests
 * through controller -> service -> repository -> database. Slower than a unit test, but it
 * catches what unit tests can't: wrong SQL, broken mappings, missing migrations.
 * Requires Docker to be running.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class MenuApiIntegrationTest {

    // @ServiceConnection auto-wires the datasource URL/user/password to this container.
    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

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
