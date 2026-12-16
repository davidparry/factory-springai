package com.davidparry.factory.arch.fixture.purity.domain;

import java.util.UUID;

/** A domain class that makes up a work id, so a test cannot name the work it asserts on. */
public final class MintsItsOwnIds {

    public String next() {
        return UUID.randomUUID().toString();
    }
}
