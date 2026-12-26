package com.dinecentral.config;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.dinecentral.AbstractIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.MockMvc;

/** Only our own website may call the API from another address. */
class CorsTest extends AbstractIntegrationTest {

    @Autowired MockMvc mvc;

    @Test
    void ourWebsiteIsAllowedAndStrangersAreNot() throws Exception {
        // the browser's "may I?" question before a request that carries a login
        mvc.perform(options("/api/orders").header("Origin", "http://localhost:5173")
                        .header("Access-Control-Request-Method", "GET").header("Access-Control-Request-Headers", "authorization"))
                .andExpect(status().isOk()).andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:5173"));
        mvc.perform(options("/api/orders").header("Origin", "https://evil.example").header("Access-Control-Request-Method", "GET"))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/menu-items").header("Origin", "https://evil.example")).andExpect(status().isForbidden());
        // being allowed to ask is not the same as being logged in
        mvc.perform(get("/api/orders").header("Origin", "http://localhost:5173")).andExpect(status().isUnauthorized());
    }
}
