package com.davidparry.factory.intake;

import org.springframework.boot.autoconfigure.condition.ConditionalOnBooleanProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.davidparry.factory.adapter.messages.IntakePoller;
import com.davidparry.factory.backend.BackendComponent;
import com.davidparry.factory.backend.ConditionalOnBackend;
import com.davidparry.factory.domain.agent.Sleeper;
import com.davidparry.factory.domain.memory.MemoryStore;
import com.davidparry.factory.domain.run.IntakePump;
import com.davidparry.factory.domain.run.SeenDeliveries;

/**
 * What the intake endpoints need when {@code factory.intake.enabled} is true: the deliveries they
 * have taken, kept on the board store so instances that share it share them, and, when messages stay
 * in this process, a poller that drains the queue the endpoints fill. Any other messages backend
 * already has its poller.
 */
@Configuration(proxyBeanMethods = false)
@ConditionalOnBooleanProperty("factory.intake.enabled")
public class IntakeConfig {

    @Bean
    SeenDeliveries seenDeliveries(MemoryStore memory) {
        return new SeenDeliveries(memory);
    }

    @Bean
    @ConditionalOnBackend(component = BackendComponent.MESSAGES, value = "local")
    IntakePoller localIntakePoller(IntakePump pump, Sleeper sleeper) {
        return new IntakePoller(pump, sleeper);
    }
}
