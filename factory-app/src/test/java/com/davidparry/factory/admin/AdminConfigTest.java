package com.davidparry.factory.admin;

import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

class AdminConfigTest {

    @Test
    void outsideTheLocalProfileTheAdminTokenIsRequired() {
        MockEnvironment cloud = new MockEnvironment();
        cloud.setActiveProfiles("cloud");

        assertThatIllegalStateException().isThrownBy(() -> new AdminConfig().adminTokenRequired(cloud).run(null))
            .withMessage("factory.admin.token is required when the local profile is not active");
        cloud.setProperty("factory.admin.token", "secret");
        assertThatCode(() -> new AdminConfig().adminTokenRequired(cloud).run(null)).doesNotThrowAnyException();
        assertThatCode(() -> new AdminConfig().adminTokenRequired(new MockEnvironment()).run(null))
            .doesNotThrowAnyException();
    }
}
