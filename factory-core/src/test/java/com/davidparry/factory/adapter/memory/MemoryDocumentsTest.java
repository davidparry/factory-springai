package com.davidparry.factory.adapter.memory;

import java.time.Instant;
import java.util.UUID;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.domain.longterm.KnowledgeType;
import com.davidparry.factory.domain.longterm.Proposition;
import com.davidparry.factory.domain.longterm.PropositionStatus;
import com.davidparry.factory.domain.longterm.SourceRef;
import com.davidparry.factory.domain.memory.ContextEntry;
import com.davidparry.factory.domain.memory.ContextId;
import com.davidparry.factory.domain.memory.MemoryEntry;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.Producer;
import com.davidparry.factory.domain.memory.WorkId;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

class MemoryDocumentsTest {

    private static final Instant AT = Instant.parse("2026-10-01T08:30:00.123456789Z");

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

        assertThat(MemoryDocuments.contextEntry(MemoryDocuments.contextEntry(entry))).isEqualTo(entry);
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

    private static Proposition proposition() {
        return new Proposition(UUID.fromString("00000000-0000-0000-0000-000000000005"), new ContextId("product:billing"),
                "qa:currency", "Q: currency? A: EUR",
                KnowledgeType.SEMANTIC, 0.912345678901234, 0.5, 0.01, 1, PropositionStatus.SUPERSEDED, true, 3,
                List.of(new SourceRef(new WorkId("REQ-1"), 3), new SourceRef(new WorkId("REQ-2"), 9)), "human:human",
                AT, AT.plusSeconds(60), AT.plusSeconds(120));
    }
}
