package com.davidparry.factory.contract.fixture;

import com.davidparry.factory.contract.fixture.modules.alpha.internal.Internal;

/** A module class reaching into an application module's internal sub-package. */
public final class ReachesIntoAModule {

    public Internal internal() {
        return new Internal();
    }
}
