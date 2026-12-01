package com.davidparry.factory.admin;

import java.net.http.HttpClient;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import org.junit.jupiter.api.Test;
import org.springframework.http.converter.json.JacksonJsonHttpMessageConverter;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import tools.jackson.databind.json.JsonMapper;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.hamcrest.Matchers.containsString;

/** The Prometheus tab is an admin route, and a window it does not offer is rejected. */
class PrometheusControllerTest {

    @Test
    void anUnconfiguredServerIsExplained() throws Exception {
        mvc("").perform(get("/api/admin/prometheus")).andExpect(status().isOk())
                .andExpect(content().json("""
                        {"available":false,"window":"15m","alerts":[],"series":[]}"""));
    }

    @Test
    void aWindowItDoesNotOfferIsRejected() throws Exception {
        mvc("").perform(get("/api/admin/prometheus").queryParam("window", "2d")).andExpect(status().isBadRequest())
                .andExpect(content().string(containsString("A Prometheus window is 5m, 15m, 1h or 6h")));
    }

    @Test
    void aTokenGatesIt() throws Exception {
        MockEnvironment environment = new MockEnvironment().withProperty("factory.admin.token", "secret");
        MockMvc gated = mvc(client(""), environment);
        gated.perform(get("/api/admin/prometheus")).andExpect(status().isUnauthorized());
        gated.perform(get("/api/admin/prometheus").header("Authorization", "Bearer secret")).andExpect(status().isOk());
    }

    private static MockMvc mvc(String url) {
        return mvc(client(url), new MockEnvironment());
    }

    private static MockMvc mvc(PrometheusClient client, MockEnvironment environment) {
        return MockMvcBuilders.standaloneSetup(new PrometheusController(client))
                .setControllerAdvice(new AdminConfig.MissingPass())
                .setMessageConverters(new JacksonJsonHttpMessageConverter(JsonMapper.builder().build()))
                .addFilters(new AdminTokenFilter(environment))
                .build();
    }

    private static PrometheusClient client(String url) {
        return new PrometheusClient(url, HttpClient.newHttpClient(),
                Clock.fixed(Instant.parse("2026-11-29T20:00:00Z"), ZoneOffset.UTC), JsonMapper.builder().build());
    }
}
