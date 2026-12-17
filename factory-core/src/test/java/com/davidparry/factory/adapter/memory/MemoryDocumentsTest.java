package com.davidparry.factory.adapter.memory;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.UUID;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.StepKey;
import com.davidparry.factory.domain.episodic.Episode;
import com.davidparry.factory.domain.episodic.EpisodeOutcome;
import com.davidparry.factory.domain.episodic.EpisodeQuery;
import com.davidparry.factory.domain.longterm.Authority;
import com.davidparry.factory.domain.longterm.KnowledgeType;
import com.davidparry.factory.domain.longterm.Proposition;
import com.davidparry.factory.domain.longterm.PropositionStatus;
import com.davidparry.factory.domain.longterm.SourceRef;
import com.davidparry.factory.domain.longterm.Validity;
import com.davidparry.factory.domain.memory.ContextEntry;
import com.davidparry.factory.domain.memory.ContextId;
import com.davidparry.factory.domain.memory.EntryRef;
import com.davidparry.factory.domain.memory.MemoryEntry;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.MemoryScope;
import com.davidparry.factory.domain.memory.Producer;
import com.davidparry.factory.domain.memory.WorkId;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

class MemoryDocumentsTest {

    private static final Instant AT = Instant.parse("2026-10-01T08:30:00.123456789Z");

    private static final MemoryScope SCOPE = new MemoryScope("acme", "factory", "Billing", "billing-api");

    @Test
    void aBoardEntryComesBackWithEveryField() {
        MemoryEntry entry = new MemoryEntry(new WorkId("REQ-1"), 7, MemoryId.PRIOR_QA, "String", "Q: currency? A: EUR",
                new Producer(Producer.Kind.AGENT, "readiness"), AT, true);

        Map<String, Object> fields = MemoryDocuments.entry(entry);

        assertThat(fields).containsKeys("work", "sequence", "slice", "type", "payload", "producerKind", "producerName",
                "recordedAt", "hidden");
        assertThat(MemoryDocuments.entry(fields)).isEqualTo(entry);
    }

    @Test
    void aContextEntryComesBackWithEveryField() {
        ContextEntry entry = new ContextEntry(MemoryId.PRIOR_QA, "String", "Q: scope? A: invoices", "human:human", 42);

        assertThat(MemoryDocuments.contextEntry(entry)).doesNotContainKeys("originWork", "originSequence");
        assertThat(MemoryDocuments.contextEntry(MemoryDocuments.contextEntry(entry))).isEqualTo(entry);
    }

    @Test
    void aContextEntryKeepsTheBoardEntryItCameFromEvenWhenTheSequenceComesBackAsText() {
        ContextEntry entry = new ContextEntry(MemoryId.PRIOR_QA, "String", "Q: scope? A: invoices", "human:human", 42,
                new EntryRef(new WorkId("REQ-1"), 7));
        Map<String, Object> fields = new HashMap<>(MemoryDocuments.contextEntry(entry));

        assertThat(fields).containsEntry("originWork", "REQ-1").containsEntry("originSequence", 7L);
        assertThat(MemoryDocuments.contextEntry(fields)).isEqualTo(entry);
        fields.put("originSequence", "7");
        assertThat(MemoryDocuments.contextEntry(fields).origin()).isEqualTo(new EntryRef(new WorkId("REQ-1"), 7));
    }

    @Test
    void entriesWithTheSameContentShareAContentKeyWhoeverAddedThemAndWhen() {
        ContextEntry entry = new ContextEntry(MemoryId.PRIOR_QA, "String", "Q: scope? A: invoices", "human:human", 1);
        ContextEntry again = new ContextEntry(MemoryId.PRIOR_QA, "String", "Q: scope? A: invoices", "agent:x", 2);
        ContextEntry other = new ContextEntry(MemoryId.PRIOR_QA, "String", "Q: scope? A: payments", "human:human", 1);

        assertThat(MemoryDocuments.contentKey(again)).isEqualTo(MemoryDocuments.contentKey(entry)).hasSize(64);
        assertThat(MemoryDocuments.contentKey(other)).isNotEqualTo(MemoryDocuments.contentKey(entry));
    }

    @Test
    void aContentKeyKeepsTheFieldsApartSoTheirBoundariesCannotBeShifted() {
        ContextEntry left = new ContextEntry(MemoryId.PRIOR_QA, "a:b", "c", "human:human", 0);
        ContextEntry right = new ContextEntry(MemoryId.PRIOR_QA, "a", "b:c", "human:human", 0);

        assertThat(MemoryDocuments.contentKey(left)).isNotEqualTo(MemoryDocuments.contentKey(right));
    }

    @Test
    void aPropositionComesBackWithItsSourcesAndTimes() {
        Proposition proposition = proposition();

        assertThat(MemoryDocuments.proposition(MemoryDocuments.proposition(proposition))).usingRecursiveComparison()
                .isEqualTo(proposition);
    }

    @Test
    void numbersAreReadFromWhicheverFormTheBackendReturns() {
        Map<String, Object> fields = new HashMap<>(MemoryDocuments.proposition(proposition()));
        UUID id = UUID.fromString("00000000-0000-0000-0000-00000000000c");
        fields.put("id", id.toString());
        fields.put("confidence", "0.123456789012345678");
        fields.put("level", 2);
        fields.put("sources", List.of(Map.of("work", "REQ-1", "sequence", "3")));

        Proposition read = MemoryDocuments.proposition(fields);

        assertThat(read.id()).isEqualTo(id);
        assertThat(read.confidence()).isEqualTo(0.123456789012345678);
        assertThat(read.level()).isEqualTo(2);
        assertThat(read.sources()).containsExactly(new SourceRef(new WorkId("REQ-1"), 3));
    }

    @Test
    void aPinStoredAsTextIsReadAndSourcesThatAreNotRefsAreLeftOut() {
        Map<String, Object> fields = new HashMap<>(MemoryDocuments.proposition(proposition()));
        fields.put("pinned", "true");
        fields.remove("sources");

        Proposition read = MemoryDocuments.proposition(fields);

        assertThat(read.pinned()).isTrue();
        assertThat(read.sources()).isEmpty();
        fields.put("sources", List.of("REQ-1#3", Map.of("work", "REQ-2", "sequence", 9)));
        assertThat(MemoryDocuments.proposition(fields).sources()).containsExactly(new SourceRef(new WorkId("REQ-2"), 9));
    }

    @Test
    void aPropositionKeepsItsAuthorityWhenItHeldAndTheOriginGroupsOfItsSources() {
        Map<String, Object> fields = MemoryDocuments.proposition(proposition());

        assertThat(fields).containsEntry("authority", "APPROVED_POLICY")
                .containsEntry("validFrom", AT.toString())
                .containsEntry("validTo", AT.plusSeconds(90).toString());
        assertThat(MemoryDocuments.proposition(fields).sources().getLast().originGroup()).isEqualTo("intake:REQ-2");
        assertThat(MemoryDocuments.proposition(MemoryDocuments.proposition(proposition().withStatus(PropositionStatus.ACTIVE)
                .withAuthority(Authority.HUMAN_ANSWER)))).satisfies(read -> assertThat(read.authority())
                        .isEqualTo(Authority.HUMAN_ANSWER));
    }

    @Test
    void aPropositionStoredBeforeAuthorityAndValidityTakesItsProducersAuthorityAndHoldsFromItsCreation() {
        Map<String, Object> fields = new HashMap<>(MemoryDocuments.proposition(proposition()));
        fields.remove("authority");
        fields.remove("validFrom");
        fields.remove("validTo");
        fields.put("sources", List.of(Map.of("work", "REQ-1", "sequence", 3)));

        Proposition read = MemoryDocuments.proposition(fields);

        assertThat(read.authority()).isEqualTo(Authority.HUMAN_ANSWER);
        assertThat(read.validity()).isEqualTo(Validity.since(AT));
        assertThat(read.sources()).singleElement().satisfies(source -> assertThat(source.ownGroup()).isTrue());
        assertThat(MemoryDocuments.proposition(read)).as("a validity still open has no end").doesNotContainKey("validTo");
        fields.put("validTo", AT.plusSeconds(5).toString());
        assertThat(MemoryDocuments.proposition(fields).validity()).isEqualTo(new Validity(AT, AT.plusSeconds(5)));
    }

    @Test
    void anEpisodeComesBackWithEveryFieldAndLeavesOutTheOnesItLacks() {
        Episode bare = new Episode(SCOPE.withRepository(null), AgentId.READINESS, 1, new WorkId("REQ-1"),
                new StepKey("readiness#1"), 1, 1, EpisodeOutcome.SUCCEEDED, null, List.of(), "Wrote the story.", null,
                List.of(), AT);

        assertThat(MemoryDocuments.episode(MemoryDocuments.episode(episode()))).isEqualTo(episode());
        assertThat(MemoryDocuments.episode(bare)).doesNotContainKeys("repository", "failureClass", "lesson")
                .containsEntry("id", bare.id())
                .containsEntry("endedAt", AT.toString());
        assertThat(MemoryDocuments.episode(MemoryDocuments.episode(bare))).isEqualTo(bare);
    }

    @Test
    void anEpisodesNumbersAreReadFromWhicheverFormTheBackendReturns() {
        Map<String, Object> fields = new HashMap<>(MemoryDocuments.episode(episode()));
        fields.put("contractVersion", "3");
        fields.put("firstAttempt", 1L);
        fields.put("evidence", List.of("2", 5));

        assertThat(MemoryDocuments.episode(fields)).isEqualTo(episode());
    }

    @Test
    void anEpisodeWithoutItsListsOrWithAWordAmongItsEvidenceIsRefusedByName() {
        Map<String, Object> fields = new HashMap<>(MemoryDocuments.episode(episode()));
        fields.remove("contexts");

        assertThatIllegalStateException().isThrownBy(() -> MemoryDocuments.episode(fields))
                .withMessage("A stored memory document has no list contexts");
        fields.put("contexts", List.of());
        fields.put("evidence", List.of(true));
        assertThatIllegalStateException().isThrownBy(() -> MemoryDocuments.episode(fields))
                .withMessage("A stored memory document has no number evidence");
    }

    @Test
    void episodesShareAPartitionExactlyWhenOneQueryReadsThemWhateverRepositoryEachRunRead() {
        String partition = (String) MemoryDocuments.episode(episode()).get("partition");

        assertThat(partition).hasSize(64)
                .isEqualTo(MemoryDocuments.episodePartition(
                        new EpisodeQuery(SCOPE.withRepository(null), AgentId.READINESS, 3, 1)));
        for (EpisodeQuery other : List.of(new EpisodeQuery(SCOPE, AgentId.TRACEABILITY, 3, 1),
                new EpisodeQuery(SCOPE, AgentId.READINESS, 4, 1),
                new EpisodeQuery(new MemoryScope("acmefactory", "x", "Billing", null), AgentId.READINESS, 3, 1),
                new EpisodeQuery(new MemoryScope("acme", "factoryx", "Billing", null), AgentId.READINESS, 3, 1))) {
            assertThat(MemoryDocuments.episodePartition(other)).isNotEqualTo(partition);
        }
        assertThat(MemoryDocuments.episodePartition(new EpisodeQuery(new MemoryScope("acme", "factoryx", "Billing",
                null), AgentId.READINESS, 3, 1))).as("the boundary between two parts cannot be shifted")
                .isNotEqualTo(MemoryDocuments.episodePartition(new EpisodeQuery(new MemoryScope("acmef", "actoryx",
                        "Billing", null), AgentId.READINESS, 3, 1)));
    }

    @Test
    void recencyKeysSortAsTextInTheOrderAQueryReturns() {
        List<Episode> episodes = new ArrayList<>();
        for (Instant ended : List.of(Instant.parse("1969-12-31T23:59:59Z"), Instant.EPOCH, AT, AT.plusNanos(1_000),
                AT.plusSeconds(86_400))) {
            for (String step : List.of("readiness#1", "readiness#2")) {
                episodes.add(new Episode(SCOPE, AgentId.READINESS, 3, new WorkId("REQ-" + ended), new StepKey(step), 1,
                        1, EpisodeOutcome.SUCCEEDED, null, List.of(), "Wrote the story.", null, List.of(), ended));
            }
        }

        assertThat(episodes.stream().sorted(Comparator.comparing(MemoryDocuments::recencyKey)).toList())
                .isEqualTo(episodes.stream().sorted(Episode.NEWEST_FIRST).toList());
        assertThat(MemoryDocuments.recencyKey(episodes.getFirst())).hasSize(20 + 1 + 64)
                .endsWith("|" + episodes.getFirst().id());
    }

    @Test
    void aDocumentMissingAFieldIsReportedByName() {
        Map<String, Object> fields = new HashMap<>(MemoryDocuments.contextEntry(
                new ContextEntry(MemoryId.PRIOR_QA, "String", "text", "human:human", 0)));
        fields.remove("payload");

        assertThatIllegalStateException().isThrownBy(() -> MemoryDocuments.contextEntry(fields))
                .withMessage("A stored memory document has no payload");
        fields.put("payload", "text");
        fields.put("addedAtMillis", true);
        assertThatIllegalStateException().isThrownBy(() -> MemoryDocuments.contextEntry(fields))
                .withMessage("A stored memory document has no number addedAtMillis");
    }

    private static Episode episode() {
        return new Episode(SCOPE, AgentId.READINESS, 3, new WorkId("REQ-1"), new StepKey("readiness#2"), 1, 2,
                EpisodeOutcome.FAILED, "semantic:invalid-output", List.of(2L, 5L), "Attempt 1 wrote no story.",
                "Ask for the currency first.", List.of(new ContextId("product:billing")), AT);
    }

    private static Proposition proposition() {
        return new Proposition(UUID.fromString("00000000-0000-0000-0000-000000000005"), new ContextId("product:billing"),
                "qa:currency", "Q: currency? A: EUR",
                KnowledgeType.SEMANTIC, 0.912345678901234, 0.5, 0.01, 1, PropositionStatus.SUPERSEDED, true, 3,
                List.of(new SourceRef(new WorkId("REQ-1"), 3), new SourceRef(new WorkId("REQ-2"), 9, "intake:REQ-2")),
                "human:human", AT, AT.plusSeconds(60), AT.plusSeconds(120), Authority.APPROVED_POLICY,
                new Validity(AT, AT.plusSeconds(90)));
    }
}
