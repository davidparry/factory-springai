package com.davidparry.factory.contract.fixture;

import org.testcontainers.containers.GenericContainer;

/** A test that starts its container from an image name instead of a TestImages image. */
public final class StartsAContainerFromAString {

    public GenericContainer<?> container() {
        return new GenericContainer<>("redis:7.4-alpine");
    }
}
