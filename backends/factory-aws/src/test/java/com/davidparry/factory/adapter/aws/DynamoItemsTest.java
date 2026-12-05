package com.davidparry.factory.adapter.aws;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import software.amazon.awssdk.core.SdkBytes;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

import com.davidparry.factory.adapter.memory.MemoryDocuments;
import com.davidparry.factory.domain.longterm.KnowledgeType;
import com.davidparry.factory.domain.longterm.Proposition;
import com.davidparry.factory.domain.longterm.SourceRef;
import com.davidparry.factory.domain.memory.ContextEntry;
import com.davidparry.factory.domain.memory.ContextId;
import com.davidparry.factory.domain.memory.MemoryEntry;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.Producer;
import com.davidparry.factory.domain.memory.WorkId;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

class DynamoItemsTest {

    private static final Instant NOW = Instant.parse("2026-10-29T12:00:00.123456789Z");

    @Test
    void aBoardEntryComesBackAsItWent() {
        MemoryEntry entry = new MemoryEntry(new WorkId("work-1"), 7, MemoryId.DECISIONS, "Verdict", "ready",
                Producer.agent("readiness"), NOW, true);

        assertThat(MemoryDocuments.entry(DynamoItems.fields(DynamoItems.item(MemoryDocuments.entry(entry)))))
                .isEqualTo(entry);
    }

    @Test
    void aContextEntryComesBackAsItWent() {
        ContextEntry entry = new ContextEntry(MemoryId.PRIOR_QA, "String", "Q: currency? A: EUR", "human:human",
                1_761_739_200_123L);

        assertThat(MemoryDocuments.contextEntry(DynamoItems.fields(DynamoItems.item(MemoryDocuments.contextEntry(entry)))))
                .isEqualTo(entry);
    }

    @Test
    void aPropositionKeepsEveryDigitOfItsNumbersAndItsSources() {
        Proposition proposition = Proposition.stated(new ContextId("product:billing"), "qa:currency", "Q: currency? A: EUR",
                KnowledgeType.SEMANTIC, 0.1 + 0.2, 1e-7, 0.0125, true, new SourceRef(new WorkId("work-1"), 3),
                "human:human", NOW).withId(java.util.UUID.fromString("00000000-0000-0000-0000-00000000002a"));

        Map<String, AttributeValue> item = DynamoItems.item(MemoryDocuments.proposition(proposition));

        assertThat(item.get("confidence").n()).isEqualTo("0.30000000000000004");
        assertThat(item.get("importance").n()).doesNotContain("E");
        assertThat(MemoryDocuments.proposition(DynamoItems.fields(item))).isEqualTo(proposition);
    }

    @Test
    void nullFieldsAreLeftOutAndAStoredNullReadsAsNull() {
        Map<String, Object> fields = new LinkedHashMap<>();
        fields.put("kept", "yes");
        fields.put("dropped", null);
        fields.put("nested", new LinkedHashMap<>(Map.of("count", 3)));

        Map<String, AttributeValue> item = DynamoItems.item(fields);

        assertThat(item).containsOnlyKeys("kept", "nested");
        assertThat(item.get("nested").m().get("count").n()).isEqualTo("3");
        assertThat(DynamoItems.fields(Map.of("gone", AttributeValue.fromNul(true)))).containsEntry("gone", null);
    }

    @Test
    void anItemsSizeCountsNamesAndUtf8ValuesAtLeastAsDynamodbDoes() {
        Map<String, AttributeValue> item = Map.of("é", AttributeValue.fromS("日本"), "n", AttributeValue.fromN("12345"),
                "b", AttributeValue.fromBool(true), "l", AttributeValue.fromL(List.of(AttributeValue.fromS("ab"))),
                "m", AttributeValue.fromM(Map.of("k", AttributeValue.fromS("v"))));

        assertThat(DynamoItems.size(item)).isEqualTo((2 + 6) + (1 + 5) + (1 + 1) + (1 + 3 + 1 + 2) + (1 + 3 + 1 + 1 + 1));
    }

    @Test
    void aNumberReadBackAsDigitsIsWrittenAsItsDigitsAndANullInsideAMapIsLeftOut() {
        Map<String, Object> sources = new LinkedHashMap<>();
        sources.put("work", "work-1");
        sources.put("sequence", null);

        AttributeValue value = DynamoItems.value(Map.of("weight", new java.math.BigDecimal("1E-7"), "source", sources));

        assertThat(value.m().get("weight").n()).isEqualTo("0.0000001");
        assertThat(value.m().get("source").m()).containsOnlyKeys("work");
    }

    @Test
    void aValueWithNoDynamodbTypeIsRefused() {
        assertThatIllegalArgumentException().isThrownBy(() -> DynamoItems.value(Instant.EPOCH))
                .withMessageContaining("Instant");
    }

    @Test
    void aStoredTypeMemoryNeverWritesIsRefused() {
        AttributeValue bytes = AttributeValue.fromB(SdkBytes.fromUtf8String("x"));

        assertThatIllegalStateException().isThrownBy(() -> DynamoItems.plain(bytes)).withMessageContaining("B");
        assertThatIllegalStateException().isThrownBy(() -> DynamoItems.size(Map.of("b", bytes)));
    }
}
