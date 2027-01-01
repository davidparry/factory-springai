package com.davidparry.factory.admin;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

import static org.assertj.core.api.Assertions.assertThat;

class RequestPathTest {

    @Test
    void theHelperExistsForCoverageOfItsConstructor() throws Exception {
        var constructor = RequestPath.class.getDeclaredConstructor();
        constructor.setAccessible(true);
        constructor.newInstance();
    }

    @Test
    void aPlainPathIsUnchanged() {
        assertThat(RequestPath.within(request("/api/runs"))).contains("/api/runs");
        assertThat(RequestPath.within(request("/"))).contains("/");
        assertThat(RequestPath.within(request(""))).contains("/");
    }

    @Test
    void anEncodedSegmentAndAPathParameterDecodeToTheSamePath() {
        assertThat(RequestPath.within(request("/%61pi/runs"))).contains("/api/runs");
        assertThat(RequestPath.within(request("/api;x=1/runs"))).contains("/api/runs");
        assertThat(RequestPath.within(request("/api/admin;x=1/runs"))).contains("/api/admin/runs");
    }

    @Test
    void dotsAndDuplicateSlashesAreNormalized() {
        assertThat(RequestPath.within(request("/api/./runs"))).contains("/api/runs");
        assertThat(RequestPath.within(request("/api/foo/../runs"))).contains("/api/runs");
        assertThat(RequestPath.within(request("//api//runs"))).contains("/api/runs");
        assertThat(RequestPath.within(request("/api/runs/"))).contains("/api/runs");
    }

    @Test
    void aPathThatWalksAboveTheRootOrCannotBeDecodedIsUnknown() {
        assertThat(RequestPath.within(request("/../api/runs"))).isEmpty();
        assertThat(RequestPath.within(request("/%"))).isEmpty();
        assertThat(RequestPath.within(request("/%ZZ"))).isEmpty();
    }

    @Test
    void aContextPathIsRemovedBeforeMatching() {
        MockHttpServletRequest request = request("/factory/api/runs");
        request.setContextPath("/factory");

        assertThat(RequestPath.within(request)).contains("/api/runs");
    }

    @Test
    void atOrUnderMatchesThePrefixAndItsChildren() {
        assertThat(RequestPath.atOrUnder("/actuator/metrics", "/actuator/metrics")).isTrue();
        assertThat(RequestPath.atOrUnder("/actuator/metrics/jvm.memory.used", "/actuator/metrics")).isTrue();
        assertThat(RequestPath.atOrUnder("/actuator/metricsfoo", "/actuator/metrics")).isFalse();
        assertThat(RequestPath.atOrUnder("/actuator/health", "/actuator/metrics")).isFalse();
    }

    private static MockHttpServletRequest request(String uri) {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", uri);
        request.setRequestURI(uri);
        return request;
    }
}
