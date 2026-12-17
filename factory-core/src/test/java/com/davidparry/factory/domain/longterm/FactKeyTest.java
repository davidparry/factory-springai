package com.davidparry.factory.domain.longterm;

import java.time.Instant;
import java.util.Comparator;
import java.util.Map;
import java.util.SortedMap;
import java.util.TreeMap;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.davidparry.factory.domain.memory.ContextId;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class FactKeyTest {

    @ParameterizedTest
    @ValueSource(strings = { "qa:invoice currency", "qa:", "requirements", "requirements:REQ-1",
            "spec:https://github.com/acme/billing", "architecture:https://github.com/acme/billing#payments",
            "readiness:REQ-1", "summary:procedural", "qa:what is a[i]", "x[]", "[a=b]", "qa:a[b=1] or not" })
    void theSubjectsTheFactoryWritesParseBackToThemselves(String subject) {
        assertThat(FactKey.parse(subject).subject()).isEqualTo(subject);
    }

    @Test
    void anEntityThePredicateSaidOfItAndQualifiersInNameOrderMakeTheSubject() {
        FactKey key = FactKey.parse("retention:period[tier=gold;region=eu]");

        assertThat(key.entity()).isEqualTo("retention");
        assertThat(key.predicate()).isEqualTo("period");
        assertThat(key.qualifiers()).containsExactly(Map.entry("region", "eu"), Map.entry("tier", "gold"));
        assertThat(key.subject()).isEqualTo("retention:period[region=eu;tier=gold]").isEqualTo(key.toString());
        assertThat(FactKey.of("retention", "period").qualifiedBy("tier", "gold").qualifiedBy("region", "eu"))
                .isEqualTo(key);
        assertThat(FactKey.parse("requirements").predicate()).isNull();
        assertThat(FactKey.parse("qa:a[b]").qualifiers()).as("a part that is not a pair is not a qualifier").isEmpty();
        assertThat(FactKey.parse("qa:a[b=1;c]").predicate()).isEqualTo("a[b=1;c]");
        assertThat(FactKey.parse("qa:a[=1]").predicate()).isEqualTo("a[=1]");
        assertThat(FactKey.parse("qa:a[b=]").predicate()).isEqualTo("a[b=]");
    }

    @Test
    void aKeyWithoutAnEntityOrWithAQualifierItCannotWriteIsRefused() {
        assertThatIllegalArgumentException().isThrownBy(() -> FactKey.parse(":scope"))
                .withMessage("A fact key starts with an entity, without a colon, not ''");
        assertThatIllegalArgumentException().isThrownBy(() -> FactKey.parse(" "))
                .withMessage("A fact key is parsed from a subject");
        assertThatIllegalArgumentException().isThrownBy(() -> FactKey.parse(null));
        assertThatIllegalArgumentException().isThrownBy(() -> FactKey.of(null, "x"));
        assertThatIllegalArgumentException().isThrownBy(() -> FactKey.of("a:b", "x"));
        assertThatIllegalArgumentException().isThrownBy(() -> FactKey.of("retention", "period").qualifiedBy("re;gion", "eu"))
                .withMessage("A qualifier is a name and a value without brackets, semicolons or equals signs");
        assertThatIllegalArgumentException().isThrownBy(() -> FactKey.of("retention", "period").qualifiedBy("region", "e=u"));
        SortedMap<String, String> missingValue = new TreeMap<>();
        missingValue.put("region", null);
        assertThatIllegalArgumentException().isThrownBy(() -> new FactKey("retention", "period", missingValue));
        SortedMap<String, String> missingName = new TreeMap<>(Comparator.nullsFirst(Comparator.naturalOrder()));
        missingName.put(null, "eu");
        assertThatIllegalArgumentException().isThrownBy(() -> new FactKey("retention", "period", missingName));
    }

    @Test
    void aPropositionReadsItsKeyFromItsSubject() {
        Proposition proposition = Proposition.stated(new ContextId("application"), "spec:billing", "catalog",
                KnowledgeType.SEMANTIC, 1.0, 1.0, 0, true, null, "agent:catalog", Instant.EPOCH);

        assertThat(proposition.key()).isEqualTo(FactKey.of("spec", "billing"));
    }
}
