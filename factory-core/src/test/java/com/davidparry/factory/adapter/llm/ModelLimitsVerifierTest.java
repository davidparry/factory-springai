package com.davidparry.factory.adapter.llm;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import com.anthropic.client.AnthropicClient;
import com.anthropic.models.models.ModelInfo;
import org.junit.jupiter.api.Test;
import org.mockito.Answers;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.ollama.api.OllamaApi;
import org.springframework.ai.retry.NonTransientAiException;
import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.Status;

import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.LlmOptions;
import com.davidparry.factory.domain.agent.ModelRole;
import com.davidparry.factory.domain.model.ModelProfile;
import com.davidparry.factory.testsupport.Models;
import com.davidparry.factory.testsupport.OfflineProviders;
import com.davidparry.factory.testsupport.ScriptedChatModel;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ModelLimitsVerifierTest {

    private static final ModelSettings CLAUDE =
            Models.anthropic("claude-sonnet-5-5").maxTokens(16000).effort("medium").settings();

    private static final ModelSettings JUDGE =
            Models.ollama("qwen3:4b-thinking-2507-q4_K_M").maxTokens(1024).settings();

    private static final ModelSettings CODER =
            Models.ollama("qwen3.6:35b-a3b-coding-mtp-q4_K_M").maxTokens(4096).settings();

    private static final DiscoveredLimits QWEN_LIMITS = new DiscoveredLimits(262144, null, Set.of("tools", "thinking"));

    private final MutableClock clock = new MutableClock(Instant.parse("2026-10-29T12:00:00Z"));

    private final List<String> mismatches = new ArrayList<>();

    /**
     * A provider that serves the window the profile claims and the build it pins verifies the
     * model, and the listener hears no mismatch.
     */
    @Test
    void agreesWhenTheProviderServesWhatTheProfileClaims() {
        ModelLimitsVerifier verifier = verifier(true, source(ModelProvider.OLLAMA,
                new DiscoveredLimits(262144, null, Set.of("completion", "tools", "thinking"))));

        ModelLimitsVerifier.RoleLimits limits = verifier.check(ModelRole.DECISION);

        assertThat(limits.status()).isEqualTo(ModelLimitsVerifier.Status.VERIFIED);
        assertThat(this.mismatches).isEmpty();
    }

    /**
     * A served window smaller than the profile's disables the model: the detail names both sizes,
     * asking to use it throws {@link ModelLimitsException}, and the listener hears it as disabled.
     */
    @Test
    void disablesARoleWhoseProfileClaimsMoreThanTheModelHas() {
        ModelLimitsVerifier verifier = verifier(true, source(ModelProvider.OLLAMA,
                new DiscoveredLimits(8192, null, Set.of("tools", "thinking"))));

        ModelLimitsVerifier.RoleLimits limits = verifier.check(ModelRole.DECISION);

        assertThat(limits.status()).isEqualTo(ModelLimitsVerifier.Status.DISABLED);
        assertThat(limits.detail()).contains("32768").contains("8192");
        assertThatThrownBy(() -> verifier.requireUsable(ModelRole.DECISION))
                .isInstanceOf(ModelLimitsException.class)
                .hasMessageContaining("qwen3:4b-thinking-2507-q4_K_M");
        assertThat(this.mismatches).containsExactly("qwen3:4b-thinking-2507-q4_K_M disabled");
    }

    @Test
    void anOutputLimitBelowTheProfileDisablesTooAndSmallerGapsOnlyWarn() {
        ModelLimitsVerifier tooMuchOutput = verifier(true,
                source(ModelProvider.ANTHROPIC, new DiscoveredLimits(1_000_000, 64_000, Set.of("thinking", "effort"))));
        ModelLimitsVerifier largerWindow = verifier(true,
                source(ModelProvider.ANTHROPIC, new DiscoveredLimits(2_000_000, 128_000, Set.of("thinking"))));

        assertThat(tooMuchOutput.check(ModelRole.DESIGN).status()).isEqualTo(ModelLimitsVerifier.Status.DISABLED);
        ModelLimitsVerifier.RoleLimits drift = largerWindow.check(ModelRole.DESIGN);
        assertThat(drift.status()).isEqualTo(ModelLimitsVerifier.Status.MISMATCH);
        assertThat(drift.detail()).contains("2000000").contains("effort");
        assertThat(this.mismatches).containsExactly("claude-sonnet-5-5 disabled", "claude-sonnet-5-5 mismatch");
    }

    @Test
    void aBuildOtherThanTheOneItsProfilePinsDisablesTheModel() {
        String rebuilt = "sha256:" + "b".repeat(64);
        ModelLimitsVerifier verifier = verifier(true, source(ModelProvider.OLLAMA,
                new DiscoveredLimits(262144, null, Set.of("tools", "thinking"), null, rebuilt)));

        ModelLimitsVerifier.RoleLimits limits = verifier.check(ModelRole.DECISION);

        assertThat(limits.status()).isEqualTo(ModelLimitsVerifier.Status.DISABLED);
        assertThat(limits.detail()).contains("is build sha256:bbbbbbbbbbbb at ollama")
                .contains("pins sha256:359d7dd4bcda").contains("pull the pinned build");
        assertThatThrownBy(() -> verifier.requireUsable(ModelRole.DECISION)).isInstanceOf(ModelLimitsException.class);
        assertThat(new ModelLimitsHealthIndicator(verifier).health().getStatus()).isEqualTo(Status.OUT_OF_SERVICE);
        assertThat(this.mismatches).containsExactly("qwen3:4b-thinking-2507-q4_K_M disabled");
    }

    @Test
    void aPinnedBuildTheProviderDoesNotConfirmIsDisabled() {
        ModelLimitsSource noBuild = new ModelLimitsSource() {
            @Override
            public ModelProvider provider() {
                return ModelProvider.OLLAMA;
            }

            @Override
            public Optional<DiscoveredLimits> discover(String model) {
                return Optional.of(QWEN_LIMITS);
            }
        };

        ModelLimitsVerifier.RoleLimits limits = verifier(true, noBuild).check(ModelRole.DECISION);

        assertThat(limits.status()).isEqualTo(ModelLimitsVerifier.Status.DISABLED);
        assertThat(limits.detail())
                .isEqualTo("is pinned to build sha256:359d7dd4bcda, but ollama reports no build for it");
    }

    @Test
    void anAliasTheProviderResolvesToAnotherIdIsDisabled() {
        ModelLimitsVerifier alias = verifier(true, source(ModelProvider.ANTHROPIC, new DiscoveredLimits(1_000_000,
                128_000, Set.of("thinking", "effort"), "claude-sonnet-5-5-20261001", null)));
        ModelLimitsVerifier snapshot = verifier(true, source(ModelProvider.ANTHROPIC,
                new DiscoveredLimits(1_000_000, 128_000, Set.of("thinking", "effort"), "claude-sonnet-5-5", null)));

        ModelLimitsVerifier.RoleLimits limits = alias.check(ModelRole.DESIGN);

        assertThat(limits.status()).isEqualTo(ModelLimitsVerifier.Status.DISABLED);
        assertThat(limits.detail()).isEqualTo("is an alias anthropic resolves to 'claude-sonnet-5-5-20261001';"
                + " name 'claude-sonnet-5-5-20261001' instead");
        assertThat(snapshot.check(ModelRole.DESIGN).status()).as("a snapshot answers with its own id")
                .isEqualTo(ModelLimitsVerifier.Status.VERIFIED);
    }

    @Test
    void missingCapabilitiesAreNotedNotDisabled() {
        ModelLimitsVerifier verifier = verifier(true,
                source(ModelProvider.OLLAMA, new DiscoveredLimits(262144, null, Set.of("completion"))));

        ModelLimitsVerifier.RoleLimits limits = verifier.check(ModelRole.DECISION);

        assertThat(limits.status()).isEqualTo(ModelLimitsVerifier.Status.MISMATCH);
        assertThat(limits.detail()).contains("thinking").contains("tools");
    }

    @Test
    void anUnreachableProviderLeavesTheRoleUsableAndIsAskedAgainLater() {
        AtomicInteger asked = new AtomicInteger();
        ModelLimitsSource flaky = new ModelLimitsSource() {
            @Override
            public ModelProvider provider() {
                return ModelProvider.OLLAMA;
            }

            @Override
            public Optional<DiscoveredLimits> discover(String model) {
                if (asked.incrementAndGet() == 1) {
                    throw new IllegalStateException("connection refused");
                }
                return Optional.of(served(model, new DiscoveredLimits(262144, null, Set.of("tools", "thinking"))));
            }
        };
        ModelLimitsVerifier verifier = verifier(true, flaky);

        assertThat(verifier.check(ModelRole.DECISION).status()).isEqualTo(ModelLimitsVerifier.Status.UNVERIFIED);
        verifier.requireUsable(ModelRole.DECISION);
        assertThat(asked).as("cached until the recheck interval passes").hasValue(1);

        this.clock.advance(Duration.ofMinutes(2));

        assertThat(verifier.check(ModelRole.DECISION).status()).isEqualTo(ModelLimitsVerifier.Status.VERIFIED);
        assertThat(asked).hasValue(2);
    }

    @Test
    void aModelTheProviderHasNotPulledIsMissingStaysUsableAndIsAskedAgainLater() {
        AtomicInteger asked = new AtomicInteger();
        ModelLimitsSource notPulledYet = new ModelLimitsSource() {
            @Override
            public ModelProvider provider() {
                return ModelProvider.OLLAMA;
            }

            @Override
            public Optional<DiscoveredLimits> discover(String model) {
                if (asked.incrementAndGet() == 1) {
                    throw new NonTransientAiException("HTTP 404 - {\"error\":\"model '" + model + "' not found\"}");
                }
                return Optional.of(served(model, QWEN_LIMITS));
            }
        };
        ModelLimitsVerifier verifier = verifier(true, notPulledYet);

        ModelLimitsVerifier.RoleLimits missing = verifier.check(ModelRole.DECISION);

        assertThat(missing.status()).isEqualTo(ModelLimitsVerifier.Status.MISSING);
        assertThat(missing.detail()).as("never the provider's body").isEqualTo("the provider has no model by that name");
        verifier.requireUsable(ModelRole.DECISION);
        assertThat(new ModelLimitsHealthIndicator(verifier).health().getStatus()).isEqualTo(Status.UP);
        assertThat(asked).as("cached until the recheck interval passes").hasValue(1);

        this.clock.advance(Duration.ofMinutes(2));

        assertThat(verifier.check(ModelRole.DECISION).status()).as("pulled since")
                .isEqualTo(ModelLimitsVerifier.Status.VERIFIED);
        assertThat(asked).hasValue(2);
        assertThat(this.mismatches).isEmpty();
    }

    @Test
    void aSlowProviderHoldsUpOnlyTheCallsOnItsOwnModel() throws Exception {
        CountDownLatch asking = new CountDownLatch(1);
        CountDownLatch answer = new CountDownLatch(1);
        AtomicInteger asked = new AtomicInteger();
        ModelLimitsSource slowOllama = new ModelLimitsSource() {
            @Override
            public ModelProvider provider() {
                return ModelProvider.OLLAMA;
            }

            @Override
            public Optional<DiscoveredLimits> discover(String model) {
                asked.incrementAndGet();
                asking.countDown();
                try {
                    answer.await();
                }
                catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                }
                return Optional.of(served(model, QWEN_LIMITS));
            }
        };
        ModelLimitsVerifier verifier = verifier(true, slowOllama,
                source(ModelProvider.ANTHROPIC, new DiscoveredLimits(1_000_000, 128_000, Set.of("thinking", "effort"))));

        try (ExecutorService callers = Executors.newVirtualThreadPerTaskExecutor()) {
            Future<ModelLimitsVerifier.RoleLimits> first = callers.submit(() -> verifier.check(ModelRole.DECISION));
            assertThat(asking.await(5, TimeUnit.SECONDS)).isTrue();
            Future<ModelLimitsVerifier.RoleLimits> second = callers.submit(() -> verifier.check(ModelRole.DECISION));

            assertThat(callers.submit(() -> verifier.check(ModelRole.DESIGN)).get(5, TimeUnit.SECONDS).status())
                    .as("Claude is checked while Ollama is still answering")
                    .isEqualTo(ModelLimitsVerifier.Status.VERIFIED);

            answer.countDown();
            assertThat(first.get(5, TimeUnit.SECONDS).status()).isEqualTo(ModelLimitsVerifier.Status.VERIFIED);
            assertThat(second.get(5, TimeUnit.SECONDS).status()).isEqualTo(ModelLimitsVerifier.Status.VERIFIED);
            assertThat(asked).as("both callers on the judge share one question").hasValue(1);
        }
        finally {
            answer.countDown();
        }
    }

    @Test
    void aQuestionThatBlowsUpIsForgottenSoTheNextCallerAsksAgain() {
        AtomicInteger asked = new AtomicInteger();
        ModelLimitsSource failsOnce = new ModelLimitsSource() {
            @Override
            public ModelProvider provider() {
                return ModelProvider.OLLAMA;
            }

            @Override
            public Optional<DiscoveredLimits> discover(String model) {
                if (asked.incrementAndGet() == 1) {
                    throw new AssertionError("a bug in the source");
                }
                return Optional.of(served(model, QWEN_LIMITS));
            }
        };
        ModelLimitsVerifier verifier = verifier(true, failsOnce);

        assertThatThrownBy(() -> verifier.check(ModelRole.DECISION)).isInstanceOf(AssertionError.class);
        assertThat(verifier.check(ModelRole.DECISION).status()).isEqualTo(ModelLimitsVerifier.Status.VERIFIED);
        assertThat(asked).hasValue(2);
    }

    @Test
    void theLaterOfTwoSourcesForOneProviderIsAsked() {
        ModelLimitsVerifier verifier = verifier(true,
                source(ModelProvider.OLLAMA, new DiscoveredLimits(8192, null, Set.of("tools", "thinking"))),
                source(ModelProvider.OLLAMA, QWEN_LIMITS));

        assertThat(verifier.check(ModelRole.DECISION).status()).isEqualTo(ModelLimitsVerifier.Status.VERIFIED);
    }

    @Test
    void aProviderWithoutASourceTrustsTheProfileAndOffMeansSkipped() {
        assertThat(verifier(true).check(ModelRole.DESIGN).status())
                .isEqualTo(ModelLimitsVerifier.Status.PROFILE_ONLY);
        assertThat(verifier(false, source(ModelProvider.OLLAMA, new DiscoveredLimits(1, null, Set.of())))
                .check(ModelRole.DECISION).status()).isEqualTo(ModelLimitsVerifier.Status.SKIPPED);
    }

    /**
     * {@link ModelLimitsHealthIndicator} reports each category's model and stays up until a
     * category's default model is disabled, which takes it out of service.
     */
    @Test
    void healthIsOutOfServiceOnlyWhenARoleIsDisabled() {
        ModelLimitsVerifier fine = verifier(true,
                source(ModelProvider.OLLAMA, new DiscoveredLimits(262144, null, Set.of("tools", "thinking"))));
        ModelLimitsVerifier broken = verifier(true,
                source(ModelProvider.OLLAMA, new DiscoveredLimits(4096, null, Set.of("tools", "thinking"))));

        Health up = new ModelLimitsHealthIndicator(fine).health();
        Health out = new ModelLimitsHealthIndicator(broken).health();

        assertThat(up.getStatus()).isEqualTo(Status.UP);
        assertThat(up.getDetails()).containsKeys("design", "decision");
        assertThat(out.getStatus()).isEqualTo(Status.OUT_OF_SERVICE);
    }

    @Test
    void aDisabledFallbackIsRefusedOnItsOwnAndLeavesHealthUp() {
        GuardedChatClientFactory factory = StubCatalog.of(CLAUDE, JUDGE).fallback(ModelRole.DESIGN, CODER)
                .factory(models());
        ResolvedModel fallback =
                factory.candidates(AgentId.DESIGN_COMPONENTS, ModelRole.DESIGN, LlmOptions.none()).get(1);
        ModelLimitsVerifier verifier = verifier(factory, true, byModel(ModelProvider.OLLAMA,
                Map.of("qwen3:4b-thinking-2507-q4_K_M", QWEN_LIMITS, "qwen3.6:35b-a3b-coding-mtp-q4_K_M",
                        new DiscoveredLimits(8192, null, Set.of("tools", "thinking")))));

        assertThatThrownBy(() -> verifier.requireUsable(fallback))
                .isInstanceOf(ModelLimitsException.class)
                .hasMessageContaining("qwen3.6:35b-a3b-coding-mtp-q4_K_M");
        verifier.requireUsable(ModelRole.DECISION);

        Health health = new ModelLimitsHealthIndicator(verifier).health();
        assertThat(health.getStatus()).as("the agents still have their default model").isEqualTo(Status.UP);
        assertThat(health.getDetails()).containsKeys("design", "decision", "qwen3.6:35b-a3b-coding-mtp-q4_K_M");
        assertThat(this.mismatches).containsExactly("qwen3.6:35b-a3b-coding-mtp-q4_K_M disabled");
    }

    @Test
    void anAgentPinningASmallerWindowIsCheckedApartFromTheCategory() {
        ModelSettings smaller = Models.ollama("qwen3:4b-thinking-2507-q4_K_M").maxTokens(1024).numCtx(8192).settings();
        GuardedChatClientFactory factory = StubCatalog.of(CLAUDE, JUDGE).agent(AgentId.READINESS, smaller)
                .factory(models());
        ResolvedModel readiness = factory.candidates(AgentId.READINESS, ModelRole.DESIGN, LlmOptions.none()).getFirst();
        ModelLimitsVerifier verifier = verifier(factory, true,
                source(ModelProvider.OLLAMA, new DiscoveredLimits(16384, null, Set.of("tools", "thinking"))));

        assertThat(verifier.check(ModelRole.DECISION).status()).isEqualTo(ModelLimitsVerifier.Status.DISABLED);
        assertThat(verifier.check(readiness).status()).as("8192 fits in 16384")
                .isEqualTo(ModelLimitsVerifier.Status.MISMATCH);
        verifier.requireUsable(readiness);
    }

    @Test
    void checkAllCoversEveryModelAnAgentMayRunOn() {
        GuardedChatClientFactory factory = StubCatalog.of(CLAUDE, JUDGE).fallback(ModelRole.DESIGN, CODER)
                .factory(models());
        factory.candidates(AgentId.DESIGN_COMPONENTS, ModelRole.DESIGN, LlmOptions.none());
        AtomicInteger asked = new AtomicInteger();
        ModelLimitsVerifier verifier = verifier(factory, true, new ModelLimitsSource() {
            @Override
            public ModelProvider provider() {
                return ModelProvider.OLLAMA;
            }

            @Override
            public Optional<DiscoveredLimits> discover(String model) {
                asked.incrementAndGet();
                return Optional.of(served(model, QWEN_LIMITS));
            }
        });

        assertThat(verifier.checkAll()).extracting(ModelLimitsVerifier.RoleLimits::model)
                .containsExactlyInAnyOrder("claude-sonnet-5-5", "qwen3:4b-thinking-2507-q4_K_M",
                        "qwen3.6:35b-a3b-coding-mtp-q4_K_M");
        verifier.checkAll();
        assertThat(asked).as("each Ollama model once").hasValue(2);
    }

    @Test
    void ollamaReadsTheArchitecturesContextLengthAndCapabilities() {
        OllamaApi api = mock(OllamaApi.class);
        when(api.showModel(any())).thenReturn(new OllamaApi.ShowModelResponse(null, null, null, null, null, null,
                null, Map.of("general.architecture", "qwen3", "qwen3.context_length", 262144), null,
                List.of("completion", "tools", "thinking"), null));
        when(api.listModels()).thenReturn(new OllamaApi.ListModelResponse(List.of(
                pulled("qwen3.6:35b-a3b-coding-mtp-q4_K_M",
                        "6f7983cafbe272cbdd2d3e88a55bc1ff2e7677cd304e4cecbdb05584d7a69649"),
                pulled("qwen3:4b-thinking-2507-q4_K_M",
                        "359d7dd4bcdab3d86b87d73ac27966f4dbb9f5efdfcc75d34a8764a09474fae7"))));

        DiscoveredLimits limits = new OllamaLimitsSource(api).discover("qwen3:4b-thinking-2507-q4_K_M").orElseThrow();

        assertThat(limits.contextWindow()).isEqualTo(262144);
        assertThat(limits.maxOutputTokens()).isNull();
        assertThat(limits.capabilities()).contains("tools", "thinking");
        assertThat(limits.digest()).as("the build pulled under that name, as a sha256 digest")
                .isEqualTo("sha256:359d7dd4bcdab3d86b87d73ac27966f4dbb9f5efdfcc75d34a8764a09474fae7");
        assertThat(new OllamaLimitsSource(api).discover("qwen3:4b-instruct-2507-q4_K_M").orElseThrow().digest())
                .as("not in the list").isNull();
        assertThat(OllamaLimitsSource.contextLength(null)).isNull();
    }

    private static OllamaApi.Model pulled(String name, String digest) {
        return new OllamaApi.Model(name, name, Instant.parse("2026-10-30T12:00:00Z"), 1L, digest, null);
    }

    @Test
    void anthropicReadsTheModelsApi() {
        AnthropicClient client = mock(AnthropicClient.class, Answers.RETURNS_DEEP_STUBS);
        ModelInfo info = mock(ModelInfo.class, Answers.RETURNS_DEEP_STUBS);
        when(info.maxInputTokens()).thenReturn(Optional.of(1_000_000L));
        when(info.maxTokens()).thenReturn(Optional.of(128_000L));
        when(info.capabilities()).thenReturn(Optional.empty());
        when(info.id()).thenReturn("claude-sonnet-5-5");
        when(client.models().retrieve("claude-sonnet-5-5")).thenReturn(info);

        DiscoveredLimits limits = new AnthropicLimitsSource(client).discover("claude-sonnet-5-5").orElseThrow();

        assertThat(limits.contextWindow()).isEqualTo(1_000_000);
        assertThat(limits.maxOutputTokens()).isEqualTo(128_000);
        assertThat(limits.capabilities()).isEmpty();
        assertThat(limits.id()).isEqualTo("claude-sonnet-5-5");
        assertThat(limits.digest()).isNull();
    }

    private ModelLimitsVerifier verifier(boolean enabled, ModelLimitsSource... sources) {
        return verifier(StubCatalog.of(CLAUDE, JUDGE).factory(models()), enabled, sources);
    }

    private ModelLimitsVerifier verifier(GuardedChatClientFactory factory, boolean enabled,
            ModelLimitsSource... sources) {
        return new ModelLimitsVerifier(factory, OfflineProviders.all(), List.of(sources), enabled, this.clock,
                Duration.ofMinutes(1),
                (role, model, disabled) -> this.mismatches.add(model + (disabled ? " disabled" : " mismatch")),
                OfflineProviders.classifier());
    }

    private static ModelLimitsSource byModel(ModelProvider provider, Map<String, DiscoveredLimits> limits) {
        return new ModelLimitsSource() {
            @Override
            public ModelProvider provider() {
                return provider;
            }

            @Override
            public Optional<DiscoveredLimits> discover(String model) {
                return Optional.ofNullable(limits.get(model)).map(found -> served(model, found));
            }
        };
    }

    private static ModelLimitsSource source(ModelProvider provider, DiscoveredLimits limits) {
        return new ModelLimitsSource() {
            @Override
            public ModelProvider provider() {
                return provider;
            }

            @Override
            public Optional<DiscoveredLimits> discover(String model) {
                return Optional.of(served(model, limits));
            }
        };
    }

    /**
     * {@code limits} as a provider reports them for {@code model}: from the build its profile pins,
     * unless they name another.
     */
    private static DiscoveredLimits served(String model, DiscoveredLimits limits) {
        if (limits.digest() != null) {
            return limits;
        }
        return new DiscoveredLimits(limits.contextWindow(), limits.maxOutputTokens(), limits.capabilities(),
                limits.id(), StubCatalog.PROFILES.find(model).map(ModelProfile::digest).orElse(null));
    }

    private static Map<ModelProvider, ChatModel> models() {
        Map<ModelProvider, ChatModel> models = new EnumMap<>(ModelProvider.class);
        models.put(ModelProvider.ANTHROPIC, ScriptedChatModel.scripted());
        models.put(ModelProvider.OLLAMA, ScriptedChatModel.scripted());
        return models;
    }

    static final class MutableClock extends Clock {

        private Instant now;

        MutableClock(Instant now) {
            this.now = now;
        }

        void advance(Duration duration) {
            this.now = this.now.plus(duration);
        }

        @Override
        public java.time.ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(java.time.ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return this.now;
        }
    }
}
