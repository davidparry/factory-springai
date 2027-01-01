package com.davidparry.factory.admin;

import java.util.ArrayList;
import java.util.List;

import jakarta.servlet.FilterChain;

import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.assertj.core.api.Assertions.assertThat;

class MetricsTokenFilterTest {

    private final List<String> passed = new ArrayList<>();

    private final FilterChain chain = (request, response) -> this.passed.add("passed");

    @Test
    void onTheLocalProfileMetricsStayOpen() throws Exception {
        MockEnvironment local = new MockEnvironment().withProperty("factory.admin.token", "admin");
        local.setActiveProfiles("local");
        MetricsTokenFilter filter = new MetricsTokenFilter(local);

        assertThat(status(filter, "/actuator/prometheus", null)).isEqualTo(200);
        assertThat(status(filter, "/actuator/metrics", null)).isEqualTo(200);
        assertThat(this.passed).containsExactly("passed", "passed");
    }

    @Test
    void outsideLocalTheAdminTokenOrAMetricsTokenOpensTheScrape() throws Exception {
        MockEnvironment cloud = new MockEnvironment().withProperty("factory.admin.token", "admin")
                .withProperty("factory.metrics.token", "metrics");
        cloud.setActiveProfiles("cloud");
        MetricsTokenFilter filter = new MetricsTokenFilter(cloud);

        assertThat(status(filter, "/actuator/prometheus", "Bearer admin")).isEqualTo(200);
        assertThat(status(filter, "/actuator/metrics/jvm.memory.used", "Bearer metrics")).isEqualTo(200);
        assertThat(status(filter, "/actuator/prometheus", "Bearer other")).isEqualTo(401);
        assertThat(status(filter, "/actuator/prometheus", null)).isEqualTo(401);
        assertThat(status(filter, "/actuator/health", null)).isEqualTo(200);
        assertThat(status(filter, "/actuator/info", null)).isEqualTo(200);
        assertThat(this.passed).containsExactly("passed", "passed", "passed", "passed");
    }

    @Test
    void aPersonsTokenAlsoOpensTheScrape() throws Exception {
        MockEnvironment cloud = new MockEnvironment().withProperty("factory.admin.people.alice", "alice-token");
        cloud.setActiveProfiles("cloud");
        MetricsTokenFilter filter = new MetricsTokenFilter(cloud);

        assertThat(status(filter, "/actuator/prometheus", "Bearer alice-token")).isEqualTo(200);
        assertThat(this.passed).containsExactly("passed");
    }

    @Test
    void anEncodedMetricsPathStillRequiresTheToken() throws Exception {
        MockEnvironment cloud = new MockEnvironment().withProperty("factory.admin.token", "admin");
        cloud.setActiveProfiles("cloud");
        MetricsTokenFilter filter = new MetricsTokenFilter(cloud);

        assertThat(status(filter, "/%61ctuator/prometheus", null)).isEqualTo(401);
        assertThat(status(filter, "/actuator;x=1/prometheus", null)).isEqualTo(401);
        assertThat(status(filter, "/%", null)).isEqualTo(401);
        assertThat(this.passed).isEmpty();
    }

    @Test
    void withNoProfileChosenTheEndpointsStayOpen() throws Exception {
        MetricsTokenFilter filter = new MetricsTokenFilter(new MockEnvironment()
                .withProperty("factory.admin.token", "admin"));

        assertThat(status(filter, "/actuator/prometheus", null)).isEqualTo(200);
        assertThat(this.passed).containsExactly("passed");
    }

    @Test
    void outsideLocalWithNoTokenEveryScrapeIsRefused() throws Exception {
        MockEnvironment cloud = new MockEnvironment();
        cloud.setActiveProfiles("cloud");
        MetricsTokenFilter filter = new MetricsTokenFilter(cloud);

        assertThat(status(filter, "/actuator/prometheus", "Bearer anything")).isEqualTo(401);
        assertThat(status(filter, "/actuator/prometheus", "Basic admin")).isEqualTo(401);
        assertThat(this.passed).isEmpty();
    }

    private int status(MetricsTokenFilter filter, String uri, String authorization) throws Exception {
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
