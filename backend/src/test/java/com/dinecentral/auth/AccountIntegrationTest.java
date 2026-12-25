package com.dinecentral.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.dinecentral.AbstractIntegrationTest;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

/** Editing your own account, and the manager's view of every order. */
class AccountIntegrationTest extends AbstractIntegrationTest {

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;

    private String token(String path, String body) throws Exception {
        String res = mvc.perform(post(path).contentType(MediaType.APPLICATION_JSON).content(body)).andReturn().getResponse().getContentAsString();
        return "Bearer " + json.readTree(res).get("token").asText();
    }

    private String login(String email, String password) throws Exception {
        return token("/api/auth/login", "{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}");
    }

    private String register(String email) throws Exception {
        return token("/api/auth/register", "{\"email\":\"" + email + "\",\"password\":\"first-password\",\"fullName\":\"Nina\"}");
    }

    @Test
    void renameAndChangePassword() throws Exception {
        String email = "acc-" + UUID.randomUUID() + "@test.com";
        String me = register(email);

        mvc.perform(patch("/api/auth/me").header("Authorization", me).contentType(MediaType.APPLICATION_JSON)
                .content("{\"fullName\":\"  Nina Shah \"}")).andExpect(jsonPath("$.fullName").value("Nina Shah"));
        mvc.perform(patch("/api/auth/me").header("Authorization", me).contentType(MediaType.APPLICATION_JSON)
                .content("{\"fullName\":\" \"}")).andExpect(status().isBadRequest());

        mvc.perform(post("/api/auth/me/password").header("Authorization", me).contentType(MediaType.APPLICATION_JSON)
                .content("{\"currentPassword\":\"wrong\",\"newPassword\":\"second-password\"}")).andExpect(status().isUnprocessableEntity());
        mvc.perform(post("/api/auth/me/password").header("Authorization", me).contentType(MediaType.APPLICATION_JSON)
                .content("{\"currentPassword\":\"first-password\",\"newPassword\":\"second-password\"}")).andExpect(status().isNoContent());

        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"" + email + "\",\"password\":\"first-password\"}")).andExpect(status().isUnauthorized());
        assertThat(login(email, "second-password")).startsWith("Bearer ");
        mvc.perform(patch("/api/auth/me").contentType(MediaType.APPLICATION_JSON).content("{\"fullName\":\"x\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void onlyManagersSeeTheWholeOrderHistory() throws Exception {
        String customer = register("hist-" + UUID.randomUUID() + "@test.com");
        long dish = json.readTree(mvc.perform(get("/api/menu-items").param("q", "Tiramisu")).andReturn().getResponse().getContentAsString()).get(0).get("id").asLong();
        String created = mvc.perform(post("/api/orders").header("Authorization", customer).contentType(MediaType.APPLICATION_JSON)
                .content("{\"branchId\":2,\"items\":[{\"menuItemId\":" + dish + ",\"quantity\":3}]}")).andReturn().getResponse().getContentAsString();
        long id = json.readTree(created).get("id").asLong();

        mvc.perform(get("/api/manager/orders").header("Authorization", customer)).andExpect(status().isForbidden());
        String manager = login("manager@dinecentral.local", "Password123!");
        JsonNode history = json.readTree(mvc.perform(get("/api/manager/orders").param("branchId", "2").param("status", "PENDING_PAYMENT")
                .header("Authorization", manager)).andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        JsonNode newest = history.get("orders").get(0);
        assertThat(newest.get("id").asLong()).isEqualTo(id);
        assertThat(newest.get("customerName").asText()).isEqualTo("Nina");
        assertThat(newest.get("items").get(0).get("quantity").asInt()).isEqualTo(3);
        assertThat(history.get("totalOrders").asLong()).isPositive();
        mvc.perform(get("/api/manager/orders").header("Authorization", manager)).andExpect(status().isOk());
    }
}
