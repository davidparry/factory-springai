package com.davidparry.factory.adapter.modeljars;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** {@code factory.modeljars.*}: how the models this JVM runs are shared between the steps that call them. */
@ConfigurationProperties("factory.modeljars")
public class ModelJarsProperties {

    /**
     * Calls let onto one open model at a time; the rest wait their turn, in the order they came. ModelJars
     * itself runs one call at a time on an open model, so more than one only moves the wait inside it.
     */
    private int callsPerModel = 1;

    public int getCallsPerModel() {
        return this.callsPerModel;
    }

    public void setCallsPerModel(int callsPerModel) {
        this.callsPerModel = callsPerModel;
    }

    /** The calls let onto each open model at a time; refused below one. */
    int turns() {
        if (this.callsPerModel < 1) {
            throw new IllegalStateException(
                    "factory.modeljars.calls-per-model is %d; set 1 or more".formatted(this.callsPerModel));
        }
        return this.callsPerModel;
    }
}
