package com.davidparry.factory.contract.fixture;

import com.davidparry.factory.contract.ContractNames;

/** A module class reaching a factory class that is in neither its module nor core. */
public final class ReachesAnotherModule {

    public String name() {
        return ContractNames.unique("queue");
    }
}
