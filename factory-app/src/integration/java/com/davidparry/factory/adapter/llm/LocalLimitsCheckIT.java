package com.davidparry.factory.adapter.llm;

import java.util.List;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import com.davidparry.factory.domain.agent.ModelRole;
import com.davidparry.factory.testsupport.ModelLimitsHealth;
import com.davidparry.factory.testsupport.Unreachable;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

/**
 * The limits check the local profile runs, with Anthropic and Ollama both down: every model an
 * agent may run on is asked for, none is refused for it, and {@code /actuator/health} shows each
 * result and stays up. Nothing leaves this machine, so it runs in every build; the live suite
 * runs the same check against the local Ollama runtime ({@code ModelLimitsOllamaIT}).
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("local")
@Timeout(value = 2, unit = TimeUnit.MINUTES)
class LocalLimitsCheckIT {

    private static final String UNREACHABLE = Unreachable.baseUrl();

    private static final List<String> SHIPPED_MODELS = List.of("claude-sonnet-5-5", "qwen3:8b-q4_K_M",
            "qwen3.6:35b-a3b-coding-mtp-q4_K_M");

    @LocalServerPort
    private int port;

    @Autowired
    private ModelLimitsVerifier limits;

    @DynamicPropertySource
    static void noProviderAnswers(DynamicPropertyRegistry registry) {
        registry.add("spring.ai.openai.base-url", () -> UNREACHABLE);
        registry.add("spring.ai.anthropic.base-url", () -> UNREACHABLE);
        registry.add("spring.ai.ollama.base-url", () -> UNREACHABLE);
    }

    @Test
    void everyModelIsAskedForAndStaysUsableWhileItsProviderIsDown() {
        List<ModelLimitsVerifier.RoleLimits> checked = this.limits.checkAll();

        assertThat(checked).extracting(ModelLimitsVerifier.RoleLimits::model).containsAll(SHIPPED_MODELS);
        assertThat(checked).allSatisfy(limits -> {
            assertThat(limits.status()).as(limits.model()).isEqualTo(ModelLimitsVerifier.Status.UNVERIFIED);
            assertThat(limits.detail()).startsWith("the provider could not be asked (");
        });
        for (ModelRole role : ModelRole.values()) {
            assertThatCode(() -> this.limits.requireUsable(role)).as(role.name()).doesNotThrowAnyException();
        }
    }

    @Test
    void healthShowsEachModelUnverifiedAndStaysUp() {
        ModelLimitsHealth health = ModelLimitsHealth.onLocalPort(this.port);

        assertThat(health.code()).isEqualTo(HttpStatus.OK);
        assertThat(health.status()).isEqualTo("UP");
        assertThat(health.models()).containsKeys(SHIPPED_MODELS.toArray(String[]::new))
                .allSatisfy((model, status) -> assertThat(status).as(model).isEqualTo("unverified"));
    }
}
