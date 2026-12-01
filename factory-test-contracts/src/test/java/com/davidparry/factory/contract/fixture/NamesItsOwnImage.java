package com.davidparry.factory.contract.fixture;

import org.testcontainers.utility.DockerImageName;

/** A test that names its image itself instead of taking it from TestImages. */
public final class NamesItsOwnImage {

    public DockerImageName image() {
        return DockerImageName.parse("redis:7.4-alpine");
    }
}
