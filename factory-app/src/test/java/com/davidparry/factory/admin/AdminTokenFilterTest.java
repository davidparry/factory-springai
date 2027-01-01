package com.davidparry.factory.admin;

import java.util.ArrayList;
import java.util.List;

import jakarta.servlet.FilterChain;

import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

class AdminTokenFilterTest {

    private final List<String> passed = new ArrayList<>();

    private final FilterChain chain = (request, response) -> this.passed
            .add(AdminTokenFilter.person((MockHttpServletRequest) request).orElse("nobody"));

    @Test
    void eachPersonsTokenNamesThemAndTheSharedTokenStandsForAdmin() throws Exception {
        AdminTokenFilter filter = new AdminTokenFilter(new MockEnvironment().withProperty("factory.admin.token", "shared")
                .withProperty("factory.admin.people.alice", "alice-token")
                .withProperty("factory.admin.people.bob", "bob-token"));

        assertThat(status(filter, "Bearer alice-token")).isEqualTo(200);
        assertThat(status(filter, "Bearer bob-token")).isEqualTo(200);
        assertThat(status(filter, "Bearer shared")).isEqualTo(200);
        assertThat(status(filter, "Bearer carol-token")).isEqualTo(401);
        assertThat(status(filter, "alice-token")).isEqualTo(401);
        assertThat(status(filter, null)).isEqualTo(401);
        assertThat(this.passed).containsExactly("alice", "bob", "admin");
    }

    @Test
    void withNoTokenTheApiIsOpenAndNamesNobody() throws Exception {
        AdminTokenFilter filter = new AdminTokenFilter(new MockEnvironment());

        assertThat(status(filter, null)).isEqualTo(200);
        assertThat(this.passed).containsExactly("nobody");
        assertThat(AdminTokenFilter.tokens(new MockEnvironment())).isEmpty();
    }

    @Test
    void aBlankTokenOrATokenTwoNamesShareCannotSayWhoSentIt() {
        assertThatIllegalStateException().isThrownBy(() -> new AdminTokenFilter(new MockEnvironment()
                .withProperty("factory.admin.people.alice", " "))).withMessage("factory.admin.people.alice needs a token");
        assertThatIllegalStateException().isThrownBy(() -> new AdminTokenFilter(new MockEnvironment()
                .withProperty("factory.admin.people.alice", "same").withProperty("factory.admin.people.bob", "same")))
                .withMessage("Each admin token must be different, so it names one person");
        assertThatIllegalStateException().isThrownBy(() -> new AdminTokenFilter(new MockEnvironment()
                .withProperty("factory.admin.token", "shared").withProperty("factory.admin.people.admin", "other")))
                .withMessage("factory.admin.people names admin twice");
    }

    @Test
    void onlyTheAdminApiIsGuarded() throws Exception {
        AdminTokenFilter filter = new AdminTokenFilter(new MockEnvironment().withProperty("factory.admin.token", "s"));
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/hitl/request");
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, this.chain);

        assertThat(response.getStatus()).isEqualTo(200);
        assertThat(this.passed).containsExactly("nobody");
    }

    @Test
    void anEncodedOrPathParameterFormStillRequiresTheToken() throws Exception {
        AdminTokenFilter filter = new AdminTokenFilter(new MockEnvironment().withProperty("factory.admin.token", "s"));

        assertThat(status(filter, "/%61pi/admin/runs", null)).isEqualTo(401);
        assertThat(status(filter, "/api;x=1/admin/runs", null)).isEqualTo(401);
        assertThat(status(filter, "/%61pi/admin/runs", "Bearer s")).isEqualTo(200);
        assertThat(status(filter, "/%", null)).isEqualTo(401);
        assertThat(this.passed).containsExactly("admin");
    }

    private int status(AdminTokenFilter filter, String authorization) throws Exception {
        return status(filter, "/api/admin/runs", authorization);
    }

    private int status(AdminTokenFilter filter, String uri, String authorization) throws Exception {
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
