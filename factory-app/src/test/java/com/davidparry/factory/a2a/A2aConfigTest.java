package com.davidparry.factory.a2a;

import java.time.Clock;
import java.util.Properties;

import org.junit.jupiter.api.Test;
import org.springframework.boot.info.BuildProperties;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import tools.jackson.databind.json.JsonMapper;

import com.davidparry.factory.adapter.memory.InMemoryMemoryStore;
import com.davidparry.factory.adapter.memory.JsonMemoryCodec;
import com.davidparry.factory.adapter.messages.InMemoryRunIntake;
import com.davidparry.factory.domain.memory.MemoryCodec;
import com.davidparry.factory.domain.memory.MemoryStore;
import com.davidparry.factory.domain.run.IntakePump;

import static org.assertj.core.api.Assertions.assertThat;

/** The server is off unless enabled, and its card names the build and asks for the run token once one is set. */
class A2aConfigTest {

    private final MemoryStore memory = new InMemoryMemoryStore(Clock.systemUTC());

    private final ApplicationContextRunner runner = new ApplicationContextRunner()
        .withUserConfiguration(A2aConfig.class, A2aController.class)
        .withBean(MemoryStore.class, () -> this.memory)
        .withBean(MemoryCodec.class, () -> new JsonMemoryCodec(JsonMapper.builder().build()))
        .withBean(JsonMapper.class, () -> JsonMapper.builder().build())
        .withBean(IntakePump.class, () -> new IntakePump(new InMemoryRunIntake(), this.memory, request -> {
            throw new IllegalStateException("no run is driven here");
        }));

    @Test
    void theServerIsOffUnlessEnabled() {
        this.runner.run(context -> assertThat(context).doesNotHaveBean(A2aServer.class)
            .doesNotHaveBean(A2aController.class));
    }

    @Test
    void anEnabledServerNamesTheBuildAndAsksForTheRunToken() {
        Properties build = new Properties();
        build.setProperty("version", "1.2.3");
        this.runner.withBean(BuildProperties.class, () -> new BuildProperties(build))
            .withPropertyValues("factory.a2a.enabled=true", "factory.runs.token=secret")
            .run(context -> {
                assertThat(context).hasSingleBean(A2aController.class);
                String card = context.getBean(A2aServer.class).card("https://factory.example.test/a2a");
                assertThat(card).contains("\"version\":\"1.2.3\"").contains("runToken")
                    .contains("https://factory.example.test/a2a");
            });
    }

    @Test
    void anEnabledServerWithoutBuildInfoOrTokenIsAnOpenUnreleasedOne() {
        this.runner.withPropertyValues("factory.a2a.enabled=true", "factory.a2a.url=https://factory.example.test/a2a")
            .run(context -> {
                String card = context.getBean(A2aServer.class).card("https://factory.example.test/a2a");
                assertThat(card).contains("\"version\":\"unreleased\"").doesNotContain("runToken");
            });
    }
}
