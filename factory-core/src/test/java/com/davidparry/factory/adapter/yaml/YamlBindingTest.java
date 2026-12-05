package com.davidparry.factory.adapter.yaml;

import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;

import org.junit.jupiter.api.Test;
import org.springframework.boot.convert.ApplicationConversionService;

import com.davidparry.factory.domain.memory.ReadPriority;

import static org.assertj.core.api.Assertions.assertThat;

class YamlBindingTest {

    record Block(String name, Integer maxTokens, Double topP, Boolean searchTool, ReadPriority priority,
            List<Item> items) {
    }

    record Item(String slice, ReadPriority priority) {
    }

    record Limits(int count, long size, Long cap, double ratio, float weight, boolean on, Boolean off,
            Duration timeout, AtomicBoolean latch, Range range) {
    }

    record Range(Integer min, Integer max) {

        Range {
            if (max == null) {
                throw new IllegalArgumentException("a range needs a max");
            }
        }
    }

    @Test
    void relaxedNamesBindLikeApplicationYml() {
        Block block = bind(Map.of("block", Map.of("name", "probe", "max_tokens", 40, "topP", "0.9", "search-tool",
                "TRUE", "priority", "Required"))).orElseThrow();

        assertThat(block).isEqualTo(new Block("probe", 40, 0.9, true, ReadPriority.REQUIRED, null));
    }

    @Test
    void nothingUnderTheRootIsEmpty() {
        assertThat(bind(Map.of())).isEmpty();
        assertThat(bind(Map.of("other", Map.of("name", "x")))).isEmpty();
    }

    @Test
    void aFractionIsNotAWholeNumber() {
        assertThat(problem(Map.of("block", Map.of("max-tokens", 1.5))))
                .isEqualTo(new YamlBinding.Invalid("block.max-tokens", "1.5", "a whole number"));
    }

    @Test
    void anUnknownEnumValueNamesTheValues() {
        assertThat(problem(Map.of("block", Map.of("priority", "critical"))))
                .isEqualTo(new YamlBinding.Invalid("block.priority", "critical", "one of required, preferred or optional"));
    }

    @Test
    void anUnknownKeyIsReportedWithTheKeysItsBlockReads() {
        assertThat(problem(Map.of("block", Map.of("name", "probe", "nmae", "x"))))
                .isEqualTo(new YamlBinding.Unknown("block", List.of("nmae"),
                        List.of("name", "max-tokens", "top-p", "search-tool", "priority", "items")));
        assertThat(problem(Map.of("block", Map.of("items", List.of(Map.of("slice", "a", "weight", 3))))))
                .isEqualTo(new YamlBinding.Unknown("block.items[0]", List.of("weight"), List.of("slice", "priority")));
        assertThat(problem(Map.of("block", Map.of("extra", Map.of("deep", 1)))))
                .as("an unknown block is reported, not what it holds")
                .isEqualTo(new YamlBinding.Unknown("block", List.of("extra"),
                        List.of("name", "max-tokens", "top-p", "search-tool", "priority", "items")));
    }

    @Test
    void anEmptyRootBindsTheWholeMappingAndNamesNoBlock() {
        assertThat(YamlBinding.bind(Map.of("slice", "a", "priority", "optional"), "", Item.class, Refused::new))
                .contains(new Item("a", ReadPriority.OPTIONAL));

        try {
            YamlBinding.bind(Map.of("slice", "a", "weight", 3), "", Item.class, Refused::new);
            throw new AssertionError("not refused");
        }
        catch (Refused refused) {
            assertThat(refused.problem)
                    .isEqualTo(new YamlBinding.Unknown("", List.of("weight"), List.of("slice", "priority")));
        }
    }

    @Test
    void aValueWhereAMappingBelongsIsNamed() {
        assertThat(problem(Map.of("block", "fast"))).isEqualTo(new YamlBinding.NotAMapping("block"));
    }

    @Test
    void aListMayMixNamesWithMappingsWhenANameConverts() {
        ApplicationConversionService conversions = new ApplicationConversionService();
        conversions.addConverter(String.class, Item.class, slice -> new Item(slice, null));

        Block block = YamlBinding.bind(Map.of("block", Map.of("items", List.of(Map.of("slice", "a", "priority",
                "optional"), "b"))), "block", Block.class, conversions, Refused::new).orElseThrow();

        assertThat(block.items()).containsExactly(new Item("a", ReadPriority.OPTIONAL), new Item("b", null));
    }

    @Test
    void eachKindOfValueSaysWhatItExpects() {
        assertThat(limits("count", "x")).isEqualTo(new YamlBinding.Invalid("limits.count", "x", "a whole number"));
        assertThat(limits("size", "x")).isEqualTo(new YamlBinding.Invalid("limits.size", "x", "a whole number"));
        assertThat(limits("cap", "x")).isEqualTo(new YamlBinding.Invalid("limits.cap", "x", "a whole number"));
        assertThat(limits("ratio", "x")).isEqualTo(new YamlBinding.Invalid("limits.ratio", "x", "a number"));
        assertThat(limits("weight", "x")).isEqualTo(new YamlBinding.Invalid("limits.weight", "x", "a number"));
        assertThat(limits("on", "x")).isEqualTo(new YamlBinding.Invalid("limits.on", "x", "true or false"));
        assertThat(limits("off", "x")).isEqualTo(new YamlBinding.Invalid("limits.off", "x", "true or false"));
        assertThat(limits("timeout", "soon")).isEqualTo(new YamlBinding.Invalid("limits.timeout", "soon", "a Duration"));
        assertThat(limits("latch", "set")).as("a type nothing converts text to")
                .isEqualTo(new YamlBinding.Invalid("limits.latch", "set", "a AtomicBoolean"));
    }

    @Test
    void aMappingItsRecordRefusesIsNamedWithoutAValue() {
        assertThat(problem(Map.of("limits", Map.of("range", Map.of("min", 1))), "limits", Limits.class))
                .isEqualTo(new YamlBinding.Invalid("limits.range", null, "a mapping"));
    }

    @Test
    void aKeyWithNoValueIsLeftUnset() {
        Map<String, Object> block = new HashMap<>();
        block.put("name", null);
        block.put("max-tokens", 4);

        assertThat(bind(Map.of("block", block))).contains(new Block(null, 4, null, null, null, null));
    }

    @Test
    void keysUnderAValueThatHoldsNoneAreReportedAtThatValue() {
        assertThat(problem(Map.of("block", Map.of("name", List.of("a", "b")))))
                .isEqualTo(new YamlBinding.Unknown("block.name", List.of("0", "1"), List.of()));
        assertThat(problem(Map.of("block", Map.of("name", List.of(Map.of("x", 1))))))
                .isEqualTo(new YamlBinding.Unknown("block.name", List.of("0"), List.of()));
        assertThat(problem(Map.of("block", Map.of("name", Map.of("x", Map.of("y", 1))))))
                .isEqualTo(new YamlBinding.Unknown("block.name", List.of("x"), List.of()));
    }

    @Test
    void eitherJoinsWithOr() {
        assertThat(YamlBinding.either(List.of("a"))).isEqualTo("a");
        assertThat(YamlBinding.either(List.of("a", "b", "c"))).isEqualTo("a, b or c");
    }

    private static Optional<Block> bind(Map<String, ?> yaml) {
        return YamlBinding.bind(yaml, "block", Block.class, problem -> new IllegalStateException(problem.toString()));
    }

    private static YamlBinding.Problem problem(Map<String, ?> yaml) {
        return problem(yaml, "block", Block.class);
    }

    private static YamlBinding.Problem limits(String key, String value) {
        return problem(Map.of("limits", Map.of(key, value)), "limits", Limits.class);
    }

    private static YamlBinding.Problem problem(Map<String, ?> yaml, String root, Class<?> type) {
        try {
            YamlBinding.bind(yaml, root, type, Refused::new);
        }
        catch (Refused refused) {
            return refused.problem;
        }
        throw new AssertionError("not refused");
    }

    private static final class Refused extends RuntimeException {

        private final YamlBinding.Problem problem;

        Refused(YamlBinding.Problem problem) {
            super(problem.toString());
            this.problem = problem;
        }
    }
}
