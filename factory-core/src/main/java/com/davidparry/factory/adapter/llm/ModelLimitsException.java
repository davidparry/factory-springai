package com.davidparry.factory.adapter.llm;

import com.davidparry.factory.domain.agent.ModelRole;

/**
 * Thrown when the limits check has disabled a model: its profile claims a larger window or output
 * limit than the provider serves, its name is an alias the provider resolves to another id, or the
 * provider serves a build other than the one the profile pins. Calls on that model are refused;
 * other models in the category keep running.
 */
public final class ModelLimitsException extends IllegalStateException {

    private final ModelRole role;

    private final String model;

    public ModelLimitsException(ModelRole role, String model, String detail) {
        super("Model '%s' for role %s is disabled: it %s".formatted(model, role, detail));
        this.role = role;
        this.model = model;
    }

    public ModelRole role() {
        return this.role;
    }

    public String model() {
        return this.model;
    }
}
