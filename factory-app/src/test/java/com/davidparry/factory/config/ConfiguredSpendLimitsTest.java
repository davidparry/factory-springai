package com.davidparry.factory.config;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.Duration;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.boot.context.properties.source.ConfigurationPropertySources;
import org.springframework.boot.env.YamlPropertySourceLoader;
import org.springframework.core.env.PropertySource;
import org.springframework.core.io.ClassPathResource;

import com.davidparry.factory.adapter.llm.CostBudget;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The demo-day hard stop: dollar caps on the two priced models, and a pass whose Embabel budget is
 * long enough to finish code generation and both spec-fix rounds.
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
    void aDemoDayStopsAtTheSonnetAndSolDollarCaps() {
        ModelsProperties models = yaml.bind("factory.models", ModelsProperties.class).get();

        assertThat(models.costBudgets()).containsOnly(
                Map.entry("claude-sonnet-5-5", new CostBudget(null, new BigDecimal("60"), new BigDecimal("320"))),
                Map.entry("gpt-6.1-sol", new CostBudget(null, new BigDecimal("25"), new BigDecimal("150"))));
        assertThat(models.prices()).as("startup refuses a cost budget on a model with no prices")
                .containsKeys(models.budgeted().toArray(String[]::new));
    }

    /**
     * {@code factory.runs} in {@code application.yml}, bound to {@link RunProperties}, gives a pass
     * 40 actions, 600000 tokens, $20 and 30 minutes, the same limits {@link RunProperties} defaults to.
     */
    @Test
    void aPassCanFinishBothSpecFixRounds() {
        RunProperties runs = yaml.bind("factory.runs", RunProperties.class).get();

        assertThat(runs.maxActions()).as("14 steps with a retry or a person's request for most of them")
                .isEqualTo(40);
        assertThat(runs.maxTokens()).as("that loop with one semantic retry is about 400000 tokens")
                .isEqualTo(600_000);
        assertThat(runs.maxCost()).isEqualTo(20.0);
        assertThat(runs.maxDuration()).isEqualTo(Duration.ofMinutes(30));
        assertThat(runs).usingRecursiveComparison().ignoringFields("retry")
                .isEqualTo(new RunProperties(null, null, null, null, null, null));
    }
}
