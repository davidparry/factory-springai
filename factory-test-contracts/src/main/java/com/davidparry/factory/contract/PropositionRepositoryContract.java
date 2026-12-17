package com.davidparry.factory.contract;

import java.time.Duration;
import java.time.Instant;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.davidparry.factory.domain.longterm.Authority;
import com.davidparry.factory.domain.longterm.KnowledgeType;
import com.davidparry.factory.domain.longterm.Proposition;
import com.davidparry.factory.domain.longterm.PropositionQuery;
import com.davidparry.factory.domain.longterm.PropositionRepository;
import com.davidparry.factory.domain.longterm.PropositionStatus;
import com.davidparry.factory.domain.longterm.SourceRef;
import com.davidparry.factory.domain.longterm.Validity;
import com.davidparry.factory.domain.memory.ContextId;
import com.davidparry.factory.domain.memory.WorkId;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

/**
 * What every {@link PropositionRepository} adapter must do: give each new proposition its own GUID
 * and replace it when it is saved again, refuse an id it did not give, hold one active
 * proposition per subject in a context, answer a query from its own context in the query's order,
 * limit and text filter, record an access without revising, and keep the board entries a proposition
 * was drawn from with their origin groups, its authority and when it held. A contested or revoked
 * proposition sits beside the active one on its subject. Each backend's test extends this class and
 * supplies an empty repository through {@link #newRepository}.
 */
public abstract class PropositionRepositoryContract {

    protected static final ContextId BILLING = new ContextId("product:billing");

    protected static final ContextId SEARCH = new ContextId("product:search");

    protected static final Instant NOW = Instant.parse("2026-10-01T00:00:00Z");

    private PropositionRepository repository;

    /** A repository that holds no propositions. */
    protected abstract PropositionRepository newRepository();

    @BeforeEach
    void setUp() {
        this.repository = newRepository();
    }

    @Test
    void savingANewPropositionAssignsAnIdAndSavingItAgainReplacesIt() {
        Proposition first = this.repository.save(stated(BILLING, "qa:currency", "Q: currency? A: EUR", 0.9));
        Proposition second = this.repository.save(stated(BILLING, "qa:scope", "Q: scope? A: billing only", 0.9));

        assertThat(first.id()).isNotNull();
        assertThat(second.id()).isNotEqualTo(first.id());
        this.repository.save(first.withStatus(PropositionStatus.SUPERSEDED));
        assertThat(this.repository.findById(first.id())).hasValueSatisfying(
                stored -> assertThat(stored.status()).isEqualTo(PropositionStatus.SUPERSEDED));
        assertThat(this.repository.findById(UUID.randomUUID())).isEmpty();
    }

    @Test
    void anIdTheRepositoryDidNotAssignIsRefusedRatherThanStored() {
        UUID foreignId = UUID.randomUUID();
        Proposition foreign = stated(BILLING, "qa:currency", "Q: currency? A: EUR", 0.9).withId(foreignId);

        assertThatIllegalStateException().isThrownBy(() -> this.repository.save(foreign))
                .withStackTraceContaining("Proposition " + foreignId + " is not stored");
        assertThat(this.repository.findById(foreignId)).isEmpty();
        assertThat(this.repository.findBySubject(BILLING, "qa:currency")).isEmpty();
    }

    @Test
    void aQuerySeesOnlyItsOwnContext() {
        this.repository.save(stated(BILLING, "qa:currency", "Q: currency? A: EUR", 0.9));
        this.repository.save(stated(SEARCH, "qa:currency", "Q: currency? A: USD", 0.9));

        assertThat(this.repository.query(PropositionQuery.forContext(BILLING), NOW))
                .extracting(Proposition::text).containsExactly("Q: currency? A: EUR");
    }

    @Test
    void aQueryKeepsItsOrderLimitAndTextFilter() {
        this.repository.save(stated(BILLING, "a", "Q: retention? A: 90 days", 0.6));
        this.repository.save(stated(BILLING, "b", "Q: currency? A: EUR", 0.9));
        this.repository.save(stated(BILLING, "c", "Q: retention of logs? A: 30 days", 0.7));

        assertThat(this.repository.query(PropositionQuery.forContext(BILLING).withLimit(2), NOW))
                .extracting(Proposition::subject).containsExactly("b", "c");
        assertThat(this.repository.query(PropositionQuery.forContext(BILLING).withText("retention"), NOW))
                .extracting(Proposition::subject).containsExactly("c", "a");
    }

    @Test
    void findBySubjectReturnsEveryStatusWithinTheContext() {
        Proposition old = this.repository.save(stated(BILLING, "qa:currency", "Q: currency? A: USD", 0.9));
        this.repository.save(old.withStatus(PropositionStatus.SUPERSEDED));
        this.repository.save(stated(BILLING, "qa:currency", "Q: currency? A: EUR", 0.9));
        this.repository.save(stated(SEARCH, "qa:currency", "Q: currency? A: GBP", 0.9));

        assertThat(this.repository.findBySubject(BILLING, "qa:currency")).extracting(Proposition::status)
                .containsExactlyInAnyOrder(PropositionStatus.SUPERSEDED, PropositionStatus.ACTIVE);
    }

    @Test
    void aContextHoldsOneActivePropositionPerSubject() {
        Proposition first = this.repository.save(stated(BILLING, "qa:currency", "Q: currency? A: USD", 0.9));

        assertThatIllegalStateException()
                .isThrownBy(() -> this.repository.save(stated(BILLING, "qa:currency", "Q: currency? A: EUR", 0.9)));
        this.repository.save(first.withStatus(PropositionStatus.SUPERSEDED));
        Proposition second = this.repository.save(stated(BILLING, "qa:currency", "Q: currency? A: EUR", 0.9, NOW.plusSeconds(1)));
        this.repository.save(stated(SEARCH, "qa:currency", "Q: currency? A: GBP", 0.9));

        assertThat(this.repository.findBySubject(BILLING, "qa:currency")).extracting(Proposition::text)
                .containsExactly("Q: currency? A: USD", "Q: currency? A: EUR");
        assertThatIllegalStateException().as("nor can a superseded one come back while another is active")
                .isThrownBy(() -> this.repository.save(first.withStatus(PropositionStatus.ACTIVE)));
        assertThat(this.repository.findById(second.id())).hasValueSatisfying(
                stored -> assertThat(stored.status()).isEqualTo(PropositionStatus.ACTIVE));
    }

    @Test
    void touchingRecordsAccessWithoutRevisingTheContent() {
        Proposition saved = this.repository.save(stated(BILLING, "qa:currency", "Q: currency? A: EUR", 0.9));
        Instant later = NOW.plus(Duration.ofHours(5));

        this.repository.touchAccessed(List.of(saved.id(), UUID.randomUUID()), later);

        assertThat(this.repository.findById(saved.id())).hasValueSatisfying(stored -> {
            assertThat(stored.lastAccessed()).isEqualTo(later);
            assertThat(stored.revised()).isEqualTo(NOW);
        });
    }

    @Test
    void touchingNothingTheRepositoryAssignedChangesNothing() {
        Proposition saved = this.repository.save(stated(BILLING, "qa:currency", "Q: currency? A: EUR", 0.9));

        this.repository.touchAccessed(List.of(), NOW.plus(Duration.ofHours(5)));
        this.repository.touchAccessed(Arrays.asList(null, UUID.randomUUID()), NOW.plus(Duration.ofHours(5)));

        assertThat(this.repository.findById(saved.id())).hasValueSatisfying(
                stored -> assertThat(stored.lastAccessed()).isEqualTo(NOW));
    }

    @Test
    void aPropositionKeepsTheBoardEntriesItWasDrawnFrom() {
        List<SourceRef> sources = List.of(new SourceRef(new WorkId("REQ-1"), 3), new SourceRef(new WorkId("REQ-2"), 7));

        Proposition saved = this.repository.save(stated(BILLING, "qa:currency", "Q: currency? A: EUR", 0.9)
                .withSources(sources));

        assertThat(this.repository.findById(saved.id())).hasValueSatisfying(
                stored -> assertThat(stored.sources()).containsExactlyElementsOf(sources));
        assertThat(this.repository.query(PropositionQuery.forContext(BILLING), NOW)).singleElement()
                .satisfies(found -> assertThat(found.sources()).containsExactlyElementsOf(sources));
        this.repository.save(saved.withSources(List.of(sources.getLast())));
        assertThat(this.repository.findBySubject(BILLING, "qa:currency")).singleElement()
                .satisfies(found -> assertThat(found.sources()).containsExactly(sources.getLast()));
    }

    @Test
    void aPropositionKeepsItsAuthorityWhenItHeldAndTheOriginGroupOfEachSource() {
        List<SourceRef> sources = List.of(new SourceRef(new WorkId("REQ-1"), 3),
                new SourceRef(new WorkId("REQ-2"), 7, "agent:readiness on REQ-2"));
        Proposition saved = this.repository.save(stated(BILLING, "retention:period", "Records are kept 7 years.", 0.9)
                .withAuthority(Authority.APPROVED_POLICY).withSources(sources));

        assertThat(this.repository.findById(saved.id())).hasValueSatisfying(stored -> {
            assertThat(stored.authority()).isEqualTo(Authority.APPROVED_POLICY);
            assertThat(stored.validity()).isEqualTo(Validity.since(NOW));
            assertThat(stored.sources()).containsExactlyElementsOf(sources);
        });
        Instant retired = NOW.plus(Duration.ofDays(2));
        this.repository.save(saved.retired(PropositionStatus.SUPERSEDED, retired));
        assertThat(this.repository.findBySubject(BILLING, "retention:period")).singleElement().satisfies(stored -> {
            assertThat(stored.status()).isEqualTo(PropositionStatus.SUPERSEDED);
            assertThat(stored.validity()).isEqualTo(new Validity(NOW, retired));
            assertThat(stored.authority()).isEqualTo(Authority.APPROVED_POLICY);
        });
    }

    @Test
    void aContestedOrRevokedPropositionSitsBesideTheActiveOneAndAQueryLeavesItOut() {
        Proposition active = this.repository.save(stated(BILLING, "retention:period", "Records are kept 7 years.", 0.9));
        Proposition contested = this.repository.save(stated(BILLING, "retention:period", "Records are kept 5 years.", 0.6)
                .withStatus(PropositionStatus.CONTESTED));
        this.repository.save(stated(BILLING, "retention:period", "Records are kept forever.", 0.5)
                .retired(PropositionStatus.REVOKED, NOW.plusSeconds(1)));

        assertThat(this.repository.query(PropositionQuery.forContext(BILLING), NOW)).extracting(Proposition::id)
                .containsExactly(active.id());
        assertThat(this.repository.query(PropositionQuery.forContext(BILLING)
                .withStatuses(EnumSet.of(PropositionStatus.CONTESTED)), NOW)).extracting(Proposition::id)
                .containsExactly(contested.id());
        assertThat(this.repository.findBySubject(BILLING, "retention:period")).extracting(Proposition::status)
                .containsExactlyInAnyOrder(PropositionStatus.ACTIVE, PropositionStatus.CONTESTED,
                        PropositionStatus.REVOKED);
    }

    private static Proposition stated(ContextId context, String subject, String text, double confidence) {
        return stated(context, subject, text, confidence, NOW);
    }

    /** {@code at} is the created time, so a later statement sorts after an earlier one when timestamps tie. */
    private static Proposition stated(ContextId context, String subject, String text, double confidence, Instant at) {
        return Proposition.stated(context, subject, text, KnowledgeType.SEMANTIC, confidence, 0.5, 0, false, null,
                "human:human", at);
    }
}
