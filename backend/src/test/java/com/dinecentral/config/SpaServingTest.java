package com.dinecentral.config;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.dinecentral.AbstractIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.MockMvc;

/** In production the backend also serves the website; that must not open any API address. */
class SpaServingTest extends AbstractIntegrationTest {

    @Autowired MockMvc mvc;

    @Test
    void pageAddressesServeTheWebsiteButTheApiStaysLocked() throws Exception {
        for (String page : new String[]{"/menu", "/orders/5", "/manager/orders"}) {
            mvc.perform(get(page)).andExpect(status().isOk()).andExpect(content().string(org.hamcrest.Matchers.containsString("spa-test")));
        }
        mvc.perform(get("/api/orders")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/does-not-exist")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/manager/orders")).andExpect(status().isUnauthorized());
        mvc.perform(post("/menu")).andExpect(status().isUnauthorized());
        mvc.perform(get("/missing.js")).andExpect(status().isNotFound());
    }
}
