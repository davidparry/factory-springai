package com.davidparry.factory.adapter.azure;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import com.azure.cosmos.CosmosException;
import com.azure.cosmos.models.CosmosBatch;
import com.azure.cosmos.models.CosmosItemOperation;
import com.azure.cosmos.models.CosmosItemOperationType;
import com.azure.cosmos.models.CosmosItemRequestOptions;
import com.azure.cosmos.models.CosmosPatchItemRequestOptions;
import com.azure.cosmos.models.CosmosPatchOperations;
import com.azure.cosmos.models.PartitionKey;

import com.davidparry.factory.adapter.azure.CosmosMemoryContainers.Stored;
import com.davidparry.factory.adapter.memory.MemoryDocuments;
import com.davidparry.factory.domain.longterm.KnowledgeType;
import com.davidparry.factory.domain.longterm.Proposition;
import com.davidparry.factory.domain.longterm.PropositionStatus;
import com.davidparry.factory.domain.memory.ContextId;
import com.davidparry.factory.domain.memory.TextDigest;

import static com.davidparry.factory.adapter.azure.CosmosMocks.batch;
import static com.davidparry.factory.adapter.azure.CosmosMocks.error;
import static com.davidparry.factory.adapter.azure.CosmosMocks.finds;
import static com.davidparry.factory.adapter.azure.CosmosMocks.item;
import static com.davidparry.factory.adapter.azure.CosmosMocks.reads;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;
import static org.assertj.core.api.Assertions.assertThatNoException;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

class CosmosPropositionRepositoryTest {

    private static final ContextId BILLING = new ContextId("product:billing");

    private static final Instant NOW = Instant.parse("2026-10-01T00:00:00Z");

    private static final String CURRENCY = "qa:currency";

    private static final String REGION = "qa:region";

    private static final UUID SEVEN = UUID.fromString("00000000-0000-0000-0000-000000000007");

    private static final UUID NINE = UUID.fromString("00000000-0000-0000-0000-000000000009");

    private final CosmosMocks cosmos = new CosmosMocks();

    private final CosmosPropositionRepository repository = new CosmosPropositionRepository(this.cosmos.containers);

    @Test
    void aNewPropositionRefusedForAnyReasonButATakenSubjectFailsNamingTheContext() {
        given(this.cosmos.propositions.executeCosmosBatch(any(CosmosBatch.class))).willReturn(batch(429, 429, 424));

        assertThatIllegalStateException()
                .isThrownBy(() -> this.repository.save(proposition(null, CURRENCY, PropositionStatus.ACTIVE)))
                .withMessage("A proposition in context 'product:billing' was refused by Cosmos DB with status 429");
        assertThatIllegalStateException()
                .isThrownBy(() -> this.repository.save(proposition(null, CURRENCY, PropositionStatus.SUPERSEDED)))
                .withMessage("A proposition in context 'product:billing' was refused by Cosmos DB with status 429");
        assertThat(sentOperations(2).get(1)).as("only an active proposition claims its subject")
                .extracting(CosmosItemOperation::getOperationType).containsExactly(CosmosItemOperationType.CREATE);
    }

    @Test
    void anUpdateThatRacedAnotherWriterReadsAgainAndLands() {
        stores(proposition(SEVEN, CURRENCY, PropositionStatus.ACTIVE));
        given(this.cosmos.propositions.executeCosmosBatch(any(CosmosBatch.class))).willReturn(batch(412, 412),
                batch(200, 200));

        this.repository.save(proposition(SEVEN, CURRENCY, PropositionStatus.ACTIVE).withLevel(1));

        verify(this.cosmos.propositions, times(2)).executeCosmosBatch(any(CosmosBatch.class));
    }

    @Test
    void anUpdateThatKeepsRacingGivesUpAfterTenAttempts() {
        stores(proposition(SEVEN, CURRENCY, PropositionStatus.ACTIVE));
        given(this.cosmos.propositions.executeCosmosBatch(any(CosmosBatch.class))).willReturn(batch(412, 412));

        assertThatIllegalStateException()
                .isThrownBy(() -> this.repository.save(proposition(SEVEN, CURRENCY, PropositionStatus.ACTIVE).withLevel(1)))
                .withMessage("A proposition in context 'product:billing' was refused by Cosmos DB with status 412");
        verify(this.cosmos.propositions, times(10)).executeCosmosBatch(any(CosmosBatch.class));
    }

    @Test
    void aReactivationWhoseReplaceRacedAnotherWriterReadsAgainAndClaimsItsSubject() {
        stores(proposition(SEVEN, CURRENCY, PropositionStatus.SUPERSEDED));
        reads(this.cosmos.propositions, CosmosPropositionRepository.markerId(CURRENCY), (Stored) null);
        given(this.cosmos.propositions.executeCosmosBatch(any(CosmosBatch.class))).willReturn(batch(412, 412, 424),
                batch(200, 200, 201));

        this.repository.save(proposition(SEVEN, CURRENCY, PropositionStatus.ACTIVE));

        assertThat(sentOperations(2).get(1)).extracting(CosmosItemOperation::getOperationType)
                .containsExactly(CosmosItemOperationType.REPLACE, CosmosItemOperationType.CREATE);
    }

    @Test
    void aSubjectsMarkerIsNamedByTheHashOfTheSubject() {
        assertThat(CosmosPropositionRepository.markerId("qa:currency"))
                .isEqualTo("active-" + TextDigest.sha256("qa:currency"))
                .matches("active-[0-9a-f]{64}");
    }

    @Test
    void anUpdateRefusedForAnyReasonButARaceFailsAtOnce() {
        stores(proposition(SEVEN, CURRENCY, PropositionStatus.ACTIVE));
        given(this.cosmos.propositions.executeCosmosBatch(any(CosmosBatch.class))).willReturn(batch(429, 429));

        assertThatIllegalStateException()
                .isThrownBy(() -> this.repository.save(proposition(SEVEN, CURRENCY, PropositionStatus.ACTIVE).withLevel(1)))
                .withMessage("A proposition in context 'product:billing' was refused by Cosmos DB with status 429");
    }

    @Test
    void reactivatingAPropositionClaimsItsSubjectUnlessAnotherWriterClaimedItFirst() {
        stores(proposition(SEVEN, CURRENCY, PropositionStatus.SUPERSEDED));
        reads(this.cosmos.propositions, CosmosPropositionRepository.markerId(CURRENCY), (Stored) null);
        given(this.cosmos.propositions.executeCosmosBatch(any(CosmosBatch.class))).willReturn(batch(200, 200, 201),
                batch(409, 424, 409));

        this.repository.save(proposition(SEVEN, CURRENCY, PropositionStatus.ACTIVE));

        assertThat(sentOperations(1).get(0)).extracting(CosmosItemOperation::getOperationType)
                .containsExactly(CosmosItemOperationType.REPLACE, CosmosItemOperationType.CREATE);
        assertThatIllegalStateException()
                .isThrownBy(() -> this.repository.save(proposition(SEVEN, CURRENCY, PropositionStatus.ACTIVE)))
                .withMessage("Context 'product:billing' already holds an active proposition on that subject");
    }

    @Test
    void aSubjectThePropositionAlreadyHoldsNeedsNoNewClaim() {
        stores(proposition(SEVEN, CURRENCY, PropositionStatus.SUPERSEDED));
        reads(this.cosmos.propositions, CosmosPropositionRepository.markerId(CURRENCY), marker(CURRENCY, SEVEN));
        given(this.cosmos.propositions.executeCosmosBatch(any(CosmosBatch.class))).willReturn(batch(200, 200));

        this.repository.save(proposition(SEVEN, CURRENCY, PropositionStatus.ACTIVE));

        assertThat(sentOperations(1).get(0)).extracting(CosmosItemOperation::getOperationType)
                .containsExactly(CosmosItemOperationType.REPLACE);
    }

    @Test
    void anActivePropositionLeavingItsSubjectReleasesOnlyAClaimItHolds() {
        stores(proposition(SEVEN, CURRENCY, PropositionStatus.ACTIVE));
        reads(this.cosmos.propositions, CosmosPropositionRepository.markerId(CURRENCY), marker(CURRENCY, NINE));
        reads(this.cosmos.propositions, CosmosPropositionRepository.markerId(REGION), (Stored) null);
        given(this.cosmos.propositions.executeCosmosBatch(any(CosmosBatch.class))).willReturn(batch(200, 200, 201));

        this.repository.save(proposition(SEVEN, REGION, PropositionStatus.ACTIVE));
        reads(this.cosmos.propositions, CosmosPropositionRepository.markerId(CURRENCY), (Stored) null);
        this.repository.save(proposition(SEVEN, CURRENCY, PropositionStatus.SUPERSEDED));

        List<List<CosmosItemOperation>> sent = sentOperations(2);
        assertThat(sent.get(0)).extracting(CosmosItemOperation::getOperationType)
                .containsExactly(CosmosItemOperationType.REPLACE, CosmosItemOperationType.CREATE);
        assertThat(sent.get(1)).extracting(CosmosItemOperation::getOperationType)
                .containsExactly(CosmosItemOperationType.REPLACE);
    }

    @Test
    void touchingAPropositionRemovedMeanwhileIsNoFailureButAnyOtherFailureIs() {
        finds(this.cosmos.propositions, "ARRAY_CONTAINS(@ids, c.id)", CosmosMemoryContainers.DOCUMENT,
                List.of(Map.of("id", SEVEN.toString(), "context", BILLING.value())));
        given(this.cosmos.propositions.patchItem(eq(SEVEN.toString()), any(PartitionKey.class), any(CosmosPatchOperations.class),
                eq(CosmosMemoryContainers.DOCUMENT))).willThrow(error(404));

        assertThatNoException().isThrownBy(() -> this.repository.touchAccessed(List.of(SEVEN), NOW));

        CosmosException unavailable = error(503);
        given(this.cosmos.propositions.patchItem(eq(SEVEN.toString()), any(PartitionKey.class), any(CosmosPatchOperations.class),
                eq(CosmosMemoryContainers.DOCUMENT))).willThrow(unavailable);

        assertThatIllegalStateException().isThrownBy(() -> this.repository.touchAccessed(List.of(SEVEN), NOW))
                .withMessage("Proposition access times could not be written").withCause(unavailable);
    }

    private void stores(Proposition proposition) {
        Map<String, Object> document = MemoryDocuments.proposition(proposition);
        document.put("id", proposition.id().toString());
        document.put("kind", "proposition");
        reads(this.cosmos.propositions, proposition.id().toString(), CosmosMocks.stored(document, "p-etag"));
    }

    private List<List<CosmosItemOperation>> sentOperations(int batches) {
        ArgumentCaptor<CosmosBatch> sent = ArgumentCaptor.forClass(CosmosBatch.class);
        verify(this.cosmos.propositions, times(batches)).executeCosmosBatch(sent.capture());
        return sent.getAllValues().stream().map(CosmosBatch::getOperations).toList();
    }

    private static Stored marker(String subject, UUID holder) {
        return CosmosMocks.stored(Map.of("id", CosmosPropositionRepository.markerId(subject), "context",
                BILLING.value(), "kind", "active", "holder", holder.toString()), "m-etag");
    }

    private static Proposition proposition(UUID id, String subject, PropositionStatus status) {
        Proposition stated = Proposition.stated(BILLING, subject, "Q: currency? A: EUR", KnowledgeType.SEMANTIC, 0.9,
                0.5, 0, false, null, "human:human", NOW);
        return (id == null ? stated : stated.withId(id)).withStatus(status);
    }
}
