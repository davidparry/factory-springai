package com.davidparry.factory.adapter.yaml;

import java.util.List;
import java.util.Map;
import java.util.Optional;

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
    void eitherJoinsWithOr() {
        assertThat(YamlBinding.either(List.of("a"))).isEqualTo("a");
        assertThat(YamlBinding.either(List.of("a", "b", "c"))).isEqualTo("a, b or c");
    }

    private static Optional<Block> bind(Map<String, ?> yaml) {
        return YamlBinding.bind(yaml, "block", Block.class, problem -> new IllegalStateException(problem.toString()));
    }

    private static YamlBinding.Problem problem(Map<String, ?> yaml) {
        try {
            YamlBinding.bind(yaml, "block", Block.class, Refused::new);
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
