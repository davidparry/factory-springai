package com.davidparry.factory.adapter.human;

import java.time.Clock;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.mail.javamail.JavaMailSenderImpl;

import com.davidparry.factory.domain.run.SecretSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

class InboxesTest {

    private static final Map<String, String> SECRETS = Map.of(
            "slack-url", "https://hooks.slack.com/services/T/B/X",
            "teams-url", "https://prod.westus.logic.azure.com/workflows/1/triggers/manual/paths/invoke",
            "hook-url", "https://bus.example.test/events",
            "hook-key", "whsec_MDEyMzQ1Njc4OWFiY2RlZg==",
            "entra-secret", "s3cret",
            "local-url", "http://127.0.0.1:9000/hook",
            "plain-http", "http://bus.example.test/events",
            "other-host", "https://evil.example.test/services/T/B/X",
            "not-a-url", "ht tp://bad url");

    private final SecretSource secrets = name -> {
        String value = SECRETS.get(name);
        if (value == null) {
            throw new IllegalArgumentException("no secret " + name);
        }
        return value;
    };

    private final MemoryInbox.Deliveries memory = new MemoryInbox.Deliveries();

    @Test
    void everyTypeIsBuiltFromItsSettings() {
        Map<String, InboxSettings> settings = new LinkedHashMap<>();
        settings.put("slack", settings("slack", "slack-url", null, null, List.of("opened", "Decided")));
        settings.put("teams", settings("teams", "teams-url", null, entra(), List.of()));
        settings.put("hook", new InboxSettings("webhook", "hook-url", "hook-key", null, null, null, null, null, null));
        settings.put("smtp", new InboxSettings("email", null, null, null, null, "factory@example.test",
                List.of("team@example.test"), null, null));
        settings.put("graph", new InboxSettings("email", null, null, entra(), "Graph", " factory@contoso.test ",
                List.of("team@contoso.test"), null, null));
        settings.put("topic", new InboxSettings("status-topic", null, null, null, null, null, null, null, null));
        settings.put("local", new InboxSettings(" Memory ", null, null, null, null, null, null, null, null));
        settings.put("loopback", settings("slack", "local-url", null, null, List.of()));

        Map<String, Inbox> inboxes = build(settings);

        assertThat(inboxes.keySet()).containsExactly("slack", "teams", "hook", "smtp", "graph", "topic", "local",
                "loopback");
        assertThat(inboxes.values()).extracting(Inbox::type).containsExactly("slack", "teams", "webhook", "email",
                "email", "status-topic", "memory", "slack");
        assertThat(inboxes.get("slack").hears("decided")).isTrue();
        assertThat(inboxes.get("teams").hears("decided")).isFalse();
        assertThat(inboxes.get("topic").hears("opened")).isTrue();
    }

    @Test
    void aTypeOrEventNobodyKnowsIsRefused() {
        refused(new InboxSettings("pager", null, null, null, null, null, null, null, null),
                "factory.hitl.inboxes.x.type is 'pager'; use one of [email, memory, slack, status-topic, teams, webhook]");
        refused(new InboxSettings(null, null, null, null, null, null, null, null, null),
                "factory.hitl.inboxes.x.type is required; use one of [email, memory, slack, status-topic, teams, webhook]");
        refused(settings("slack", "slack-url", null, null, List.of("closed")),
                "factory.hitl.inboxes.x.events has 'closed'; use opened or decided");
        refused(new InboxSettings("status-topic", null, null, null, null, null, null, List.of("decided"), null),
                "factory.hitl.inboxes.x is the status topic, which hears only opened");
    }

    @Test
    void addressesAreHttpsAndSlackIsSlack() {
        refused(settings("slack", "other-host", null, null, List.of()),
                "factory.hitl.inboxes.x.url-secret must name a hooks.slack.com URL");
        refused(settings("webhook", "plain-http", null, null, List.of()),
                "factory.hitl.inboxes.x.url-secret must be an https URL");
        refused(settings("teams", "not-a-url", null, null, List.of()),
                "factory.hitl.inboxes.x.url-secret is not a URL");
        assertThat(Inboxes.secure("where", "http://localhost:5174/r").getPort()).isEqualTo(5174);
        assertThat(Inboxes.secure("where", "http://[::1]:5174/r").getHost()).isEqualTo("[::1]");
        assertThatIllegalStateException().isThrownBy(() -> Inboxes.secure("where", "mailto:team@example.test"))
                .withMessage("where must be an https URL");
        assertThatIllegalStateException().isThrownBy(() -> Inboxes.secure("where", "file:///etc/passwd"))
                .withMessage("where must be an https URL");
        assertThatIllegalStateException().isThrownBy(() -> Inboxes.secure("where", "ftp://files.example.test/r"))
                .withMessage("where must be an https URL");
        assertThatIllegalStateException().isThrownBy(() -> Inboxes.secure("where", "//bus.example.test/events"))
                .withMessage("where must be an https URL");
        assertThat(Inboxes.secure("where", "HTTPS://bus.example.test/events").getHost()).isEqualTo("bus.example.test");
    }

    @Test
    void theStatusTopicMayNameOpened() {
        assertThat(build(Map.of("x", new InboxSettings("status-topic", null, null, null, null, null, null,
                List.of("opened"), null))).get("x").hears("opened")).isTrue();
    }

    @Test
    void aTeamsInboxWithoutAnEntraBlockPostsWithoutAToken() {
        assertThat(build(Map.of("x", settings("teams", "teams-url", null, null, List.of()))).get("x").type())
                .isEqualTo("teams");
    }

    @Test
    void everySecretIsNamedAndResolvesAndNoValueIsShown() {
        refused(settings("slack", null, null, null, List.of()), "factory.hitl.inboxes.x.url-secret names the secret it needs");
        refused(settings("slack", "missing", null, null, List.of()),
                "factory.hitl.inboxes.x.url-secret names secret missing, which does not resolve");
        refused(new InboxSettings("webhook", "hook-url", " ", null, null, null, null, null, null),
                "factory.hitl.inboxes.x.signing-secret names the secret it needs");
        assertThatIllegalStateException().isThrownBy(() -> build(Map.of("x", settings("slack", "other-host", null,
                null, List.of())))).withMessageNotContaining("evil.example.test");
    }

    @Test
    void anEntraBlockIsCompleteAndGraphNeedsOne() {
        refused(settings("teams", "teams-url", null, new InboxSettings.Entra("tenant", null, "entra-secret", null),
                List.of()), "factory.hitl.inboxes.x.entra needs tenant-id, client-id and client-secret");
        refused(settings("teams", "teams-url", null, new InboxSettings.Entra(" ", "client", "entra-secret", null),
                List.of()), "factory.hitl.inboxes.x.entra needs tenant-id, client-id and client-secret");
        refused(settings("teams", "teams-url", null, new InboxSettings.Entra("tenant", "client", null, null),
                List.of()), "factory.hitl.inboxes.x.entra needs tenant-id, client-id and client-secret");
        refused(settings("teams", "teams-url", null, new InboxSettings.Entra("tenant", "client", "missing", null),
                List.of()), "factory.hitl.inboxes.x.entra.client-secret names secret missing, which does not resolve");
        refused(settings("teams", "teams-url", null, new InboxSettings.Entra("tenant", "client", "entra-secret",
                "http://login.example.test"), List.of()), "factory.hitl.inboxes.x.entra.authority must be an https URL");
        refused(new InboxSettings("email", null, null, null, "graph", "factory@contoso.test", List.of("a@b.test"), null,
                null), "factory.hitl.inboxes.x sends through Microsoft Graph, so it needs an entra block");
        refused(new InboxSettings("email", null, null, entra(), "graph", "factory@contoso.test", List.of("a@b.test"),
                null, "http://graph.example.test"), "factory.hitl.inboxes.x.graph-url must be an https URL");
    }

    @Test
    void anEmailInboxNeedsAFromAToAndATransport() {
        refused(new InboxSettings("email", null, null, null, null, " ", List.of("a@b.test"), null, null),
                "factory.hitl.inboxes.x.from is required");
        refused(new InboxSettings("email", null, null, null, null, null, List.of("a@b.test"), null, null),
                "factory.hitl.inboxes.x.from is required");
        refused(new InboxSettings("email", null, null, null, null, "f@b.test", List.of(), null, null),
                "factory.hitl.inboxes.x.to lists at least one address");
        refused(new InboxSettings("email", null, null, null, null, "f@b.test", java.util.Arrays.asList("a@b.test", " "),
                null, null), "factory.hitl.inboxes.x.to lists at least one address");
        refused(new InboxSettings("email", null, null, null, "pigeon", "f@b.test", List.of("a@b.test"), null, null),
                "factory.hitl.inboxes.x.transport is 'pigeon'; use smtp or graph");
        assertThatIllegalStateException().isThrownBy(() -> Inboxes.build(Map.of("x", new InboxSettings("email", null,
                null, null, null, "f@b.test", List.of("a@b.test"), null, null)), this.secrets, null, Inboxes.client(),
                Clock.systemUTC(), this.memory)).withMessage("factory.hitl.inboxes.x sends by smtp, so set spring.mail.host");
    }

    private Map<String, Inbox> build(Map<String, InboxSettings> settings) {
        return Inboxes.build(settings, this.secrets, new JavaMailSenderImpl(), Inboxes.client(), Clock.systemUTC(),
                this.memory);
    }

    private void refused(InboxSettings settings, String message) {
        assertThatIllegalStateException().isThrownBy(() -> build(Map.of("x", settings))).withMessage(message);
    }

    private static InboxSettings settings(String type, String urlSecret, String signingSecret, InboxSettings.Entra entra,
            List<String> events) {
        return new InboxSettings(type, urlSecret, signingSecret == null && "webhook".equals(type) ? "hook-key"
                : signingSecret, entra, null, null, null, events, null);
    }

    private static InboxSettings.Entra entra() {
        return new InboxSettings.Entra("tenant", "client", "entra-secret", null);
    }
}
