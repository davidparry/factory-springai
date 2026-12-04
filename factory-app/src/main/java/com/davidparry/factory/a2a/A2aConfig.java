package com.davidparry.factory.a2a;

import java.time.Duration;
import java.util.Objects;

import org.springframework.ai.agent.checkpoint.CheckpointStore;
import org.springframework.ai.agent.checkpoint.InMemoryCheckpointStore;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBooleanProperty;
import org.springframework.boot.convert.DurationStyle;
import org.springframework.boot.info.BuildProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;

import com.davidparry.factory.domain.memory.MemoryCodec;
import com.davidparry.factory.domain.memory.MemoryStore;
import com.davidparry.factory.domain.run.IntakePump;

import tools.jackson.databind.json.JsonMapper;

/**
 * Serves the factory as an A2A agent when {@code factory.a2a.enabled} is true. A task's place in its
 * graph is checkpointed in memory, as the SDK keeps its tasks, so both are this instance's alone.
 */
@Configuration(proxyBeanMethods = false)
@ConditionalOnBooleanProperty("factory.a2a.enabled")
public class A2aConfig {

    @Bean
    A2aServer a2aServer(IntakePump intake, MemoryStore memory, MemoryCodec codec, JsonMapper json,
            ObjectProvider<BuildProperties> build, Environment environment) {
        CheckpointStore checkpoints = new InMemoryCheckpointStore();
        String version = build.stream().map(BuildProperties::getVersion).filter(Objects::nonNull).findFirst()
            .orElse("unreleased");
        String url = environment.getProperty("factory.a2a.url", "");
        boolean secured = !environment.getProperty("factory.runs.token", "").isBlank();
        Duration wait = DurationStyle.detectAndParse(environment.getProperty("factory.a2a.wait", "10m"));
        return new A2aServer(WorkAgent.of(intake, memory, codec, json, checkpoints), checkpoints,
                A2aServer.card(version, url.isBlank() ? "/a2a" : url, secured), wait);
    }
}
