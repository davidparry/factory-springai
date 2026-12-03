package com.davidparry.factory.adapter.modeljars;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;

import org.modeljars.ModelJarException;

import com.davidparry.factory.domain.agent.ReasonCode;
import com.davidparry.factory.domain.agent.StepFailure;

/**
 * What a ModelJars failure means to a step, and the JVM flags inference needs. A name no marker on
 * the classpath matches is {@code not-found}, and weights that could not be downloaded, installed or
 * read are {@code provider-unreachable}, worth another try; any other ModelJars error, a SHA-256
 * mismatch included, is {@code provider-unavailable}. An argument error the models libraries throw
 * for a prompt past the window is {@code context-budget}.
 */
final class ModelJarsFailures {

    /** How ModelJars begins its error for a name no marker on the classpath has. */
    static final String NOT_FOUND = "No ModelJar matched ";

    /** The flags inference needs, on the java command line or in {@code JDK_JAVA_OPTIONS}. */
    static final List<String> JVM_FLAGS = List.of("--add-modules=jdk.incubator.vector",
            "--enable-native-access=ALL-UNNAMED");

    private static final List<String> NOT_FOUND_MESSAGES = List.of(NOT_FOUND, "No qualified ModelJar matched ");

    private static final List<String> UNREACHABLE_MESSAGES = List.of("Unable to download ",
            "Unable to install model artifact ", "Unable to verify model artifact: ");

    /** What the models libraries say when a prompt runs past the window the model was opened with. */
    private static final Pattern OVERFLOW = Pattern
        .compile("position out of range|exceeds?\\b.*\\bcontext|reached context length");

    private static final String MODELS_LIBRARIES = "com.integrallis.models.";

    private ModelJarsFailures() {
    }

    /** The {@link #JVM_FLAGS} this JVM started without. */
    static List<String> missingJvmFlags() {
        List<String> missing = new ArrayList<>();
        if (ModuleLayer.boot().findModule("jdk.incubator.vector").isEmpty()) {
            missing.add(JVM_FLAGS.get(0));
        }
        if (!ModelJarsFailures.class.getModule().isNativeAccessEnabled()) {
            missing.add(JVM_FLAGS.get(1));
        }
        return missing;
    }

    /** What {@code error} means to a step, or nothing when it is not a ModelJars failure. */
    static Optional<StepFailure> classify(Throwable error) {
        if (error instanceof ModelJarException failure) {
            return Optional.of(fromModelJars(failure.getMessage()));
        }
        if (error instanceof IllegalArgumentException argument && overflowed(argument)) {
            return Optional.of(new StepFailure.Fatal(ReasonCode.CONTEXT_BUDGET,
                    "the prompt does not fit the window the model was opened with"));
        }
        return Optional.empty();
    }

    private static StepFailure fromModelJars(String message) {
        String text = message == null ? "" : message;
        if (NOT_FOUND_MESSAGES.stream().anyMatch(text::startsWith)) {
            return new StepFailure.Fatal(ReasonCode.NOT_FOUND, "no ModelJars marker on the classpath names the model");
        }
        if (UNREACHABLE_MESSAGES.stream().anyMatch(text::startsWith)) {
            return new StepFailure.Transient(ReasonCode.PROVIDER_UNREACHABLE,
                    "the model's weights could not be downloaded or verified");
        }
        return new StepFailure.Fatal(ReasonCode.PROVIDER_UNAVAILABLE, "ModelJars cannot run the model in this JVM");
    }

    /** Only an argument error the models libraries throw themselves, so another library's message never matches. */
    private static boolean overflowed(IllegalArgumentException error) {
        StackTraceElement[] trace = error.getStackTrace();
        return error.getMessage() != null && trace.length > 0 && trace[0].getClassName().startsWith(MODELS_LIBRARIES)
                && OVERFLOW.matcher(error.getMessage()).find();
    }
}
