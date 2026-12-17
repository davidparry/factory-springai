package com.davidparry.factory.intake;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.run.IntakeMessage;
import com.davidparry.factory.domain.run.RiskTier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CloudEventTest {

    private static final CloudEvent.Data DATA = new CloudEvent.Data("Charge the card. AC-1: the charge is in EUR.",
            List.of("billing"), "Ada Lovelace", "medium");

    @Test
    void aStartNamesItsWorkTextContextsOwnerAndTierAndIsKeyedBySourceAndId() {
        Delivery delivery = event("1.0", "evt-1", "/tickets", CloudEvent.START, "REQ-1", DATA).delivery();

        assertThat(delivery.key()).isEqualTo("event\n/tickets\nevt-1");
        assertThat(delivery.message()).isEqualTo(new IntakeMessage(new WorkId("REQ-1"), IntakeMessage.Kind.START,
                "Charge the card. AC-1: the charge is in EUR.", List.of("billing"), "Ada Lovelace", RiskTier.MEDIUM));
        assertThat(event("1.0", "evt-1", "/orders", CloudEvent.START, "REQ-1", DATA).delivery().key())
                .as("another source's event with the same id is another event")
                .isNotEqualTo(delivery.key());
    }

    @Test
    void aStartMayNameTheContextsItsRunPublishesTo() {
        CloudEvent.Data data = new CloudEvent.Data("Charge the card.", List.of("factory", "billing"), "Ada Lovelace",
                "low", List.of("billing"));

        assertThat(event("1.0", "evt-5", "/tickets", CloudEvent.START, "REQ-1", data).delivery().message().publishTo())
                .containsExactly("billing");
        assertThat(event("1.0", "evt-6", "/tickets", CloudEvent.START, "REQ-1", DATA).delivery().message().publishTo())
                .isEmpty();
    }

    @Test
    void anAnswerCarriesItsTextAlone() {
        Delivery delivery = event("1.0", "evt-2", "/tickets", CloudEvent.ANSWER, "REQ-1", DATA).delivery();

        assertThat(delivery.message()).isEqualTo(new IntakeMessage(new WorkId("REQ-1"), IntakeMessage.Kind.ANSWER,
                "Charge the card. AC-1: the charge is in EUR.", List.of()));
    }

    @Test
    void anEventWithoutDataOrATierIsABlankStartForTheDeploymentsOwnerAtLowRisk() {
        assertThat(event("1.0", "evt-3", "/tickets", CloudEvent.START, "REQ-1", null).delivery().message())
                .isEqualTo(new IntakeMessage(new WorkId("REQ-1"), IntakeMessage.Kind.START, "", List.of()));
        assertThat(event("1.0", "evt-4", "/tickets", CloudEvent.START, "REQ-1",
                new CloudEvent.Data("Charge.", null, null, " ")).delivery().message().riskTier()).isNull();
    }

    @Test
    void anEventTheIntakeCannotTakeIsRefusedWithItsReason() {
        assertRefused(event("0.3", "evt-1", "/tickets", CloudEvent.START, "REQ-1", DATA),
                "A CloudEvent has specversion 1.0");
        assertRefused(event(null, "evt-1", "/tickets", CloudEvent.START, "REQ-1", DATA),
                "A CloudEvent has specversion 1.0");
        assertRefused(event("1.0", "evt-1", null, CloudEvent.START, "REQ-1", DATA), "A CloudEvent needs a source");
        assertRefused(event("1.0", " ", "/tickets", CloudEvent.START, "REQ-1", DATA), "A CloudEvent needs an id");
        assertRefused(event("1.0", "evt-1", "/tickets", CloudEvent.START, "", DATA),
                "A CloudEvent needs a subject, the work's id");
        assertRefused(event("1.0", "evt-1", "/tickets", null, "REQ-1", DATA), "A CloudEvent needs a type");
        assertRefused(event("1.0", "evt-1", "/tickets", "com.example.order.created", "REQ-1", DATA),
                "A CloudEvent of type com.example.order.created neither starts nor answers a run; send "
                        + "com.davidparry.factory.run.start or com.davidparry.factory.run.answer");
        assertRefused(event("1.0", "evt-1", "/tickets", CloudEvent.START, "REQ-1",
                new CloudEvent.Data("Charge.", null, null, "extreme")), "A risk tier is low, medium or high");
    }

    private static CloudEvent event(String version, String id, String source, String type, String subject,
            CloudEvent.Data data) {
        return new CloudEvent(version, id, source, type, subject, data);
    }

    private static void assertRefused(CloudEvent event, String reason) {
        assertThatThrownBy(event::delivery).isInstanceOf(IllegalArgumentException.class).hasMessage(reason);
    }
}
