package com.davidparry.factory.adapter.human;

import java.io.IOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.run.HumanLinks;
import com.davidparry.factory.domain.run.HumanNotice;
import com.davidparry.factory.testsupport.MutableClock;
import tools.jackson.databind.JsonNode;

import static org.assertj.core.api.Assertions.assertThat;

class HttpInboxesTest {

    private static final Instant NOW = Instant.parse("2026-11-30T09:00:00Z");

    private final MutableClock clock = new MutableClock(NOW);

    private final StubHttp stub;

    private final HttpSend http;

    HttpInboxesTest() throws IOException {
        this.stub = new StubHttp();
        this.http = new HttpSend(HttpSend.client(), this.clock);
    }

    @AfterEach
    void stop() {
        this.stub.close();
    }

    @Test
    void slackGetsBlocksWithAFallbackAndAButtonAndValuesCannotAddLinks() {
        SlackInbox slack = new SlackInbox("design-review", this.stub.uri("/services/T/B/X"), Set.of("opened"),
                this.http);

        Inbox.Attempt attempt = slack.send(opened("Review <!channel> & ship"), "delivery-1");

        JsonNode message = json(this.stub.received().getFirst().body());
        assertThat(attempt).isInstanceOf(Inbox.Attempt.Sent.class);
        assertThat(slack.name()).isEqualTo("design-review");
        assertThat(slack.type()).isEqualTo("slack");
        assertThat(slack.interval()).isEqualTo(Duration.ofSeconds(1));
        assertThat(slack.hears("opened")).isTrue();
        assertThat(slack.hears("decided")).isFalse();
        assertThat(this.stub.received().getFirst().headers()).containsEntry("content-type", "application/json");
        assertThat(message.path("text").asString()).isEqualTo("Review &lt;!channel&gt; &amp; ship");
        assertThat(message.path("unfurl_links").asBoolean(true)).isFalse();
        assertThat(message.path("blocks").get(0).path("text").path("text").asString())
                .isEqualTo("Review <!channel> & ship");
        assertThat(message.path("blocks").get(1).path("fields").get(0).path("text").asString())
                .isEqualTo("*Needed*\nA review");
        assertThat(message.path("blocks").get(2).path("elements").get(0).path("url").asString())
                .isEqualTo("https://hitl.example.test/r#token-1");
        assertThat(message.path("blocks").get(3).path("elements").get(0).path("text").asString())
                .startsWith("Anyone who gets this message");
    }

    @Test
    void aDecidedNoticeHasNoButtonAndALongHeadlineIsCut() {
        String payload = SlackInbox.payload(NoticeFacts.of(decided("x".repeat(200))));
        JsonNode message = json(payload);

        assertThat(message.path("blocks").size()).isEqualTo(3);
        assertThat(message.path("blocks").get(0).path("text").path("text").asString()).hasSize(150).endsWith("…");
        assertThat(message.path("blocks").get(1).path("fields").get(0).path("text").asString())
                .isEqualTo("*Decision*\napprove");
        assertThat(payload).doesNotContain("Expires");
    }

    @Test
    void theReplyDecidesWhetherToTryAgain() {
        URI url = this.stub.uri("/hook");
        this.stub.reply(429, "", Map.of("Retry-After", "7")).reply(503).reply(404).reply(400).reply(408)
                .reply(429, "", Map.of("Retry-After", DateTimeFormatter.RFC_1123_DATE_TIME
                        .format(NOW.plusSeconds(30).atOffset(ZoneOffset.UTC))))
                .reply(429, "", Map.of("Retry-After", "soon")).reply(204);

        assertThat(post(url)).isEqualTo(new Inbox.Attempt.Retry("http-429", Duration.ofSeconds(7)));
        assertThat(post(url)).isEqualTo(new Inbox.Attempt.Retry("http-503", null));
        assertThat(post(url)).isEqualTo(new Inbox.Attempt.Permanent("http-404"));
        assertThat(post(url)).isEqualTo(new Inbox.Attempt.Permanent("http-400"));
        assertThat(post(url)).isEqualTo(new Inbox.Attempt.Retry("http-408", null));
        assertThat(post(url)).isEqualTo(new Inbox.Attempt.Retry("http-429", Duration.ofSeconds(30)));
        assertThat(post(url)).isEqualTo(new Inbox.Attempt.Retry("http-429", null));
        assertThat(post(url)).isInstanceOf(Inbox.Attempt.Sent.class);
        assertThat(this.http.attempt(503, Optional.of("Wed, 21 Oct 2015 07:28:00 GMT")))
                .isEqualTo(new Inbox.Attempt.Retry("http-503", Duration.ZERO));
        assertThat(this.http.attempt(429, Optional.of("-5"))).isEqualTo(new Inbox.Attempt.Retry("http-429",
                Duration.ZERO));
    }

    @Test
    void aServerThatIsGoneIsWorthAnotherAttempt() {
        URI gone = this.stub.uri("/hook");
        this.stub.close();

        assertThat(post(gone)).isEqualTo(new Inbox.Attempt.Retry("io", null));
    }

    @Test
    void teamsGetsAnAdaptiveCardWithEscapedMarkdownAndAnOpenUrlButton() {
        TeamsInbox teams = new TeamsInbox("design-review", this.stub.uri("/workflows/run"), Set.of("opened"),
                this.http, null);

        assertThat(teams.send(opened("Review [this](https://evil.test) *now*"), "delivery-1"))
                .isInstanceOf(Inbox.Attempt.Sent.class);

        StubHttp.Received post = this.stub.received().getFirst();
        JsonNode attachment = json(post.body()).path("attachments").get(0);
        JsonNode card = attachment.path("content");
        assertThat(teams.name()).isEqualTo("design-review");
        assertThat(teams.type()).isEqualTo("teams");
        assertThat(teams.interval()).isEqualTo(Duration.ofSeconds(12));
        assertThat(teams.hears("decided")).isFalse();
        assertThat(post.headers()).doesNotContainKey("authorization");
        assertThat(attachment.path("contentType").asString()).isEqualTo("application/vnd.microsoft.card.adaptive");
        assertThat(card.path("version").asString()).isEqualTo("1.5");
        assertThat(card.path("body").get(0).path("text").asString())
                .isEqualTo("Review \\[this\\]\\(https://evil.test\\) \\*now\\*");
        assertThat(card.path("body").get(1).path("facts").get(3).path("value").asString()).isEqualTo("REQ-1");
        assertThat(card.path("actions").get(0).path("type").asString()).isEqualTo("Action.OpenUrl");
        assertThat(card.path("actions").get(0).path("url").asString()).isEqualTo("https://hitl.example.test/r#token-1");
        assertThat(TeamsInbox.payload(NoticeFacts.of(decided("Done")))).doesNotContain("Action.OpenUrl");
    }

    @Test
    void teamsBehindEntraCarriesAClientCredentialsTokenAndKeepsIt() {
        this.stub.reply(200, "{\"access_token\":\"tok-1\",\"expires_in\":3600}", Map.of()).reply(202).reply(202);
        EntraTokens tokens = new EntraTokens(this.stub.uri("").toString() + "/", "tenant one", "client-1", "s3cret&",
                this.http, this.clock);
        TeamsInbox teams = new TeamsInbox("design-review", this.stub.uri("/workflows/run"), Set.of("opened"),
                this.http, tokens);

        teams.send(opened("Review"), "delivery-1");
        teams.send(opened("Review"), "delivery-2");

        List<StubHttp.Received> received = this.stub.received();
        assertThat(received).extracting(StubHttp.Received::path).containsExactly(
                "/tenant+one/oauth2/v2.0/token", "/workflows/run", "/workflows/run");
        assertThat(received.getFirst().body()).isEqualTo("grant_type=client_credentials&client_id=client-1"
                + "&client_secret=s3cret%26&scope=https%3A%2F%2Fservice.flow.microsoft.com%2F%2F.default");
        assertThat(received.get(1).headers()).containsEntry("authorization", "Bearer tok-1");
        assertThat(received.get(2).headers()).containsEntry("authorization", "Bearer tok-1");
    }

    @Test
    void aTokenIsFetchedAgainAMinuteBeforeItExpiresAndAFailedFetchIsRetried() {
        this.stub.reply(200, "{\"access_token\":\"tok-1\",\"expires_in\":120}", Map.of())
                .reply(200, "{\"access_token\":\"tok-2\",\"expires_in\":120}", Map.of())
                .reply(401, "{\"error\":\"invalid_client\"}", Map.of())
                .reply(200, "{\"expires_in\":120}", Map.of())
                .reply(200, "not json", Map.of());
        EntraTokens tokens = new EntraTokens(this.stub.uri("").toString(), "tenant", "client", "secret", this.http,
                this.clock);

        assertThat(tokens.token("scope-a")).contains("tok-1");
        this.clock.advance(Duration.ofSeconds(59));
        assertThat(tokens.token("scope-a")).contains("tok-1");
        this.clock.advance(Duration.ofSeconds(1));
        assertThat(tokens.token("scope-a")).contains("tok-2");
        assertThat(tokens.token("scope-b")).isEmpty();
        assertThat(tokens.token("scope-b")).isEmpty();
        assertThat(tokens.token("scope-b")).isEmpty();
        assertThat(this.stub.received()).hasSize(5);

        this.stub.reply(500);
        TeamsInbox teams = new TeamsInbox("t", this.stub.uri("/run"), Set.of("opened"), this.http, tokens);
        assertThat(teams.send(opened("Review"), "delivery-1")).isEqualTo(new Inbox.Attempt.Retry("entra-token", null));
    }

    @Test
    void aWebhookGetsASignedCloudEventWithTheSameIdOnEveryAttempt() throws Exception {
        byte[] key = "0123456789abcdef0123456789abcdef".getBytes(StandardCharsets.UTF_8);
        String secret = "whsec_" + Base64.getEncoder().encodeToString(key);
        WebhookInbox webhook = new WebhookInbox("bus", this.stub.uri("/events"), secret, Set.of("opened", "decided"),
                this.http, this.clock);
        this.stub.reply(503);

        assertThat(webhook.send(opened("Review"), "delivery-1")).isInstanceOf(Inbox.Attempt.Retry.class);
        this.clock.advance(Duration.ofSeconds(5));
        assertThat(webhook.send(opened("Review"), "delivery-1")).isInstanceOf(Inbox.Attempt.Sent.class);

        StubHttp.Received first = this.stub.received().get(0);
        StubHttp.Received second = this.stub.received().get(1);
        JsonNode event = json(second.body());
        assertThat(webhook.name()).isEqualTo("bus");
        assertThat(webhook.type()).isEqualTo("webhook");
        assertThat(webhook.hears("decided")).isTrue();
        assertThat(first.headers().get("webhook-id")).isEqualTo("msg_delivery-1").isEqualTo(second.headers()
                .get("webhook-id"));
        assertThat(second.headers()).containsEntry("content-type", "application/cloudevents+json")
                .containsEntry("webhook-timestamp", Long.toString(NOW.getEpochSecond() + 5));
        assertThat(second.headers().get("webhook-signature")).isEqualTo("v1," + hmac(key, "msg_delivery-1."
                + (NOW.getEpochSecond() + 5) + "." + second.body()));
        assertThat(event.path("specversion").asString()).isEqualTo("1.0");
        assertThat(event.path("type").asString()).isEqualTo("com.davidparry.factory.human.request.opened");
        assertThat(event.path("source").asString()).isEqualTo("/factory/human-requests");
        assertThat(event.path("subject").asString()).isEqualTo("request-1");
        assertThat(event.path("data").path("link").asString()).isEqualTo("https://hitl.example.test/r#token-1");
        assertThat(event.path("data").has("outcome")).isFalse();
        assertThat(json(WebhookInbox.event(decided("Done"), "msg_x", NOW)).path("data").path("outcome").asString())
                .isEqualTo("approve");
        assertThat(WebhookInbox.key("plain")).isEqualTo("plain".getBytes(StandardCharsets.UTF_8));
    }

    @Test
    void graphMailIsSentAsTheFromMailboxWithTheInboxesToken() {
        this.stub.reply(200, "{\"access_token\":\"graph-1\",\"expires_in\":3600}", Map.of()).reply(202);
        EntraTokens tokens = new EntraTokens(this.stub.uri("").toString(), "tenant", "client", "secret", this.http,
                this.clock);
        EmailInbox email = EmailInbox.graph("approvers", "factory@contoso.test", List.of("team@contoso.test"),
                Set.of("opened"), this.stub.uri("/v1.0/").toString(), this.http, tokens);

        assertThat(email.send(opened("Review <now>"), "delivery-1")).isInstanceOf(Inbox.Attempt.Sent.class);

        StubHttp.Received send = this.stub.received().get(1);
        JsonNode request = json(send.body());
        assertThat(email.name()).isEqualTo("approvers");
        assertThat(email.type()).isEqualTo("email");
        assertThat(email.hears("opened")).isTrue();
        assertThat(this.stub.received().getFirst().body()).contains("scope=https%3A%2F%2Fgraph.microsoft.com%2F.default");
        assertThat(send.path()).isEqualTo("/v1.0/users/factory%40contoso.test/sendMail");
        assertThat(send.headers()).containsEntry("authorization", "Bearer graph-1");
        assertThat(request.path("message").path("subject").asString()).isEqualTo("Review <now>");
        assertThat(request.path("message").path("body").path("content").asString()).contains("Review &lt;now&gt;")
                .contains("href=\"https://hitl.example.test/r#token-1\"");
        assertThat(request.path("message").path("toRecipients").get(0).path("emailAddress").path("address")
                .asString()).isEqualTo("team@contoso.test");
        assertThat(request.path("saveToSentItems").asBoolean(true)).isFalse();
    }

    @Test
    void graphMailWithoutATokenIsRetried() {
        this.stub.reply(400);
        EntraTokens tokens = new EntraTokens(this.stub.uri("").toString(), "tenant", "client", "secret", this.http,
                this.clock);
        EmailInbox email = EmailInbox.graph("approvers", "factory@contoso.test", List.of("team@contoso.test"),
                Set.of("opened"), this.stub.uri("").toString(), this.http, tokens);

        assertThat(email.send(opened("Review"), "delivery-1")).isEqualTo(new Inbox.Attempt.Retry("entra-token", null));
    }

    private Inbox.Attempt post(URI url) {
        return this.http.post(url, "application/json", "{}", Map.of());
    }

    private static HumanNotice opened(String title) {
        return new HumanNotice(new WorkId("REQ-1"), "request-1", "review", "design.components", "design.components#1",
                "always", title, NOW.plus(Duration.ofHours(72)).toEpochMilli(), HumanLinks.work("hash-1"),
                "https://hitl.example.test/r#token-1", "", List.of("design-review"));
    }

    private static HumanNotice decided(String title) {
        return new HumanNotice(new WorkId("REQ-1"), "request-1", "review", "design.components", "design.components#1",
                "always", title, NOW.plus(Duration.ofHours(72)).toEpochMilli(), HumanLinks.work("hash-1"), "",
                "approve", List.of());
    }

    private static JsonNode json(String text) {
        return JsonSchemas.JSON.readTree(text);
    }

    private static String hmac(byte[] key, String content) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(key, "HmacSHA256"));
        return Base64.getEncoder().encodeToString(mac.doFinal(content.getBytes(StandardCharsets.UTF_8)));
    }
}
