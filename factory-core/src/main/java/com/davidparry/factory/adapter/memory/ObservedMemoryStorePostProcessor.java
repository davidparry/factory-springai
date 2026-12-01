package com.davidparry.factory.adapter.memory;

import java.util.Objects;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.config.BeanPostProcessor;

import com.davidparry.factory.domain.memory.MemoryListener;
import com.davidparry.factory.domain.memory.MemoryStore;

/**
 * Wraps every {@link MemoryStore} bean in an {@link ObservedMemoryStore}, whichever module declared
 * it, so no backend can leave the listeners out. A module declares its store with the return type
 * {@code MemoryStore}, since the bean it gets back is the wrapper.
 */
public final class ObservedMemoryStorePostProcessor implements BeanPostProcessor {

    private final ObjectProvider<MemoryListener> listeners;

    public ObservedMemoryStorePostProcessor(ObjectProvider<MemoryListener> listeners) {
        this.listeners = Objects.requireNonNull(listeners, "listeners");
    }

    @Override
    public Object postProcessAfterInitialization(Object bean, String beanName) {
        if (bean instanceof MemoryStore store && !(bean instanceof ObservedMemoryStore)) {
            return new ObservedMemoryStore(store, this.listeners.orderedStream().toList());
        }
        return bean;
    }
}
