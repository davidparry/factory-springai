package com.davidparry.factory.arch.fixture.purity.domain;

import com.davidparry.factory.config.CanaryProperties;

/** A domain class that reads a setting where configuration binds it, instead of being given the value. */
public final class ReachesConfiguration {

    public boolean on(CanaryProperties properties) {
        return properties.enabled();
    }
}
