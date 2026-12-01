package com.davidparry.factory.arch.fixture;

import com.davidparry.factory.arch.fixture.modules.alpha.Exposed;

/** Code outside the modules that uses a type its module exposes. */
public final class UsesAnExposedType {

    public Exposed exposed() {
        return new Exposed();
    }
}
