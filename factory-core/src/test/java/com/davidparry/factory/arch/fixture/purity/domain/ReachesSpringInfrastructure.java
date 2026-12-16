package com.davidparry.factory.arch.fixture.purity.domain;

import org.springframework.context.ApplicationContext;

/** A domain class that looks its collaborators up in the application context. */
public final class ReachesSpringInfrastructure {

    public Object lookUp(ApplicationContext context, String name) {
        return context.getBean(name);
    }
}
