package com.davidparry.factory.intake;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.domain.run.IntakeMessage;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AlertmanagerPayloadTest {

    @Test
    void eachFiringAlertStartsARunOnItsFingerprintAndFiringTimeWithItsLabelsAndAnnotations() {
        AlertmanagerPayload payload = new AlertmanagerPayload("4", List.of(
                new AlertmanagerPayload.Alert("firing", Map.of("tool", "searchRequirements", "alertname",
                        "ToolLimitHitRepeatedly", "severity", "warning"), Map.of("summary", "A tool keeps hitting its cap"),
                        "2026-12-04T11:00:00+01:00", "abc123"),
                new AlertmanagerPayload.Alert("resolved", Map.of(), Map.of(), "yesterday", "../not-a-fingerprint")));

        assertThat(payload.deliveries()).singleElement().satisfies(delivery -> {
            assertThat(delivery.key()).isEqualTo("alert\nalert-abc123-20261204T100000Z");
            IntakeMessage message = delivery.message();
            assertThat(message.work().value()).isEqualTo("alert-abc123-20261204T100000Z");
            assertThat(message.kind()).isEqualTo(IntakeMessage.Kind.START);
            assertThat(message.owner()).as("the deployment's owner owns it").isNull();
            assertThat(message.text()).isEqualTo("""
                    Alert ToolLimitHitRepeatedly has been firing since 2026-12-04T10:00:00Z.

                    Labels:
                    - alertname: ToolLimitHitRepeatedly
                    - severity: warning
                    - tool: searchRequirements

                    Annotations:
                    - summary: A tool keeps hitting its cap""");
        });
    }

    @Test
    void anAlertThatFiresAgainLaterIsANewWorkAndAnUnnamedOneSaysSo() {
        List<Delivery> deliveries = new AlertmanagerPayload("4", List.of(
                new AlertmanagerPayload.Alert("firing", null, null, "2026-12-04T10:00:00Z", "abc123"),
                new AlertmanagerPayload.Alert("firing", null, null, "2026-12-05T08:30:00.123456789Z", "abc123")))
                .deliveries();

        assertThat(deliveries).extracting(delivery -> delivery.message().work().value())
                .containsExactly("alert-abc123-20261204T100000Z", "alert-abc123-20261205T083000Z");
        assertThat(deliveries.getFirst().message().text())
                .isEqualTo("Alert without a name has been firing since 2026-12-04T10:00:00Z.");
    }

    @Test
    void aWebhookWithoutAlertsStartsNothing() {
        assertThat(new AlertmanagerPayload("4", null).deliveries()).isEmpty();
    }

    @Test
    void aWebhookTheIntakeCannotReadIsRefusedWithItsReason() {
        assertRefused(new AlertmanagerPayload("3", List.of()), "An Alertmanager webhook is version 4");
        assertRefused(new AlertmanagerPayload(null, List.of()), "An Alertmanager webhook is version 4");
        assertRefused(firing(null, "2026-12-04T10:00:00Z"), "A firing alert needs its fingerprint, in letters and digits");
        assertRefused(firing("../abc", "2026-12-04T10:00:00Z"),
                "A firing alert needs its fingerprint, in letters and digits");
        assertRefused(firing("abc123", null), "A firing alert needs the time it started, startsAt, in RFC 3339");
        assertRefused(firing("abc123", "yesterday"), "A firing alert needs the time it started, startsAt, in RFC 3339");
    }

    private static AlertmanagerPayload firing(String fingerprint, String startsAt) {
        return new AlertmanagerPayload("4",
                List.of(new AlertmanagerPayload.Alert("firing", Map.of(), Map.of(), startsAt, fingerprint)));
    }

    private static void assertRefused(AlertmanagerPayload payload, String reason) {
        assertThatThrownBy(payload::deliveries).isInstanceOf(IllegalArgumentException.class).hasMessage(reason);
    }
}
