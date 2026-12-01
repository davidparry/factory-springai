package com.davidparry.factory.adapter.modeljars.fixture;

import org.modeljars.ModelJar;
import org.modeljars.ModelJarRuntime;
import org.modeljars.ModelJars;
import org.modeljars.ModelLoadOptions;

/** A module class that opens a model itself, outside the chat model's one open per window, turns and shutdown. */
public final class OpensAModelBesideTheChatModel {

    public ModelJarRuntime open(String coordinate) {
        return ModelJars.openRuntime(ModelJar.of(coordinate), ModelLoadOptions.defaults());
    }
}
