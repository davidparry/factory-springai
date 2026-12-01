package com.davidparry.factory.domain.run;

/**
 * A start named no owner, and the deployment named none either. Nothing is written to the board.
 */
public final class UnownedStart extends IllegalArgumentException {

    public UnownedStart() {
        super("A start needs an owner");
    }
}
