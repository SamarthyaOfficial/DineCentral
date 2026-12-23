package com.dinecentral.order;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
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
import org.springframework.test.web.servlet.ResultActions;

/** End-to-end through security, controller, service, JPA and a real Postgres (mock payment gateway). */
class OrdersApiIntegrationTest extends AbstractIntegrationTest {

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;

    private String register() throws Exception {
        String res = mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"o-" + UUID.randomUUID() + "@test.com\","
                                + "\"password\":\"correct-horse\",\"fullName\":\"Buyer\"}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return "Bearer " + json.readTree(res).get("token").asText();
    }

    private ResultActions createOrder(String auth, String body) throws Exception {
        return mvc.perform(post("/api/orders").header("Authorization", auth)
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    /** Looks up a real seeded item id and price so tests don't hard-code ids. */
    private JsonNode firstMenuItem() throws Exception {
        String res = mvc.perform(get("/api/menu-items").param("q", "Tiramisu"))
                .andReturn().getResponse().getContentAsString();
        return json.readTree(res).get(0);
    }

    @Test
    void ordersRequireLogin() throws Exception {
        mvc.perform(post("/api/orders").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/orders")).andExpect(status().isUnauthorized());
    }

    @Test
    void clientSuppliedPriceIsIgnoredAndServerTotalIsUsed() throws Exception {
        String auth = register();
        JsonNode item = firstMenuItem(); // Tiramisu, 6.50
        String body = "{\"branchId\":1,\"items\":[{\"menuItemId\":" + item.get("id").asLong()
                + ",\"quantity\":2,\"price\":0.01}],\"total\":0.01}";

        createOrder(auth, body)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status", is("PENDING_PAYMENT")))
                .andExpect(jsonPath("$.total", is(13.0)))                // 2 x 6.50, NOT 0.01
                .andExpect(jsonPath("$.items[0].unitPrice", is(6.5)));
    }

    @Test
    void fullHappyPathCreateCheckoutConfirmThenAppearsInHistory() throws Exception {
        String auth = register();
        long itemId = firstMenuItem().get("id").asLong();
        String created = createOrder(auth, "{\"branchId\":1,\"items\":[{\"menuItemId\":" + itemId + ",\"quantity\":1}]}")
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        long orderId = json.readTree(created).get("id").asLong();

        String checkout = mvc.perform(post("/api/orders/" + orderId + "/checkout").header("Authorization", auth))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.provider", is("mock")))
                .andExpect(jsonPath("$.checkoutUrl", containsString("/checkout/success?order=" + orderId)))
                .andReturn().getResponse().getContentAsString();
        String url = json.readTree(checkout).get("checkoutUrl").asText();
        String reference = url.substring(url.indexOf("session_id=") + "session_id=".length());

        // paying a wrong reference is refused
        mvc.perform(post("/api/orders/" + orderId + "/confirm-payment").header("Authorization", auth)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"reference\":\"mock_wrong\"}"))
                .andExpect(status().isUnprocessableEntity());

        String confirmBody = "{\"reference\":\"" + reference + "\"}";
        for (int i = 0; i < 2; i++) { // second call proves idempotency
            mvc.perform(post("/api/orders/" + orderId + "/confirm-payment").header("Authorization", auth)
                            .contentType(MediaType.APPLICATION_JSON).content(confirmBody))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.status", is("PAID")))
                    .andExpect(jsonPath("$.paidAt").isNotEmpty());
        }

        mvc.perform(get("/api/orders").header("Authorization", auth))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].status", is("PAID")));
    }

    @Test
    void simultaneousConfirmRequestsAllSucceedBecauseConfirmIsIdempotent() throws Exception {
        String auth = register();
        long itemId = firstMenuItem().get("id").asLong();
        long orderId = json.readTree(createOrder(auth,
                "{\"branchId\":1,\"items\":[{\"menuItemId\":" + itemId + ",\"quantity\":1}]}")
                .andReturn().getResponse().getContentAsString()).get("id").asLong();
        String url = json.readTree(mvc.perform(post("/api/orders/" + orderId + "/checkout").header("Authorization", auth))
                .andReturn().getResponse().getContentAsString()).get("checkoutUrl").asText();
        String body = "{\"reference\":\"" + url.substring(url.indexOf("session_id=") + 11) + "\"}";

        // Fire 6 confirms at the same instant, like React StrictMode / a double click would.
        var pool = java.util.concurrent.Executors.newFixedThreadPool(6);
        var start = new java.util.concurrent.CountDownLatch(1);
        java.util.List<java.util.concurrent.Future<Integer>> results = new java.util.ArrayList<>();
        for (int n = 0; n < 6; n++) {
            results.add(pool.submit(() -> {
                start.await();
                return mvc.perform(post("/api/orders/" + orderId + "/confirm-payment")
                                .header("Authorization", auth).contentType(MediaType.APPLICATION_JSON).content(body))
                        .andReturn().getResponse().getStatus();
            }));
        }
        start.countDown();
        for (var f : results) {
            org.assertj.core.api.Assertions.assertThat(f.get()).isEqualTo(200); // never 409
        }
        pool.shutdown();

        mvc.perform(get("/api/orders/" + orderId).header("Authorization", auth))
                .andExpect(jsonPath("$.status", is("PAID")));
    }

    @Test
    void otherUsersCannotSeeOrPayForMyOrder() throws Exception {
        String alice = register();
        String mallory = register();
        long itemId = firstMenuItem().get("id").asLong();
        String created = createOrder(alice, "{\"branchId\":1,\"items\":[{\"menuItemId\":" + itemId + ",\"quantity\":1}]}")
                .andReturn().getResponse().getContentAsString();
        long orderId = json.readTree(created).get("id").asLong();

        mvc.perform(get("/api/orders/" + orderId).header("Authorization", mallory)).andExpect(status().isNotFound());
        mvc.perform(post("/api/orders/" + orderId + "/checkout").header("Authorization", mallory))
                .andExpect(status().isNotFound());
        mvc.perform(get("/api/orders").header("Authorization", mallory))
                .andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void invalidRequestsAreRejected() throws Exception {
        String auth = register();
        long itemId = firstMenuItem().get("id").asLong();
        // quantity 0 and 21 -> 400 (Bean Validation)
        createOrder(auth, "{\"branchId\":1,\"items\":[{\"menuItemId\":" + itemId + ",\"quantity\":0}]}")
                .andExpect(status().isBadRequest());
        createOrder(auth, "{\"branchId\":1,\"items\":[{\"menuItemId\":" + itemId + ",\"quantity\":21}]}")
                .andExpect(status().isBadRequest());
        // empty cart -> 400
        createOrder(auth, "{\"branchId\":1,\"items\":[]}").andExpect(status().isBadRequest());
        // unknown item -> 422 (business rule); unknown branch -> 404
        createOrder(auth, "{\"branchId\":1,\"items\":[{\"menuItemId\":999999,\"quantity\":1}]}")
                .andExpect(status().isUnprocessableEntity());
        createOrder(auth, "{\"branchId\":999,\"items\":[{\"menuItemId\":" + itemId + ",\"quantity\":1}]}")
                .andExpect(status().isNotFound());
    }
}
