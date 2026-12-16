package com.davidparry.factory.admin;

import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

class AdminConfigTest {

    @Test
    void outsideTheLocalProfileTheAdminTokenOrAPersonsTokenIsRequired() {
        MockEnvironment cloud = new MockEnvironment();
        cloud.setActiveProfiles("cloud");

        assertThatIllegalStateException().isThrownBy(() -> new AdminConfig().adminTokenRequired(cloud).run(null))
            .withMessage("factory.admin.token is required when the local profile is not active, unless "
                    + "factory.admin.people gives each person a token");
        cloud.setProperty("factory.admin.token", "secret");
        assertThatCode(() -> new AdminConfig().adminTokenRequired(cloud).run(null)).doesNotThrowAnyException();
        MockEnvironment people = new MockEnvironment().withProperty("factory.admin.people.alice", "alice-secret");
        people.setActiveProfiles("cloud");
        assertThatCode(() -> new AdminConfig().adminTokenRequired(people).run(null)).doesNotThrowAnyException();
        assertThatCode(() -> new AdminConfig().adminTokenRequired(new MockEnvironment()).run(null))
            .doesNotThrowAnyException();
    }

    @Test
    void onTheLocalProfileAnInboxThatSendsOutsideTheProcessNeedsAToken() {
        MockEnvironment memory = new MockEnvironment().withProperty("factory.hitl.inboxes.local.type", "memory");
        memory.setActiveProfiles("local");
        MockEnvironment mail = new MockEnvironment().withProperty("factory.hitl.inboxes.local.type", "memory")
                .withProperty("factory.hitl.inboxes.mail.type", "email")
                .withProperty("factory.hitl.inboxes.mail.to", "you@localhost");
        mail.setActiveProfiles("local");

        assertThatCode(() -> new AdminConfig().adminTokenRequired(memory).run(null)).doesNotThrowAnyException();
        assertThatIllegalStateException().isThrownBy(() -> new AdminConfig().adminTokenRequired(mail).run(null))
            .withMessage("factory.admin.token is required when an inbox sends notices outside this process, unless "
                    + "factory.admin.people gives each person a token");
        mail.setProperty("factory.admin.people.you", "your-token");
        assertThatCode(() -> new AdminConfig().adminTokenRequired(mail).run(null)).doesNotThrowAnyException();
    }
}
