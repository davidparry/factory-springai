package com.davidparry.factory.backend;

import org.springframework.boot.diagnostics.AbstractFailureAnalyzer;
import org.springframework.boot.diagnostics.FailureAnalysis;

/** Prints a {@link BackendNotPackagedException} as the setting at fault and the fix, not a stack trace. */
final class BackendNotPackagedFailureAnalyzer extends AbstractFailureAnalyzer<BackendNotPackagedException> {

    @Override
    protected FailureAnalysis analyze(Throwable rootFailure, BackendNotPackagedException cause) {
        return new FailureAnalysis(cause.description(), cause.action(), cause);
    }
}
