package com.dinecentral.dashboard;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.dinecentral.AbstractIntegrationTest;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

class DashboardIntegrationTest extends AbstractIntegrationTest {

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;

    private String login(String email) throws Exception {
        String res = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"" + email + "\",\"password\":\"Password123!\"}")).andReturn().getResponse().getContentAsString();
        return "Bearer " + json.readTree(res).get("token").asText();
    }

    private JsonNode dashboard(String manager, String query) throws Exception {
        return json.readTree(mvc.perform(get("/api/manager/dashboard" + query).header("Authorization", manager))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
    }

    /** A paid order for a fresh customer. Tiramisu costs 6.50. */
    private void paidOrder(long branchId, int quantity) throws Exception {
        String reg = mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"d-" + UUID.randomUUID() + "@t.com\",\"password\":\"correct-horse\",\"fullName\":\"D\"}")).andReturn().getResponse().getContentAsString();
        String c = "Bearer " + json.readTree(reg).get("token").asText();
        long dish = json.readTree(mvc.perform(get("/api/menu-items").param("q", "Tiramisu")).andReturn().getResponse().getContentAsString()).get(0).get("id").asLong();
        long id = json.readTree(mvc.perform(post("/api/orders").header("Authorization", c).contentType(MediaType.APPLICATION_JSON)
                .content("{\"branchId\":" + branchId + ",\"items\":[{\"menuItemId\":" + dish + ",\"quantity\":" + quantity + "}]}")).andReturn().getResponse().getContentAsString()).get("id").asLong();
        String url = json.readTree(mvc.perform(post("/api/orders/" + id + "/checkout").header("Authorization", c)).andReturn().getResponse().getContentAsString()).get("checkoutUrl").asText();
        mvc.perform(post("/api/orders/" + id + "/confirm-payment").header("Authorization", c).contentType(MediaType.APPLICATION_JSON)
                .content("{\"reference\":\"" + url.substring(url.indexOf("session_id=") + 11) + "\"}")).andExpect(status().isOk());
    }

    private static long tiramisuQuantity(JsonNode d) {
        for (JsonNode t : d.get("topDishes")) if (t.get("name").asText().equals("Tiramisu")) return t.get("quantity").asLong();
        return 0;
    }

    @Test
    void salesAppearInTheNumbersAndRespectTheBranchFilter() throws Exception {
        String m = login("manager@dinecentral.local");
        JsonNode allBefore = dashboard(m, "?days=7"), riverBefore = dashboard(m, "?days=7&branchId=2");

        paidOrder(2, 2);   // 13.00 at Riverside
        paidOrder(2, 1);   //  6.50 at Riverside
        paidOrder(1, 1);   //  6.50 at Downtown

        JsonNode allAfter = dashboard(m, "?days=7"), riverAfter = dashboard(m, "?days=7&branchId=2");
        assertThat(allAfter.get("kpis").get("ordersToday").asLong() - allBefore.get("kpis").get("ordersToday").asLong()).isEqualTo(3);
        assertThat(allAfter.get("kpis").get("revenueToday").decimalValue().subtract(allBefore.get("kpis").get("revenueToday").decimalValue())).isEqualByComparingTo("26.00");
        assertThat(riverAfter.get("kpis").get("ordersToday").asLong() - riverBefore.get("kpis").get("ordersToday").asLong()).isEqualTo(2);
        assertThat(riverAfter.get("kpis").get("revenueToday").decimalValue().subtract(riverBefore.get("kpis").get("revenueToday").decimalValue())).isEqualByComparingTo("19.50");
        assertThat(tiramisuQuantity(allAfter) - tiramisuQuantity(allBefore)).isEqualTo(4);
        assertThat(allAfter.get("kpis").get("averageOrderValue").decimalValue().signum()).isPositive();
    }

    @Test
    void theDailyListCoversEveryDayEndingToday() throws Exception {
        JsonNode d = dashboard(login("manager@dinecentral.local"), "?days=7");
        assertThat(d.get("daily")).hasSize(7);
        assertThat(d.get("daily").get(6).get("date").asText()).isEqualTo(LocalDate.now(ZoneOffset.UTC).toString());
        assertThat(d.get("daily").get(0).get("date").asText()).isEqualTo(LocalDate.now(ZoneOffset.UTC).minusDays(6).toString());
    }

    @Test
    void branchComparisonAlwaysListsEveryBranch() throws Exception {
        JsonNode d = dashboard(login("manager@dinecentral.local"), "?days=1&branchId=1");
        assertThat(d.get("branches")).hasSizeGreaterThanOrEqualTo(2); // even with a branch filter, the comparison shows all
    }

    @Test
    void unpaidOrdersNeverCountAsSales() throws Exception {
        String m = login("manager@dinecentral.local");
        long before = dashboard(m, "?days=7").get("kpis").get("ordersInRange").asLong();
        String reg = mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"u-" + UUID.randomUUID() + "@t.com\",\"password\":\"correct-horse\",\"fullName\":\"U\"}")).andReturn().getResponse().getContentAsString();
        String c = "Bearer " + json.readTree(reg).get("token").asText();
        long dish = json.readTree(mvc.perform(get("/api/menu-items").param("q", "Cola")).andReturn().getResponse().getContentAsString()).get(0).get("id").asLong();
        mvc.perform(post("/api/orders").header("Authorization", c).contentType(MediaType.APPLICATION_JSON)
                .content("{\"branchId\":1,\"items\":[{\"menuItemId\":" + dish + ",\"quantity\":1}]}")).andExpect(status().isCreated()); // created, never paid
        assertThat(dashboard(m, "?days=7").get("kpis").get("ordersInRange").asLong()).isEqualTo(before);
    }

    @Test
    void validationAndAccessRules() throws Exception {
        String m = login("manager@dinecentral.local");
        mvc.perform(get("/api/manager/dashboard").param("days", "0").header("Authorization", m)).andExpect(status().isBadRequest());
        mvc.perform(get("/api/manager/dashboard").param("days", "91").header("Authorization", m)).andExpect(status().isBadRequest());
        mvc.perform(get("/api/manager/dashboard").header("Authorization", login("kitchen@dinecentral.local"))).andExpect(status().isForbidden());
        mvc.perform(get("/api/manager/dashboard").header("Authorization", login("customer@dinecentral.local"))).andExpect(status().isForbidden());
        mvc.perform(get("/api/manager/dashboard")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/manager/dashboard").header("Authorization", m)).andExpect(jsonPath("$.days", is(7)));
    }
}
