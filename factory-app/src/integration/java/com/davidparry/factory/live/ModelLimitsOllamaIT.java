package com.davidparry.factory.live;

import java.util.Collection;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import com.davidparry.factory.adapter.llm.GuardedChatClientFactory;
import com.davidparry.factory.adapter.llm.ModelLimitsVerifier;
import com.davidparry.factory.adapter.llm.ModelProvider;
import com.davidparry.factory.adapter.llm.ResolvedModel;
import com.davidparry.factory.testsupport.LocalOllama;
import com.davidparry.factory.testsupport.ModelLimitsHealth;
import com.davidparry.factory.testsupport.Unreachable;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The limits check the local profile runs, on the shipped model configuration and the Ollama
 * runtime on this machine: each Ollama model is verified when it is pulled, at the build its
 * profile pins, and reported missing when it is not pulled, and {@code /actuator/health} says the
 * same while staying up. Anthropic is pointed at a port nothing listens on, so no key leaves the
 * machine and Claude stays unverified.
 *
 * <p>Opt-in with {@code mvn verify -Pollama}. No model is pulled or called; the check reads
 * Ollama's {@code /api/show} and {@code /api/tags}.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("local")
@Timeout(value = 2, unit = TimeUnit.MINUTES)
class ModelLimitsOllamaIT {

    private static final Logger log = LoggerFactory.getLogger(ModelLimitsOllamaIT.class);

    private static final LocalOllama OLLAMA = LocalOllama.fromEnvironment();

    private static final String UNREACHABLE = Unreachable.baseUrl();

    @LocalServerPort
    private int port;

    @Autowired
    private ModelLimitsVerifier limits;

    @Autowired
    private GuardedChatClientFactory models;

    @DynamicPropertySource
    static void theLocalOllamaAndNoAnthropic(DynamicPropertyRegistry registry) {
        registry.add("spring.ai.ollama.base-url", OLLAMA::baseUrl);
        registry.add("spring.ai.anthropic.base-url", () -> UNREACHABLE);
    }

    @Test
    void eachOllamaModelIsVerifiedWhenPulledAndMissingWhenNot() {
        for (ResolvedModel model : everyModel()) {
            ModelLimitsVerifier.RoleLimits limits = this.limits.check(model);

            log.info("{} on {}: {} ({})", model.role(), model.model(), limits.status(), limits.detail());
            assertThat(limits.status()).as("%s: %s", model.model(), limits.detail()).isEqualTo(expected(model));
        }
    }

    @Test
    void healthShowsEachResultAndStaysUp() {
        Collection<ResolvedModel> models = everyModel();

        ModelLimitsHealth health = ModelLimitsHealth.onLocalPort(this.port);

        assertThat(health.code()).isEqualTo(HttpStatus.OK);
        assertThat(health.status()).isEqualTo("UP");
        for (ResolvedModel model : models) {
            assertThat(health.models()).containsEntry(model.model(),
                    expected(model).name().toLowerCase(Locale.ROOT));
        }
    }

    /** Category defaults, agent overrides and fallbacks, Ollama's among them. */
    private Collection<ResolvedModel> everyModel() {
        this.limits.checkAll();
        Collection<ResolvedModel> models = this.models.resolvedModels();
        assertThat(models).extracting(ResolvedModel::provider).contains(ModelProvider.OLLAMA);
        return models;
    }

    private static ModelLimitsVerifier.Status expected(ResolvedModel model) {
        return switch (model.provider()) {
            case OLLAMA -> OLLAMA.hasPulled(model.model()) ? ModelLimitsVerifier.Status.VERIFIED
                    : ModelLimitsVerifier.Status.MISSING;
            case ANTHROPIC -> ModelLimitsVerifier.Status.UNVERIFIED;
            default -> ModelLimitsVerifier.Status.PROFILE_ONLY;
        };
    }
}
