package com.davidparry.factory.arch.fixture;

import com.davidparry.factory.arch.fixture.modules.alpha.internal.Internal;

/** Code outside the modules that reaches into a module's internal sub-package. */
public final class ReachesIntoAModule {

    public Internal internal() {
        return new Internal();
    }
}
