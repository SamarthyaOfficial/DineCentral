package com.dinecentral.delivery;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.dinecentral.AbstractIntegrationTest;
import com.dinecentral.auth.GoogleTokenVerifier;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/** Home delivery end to end with our own riders, and Google sign-in (with Google itself faked). */
class DeliveryIntegrationTest extends AbstractIntegrationTest {

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @MockitoBean GoogleTokenVerifier google;

    private JsonNode send(String method, String path, String bearer, String body, int expected) throws Exception {
        var req = method.equals("GET") ? get(path) : post(path);
        if (bearer != null) {
            req.header("Authorization", bearer);
        }
        if (body != null) {
            req.contentType(MediaType.APPLICATION_JSON).content(body);
        }
        String res = mvc.perform(req).andExpect(status().is(expected)).andReturn().getResponse().getContentAsString();
        return res.isEmpty() ? null : json.readTree(res);
    }

    private String login(String email) throws Exception {
        return "Bearer " + send("POST", "/api/auth/login", null, "{\"email\":\"" + email + "\",\"password\":\"Password123!\"}", 200).get("token").asText();
    }

    private String newCustomer() throws Exception {
        return "Bearer " + send("POST", "/api/auth/register", null,
                "{\"email\":\"d-" + UUID.randomUUID() + "@test.com\",\"password\":\"correct-horse\",\"fullName\":\"Dev\"}", 201).get("token").asText();
    }

    private long paidDelivery(String customer) throws Exception {
        long dish = send("GET", "/api/menu-items?q=Tiramisu", null, null, 200).get(0).get("id").asLong();
        JsonNode order = send("POST", "/api/orders", customer, "{\"branchId\":1,\"items\":[{\"menuItemId\":" + dish
                + ",\"quantity\":2}],\"delivery\":{\"address\":\"14 Lake View Road, Flat 3\",\"phone\":\"+91 98765 43210\"}}", 201);
        assertThat(order.get("fulfilmentType").asText()).isEqualTo("DELIVERY");
        assertThat(order.get("total").decimalValue()).isEqualByComparingTo("16.50"); // 2 x 6.50 + 3.50 fee, set by the server
        long id = order.get("id").asLong();
        String url = send("POST", "/api/orders/" + id + "/checkout", customer, null, 200).get("checkoutUrl").asText();
        send("POST", "/api/orders/" + id + "/confirm-payment", customer, "{\"reference\":\"" + url.substring(url.indexOf("session_id=") + 11) + "\"}", 200);
        return id;
    }

    private JsonNode find(JsonNode list, long id) {
        for (JsonNode n : list) {
            if (n.get("id").asLong() == id) {
                return n;
            }
        }
        return null;
    }

    @Test
    void theWholeDeliveryJourney() throws Exception {
        String customer = newCustomer(), kitchen = login("kitchen@dinecentral.local"), rider = login("rider@dinecentral.local");
        long id = paidDelivery(customer);

        JsonNode open = find(send("GET", "/api/rider/orders", rider, null, 200).get("open"), id);
        assertThat(open).isNotNull();
        assertThat(open.get("phone").isNull()).isTrue(); // the number is shown only after taking the order
        send("POST", "/api/rider/orders/" + id + "/accept", rider, null, 204);
        send("POST", "/api/rider/orders/" + id + "/accept", rider, null, 204); // double tap
        assertThat(find(send("GET", "/api/rider/orders", rider, null, 200).get("mine"), id).get("phone").asText()).contains("98765");
        send("POST", "/api/rider/orders/" + id + "/picked-up", rider, null, 422); // not cooked yet

        for (String s : new String[]{"PREPARING", "READY"}) {
            send("POST", "/api/kitchen/orders/" + id + "/status", kitchen, "{\"status\":\"" + s + "\"}", 200);
        }
        send("POST", "/api/kitchen/orders/" + id + "/status", kitchen, "{\"status\":\"COMPLETED\"}", 422); // the rider's job
        send("POST", "/api/orders/" + id + "/collected", customer, null, 422); // not on the road yet
        send("POST", "/api/rider/orders/" + id + "/delivered", rider, null, 422);
        send("POST", "/api/rider/orders/" + id + "/picked-up", rider, null, 204);
        JsonNode order = send("GET", "/api/orders/" + id, customer, null, 200);
        assertThat(order.get("status").asText()).isEqualTo("OUT_FOR_DELIVERY");
        assertThat(order.get("riderName").asText()).isEqualTo("Ravi Singh");
        send("POST", "/api/rider/orders/" + id + "/delivered", rider, null, 204);
        assertThat(send("GET", "/api/orders/" + id, customer, null, 200).get("status").asText()).isEqualTo("COMPLETED");
    }

    @Test
    void onlyRidersUseTheRiderScreenAndAddressesAreValidated() throws Exception {
        String customer = newCustomer();
        send("GET", "/api/rider/orders", customer, null, 403);
        send("GET", "/api/rider/orders", login("kitchen@dinecentral.local"), null, 403);
        send("GET", "/api/kitchen/orders", login("rider@dinecentral.local"), null, 403);
        send("POST", "/api/orders", customer, "{\"branchId\":1,\"items\":[{\"menuItemId\":1,\"quantity\":1}],\"delivery\":{\"address\":\"x\",\"phone\":\"abc\"}}", 400);
    }

    @Test
    void googleSignInCreatesACustomerAndTakesOverAnUnverifiedPasswordAccount() throws Exception {
        String email = "g-" + UUID.randomUUID() + "@test.com";
        when(google.verify("good")).thenReturn(Optional.of(new GoogleTokenVerifier.Identity("sub-" + email, email, "Gita")));
        when(google.verify("forged")).thenReturn(Optional.empty());

        send("POST", "/api/auth/google", null, "{\"credential\":\"forged\"}", 401);
        send("POST", "/api/auth/register", null, "{\"email\":\"" + email + "\",\"password\":\"squatter-pass\",\"fullName\":\"Squatter\"}", 201);
        JsonNode first = send("POST", "/api/auth/google", null, "{\"credential\":\"good\"}", 200);
        assertThat(first.at("/user/role").asText()).isEqualTo("CUSTOMER");
        assertThat(first.at("/user/googleLinked").asBoolean()).isTrue();
        send("POST", "/api/auth/login", null, "{\"email\":\"" + email + "\",\"password\":\"squatter-pass\"}", 401);
        assertThat(send("POST", "/api/auth/google", null, "{\"credential\":\"good\"}", 200).at("/user/id")).isEqualTo(first.at("/user/id"));

        when(google.verify("staff")).thenReturn(Optional.of(new GoogleTokenVerifier.Identity("sub-x", "manager@dinecentral.local", "X")));
        send("POST", "/api/auth/google", null, "{\"credential\":\"staff\"}", 401);
    }
}
