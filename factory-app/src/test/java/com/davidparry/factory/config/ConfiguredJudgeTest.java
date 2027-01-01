package com.davidparry.factory.config;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;

import com.davidparry.factory.FactoryApplication;
import com.davidparry.factory.adapter.agent.ClasspathAgentPackLoader;
import com.davidparry.factory.adapter.llm.GuardedChatClientFactory;
import com.davidparry.factory.adapter.llm.ModelProvider;
import com.davidparry.factory.adapter.llm.ResolvedModel;
import com.davidparry.factory.adapter.modeljars.ModelJarsScreenModel;
import com.davidparry.factory.adapter.modeljars.ModelJarsScreenProperties;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.AgentPack;
import com.davidparry.factory.domain.agent.ModelRole;
import com.davidparry.factory.domain.run.ScreenModel;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The judge {@code application.yml} ships, which runs inside the JVM, and its screen, which looks
 * only for phrases until one setting hands it the judge's model. Every other test here also reads
 * {@code src/test/resources/config/application.yml}, which puts the judge on the Ollama model they
 * script, so this one boots the application on its own configuration alone, with the JVM flags
 * Surefire starts it with, as a jar starts. Nothing calls the judge or screens a text, so the weights
 * stay undownloaded.
 */
class ConfiguredJudgeTest {

    private static final String QWEN3_8B = "org.modeljars.huggingface:qwen.qwen3-8b-gguf.q4_k_m:3.0.0-q4_k_m.3";

    @Test
    void theJudgeRunsInsideTheJvmOnTheModelThatPassedTheGoldenSet() {
        try (ConfigurableApplicationContext context = shipped()) {
            ResolvedModel judge = context.getBean(GuardedChatClientFactory.class).resolve(ModelRole.DECISION);

            assertThat(judge.provider()).isEqualTo(ModelProvider.MODELJARS);
            assertThat(judge.model()).isEqualTo(QWEN3_8B);
            assertThat(judge.think()).as("without its thinking it judged two of the three golden cases wrong")
                .isTrue();
            assertThat(judge.temperature()).isZero();
            AgentPack validator = context.getBean(ClasspathAgentPackLoader.class).load().stream()
                .filter(pack -> pack.id().equals(AgentId.DEVELOPMENT_VALIDATE)).findFirst().orElseThrow();
            assertThat(validator.modelRole()).isEqualTo(ModelRole.DECISION);
            assertThat(validator.llm().isEmpty()).as("the validator inherits the environment's decision model").isTrue();
            ResolvedModel review = context.getBean(GuardedChatClientFactory.class).resolve(ModelRole.REVIEW);
            assertThat(review.provider()).isEqualTo(ModelProvider.OPENAI);
            assertThat(review.model()).isEqualTo("gpt-6.1-sol");
            assertThat(review.temperature()).as("gpt-6.1-sol rejects sampling, as REVIEW leaves it").isNull();
        }
    }

    @Test
    void theOllamaDeliveryJudgeHasRoomForTheDiffAndReviewedTestsWithoutChangingReadiness() {
        try (ConfigurableApplicationContext context = shipped("--spring.profiles.active=local,ollama-judge")) {
            assertThat(context.getBean(GuardedChatClientFactory.class).resolve(ModelRole.DECISION).provider())
                    .isEqualTo(ModelProvider.OLLAMA);
            ModelsProperties models = context.getBean(ModelsProperties.class);
            assertThat(models.agent(AgentId.DEVELOPMENT_VALIDATE).orElseThrow().settings().numCtx())
                    .isEqualTo(40960);
            assertThat(models.agent(AgentId.READINESS)).isEmpty();
        }
    }

    @Test
    void theScreenLooksOnlyForPhrases() {
        try (ConfigurableApplicationContext context = shipped()) {
            assertThat(context.getBeanProvider(ScreenModel.class).getIfAvailable())
                .as("Qwen3 8B refused 2 of 38 requirements, and the default must let every one through")
                .isNull();
        }
    }

    @Test
    void oneSettingHandsTheScreenTheJudgesModel() {
        try (ConfigurableApplicationContext context = shipped("--factory.screen.backend=modeljars")) {
            assertThat(context.getBean(ScreenModel.class)).isInstanceOf(ModelJarsScreenModel.class);
            ModelJarsScreenProperties screen = context.getBean(ModelJarsScreenProperties.class);
            assertThat(screen.getModel()).as("one download for both").isEqualTo(QWEN3_8B);
            assertThat(screen.getNumCtx()).isEqualTo(8192);
        }
    }

    private static ConfigurableApplicationContext shipped(String... settings) {
        List<String> arguments = new ArrayList<>(List.of("--spring.config.location=classpath:/"));
        arguments.addAll(List.of(settings));
        return new SpringApplicationBuilder(FactoryApplication.class).web(WebApplicationType.NONE)
            .run(arguments.toArray(String[]::new));
    }
}
