package com.davidparry.factory.adapter.aws;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import software.amazon.awssdk.core.SdkBytes;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

class DynamoItemsTest {

    @Test
    void aSnapshotHeadComesBackAsItWent() {
        Map<String, Object> head = new LinkedHashMap<>();
        head.put("processId", "work-1");
        head.put("status", "WAITING");
        head.put("version", "3");
        head.put("metadata", "{\"owner\":\"alice\"}");

        assertThat(DynamoItems.fields(DynamoItems.item(head))).isEqualTo(head);
    }

    @Test
    void numbersKeepEveryDigit() {
        Map<String, AttributeValue> item = DynamoItems.item(Map.of("confidence", 0.1 + 0.2, "importance", 1e-7,
                "version", 1_790_000_000_000L, "count", 3, "exact", new BigDecimal("0.0125")));

        assertThat(item.get("confidence").n()).isEqualTo("0.30000000000000004");
        assertThat(item.get("importance").n()).doesNotContain("E");
        assertThat(item.get("version").n()).isEqualTo("1790000000000");
        assertThat(item.get("count").n()).isEqualTo("3");
        assertThat(item.get("exact").n()).isEqualTo("0.0125");
        assertThat(DynamoItems.item(Map.of("flag", true, "list", List.of("a"))).get("list").l())
                .containsExactly(AttributeValue.fromS("a"));
    }

    @Test
    void nullFieldsAreLeftOutAndAStoredNullReadsAsNull() {
        Map<String, Object> nested = new LinkedHashMap<>();
        nested.put("count", 3);
        nested.put("dropped", null);
        Map<String, Object> fields = new LinkedHashMap<>();
        fields.put("kept", "yes");
        fields.put("dropped", null);
        fields.put("nested", nested);

        Map<String, AttributeValue> item = DynamoItems.item(fields);

        assertThat(item).containsOnlyKeys("kept", "nested");
        assertThat(item.get("nested").m()).containsOnlyKeys("count");
        assertThat(item.get("nested").m().get("count").n()).isEqualTo("3");
        assertThat(DynamoItems.fields(Map.of("gone", AttributeValue.fromNul(true)))).containsEntry("gone", null);
    }

    @Test
    void aStoredItemReadsBackAsPlainValues() {
        Map<String, AttributeValue> item = new LinkedHashMap<>();
        item.put("flag", AttributeValue.fromBool(true));
        item.put("list", AttributeValue.fromL(List.of(AttributeValue.fromS("a"), AttributeValue.fromN("2"))));
        item.put("map", AttributeValue.fromM(Map.of("k", AttributeValue.fromS("v"))));

        assertThat(DynamoItems.fields(item)).containsEntry("flag", true).containsEntry("list", List.of("a", "2"))
                .containsEntry("map", Map.of("k", "v"));
    }

    @Test
    void aSetMemoryNeverWritesHasNoSize() {
        assertThatIllegalStateException()
                .isThrownBy(() -> DynamoItems.size(Map.of("tags", AttributeValue.fromSs(List.of("a")))))
                .withMessageContaining("SS");
    }

    @Test
    void anItemsSizeCountsNamesAndUtf8ValuesAtLeastAsDynamodbDoes() {
        Map<String, AttributeValue> item = Map.of("é", AttributeValue.fromS("日本"), "n", AttributeValue.fromN("12345"),
                "b", AttributeValue.fromBool(true), "l", AttributeValue.fromL(List.of(AttributeValue.fromS("ab"))),
                "m", AttributeValue.fromM(Map.of("k", AttributeValue.fromS("v"))));

        assertThat(DynamoItems.size(item)).isEqualTo((2 + 6) + (1 + 5) + (1 + 1) + (1 + 3 + 1 + 2) + (1 + 3 + 1 + 1 + 1));
    }

    @Test
    void aValueWithNoDynamodbTypeIsRefused() {
        assertThatIllegalArgumentException().isThrownBy(() -> DynamoItems.value(Instant.EPOCH))
                .withMessageContaining("Instant");
    }

    @Test
    void aBodyChunkCountsItsBytesButIsNoField() {
        AttributeValue bytes = AttributeValue.fromB(SdkBytes.fromUtf8String("xyz"));

        assertThat(DynamoItems.size(Map.of("data", bytes))).isEqualTo(4 + 3);
        assertThatIllegalStateException().isThrownBy(() -> DynamoItems.plain(bytes)).withMessageContaining("B");
    }
}
