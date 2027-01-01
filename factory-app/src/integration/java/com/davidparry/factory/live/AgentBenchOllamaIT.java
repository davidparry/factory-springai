package com.davidparry.factory.live;

import org.junit.jupiter.api.BeforeAll;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import com.davidparry.factory.bench.AgentBenchSuite;
import com.davidparry.factory.bench.BenchManifest;
import com.davidparry.factory.testsupport.LocalOllama;

/**
 * The agent bench on the local Ollama runtime. Offline cases stay on the scripted gate; this suite
 * runs every agent whose bench lists {@code ollama} and whose first model is Ollama.
 *
 * <p>Opt-in with {@code mvn verify -Pollama}. Narrow it with {@code -Dbench.agent} and
 * {@code -Dbench.cases}. Decision uses {@code qwen3:8b-q4_K_M}; design and review use
 * {@code qwen3.6:35b-a3b-coding-mtp-q4_K_M}.
 */
class AgentBenchOllamaIT extends AgentBenchSuite {

    private static final String DECISION_MODEL = System.getProperty("live.decision.model", "qwen3:8b-q4_K_M");

    private static final String DESIGN_MODEL = System.getProperty("live.design.model",
            "qwen3.6:35b-a3b-coding-mtp-q4_K_M");

    private static final LocalOllama OLLAMA = LocalOllama.fromEnvironment();

    @BeforeAll
    static void bothModelsArePulled() {
        OLLAMA.requirePulled(DECISION_MODEL, DESIGN_MODEL);
    }

    @DynamicPropertySource
    static void runEveryRoleOnLocalModels(DynamicPropertyRegistry registry) {
        registry.add("spring.ai.ollama.base-url", OLLAMA::baseUrl);
        registry.add("factory.models.allowed", () -> DECISION_MODEL + "," + DESIGN_MODEL);
        registry.add("factory.models.decision.provider", () -> "ollama");
        registry.add("factory.models.decision.model", () -> DECISION_MODEL);
        registry.add("factory.models.design.provider", () -> "ollama");
        registry.add("factory.models.design.model", () -> DESIGN_MODEL);
        registry.add("factory.models.design.effort", () -> "");
        registry.add("factory.models.design.max-tokens", () -> 4096);
        registry.add("factory.models.design.fallbacks", () -> "");
        registry.add("factory.models.review.provider", () -> "ollama");
        registry.add("factory.models.review.model", () -> DESIGN_MODEL);
        registry.add("factory.models.review.effort", () -> "");
        registry.add("factory.models.review.max-tokens", () -> 4096);
        registry.add("factory.models.review.fallbacks", () -> "");
    }

    @Override
    protected BenchManifest.Suite suite() {
        return BenchManifest.Suite.OLLAMA;
    }
}
