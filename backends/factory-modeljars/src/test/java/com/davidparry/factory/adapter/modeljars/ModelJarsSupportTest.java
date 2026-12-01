package com.davidparry.factory.adapter.modeljars;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Stream;

import com.integrallis.models.runtime.chat.ChatTemplate;
import io.micrometer.observation.ObservationRegistry;
import org.junit.jupiter.api.Test;
import org.modeljars.ModelJarException;
import org.modeljars.ModelJarRegistry;
import org.springframework.ai.chat.prompt.ChatOptions;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.core.io.DefaultResourceLoader;

import com.davidparry.factory.adapter.llm.DiscoveredLimits;
import com.davidparry.factory.adapter.llm.ModelProfiles;
import com.davidparry.factory.adapter.llm.ModelProvider;
import com.davidparry.factory.adapter.llm.ModelSettings;
import com.davidparry.factory.adapter.llm.ProviderSupport;
import com.davidparry.factory.adapter.llm.ResolvedModel;
import com.davidparry.factory.domain.agent.ModelRole;
import com.davidparry.factory.domain.agent.ReasonCode;
import com.davidparry.factory.domain.agent.StepFailure;
import com.davidparry.factory.domain.model.ModelProfile;
import com.davidparry.factory.domain.model.Thinking;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;
import static org.assertj.core.api.Assertions.assertThatNoException;

class ModelJarsSupportTest {

    /** The smallest marker, which the module packages for wiring checks; its weights never download here. */
    static final String SMALLEST = "org.modeljars.huggingface:ggml-org.qwen3-0.6b-gguf.q4_0:3.0.0-q4_0.1";

    static final String SMALLEST_DIGEST = "sha256:da2572f16c06133561ce56accaa822216f2391ef4d37fba427801cd6736417d4";

    private final List<String> missingFlags = new ArrayList<>();

    private final AtomicInteger closed = new AtomicInteger();

    private final ModelJarsChatModel model = new ModelJarsChatModel(
            (coordinate, window) -> new ModelJarsChatModel.Opened(new FakeModel(), ChatTemplate.CHATML_NO_THINK,
                    Set.of("chat"), this.closed::incrementAndGet),
            ObservationRegistry.NOOP, 1);

    private final ModelJarsSupport support = new ModelJarsSupport(this.model, ModelJarsCatalog.fromClasspath(),
            () -> this.missingFlags);

    @Test
    void itAnswersForModelJarsWithItsOwnChatModelAndLimits() {
        assertThat(this.support.provider()).isEqualTo(ModelProvider.MODELJARS);
        assertThat(this.support.chatModel()).containsSame(this.model);
        assertThat(this.support.limitsSource()).get()
            .satisfies(source -> assertThat(source.provider()).isEqualTo(ModelProvider.MODELJARS));
        assertThat(this.support.keys()).containsExactlyInAnyOrder("top-k", "seed", "think", "num-ctx")
            .isSubsetOf(ProviderSupport.OPTIONAL_KEYS);
        assertThat(this.support.cutsLongPrompts()).as("an overflowing prompt fails").isFalse();
        assertThat(this.support.cachesByItself()).isFalse();
    }

    @Test
    void optionsNameTheMarkerAndCarryTheWindowSeedAndThink() {
        ResolvedModel judge = new ResolvedModel(ModelRole.DECISION, ModelProvider.MODELJARS, SMALLEST,
                profile(SMALLEST, SMALLEST_DIGEST, 4096), 1024, 0.0, null, null, 42, null, false, null, null);

        ChatOptions options = this.support.options(judge).build();

        assertThat(options).isInstanceOfSatisfying(ModelJarsChatOptions.class, own -> {
            assertThat(own.getModel()).isEqualTo(SMALLEST);
            assertThat(own.getMaxTokens()).isEqualTo(1024);
            assertThat(own.getNumCtx()).isEqualTo(4096);
            assertThat(own.getSeed()).isEqualTo(42);
            assertThat(own.getThink()).isFalse();
            assertThat(own.getTemperature()).as("the caller adds portable sampling").isNull();
        });
    }

    @Test
    void aReplyEndsNormallyWhenTheModelStopsAndIsTruncatedAtTheLimit() {
        assertThat(this.support.finishReasons().check("STOP")).isEmpty();
        assertThat(this.support.finishReasons().check("LENGTH")).get()
            .satisfies(failure -> assertThat(failure.is(ReasonCode.OUTPUT_TRUNCATED)).isTrue());
        assertThat(this.support.finishReasons().check("REPETITION_LOOP")).get()
            .satisfies(failure -> assertThat(failure.is(ReasonCode.UNEXPECTED_FINISH)).isTrue());
    }

    @Test
    void aPackagedMarkerWithItsDigestAndAWindowIsServable() {
        assertThatNoException().isThrownBy(() -> this.support.requireServable(merged(SMALLEST, false),
                profile(SMALLEST, SMALLEST_DIGEST, 4096)));
        assertThatNoException().isThrownBy(() -> this.support.requireServable(merged(SMALLEST, true),
                profile(SMALLEST, SMALLEST_DIGEST, 4096)));
    }

    @Test
    void eachPackagedMarkerHasASeedProfileThatPinsItsWeights() {
        ModelProfiles seeds = ModelProfiles.load(new DefaultResourceLoader().getResource(ModelProfiles.SEEDS),
                Map.of());
        List<String> seeded = seeds.models().stream().filter(model -> model.startsWith("org.modeljars.")).toList();

        assertThat(seeded).containsExactlyInAnyOrderElementsOf(ModelJarRegistry.fromClasspath().descriptors().stream()
            .map(marker -> marker.markerCoordinate().toString())
            .toList());
        for (String model : seeded) {
            ModelProfile profile = seeds.require(model);
            assertThatNoException().as(model)
                .isThrownBy(() -> this.support.requireServable(merged(model, false), profile));
            DiscoveredLimits marker = this.support.limitsSource().orElseThrow().discover(model).orElseThrow();
            assertThat(marker.contextWindow()).as(model).isEqualTo(profile.contextWindow());
            assertThat(marker.capabilities()).as("%s is profiled as thinking", model).contains("thinking");
        }
    }

    @Test
    void anAliasAnotherVersionOrANameWithoutAMarkerIsRefused() {
        for (String name : List.of("qwen3_0_6b_q4_0", "org.modeljars.huggingface:ggml-org.qwen3-0.6b-gguf.q4_0:3.0.0-q4_0.0",
                "qwen3:4b-instruct-2507-q4_K_M")) {
            assertThatIllegalStateException()
                .isThrownBy(() -> this.support.requireServable(merged(name, null), profile(name, SMALLEST_DIGEST, 4096)))
                .withMessage("factory.models.decision.model is '%s', which names no ModelJars marker on the classpath; "
                        + "name a packaged marker by its full Maven coordinate, group:artifact:version", name);
        }
    }

    @Test
    void aProfileThatPinsNoBuildOrAnotherIsRefused() {
        assertThatIllegalStateException()
            .isThrownBy(() -> this.support.requireServable(merged(SMALLEST, null), profile(SMALLEST, null, 4096)))
            .withMessage("factory.models.decision.model is '%s', whose profile pins no build but whose marker pins %s; "
                    + "set the profile's digest to the marker's, in models/profiles.yml or factory.models.profiles.[%s]",
                    SMALLEST, SMALLEST_DIGEST, SMALLEST);
        String other = "sha256:" + "0".repeat(64);
        assertThatIllegalStateException()
            .isThrownBy(() -> this.support.requireServable(merged(SMALLEST, null), profile(SMALLEST, other, 4096)))
            .withMessageContaining("whose profile pins %s but whose marker pins %s", other, SMALLEST_DIGEST);
    }

    @Test
    void aProfileWithoutAWindowIsRefused() {
        assertThatIllegalStateException()
            .isThrownBy(() -> this.support.requireServable(merged(SMALLEST, null),
                    profile(SMALLEST, SMALLEST_DIGEST, null)))
            .withMessage("factory.models.decision.model is '%s', whose profile sets no num-ctx; set the window "
                    + "modeljars opens it with, which sizes its KV cache, in models/profiles.yml or "
                    + "factory.models.profiles.[%s]", SMALLEST, SMALLEST);
    }

    @Test
    void thinkOnAModelWhoseTemplateCannotSwitchIsRefused() {
        ModelJarsSupport llama = new ModelJarsSupport(this.model,
                new ModelJarsCatalog(ModelJarRegistry.fromClasspath(), marker -> List.of("llama3")), List::of);

        assertThatIllegalStateException()
            .isThrownBy(() -> llama.requireServable(merged(SMALLEST, true), profile(SMALLEST, SMALLEST_DIGEST, 4096)))
            .withMessage("factory.models.decision.think is true, but '%s' has no chat template both with and without "
                    + "its thinking block; leave it unset", SMALLEST);
        assertThatNoException().isThrownBy(
                () -> llama.requireServable(merged(SMALLEST, null), profile(SMALLEST, SMALLEST_DIGEST, 4096)));
    }

    @Test
    void aJvmStartedWithoutTheVectorApiOrNativeAccessIsRefusedNamingTheFlags() {
        this.missingFlags.addAll(ModelJarsSupport.JVM_FLAGS);

        assertThatIllegalStateException()
            .isThrownBy(() -> this.support.requireServable(merged(SMALLEST, null),
                    profile(SMALLEST, SMALLEST_DIGEST, 4096)))
            .withMessage("factory.models.decision.model is '%s', which modeljars runs inside this JVM, but the JVM "
                    + "started without --add-modules=jdk.incubator.vector and --enable-native-access=ALL-UNNAMED; "
                    + "start java with --add-modules=jdk.incubator.vector --enable-native-access=ALL-UNNAMED, or set "
                    + "JDK_JAVA_OPTIONS to them", SMALLEST);
    }

    @Test
    void theFlagsMissingAreTheOnesThisJvmStartedWithout() {
        boolean vectorApi = ModuleLayer.boot().findModule("jdk.incubator.vector").isPresent();
        boolean nativeAccess = ModelJarsSupport.class.getModule().isNativeAccessEnabled();

        assertThat(ModelJarsSupport.missingJvmFlags()).containsExactlyElementsOf(
                Stream.of(vectorApi ? null : ModelJarsSupport.JVM_FLAGS.get(0),
                        nativeAccess ? null : ModelJarsSupport.JVM_FLAGS.get(1)).filter(Objects::nonNull).toList());
    }

    @Test
    void aNameWithoutAMarkerIsAMissingModel() {
        StepFailure missing = new StepFailure.Fatal(ReasonCode.NOT_FOUND,
                "no ModelJars marker on the classpath names the model");

        assertThat(this.support.classify(new ModelJarException("No ModelJar matched qwen3:4b"))).contains(missing);
        assertThat(this.support.classify(new ModelJarException("No qualified ModelJar matched qwen3:4b")))
            .contains(missing);
    }

    @Test
    void weightsThatCouldNotBeDownloadedOrVerifiedAreWorthAnotherTry() {
        for (String message : List.of("Unable to download https://huggingface.co/ggml-org/Qwen3-0.6B-GGUF",
                "Unable to install model artifact /cache/qwen3.gguf", "Unable to verify model artifact: /cache/qwen3.gguf")) {
            assertThat(this.support.classify(new ModelJarException(message, new IOException("connection reset"))))
                .contains(new StepFailure.Transient(ReasonCode.PROVIDER_UNREACHABLE,
                        "the model's weights could not be downloaded or verified"));
        }
    }

    @Test
    void anythingElseModelJarsRefusesIsAProviderThatCannotServeTheModel() {
        StepFailure unavailable = new StepFailure.Fatal(ReasonCode.PROVIDER_UNAVAILABLE,
                "ModelJars cannot run the model in this JVM");

        for (String message : List.of("Model artifact SHA-256 mismatch for qwen3.gguf",
                "ModelJars local inference requires the JDK Vector module. Restart with Java 25 or newer")) {
            assertThat(this.support.classify(new ModelJarException(message))).contains(unavailable);
        }
        assertThat(this.support.classify(new ModelJarException(null))).contains(unavailable);
    }

    @Test
    void aPromptPastTheWindowTheModelOpenedWithDoesNotFit() {
        StepFailure overflow = new StepFailure.Fatal(ReasonCode.CONTEXT_BUDGET,
                "the prompt does not fit the window the model was opened with");

        for (String message : List.of("position out of range: 16384", "position exceeds the configured context: 5000",
                "prompt exceeds context length: 9000", "12 tokens exceed context length: 4096",
                "generation has reached context length 8192")) {
            assertThat(this.support.classify(thrownByTheModelsLibraries(message))).as(message).contains(overflow);
        }
    }

    @Test
    void anArgumentErrorIsAnOverflowOnlyWhenTheModelsLibrariesSaySo() {
        assertThat(this.support.classify(new IllegalArgumentException("position out of range: 3")))
            .as("thrown here, not by the models libraries").isEmpty();
        assertThat(this.support.classify(thrownByTheModelsLibraries("invalid KV dimensions or context length")))
            .isEmpty();
        assertThat(this.support.classify(thrownByTheModelsLibraries(null))).isEmpty();
        IllegalArgumentException traceless = new IllegalArgumentException("position out of range: 3");
        traceless.setStackTrace(new StackTraceElement[0]);
        assertThat(this.support.classify(traceless)).isEmpty();
        assertThat(this.support.classify(new IllegalStateException("position out of range: 3"))).isEmpty();
    }

    @Test
    void closingTheSupportClosesTheModelsItOpened() {
        this.model.call(new Prompt("REQ-1", ModelJarsChatOptions.builder().model(SMALLEST).numCtx(4096).build()));

        this.support.close();

        assertThat(this.closed).hasValue(1);
    }

    static ModelSettings.Merged merged(String model, Boolean think) {
        return ModelSettings.merge(ModelRole.DECISION, List.of(ModelSettings.Layer.category(ModelRole.DECISION,
                new ModelSettings(ModelProvider.MODELJARS, model, null, null, null, null, null, null, null, think, null,
                        null))));
    }

    static ModelProfile profile(String model, String digest, Integer numCtx) {
        return ModelProfile.builder(model)
            .contextWindow(40960)
            .maxOutputTokens(32768)
            .numCtx(numCtx)
            .tokenMultiplier(1.15)
            .sampling(true)
            .thinking(Thinking.OPTIONAL)
            .digest(digest)
            .build();
    }

    private static IllegalArgumentException thrownByTheModelsLibraries(String message) {
        IllegalArgumentException error = new IllegalArgumentException(message);
        error.setStackTrace(new StackTraceElement[] {
                new StackTraceElement("com.integrallis.models.backend.purejava.KvCache", "append", "KvCache.java", 88) });
        return error;
    }
}
