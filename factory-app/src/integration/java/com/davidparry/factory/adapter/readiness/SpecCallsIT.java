package com.davidparry.factory.adapter.readiness;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.TimeUnit;

import io.modelcontextprotocol.client.McpSyncClient;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import com.davidparry.factory.adapter.agent.SpecJar;
import com.davidparry.factory.adapter.agent.SpecSessions;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.AgentObserver;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The spec MCP server factory-app carries, started as the factory starts it, from the jar's default
 * location with nothing set, on a checkout of its own: the calls the catalog step makes on it, in
 * their order. FakeSpecServer answers them everywhere else, so a build that leaves the jar out of the
 * classes, or a server whose replies {@link SpecCalls} cannot read, fails here and nowhere else.
 */
@Timeout(value = 2, unit = TimeUnit.MINUTES)
class SpecCallsIT {

    private static final AgentId STEP = AgentId.REQUIREMENTS_CATALOG;

    private static final AgentObserver OBSERVER = AgentObserver.none();

    private static final String ROOT = "requirements/requirements.json";

    private static final String PAYMENTS = "requirements/payments.json";

    @TempDir
    Path checkout;

    @Test
    void theCatalogStepsCallsAreAnsweredByTheServerTheFactoryCarries() throws IOException {
        Files.createDirectories(this.checkout.resolve("requirements"));
        Files.writeString(this.checkout.resolve(ROOT), "{\"project\":\"shop\",\"requirements\":[]}");

        try (SpecSessions sessions = SpecSessions.start(new SpecJar(SpecJar.BUNDLED), Duration.ofMinutes(1))) {
            McpSyncClient spec = sessions.client(this.checkout)
                    .orElseThrow(() -> new AssertionError(sessions.require(this.checkout).orElse("no spec server")));

            SpecCalls.include(spec, PAYMENTS, STEP, OBSERVER);
            String ask = SpecCalls.ask(spec, "Shoppers pay for their order by card.", PAYMENTS, STEP, OBSERVER);
            String card = SpecCalls.create(spec, ask, "Pay by card",
                    "As a shopper, I want to pay by card so that my order is placed.",
                    List.of("Given a cart totalling 20.00 EUR, when the shopper pays by card, then the order status is \"PAID\"",
                            "Given an expired card, when the shopper pays, then the payment is refused with \"card expired\""),
                    PAYMENTS, STEP, OBSERVER);
            String quick = SpecCalls.create(spec, ask, "Pay quickly", "As a shopper, I want to pay quickly.",
                    List.of("Given a cart, when the shopper pays, then it should work properly"), PAYMENTS, STEP, OBSERVER);

            assertThat(sessions.release()).as("the name and version the server gave").startsWith("factory-spec-mcp ");
            assertThat(List.of(ask, card, quick)).containsExactly("ASK-001", "REQ-001", "REQ-002");
            assertThat(read(ROOT).path("includes").path(0).asString()).isEqualTo("payments.json");
            assertThat(SpecCalls.validate(spec, STEP, OBSERVER)).isEmpty();

            SpecCalls.exclude(spec, ask, List.of(2), "out of scope", STEP, OBSERVER);
            SpecCalls.Standing confirmed = SpecCalls.confirm(spec, ask, List.of(1), STEP, OBSERVER);

            assertThat(confirmed.ready()).isFalse();
            assertThat(confirmed.pending()).isEmpty();
            assertThat(confirmed.reasons()).containsExactly(quick + " is not accepted");
            JsonNode written = read(PAYMENTS).path("requirements");
            assertThat(written.path(0).path("proposals").path(1).path("status").asString()).isEqualTo("excluded");
            assertThat(written.path(1).path("acceptance").path("by").asString()).as("who accepted " + card)
                    .isEqualTo("user");

            SpecCalls.delete(spec, quick, false, STEP, OBSERVER);
            SpecCalls.delete(spec, ask, true, STEP, OBSERVER);

            assertThat(read(PAYMENTS).path("requirements").isEmpty()).isTrue();
            assertThat(SpecCalls.validate(spec, STEP, OBSERVER))
                    .containsExactly("spec: the requirements array is missing or empty");
        }
    }

    private JsonNode read(String file) throws IOException {
        return JsonMapper.shared().readTree(Files.readString(this.checkout.resolve(file)));
    }

}
