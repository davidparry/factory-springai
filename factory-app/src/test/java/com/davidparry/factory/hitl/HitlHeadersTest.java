package com.davidparry.factory.hitl;

import java.util.ArrayList;
import java.util.List;

import jakarta.servlet.FilterChain;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.assertj.core.api.Assertions.assertThat;

class HitlHeadersTest {

    private final List<String> passed = new ArrayList<>();

    private final FilterChain chain = (request, response) -> this.passed.add("passed");

    @Test
    void aHitlPathGetsTheCapabilityHeaders() throws Exception {
        MockHttpServletResponse response = filter("/api/hitl/request");

        assertThat(response.getHeader("Cache-Control")).isEqualTo("no-store");
        assertThat(response.getHeader("Referrer-Policy")).isEqualTo("no-referrer");
        assertThat(response.getHeader("X-Robots-Tag")).isEqualTo("noindex");
        assertThat(response.getHeader("X-Content-Type-Options")).isEqualTo("nosniff");
        assertThat(this.passed).containsExactly("passed");
    }

    @Test
    void anotherPathIsLeftAlone() throws Exception {
        MockHttpServletResponse response = filter("/api/admin/runs");

        assertThat(response.getHeader("Cache-Control")).isNull();
        assertThat(this.passed).containsExactly("passed");
    }

    @Test
    void anEncodedOrPathParameterFormStillGetsTheHeaders() throws Exception {
        assertThat(filter("/%61pi/hitl/request").getHeader("Cache-Control")).isEqualTo("no-store");
        assertThat(filter("/api;x=1/hitl/request").getHeader("Cache-Control")).isEqualTo("no-store");
        assertThat(filter("/%").getHeader("Cache-Control")).isEqualTo("no-store");
        assertThat(this.passed).containsExactly("passed", "passed", "passed");
    }

    private MockHttpServletResponse filter(String uri) throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", uri);
        request.setRequestURI(uri);
        MockHttpServletResponse response = new MockHttpServletResponse();
        new HitlHeaders().doFilter(request, response, this.chain);
        return response;
    }
}
