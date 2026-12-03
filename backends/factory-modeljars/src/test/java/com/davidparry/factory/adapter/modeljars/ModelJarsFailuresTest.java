package com.davidparry.factory.adapter.modeljars;

import java.io.IOException;
import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.modeljars.ModelJarException;

import com.davidparry.factory.domain.agent.ReasonCode;
import com.davidparry.factory.domain.agent.StepFailure;

import static org.assertj.core.api.Assertions.assertThat;

class ModelJarsFailuresTest {

    @Test
    void theFlagsMissingAreTheOnesThisJvmStartedWithout() {
        boolean vectorApi = ModuleLayer.boot().findModule("jdk.incubator.vector").isPresent();
        boolean nativeAccess = ModelJarsFailures.class.getModule().isNativeAccessEnabled();

        assertThat(ModelJarsFailures.missingJvmFlags()).containsExactlyElementsOf(
                Stream.of(vectorApi ? null : ModelJarsFailures.JVM_FLAGS.get(0),
                        nativeAccess ? null : ModelJarsFailures.JVM_FLAGS.get(1)).filter(Objects::nonNull).toList());
    }

    @Test
    void aNameWithoutAMarkerIsAMissingModel() {
        StepFailure missing = new StepFailure.Fatal(ReasonCode.NOT_FOUND,
                "no ModelJars marker on the classpath names the model");

        assertThat(ModelJarsFailures.classify(new ModelJarException("No ModelJar matched qwen3:4b"))).contains(missing);
        assertThat(ModelJarsFailures.classify(new ModelJarException("No qualified ModelJar matched qwen3:4b")))
            .contains(missing);
    }

    @Test
    void weightsThatCouldNotBeDownloadedOrVerifiedAreWorthAnotherTry() {
        for (String message : List.of("Unable to download https://huggingface.co/ggml-org/Qwen3-0.6B-GGUF",
                "Unable to install model artifact /cache/qwen3.gguf", "Unable to verify model artifact: /cache/qwen3.gguf")) {
            assertThat(ModelJarsFailures.classify(new ModelJarException(message, new IOException("connection reset"))))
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
            assertThat(ModelJarsFailures.classify(new ModelJarException(message))).contains(unavailable);
        }
        assertThat(ModelJarsFailures.classify(new ModelJarException(null))).contains(unavailable);
    }

    @Test
    void aPromptPastTheWindowTheModelOpenedWithDoesNotFit() {
        StepFailure overflow = new StepFailure.Fatal(ReasonCode.CONTEXT_BUDGET,
                "the prompt does not fit the window the model was opened with");

        for (String message : List.of("position out of range: 16384", "position exceeds the configured context: 5000",
                "prompt exceeds context length: 9000", "12 tokens exceed context length: 4096",
                "generation has reached context length 8192")) {
            assertThat(ModelJarsFailures.classify(thrownByTheModelsLibraries(message))).as(message).contains(overflow);
        }
    }

    @Test
    void anArgumentErrorIsAnOverflowOnlyWhenTheModelsLibrariesSaySo() {
        assertThat(ModelJarsFailures.classify(new IllegalArgumentException("position out of range: 3")))
            .as("thrown here, not by the models libraries").isEmpty();
        assertThat(ModelJarsFailures.classify(thrownByTheModelsLibraries("invalid KV dimensions or context length")))
            .isEmpty();
        assertThat(ModelJarsFailures.classify(thrownByTheModelsLibraries(null))).isEmpty();
        IllegalArgumentException traceless = new IllegalArgumentException("position out of range: 3");
        traceless.setStackTrace(new StackTraceElement[0]);
        assertThat(ModelJarsFailures.classify(traceless)).isEmpty();
        assertThat(ModelJarsFailures.classify(new IllegalStateException("position out of range: 3"))).isEmpty();
    }

    private static IllegalArgumentException thrownByTheModelsLibraries(String message) {
        IllegalArgumentException error = new IllegalArgumentException(message);
        error.setStackTrace(new StackTraceElement[] {
                new StackTraceElement("com.integrallis.models.backend.purejava.KvCache", "append", "KvCache.java", 88) });
        return error;
    }
}
