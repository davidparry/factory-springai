package com.davidparry.factory.admin;

import java.util.ArrayList;
import java.util.List;

import jakarta.servlet.FilterChain;

import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.assertj.core.api.Assertions.assertThat;

class RunTokenFilterTest {

    private final List<String> passed = new ArrayList<>();

    private final FilterChain chain = (request, response) -> this.passed.add("passed");

    @Test
    void aTokenIsRequiredOnRunsIntakeAndA2a() throws Exception {
        RunTokenFilter filter = new RunTokenFilter(new MockEnvironment().withProperty("factory.runs.token", "secret"));

        assertThat(status(filter, "/api/runs", "Bearer secret")).isEqualTo(200);
        assertThat(status(filter, "/api/intake/events", "Bearer secret")).isEqualTo(200);
        assertThat(status(filter, "/a2a", "Bearer secret")).isEqualTo(200);
        assertThat(status(filter, "/a2a/tasks", "Bearer secret")).isEqualTo(200);
        assertThat(status(filter, "/api/runs", null)).isEqualTo(401);
        assertThat(status(filter, "/api/runs", "Basic secret")).isEqualTo(401);
        assertThat(this.passed).containsExactly("passed", "passed", "passed", "passed");
    }

    @Test
    void withNoTokenTheApiIsOpen() throws Exception {
        RunTokenFilter filter = new RunTokenFilter(new MockEnvironment());

        assertThat(status(filter, "/api/runs", null)).isEqualTo(200);
        assertThat(this.passed).containsExactly("passed");
    }

    @Test
    void onlyTheRunIntakeAndA2aPathsAreGuarded() throws Exception {
        RunTokenFilter filter = new RunTokenFilter(new MockEnvironment().withProperty("factory.runs.token", "s"));

        assertThat(status(filter, "/api/admin/runs", null)).isEqualTo(200);
        assertThat(status(filter, "/.well-known/agent-card.json", null)).isEqualTo(200);
        assertThat(this.passed).containsExactly("passed", "passed");
    }

    @Test
    void anEncodedOrPathParameterFormStillRequiresTheToken() throws Exception {
        RunTokenFilter filter = new RunTokenFilter(new MockEnvironment().withProperty("factory.runs.token", "secret"));

        assertThat(status(filter, "/%61pi/runs", null)).isEqualTo(401);
        assertThat(status(filter, "/api;x=1/runs", null)).isEqualTo(401);
        assertThat(status(filter, "/%61pi/intake/events", null)).isEqualTo(401);
        assertThat(status(filter, "/a2a;x=1", null)).isEqualTo(401);
        assertThat(status(filter, "/%61pi/runs", "Bearer secret")).isEqualTo(200);
        assertThat(this.passed).containsExactly("passed");
    }

    @Test
    void aPathThatCannotBeDecodedIsGuarded() throws Exception {
        RunTokenFilter filter = new RunTokenFilter(new MockEnvironment().withProperty("factory.runs.token", "secret"));

        assertThat(status(filter, "/%", null)).isEqualTo(401);
        assertThat(this.passed).isEmpty();
    }

    private int status(RunTokenFilter filter, String uri, String authorization) throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", uri);
        request.setRequestURI(uri);
        if (authorization != null) {
            request.addHeader("Authorization", authorization);
        }
        MockHttpServletResponse response = new MockHttpServletResponse();
        filter.doFilter(request, response, this.chain);
        return response.getStatus();
    }
}
