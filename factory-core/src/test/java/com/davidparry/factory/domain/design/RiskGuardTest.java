package com.davidparry.factory.domain.design;

import java.time.Clock;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.adapter.memory.InMemoryMemoryStore;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.AttemptContext;
import com.davidparry.factory.domain.agent.ReasonCode;
import com.davidparry.factory.domain.agent.StepAttempt;
import com.davidparry.factory.domain.agent.StepFailure;
import com.davidparry.factory.domain.agent.StepFailureException;
import com.davidparry.factory.domain.agent.StepKey;
import com.davidparry.factory.domain.memory.BoardView;
import com.davidparry.factory.domain.memory.MemoryCodec;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.Producer;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.testsupport.JsonFixtures;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RiskGuardTest {

    private static final WorkId WORK = new WorkId("REQ-1");

    private final InMemoryMemoryStore memory = new InMemoryMemoryStore(Clock.systemUTC());

    private final MemoryCodec codec = JsonFixtures.codec();

    private final RiskGuard guard = new RiskGuard(this.codec);

    @Test
    void aBlankRiskOrOneListedTwiceIsRefused() {
        rejected(() -> this.guard.verify(new RiskList(List.of("AC-1 scope", " "))), "a risk is blank");
        rejected(() -> this.guard.verify(new RiskList(List.of("AC-1 scope creep", "  ac-1   Scope\tcreep "))),
                "\"ac-1   Scope\tcreep\" is listed more than once");
        assertThat(this.guard.verify(new RiskList(List.of()))).isEqualTo(new RiskList(List.of()));
        assertThatThrownBy(() -> this.guard.verify(null)).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new RiskGuard(null)).isInstanceOf(NullPointerException.class);
    }

    @Test
    void everyRiskNamesAComponentOrARequirementTheBoardHolds() {
        requirements("Refund a card.\nAC-1: the refund reaches the card\nAC-4: the refund is audited");
        drafted(new ComponentDraft(List.of(new ComponentDraft.Component("refunds", "Refund Service", "refunds",
                List.of("AC-1", "AC-2"))), "why"));
        RiskList named = new RiskList(List.of("A slow gateway delays Refunds", "(ac-2) could be skipped",
                "AC-4: an audit gap"));

        assertThat(this.guard.verify(named, board())).isSameAs(named);
        rejected(() -> this.guard.verify(new RiskList(List.of("AC-1 is clear", "Scope creep")), board()),
                "\"Scope creep\" names no component or requirement; name one of AC-1, AC-2, AC-4, refunds");
        rejected(() -> this.guard.verify(new RiskList(List.of("AC-10 and refundsX are not ids here")), board()),
                "\"AC-10 and refundsX are not ids here\" names no component or requirement; name one of AC-1, AC-2,"
                        + " AC-4, refunds");
    }

    @Test
    void requirementsAloneAreEnoughToName() {
        requirements("REQ-11: Shoppers attach photos.\nAC-1: A shopper can attach photos.");

        assertThat(this.guard.verify(new RiskList(List.of("REQ-11 photos may hold personal data")), board()))
                .isEqualTo(new RiskList(List.of("REQ-11 photos may hold personal data")));
        rejected(() -> this.guard.verify(new RiskList(List.of("Photos may hold personal data")), board()),
                "\"Photos may hold personal data\" names no component or requirement; name one of AC-1, REQ-11");
    }

    @Test
    void aBoardWithNoIdLeavesNothingToNameButABlankCitationIsNotOne() {
        RiskList risks = new RiskList(List.of("Scope creep"));
        assertThat(this.guard.verify(risks, board())).isSameAs(risks);

        requirements("Refunds are audited, with no ids at all.");
        assertThat(this.guard.verify(risks, board())).isSameAs(risks);

        drafted(new ComponentDraft(List.of(new ComponentDraft.Component("audit", "Audit", "audits", List.of(" "))),
                "why"));
        rejected(() -> this.guard.verify(new RiskList(List.of("Scope -  creep")), board()),
                "\"Scope -  creep\" names no component or requirement; name one of audit");
        assertThatThrownBy(() -> this.guard.verify(risks, null)).isInstanceOf(NullPointerException.class);
    }

    private static void rejected(org.assertj.core.api.ThrowableAssert.ThrowingCallable call, String detail) {
        assertThatThrownBy(call).isInstanceOf(StepFailureException.class)
                .extracting(ex -> ((StepFailureException) ex).failure())
                .isEqualTo(new StepFailure.Semantic(ReasonCode.SCHEMA_INVALID, detail));
    }

    private void requirements(String text) {
        this.memory.append(WORK, this.memory.head(WORK), Producer.source("requirements-fetcher"),
                List.of(this.codec.entry(MemoryId.REQUIREMENTS, text)));
    }

    private BoardView board() {
        return new BoardView(this.memory, this.codec, WORK);
    }

    private void drafted(ComponentDraft draft) {
        StepAttempt record = StepAttempt.succeeded(AttemptContext.first(StepKey.of(AgentId.DESIGN_COMPONENTS, 1)),
                AgentId.DESIGN_COMPONENTS, this.codec.typeOf(ComponentDraft.class), this.codec.encode(draft));
        this.memory.append(WORK, this.memory.head(WORK), Producer.agent(AgentId.DESIGN_COMPONENTS.value()),
                List.of(this.codec.entry(MemoryId.ATTEMPTS, record)));
    }
}
