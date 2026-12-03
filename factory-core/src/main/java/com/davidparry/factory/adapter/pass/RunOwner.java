package com.davidparry.factory.adapter.pass;

import java.util.Objects;

import com.embabel.agent.api.identity.User;

/**
 * The person a run is for, as Embabel's process identities carry it. A snapshot does not keep
 * identities, so the run's {@code RunGovernance} on its blackboard stays the record of its owner.
 */
record RunOwner(String id) implements User {

    RunOwner {
        Objects.requireNonNull(id, "id");
    }

    @Override
    public String getId() {
        return this.id;
    }

    @Override
    public String getDisplayName() {
        return this.id;
    }

    @Override
    public String getUsername() {
        return this.id;
    }

    @Override
    public String getEmail() {
        return null;
    }
}
