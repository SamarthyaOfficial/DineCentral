package com.dinecentral.fulfilment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.dinecentral.AbstractIntegrationTest;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

/** The whole restaurant flow, end to end: pay -> cook -> hand over, with every access rule. */
class FulfilmentIntegrationTest extends AbstractIntegrationTest {

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired org.springframework.jdbc.core.simple.JdbcClient jdbc;

    private String login(String email) throws Exception {
        String res = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"" + email + "\",\"password\":\"Password123!\"}")).andReturn().getResponse().getContentAsString();
        return "Bearer " + json.readTree(res).get("token").asText();
    }

    private String newCustomer() throws Exception {
        String res = mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"f-" + UUID.randomUUID() + "@test.com\",\"password\":\"correct-horse\",\"fullName\":\"Hungry\"}"))
                .andReturn().getResponse().getContentAsString();
        return "Bearer " + json.readTree(res).get("token").asText();
    }

    private long dishId() throws Exception {
        return json.readTree(mvc.perform(get("/api/menu-items").param("q", "Tiramisu")).andReturn().getResponse().getContentAsString()).get(0).get("id").asLong();
    }

    /** A customer places an order at the given branch and pays (mock gateway). Returns the order id. */
    private long paidOrder(String customer, long branchId) throws Exception {
        String created = mvc.perform(post("/api/orders").header("Authorization", customer).contentType(MediaType.APPLICATION_JSON)
                .content("{\"branchId\":" + branchId + ",\"items\":[{\"menuItemId\":" + dishId() + ",\"quantity\":2}]}"))
                .andReturn().getResponse().getContentAsString();
        long id = json.readTree(created).get("id").asLong();
        String url = json.readTree(mvc.perform(post("/api/orders/" + id + "/checkout").header("Authorization", customer))
                .andReturn().getResponse().getContentAsString()).get("checkoutUrl").asText();
        mvc.perform(post("/api/orders/" + id + "/confirm-payment").header("Authorization", customer).contentType(MediaType.APPLICATION_JSON)
                .content("{\"reference\":\"" + url.substring(url.indexOf("session_id=") + 11) + "\"}")).andExpect(status().isOk());
        return id;
    }

    private void move(String who, String path, String statusBody, int expected) throws Exception {
        mvc.perform(post(path).header("Authorization", who).contentType(MediaType.APPLICATION_JSON).content(statusBody))
                .andExpect(status().is(expected));
    }

    @Test
    void theFullJourneyPaidCookedReadyHandedOver() throws Exception {
        String customer = newCustomer(), kitchen = login("kitchen@dinecentral.local"), counter = login("staff@dinecentral.local");
        long id = paidOrder(customer, 1);

        mvc.perform(get("/api/kitchen/orders").header("Authorization", kitchen))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id == " + id + ")].status").value("PAID"))
                .andExpect(jsonPath("$[?(@.id == " + id + ")].items[0].name").value("Tiramisu"))
                .andExpect(jsonPath("$[?(@.id == " + id + ")].items[0].quantity").value(2));

        move(kitchen, "/api/kitchen/orders/" + id + "/status", "{\"status\":\"PREPARING\"}", 200);
        move(kitchen, "/api/kitchen/orders/" + id + "/status", "{\"status\":\"PREPARING\"}", 200); // double tap is harmless
        move(kitchen, "/api/kitchen/orders/" + id + "/status", "{\"status\":\"READY\"}", 200);

        mvc.perform(get("/api/counter/orders").header("Authorization", counter))
                .andExpect(jsonPath("$[?(@.id == " + id + ")].status").value("READY"));
        mvc.perform(post("/api/counter/orders/" + id + "/complete").header("Authorization", counter))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status", is("COMPLETED")));

        mvc.perform(get("/api/orders/" + id).header("Authorization", customer)).andExpect(jsonPath("$.status", is("COMPLETED")));
        mvc.perform(get("/api/counter/orders").header("Authorization", counter)).andExpect(jsonPath("$[?(@.id == " + id + ")]").isEmpty());
    }

    @Test
    void theCustomerOrTheKitchenCanCloseAReadyOrder() throws Exception {
        String customer = newCustomer(), stranger = newCustomer(), kitchen = login("kitchen@dinecentral.local");
        long first = paidOrder(customer, 1), second = paidOrder(customer, 1);

        mvc.perform(post("/api/orders/" + first + "/collected").header("Authorization", customer)).andExpect(status().isUnprocessableEntity());
        for (long id : new long[]{first, second}) {
            move(kitchen, "/api/kitchen/orders/" + id + "/status", "{\"status\":\"PREPARING\"}", 200);
            move(kitchen, "/api/kitchen/orders/" + id + "/status", "{\"status\":\"READY\"}", 200);
        }
        mvc.perform(post("/api/orders/" + first + "/collected").header("Authorization", stranger)).andExpect(status().isNotFound());
        mvc.perform(post("/api/orders/" + first + "/collected").header("Authorization", customer)).andExpect(jsonPath("$.status", is("COMPLETED")));
        mvc.perform(post("/api/orders/" + first + "/collected").header("Authorization", customer)).andExpect(status().isOk());
        move(kitchen, "/api/kitchen/orders/" + second + "/status", "{\"status\":\"COMPLETED\"}", 200);
        mvc.perform(get("/api/kitchen/orders").header("Authorization", kitchen))
                .andExpect(jsonPath("$[?(@.id == " + first + " || @.id == " + second + ")]").isEmpty());
    }

    @Test
    void rolesAreEnforced() throws Exception {
        String customer = newCustomer(), kitchen = login("kitchen@dinecentral.local"), counter = login("staff@dinecentral.local");
        long id = paidOrder(customer, 1);

        move(counter, "/api/kitchen/orders/" + id + "/status", "{\"status\":\"PREPARING\"}", 403);   // counter staff are not in the kitchen
        move(customer, "/api/kitchen/orders/" + id + "/status", "{\"status\":\"PREPARING\"}", 403);  // customers only watch
        move(kitchen, "/api/kitchen/orders/" + id + "/status", "{\"status\":\"COMPLETED\"}", 422);    // cooks may hand over, but not before it is READY
        move(kitchen, "/api/kitchen/orders/" + id + "/status", "{\"status\":\"PAID\"}", 403);         // nobody forces payment states
        mvc.perform(post("/api/counter/orders/" + id + "/complete").header("Authorization", kitchen)).andExpect(status().isForbidden());
    }

    @Test
    void illegalJumpsAreRefusedByTheStateMachine() throws Exception {
        String customer = newCustomer(), kitchen = login("kitchen@dinecentral.local");
        long id = paidOrder(customer, 1);
        move(kitchen, "/api/kitchen/orders/" + id + "/status", "{\"status\":\"READY\"}", 422); // PAID -> READY skips PREPARING
        move(kitchen, "/api/kitchen/orders/" + id + "/status", "{\"status\":\"BANANA\"}", 400);
    }

    @Test
    void branchesAreIsolatedAndManagersChooseOne() throws Exception {
        String customer = newCustomer(), kitchen = login("kitchen@dinecentral.local"), manager = login("manager@dinecentral.local");
        long riverside = paidOrder(customer, 2); // the demo kitchen works at branch 1

        mvc.perform(get("/api/kitchen/orders").header("Authorization", kitchen)).andExpect(jsonPath("$[?(@.id == " + riverside + ")]").isEmpty());
        move(kitchen, "/api/kitchen/orders/" + riverside + "/status", "{\"status\":\"PREPARING\"}", 404);   // looks like it does not exist
        mvc.perform(get("/api/kitchen/orders").param("branchId", "2").header("Authorization", kitchen)).andExpect(status().isForbidden());

        mvc.perform(get("/api/kitchen/orders").header("Authorization", manager)).andExpect(status().isBadRequest()); // must choose
        mvc.perform(get("/api/kitchen/orders").param("branchId", "2").header("Authorization", manager))
                .andExpect(status().isOk()).andExpect(jsonPath("$[?(@.id == " + riverside + ")]").isNotEmpty());
        move(manager, "/api/kitchen/orders/" + riverside + "/status", "{\"status\":\"PREPARING\"}", 200);
    }

    @Test
    void ordersPaidLongAgoDoNotClogTheQueue() throws Exception {
        String customer = newCustomer(), kitchen = login("kitchen@dinecentral.local");
        long old = paidOrder(customer, 1), fresh = paidOrder(customer, 1);
        jdbc.sql("UPDATE orders SET paid_at = now() - interval '3 days' WHERE id = :id").param("id", old).update();

        mvc.perform(get("/api/kitchen/orders").header("Authorization", kitchen))
                .andExpect(jsonPath("$[?(@.id == " + old + ")]").isEmpty())
                .andExpect(jsonPath("$[?(@.id == " + fresh + ")]").isNotEmpty());
    }

    @Test
    void kitchenScreensDoNotLeakPricesOrCustomerDetails() throws Exception {
        String customer = newCustomer(), kitchen = login("kitchen@dinecentral.local");
        paidOrder(customer, 1);
        String body = mvc.perform(get("/api/kitchen/orders").header("Authorization", kitchen)).andReturn().getResponse().getContentAsString();
        assertThat(body).doesNotContain("price").doesNotContain("total").doesNotContain("email").doesNotContain("userId");
    }

    @Test
    void aCustomerCanOnlyWatchTheirOwnOrderLive() throws Exception {
        String owner = newCustomer(), other = newCustomer(), kitchen = login("kitchen@dinecentral.local");
        long id = paidOrder(owner, 1);

        mvc.perform(get("/api/orders/" + id + "/stream").header("Authorization", other)).andExpect(status().isNotFound());
        mvc.perform(get("/api/orders/" + id + "/stream")).andExpect(status().isUnauthorized());

        // the owner connects; when the kitchen acts, the open connection receives the update
        MvcResult stream = mvc.perform(get("/api/orders/" + id + "/stream").header("Authorization", owner))
                .andExpect(request().asyncStarted()).andReturn();
        move(kitchen, "/api/kitchen/orders/" + id + "/status", "{\"status\":\"PREPARING\"}", 200);
        String received = stream.getResponse().getContentAsString();
        assertThat(received).contains("event:ready").contains("event:order-changed").contains("\"status\":\"PREPARING\"");
    }

    @Test
    void streamsAreLockedToTheRightRoles() throws Exception {
        String customer = newCustomer(), counter = login("staff@dinecentral.local");
        mvc.perform(get("/api/kitchen/stream").header("Authorization", customer)).andExpect(status().isForbidden());
        mvc.perform(get("/api/kitchen/stream").header("Authorization", counter)).andExpect(status().isForbidden());
        mvc.perform(get("/api/counter/stream").header("Authorization", counter)).andExpect(request().asyncStarted());
    }
}
