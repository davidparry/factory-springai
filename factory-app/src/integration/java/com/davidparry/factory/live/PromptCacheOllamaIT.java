package com.davidparry.factory.live;

import java.time.Duration;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import com.embabel.agent.spi.support.springai.SpringAiLlmService;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.ChatOptions;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.ollama.api.OllamaChatOptions;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import com.davidparry.factory.adapter.llm.ModelProvider;
import com.davidparry.factory.adapter.llm.ModelServices;
import com.davidparry.factory.adapter.llm.ModelSettings;
import com.davidparry.factory.domain.agent.ModelRole;
import com.davidparry.factory.testsupport.LocalOllama;
import com.davidparry.factory.testsupport.Unreachable;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Ollama counts a prompt in full even when a loaded model reads most of it from its cache. A pass's
 * token budget ({@code factory.runs.max-tokens}) and its spend entries count the prompt tokens a
 * reply reports, so a count of only the tokens evaluated, as Ollama 0.30.0 and 0.30.1 reported,
 * would leave most of every prompt the cache sped up out of both. The two calls go through the
 * Embabel service the factory builds for the model, with the options it sends: the window, the
 * keep-alive and {@code truncate: false}.
 *
 * <p>Opt-in with {@code mvn verify -Pollama}, with the model pulled; pick another with
 * {@code -Dlive.cache.model}. Anthropic is pointed at a port nothing listens on.
 */
@SpringBootTest
@ActiveProfiles("local")
@Timeout(value = 5, unit = TimeUnit.MINUTES)
class PromptCacheOllamaIT {

    private static final Logger log = LoggerFactory.getLogger(PromptCacheOllamaIT.class);

    private static final String MODEL = System.getProperty("live.cache.model", "qwen3:4b-instruct-2507-q4_K_M");

    private static final LocalOllama OLLAMA = LocalOllama.fromEnvironment();

    /** About 4000 tokens, well inside the window the call asks for. */
    private static final String RULES = IntStream.rangeClosed(1, 150)
            .mapToObj(n -> "Rule %d: a refund of %d.00 EUR is written to the audit log with the agent id."
                    .formatted(n, n))
            .collect(Collectors.joining("\n"));

    @Autowired
    private ModelServices models;

    @BeforeAll
    static void theModelIsPulled() {
        OLLAMA.requirePulled(MODEL);
    }

    @DynamicPropertySource
    static void ollamaOnly(DynamicPropertyRegistry registry) {
        registry.add("spring.ai.ollama.base-url", OLLAMA::baseUrl);
        registry.add("spring.ai.anthropic.base-url", Unreachable::baseUrl);
    }

    @Test
    void aPromptReadFromTheCacheIsStillCountedInFull() {
        ModelSettings settings = new ModelSettings(ModelProvider.OLLAMA, MODEL, null, null, null, null, 8, null, 8192,
                null, null, null, null);
        SpringAiLlmService service = (SpringAiLlmService) this.models.service(settings);
        ChatOptions options = service.convertOptions(this.models.options(settings, ModelRole.DESIGN));
        Prompt prompt = new Prompt(List.of(new SystemMessage(RULES), new UserMessage("Reply with the word OK.")),
                options);

        ChatResponse cold = service.getChatModel().call(prompt);
        ChatResponse warm = service.getChatModel().call(prompt);

        log.info("{} with keep-alive {}: {} prompt tokens in {}, then {} in {}", MODEL,
                ((OllamaChatOptions) options).getKeepAlive(), promptTokens(cold), evaluated(cold), promptTokens(warm),
                evaluated(warm));
        assertThat(promptTokens(cold)).as("the whole prompt, read fresh").isGreaterThan(2000);
        assertThat(promptTokens(warm)).as("prompt_eval_count of the call the cache could serve")
                .isGreaterThanOrEqualTo(promptTokens(cold));
    }

    private static int promptTokens(ChatResponse response) {
        return response.getMetadata().getUsage().getPromptTokens();
    }

    private static Duration evaluated(ChatResponse response) {
        return response.getMetadata().get("prompt-eval-duration");
    }
}
