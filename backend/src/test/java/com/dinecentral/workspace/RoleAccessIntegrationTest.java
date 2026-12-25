package com.dinecentral.workspace;

import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.notNullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.dinecentral.AbstractIntegrationTest;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

/**
 * The "door is only a hint" rule, tested: for every role and every locked area, is the SERVER
 * saying yes or no? (Uses the demo accounts that DemoUserSeeder creates at startup.)
 */
class RoleAccessIntegrationTest extends AbstractIntegrationTest {

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;

    private String tokenFor(String email) throws Exception {
        String res = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"Password123!\"}"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return "Bearer " + json.readTree(res).get("token").asText();
    }

    // account, area, expected HTTP status
    @ParameterizedTest(name = "{0} -> /api/{1}/overview = {2}")
    @CsvSource({
            "customer@dinecentral.local, kitchen, 403",
            "customer@dinecentral.local, counter, 403",
            "customer@dinecentral.local, manager, 403",
            "kitchen@dinecentral.local,  kitchen, 200",
            "kitchen@dinecentral.local,  counter, 403",
            "kitchen@dinecentral.local,  manager, 403",
            "staff@dinecentral.local,    kitchen, 403",
            "staff@dinecentral.local,    counter, 200",
            "staff@dinecentral.local,    manager, 403",
            "manager@dinecentral.local,  kitchen, 200",
            "manager@dinecentral.local,  counter, 200",
            "manager@dinecentral.local,  manager, 200",
    })
    void eachRoleCanOnlyEnterItsOwnAreas(String email, String area, int expected) throws Exception {
        mvc.perform(get("/api/" + area + "/overview").header("Authorization", tokenFor(email.trim())))
                .andExpect(status().is(expected));
    }

    @Test
    void anonymousVisitorsGet401NotA403() throws Exception {
        mvc.perform(get("/api/kitchen/overview")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/manager/overview")).andExpect(status().isUnauthorized());
    }

    @Test
    void employeesBelongToABranchAndManagersOverseeAll() throws Exception {
        mvc.perform(get("/api/kitchen/overview").header("Authorization", tokenFor("kitchen@dinecentral.local")))
                .andExpect(jsonPath("$.branchId", notNullValue()));
        mvc.perform(get("/api/manager/overview").header("Authorization", tokenFor("manager@dinecentral.local")))
                .andExpect(jsonPath("$.branchId").doesNotExist()); // managers have no single branch
    }

    @Test
    void selfRegistrationStillOnlyCreatesCustomers() throws Exception {
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"newbie-" + System.nanoTime() + "@test.com\",\"password\":\"correct-horse\","
                                + "\"fullName\":\"Newbie\",\"role\":\"KITCHEN\",\"branchId\":1}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.user.role", is("CUSTOMER")))
                .andExpect(jsonPath("$.user.branchId").value((Object) null));
    }
}
