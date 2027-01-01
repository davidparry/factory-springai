package com.davidparry.factory.config;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.boot.context.properties.source.ConfigurationPropertySources;
import org.springframework.boot.env.YamlPropertySourceLoader;
import org.springframework.core.env.PropertySource;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.DefaultResourceLoader;

import com.davidparry.factory.adapter.llm.CostBudget;
import com.davidparry.factory.adapter.llm.ModelProfiles;
import com.davidparry.factory.domain.run.RunLimits;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

/**
 * The demo-day hard stop: dollar caps on the two priced models, and a run long enough to finish
 * code generation and both spec-fix rounds.
 */
class ConfiguredSpendLimitsTest {

    private static Binder yaml;

    @BeforeAll
    static void loadApplicationYaml() throws IOException {
        List<PropertySource<?>> sources = new YamlPropertySourceLoader().load("application.yml",
                new ClassPathResource("application.yml"));
        yaml = new Binder(ConfigurationPropertySources.from(sources));
    }

    @Test
    void aDemoDayStopsAtTheSonnetAndMiniDollarCaps() {
        ModelsProperties models = yaml.bind("factory.models", ModelsProperties.class).get();
        ModelProfiles profiles = ModelProfiles.load(new DefaultResourceLoader().getResource(ModelProfiles.SEEDS),
                models.profiles());

        assertThat(models.costBudgets()).containsOnly(
                Map.entry("claude-sonnet-5-5", new CostBudget(null, new BigDecimal("60"), new BigDecimal("320"))),
                Map.entry("gpt-6.1-sol", new CostBudget(null, new BigDecimal("25"), new BigDecimal("150"))));
        assertThatCode(() -> CostBudget.requirePriced(models.costBudgets(), profiles))
                .as("startup refuses a cost budget on a model with no prices")
                .doesNotThrowAnyException();
    }

    /**
     * {@code factory.runs} in {@code application.yml}, bound to {@link RunProperties}, gives a run
     * 40 steps, 1200000 tokens, 2 RED/delivery review rounds and 2 design review rounds, the same
     * limits as {@code RunLimits.defaults()}.
     */
    @Test
    void aRunCanFinishItsLongestRoute() {
        RunLimits limits = yaml.bind("factory.runs", RunProperties.class).get().toLimits();

        assertThat(limits.maxSteps()).as("22 through RED review, 3 delivery rounds and 2 rounds of test rework")
                .isEqualTo(22 + 3 * 4 + 2 * 3);
        assertThat(limits.maxTokens()).as("an assured live run spent 599041 tokens before implementation")
                .isEqualTo(1_200_000);
        assertThat(limits.maxReviewRounds()).as("one send-back at the review-round limit").isEqualTo(2);
        assertThat(limits.maxDesignReviewRounds()).as("one design send-back before a person decides").isEqualTo(2);
        assertThat(limits).isEqualTo(RunLimits.defaults());
    }
}
