package com.davidparry.factory.e2e;

import com.davidparry.factory.domain.memory.ContextId;

/** The propositions long-term memory holds, read where its backend keeps them. */
interface LongTermProbe extends AutoCloseable {

    /** Propositions stored for the context, at every level and status. */
    long propositions(ContextId context);

    @Override
    void close();
}
