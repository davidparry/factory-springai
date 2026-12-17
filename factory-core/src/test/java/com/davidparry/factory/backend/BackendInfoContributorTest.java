package com.davidparry.factory.backend;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.boot.actuate.info.Info;
import org.springframework.mock.env.MockEnvironment;

import static org.assertj.core.api.Assertions.assertThat;

class BackendInfoContributorTest {

    @Test
    void namesThePackagedModulesAndEachComponentsBackend() {
        BackendSelection selection = BackendSelection.from(new MockEnvironment()
            .withProperty("factory.memory.backend", "jdbc")
            .withProperty("factory.memory.events.backends", "kafka"));
        Info.Builder builder = new Info.Builder();

        new BackendInfoContributor(selection, FactoryModules.of(new CoreModule(), TestModule.KAFKA, TestModule.JDBC))
            .contribute(builder);

        assertThat(builder.build().getDetails()).containsEntry("factory", Map.ofEntries(
                Map.entry("modules", List.of("jdbc", "kafka")),
                Map.entry("backends", Map.ofEntries(
                        Map.entry("board", "jdbc"),
                        Map.entry("context", "jdbc"),
                        Map.entry("long-term", "jdbc"),
                        Map.entry("locks", "jdbc"),
                        Map.entry("events", List.of("kafka")),
                        Map.entry("spend", "memory"),
                        Map.entry("messages", "local"),
                        Map.entry("archive", "local"),
                        Map.entry("secrets", "local"),
                        Map.entry("screen", "phrases"),
                        Map.entry("improvement", "memory"),
                        Map.entry("episodes", "memory")))));
    }
}
