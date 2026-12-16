package com.davidparry.factory.specmcp.catalog;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JsonTextTest {

    @Test
    void membersAndElementsTakeALineEachAndEmptyContainersStayShut() {
        Map<String, Object> value = new LinkedHashMap<>();
        value.put("id", "REQ-001");
        value.put("count", 2);
        value.put("number", 7L);
        value.put("valid", true);
        value.put("issues", List.of());
        value.put("nested", Map.of());
        value.put("words", List.of("a", "b"));
        value.put("none", null);
        assertThat(JsonText.pretty(value)).isEqualTo("""
                {
                  "id": "REQ-001",
                  "count": 2,
                  "number": 7,
                  "valid": true,
                  "issues": [],
                  "nested": {},
                  "words": [
                    "a",
                    "b"
                  ],
                  "none": null
                }""");
    }

    @Test
    void onlyQuotesBackslashesAndControlCharactersAreEscaped() {
        assertThat(JsonText.pretty("\"\\\b\f\n\r\t\u0001é/")).isEqualTo("\"\\\"\\\\\\b\\f\\n\\r\\t\\u0001é/\"");
    }

    @Test
    void aValueJsonHasNoWordForIsRefused() {
        assertThatThrownBy(() -> JsonText.pretty(1.5)).isInstanceOf(IllegalArgumentException.class)
            .hasMessage("JSON has no Double");
    }
}
