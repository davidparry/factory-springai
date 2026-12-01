package com.davidparry.factory.adapter.llm;

/**
 * Asked by {@link ModelRouter} before every call whether the model about to take it may be used.
 */
@FunctionalInterface
public interface ModelGate {

    /** Throws {@link ModelLimitsException} when the model is disabled. */
    void requireUsable(ResolvedModel model);

    /** A gate that lets every model through. */
    static ModelGate open() {
        return model -> {
        };
    }
}
