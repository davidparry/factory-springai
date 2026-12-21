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
     * 25 steps, 600000 tokens, 2 architecture review rounds and 2 design review rounds, the same
     * limits as {@code RunLimits.defaults()}.
     */
    @Test
    void aRunCanFinishItsLongestRoute() {
        RunLimits limits = yaml.bind("factory.runs", RunProperties.class).get().toLimits();

        assertThat(limits.maxSteps()).as("the survey, 3 readiness rounds, the catalog, the components, the risks,"
                + " 2 design rounds of 3 and 4 steps, the technical design, the setup, and 2 rounds each of"
                + " scenarios, unit tests and review is 22").isEqualTo(25);
        assertThat(limits.maxTokens()).as("that loop with one semantic retry is about 400000 tokens")
                .isEqualTo(600_000);
        assertThat(limits.maxReviewRounds()).as("one send-back before a person decides").isEqualTo(2);
        assertThat(limits.maxDesignReviewRounds()).as("one design send-back before a person decides").isEqualTo(2);
        assertThat(limits).isEqualTo(RunLimits.defaults());
    }
}
