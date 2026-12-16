package com.davidparry.factory.arch.fixture.purity.domain;

/** A domain class that waits between retries itself, so its test has to wait too. */
public final class SleepsOnItsOwn {

    public void pause() throws InterruptedException {
        Thread.sleep(10L);
    }
}
