package com.davidparry.factory.contract.fixture;

import org.testcontainers.containers.GenericContainer;

import com.davidparry.factory.testsupport.TestImages;

/** A test that takes its images from TestImages, and Redis's through the server switch. */
public final class KeepsTheTestRules {

    public GenericContainer<?> redis() {
        return new GenericContainer<>(TestImages.redisServer());
    }

    public GenericContainer<?> postgres() {
        return new GenericContainer<>(TestImages.POSTGRES);
    }
}
