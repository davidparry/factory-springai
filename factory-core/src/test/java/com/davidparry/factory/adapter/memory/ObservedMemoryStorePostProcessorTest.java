package com.davidparry.factory.adapter.memory;

import java.time.Clock;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.davidparry.factory.domain.memory.MemoryEntry;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.MemoryListener;
import com.davidparry.factory.domain.memory.MemoryStore;
import com.davidparry.factory.domain.memory.NewEntry;
import com.davidparry.factory.domain.memory.Producer;
import com.davidparry.factory.domain.memory.WorkId;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

class ObservedMemoryStorePostProcessorTest {

    @Test
    void aModulesStoreIsWrappedSoListenersHearItsWrites() {
        new ApplicationContextRunner().withUserConfiguration(Wrapping.class).run(context -> {
            MemoryStore store = context.getBean(MemoryStore.class);
            assertThat(store).isInstanceOf(ObservedMemoryStore.class);

            List<MemoryEntry> appended = store.append(new WorkId("observed"), 0, Producer.agent("readiness"),
                    List.of(new NewEntry(MemoryId.DECISIONS, "Verdict", "ready")));

            assertThat(context.getBean(Recording.class).appended).containsExactlyElementsOf(appended);
        });
    }

    @Test
    @SuppressWarnings("unchecked")
    void anAlreadyObservedStoreAndOtherBeansAreLeftAlone() {
        ObservedMemoryStorePostProcessor processor = new ObservedMemoryStorePostProcessor(mock(ObjectProvider.class));
        ObservedMemoryStore observed = new ObservedMemoryStore(new InMemoryMemoryStore(Clock.systemUTC()), List.of());

        assertThat(processor.postProcessAfterInitialization(observed, "store")).isSameAs(observed);
        assertThat(processor.postProcessAfterInitialization("text", "text")).isEqualTo("text");
    }

    @Configuration(proxyBeanMethods = false)
    static class Wrapping {

        @Bean
        static ObservedMemoryStorePostProcessor observedMemoryStores(ObjectProvider<MemoryListener> listeners) {
            return new ObservedMemoryStorePostProcessor(listeners);
        }

        @Bean
        MemoryStore moduleStore() {
            return new InMemoryMemoryStore(Clock.systemUTC());
        }

        @Bean
        Recording recording() {
            return new Recording();
        }
    }

    static final class Recording implements MemoryListener {

        final List<MemoryEntry> appended = new ArrayList<>();

        @Override
        public void onAppended(List<MemoryEntry> entries) {
            this.appended.addAll(entries);
        }
    }
}
