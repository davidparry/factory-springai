package com.davidparry.factory.intake;

import org.springframework.boot.autoconfigure.condition.ConditionalOnBooleanProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.davidparry.factory.adapter.messages.IntakePoller;
import com.davidparry.factory.backend.BackendComponent;
import com.davidparry.factory.backend.ConditionalOnBackend;
import com.davidparry.factory.domain.agent.Sleeper;
import com.davidparry.factory.domain.memory.MemoryCodec;
import com.davidparry.factory.domain.memory.MemoryStore;
import com.davidparry.factory.domain.run.IntakeInbox;
import com.davidparry.factory.domain.run.IntakePump;
import com.davidparry.factory.domain.run.PassLocks;

/**
 * The HTTP inbox and its recovery poller run when {@code factory.intake.enabled} is true, independent
 * of the messages backend. Local broker intake keeps its own poller when the endpoints are enabled;
 * nonlocal broker intake already has a poller.
 */
@Configuration(proxyBeanMethods = false)
@ConditionalOnBooleanProperty("factory.intake.enabled")
public class IntakeConfig {

    @Bean
    IntakeInbox intakeInbox(MemoryStore memory, MemoryCodec codec, IntakePump pump, PassLocks locks) {
        return new IntakeInbox(memory, codec, pump, locks);
    }

    @Bean
    IntakePoller httpIntakePoller(IntakeInbox inbox, Sleeper sleeper) {
        return new IntakePoller("http-intake", inbox::drain, sleeper);
    }

    @Bean
    @ConditionalOnBackend(component = BackendComponent.MESSAGES, value = "local")
    IntakePoller localIntakePoller(IntakePump pump, Sleeper sleeper) {
        return new IntakePoller(pump, sleeper);
    }
}
