package com.davidparry.factory.config;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;

import com.embabel.common.ai.decision.DecisionService;
import com.embabel.common.ai.model.DecisionServiceRegistry;

import com.davidparry.factory.FactoryApplication;
import com.davidparry.factory.adapter.llm.FactoryRoleResolver;
import com.davidparry.factory.adapter.llm.ModelProvider;
import com.davidparry.factory.adapter.llm.ModelServices;
import com.davidparry.factory.adapter.modeljars.ModelJarsDecisions;
import com.davidparry.factory.adapter.modeljars.ModelJarsScreenProperties;
import com.davidparry.factory.adapter.screen.InputScreen;
import com.davidparry.factory.adapter.screen.PhraseDecisions;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The judge {@code application.yml} ships, which runs inside the JVM, and its screen, which looks
 * only for phrases until one setting hands it the judge's model. Every other test here also reads
 * {@code src/test/resources/config/application.yml}, which puts the judge on the Ollama model they
 * script, so this one boots the application on its own configuration alone, with the JVM flags
 * Surefire starts it with, as a jar starts. Nothing calls the judge or screens a text, so the weights
 * stay undownloaded, and the embedding model is left off for the same reason.
 */
class ConfiguredJudgeTest {

    private static final String QWEN3_8B = "org.modeljars.huggingface:qwen.qwen3-8b-gguf.q4_k_m:3.0.0-q4_k_m.3";

    @Test
    void theJudgeRunsInsideTheJvmOnTheModelThatPassedTheGoldenSet() {
        try (ConfigurableApplicationContext context = shipped()) {
            FactoryRoleResolver.Choice judge = context.getBean(FactoryRoleResolver.class).choose("decision")
                .orElseThrow();

            assertThat(judge.settings().provider()).isEqualTo(ModelProvider.MODELJARS);
            assertThat(judge.settings().model()).isEqualTo(QWEN3_8B);
            assertThat(judge.settings().think()).as("without its thinking it judged two of the three golden cases wrong")
                .isTrue();
            assertThat(context.getBean(ModelServices.class).options(judge.settings(), judge.role()).getTemperature())
                .isZero();
        }
    }

    @Test
    void theScreenLooksOnlyForPhrases() {
        try (ConfigurableApplicationContext context = shipped()) {
            assertThat(screen(context))
                .as("Qwen3 8B refused 2 of 38 requirements, and the default must let every one through")
                .isInstanceOf(PhraseDecisions.class);
        }
    }

    @Test
    void oneSettingHandsTheScreenTheJudgesModel() {
        try (ConfigurableApplicationContext context = shipped("--factory.screen.backend=modeljars")) {
            assertThat(screen(context)).isInstanceOf(ModelJarsDecisions.class);
            ModelJarsScreenProperties screen = context.getBean(ModelJarsScreenProperties.class);
            assertThat(screen.getModel()).as("one download for both").isEqualTo(QWEN3_8B);
            assertThat(screen.getNumCtx()).isEqualTo(8192);
        }
    }

    private static DecisionService screen(ConfigurableApplicationContext context) {
        return context.getBean(DecisionServiceRegistry.class).decisions().byRole(InputScreen.ROLE);
    }

    private static ConfigurableApplicationContext shipped(String... settings) {
        List<String> arguments = new ArrayList<>(List.of("--spring.config.location=classpath:/",
                "--embabel.agent.platform.models.onnx.embeddings.enabled=false"));
        arguments.addAll(List.of(settings));
        return new SpringApplicationBuilder(FactoryApplication.class).web(WebApplicationType.NONE)
            .run(arguments.toArray(String[]::new));
    }
}
