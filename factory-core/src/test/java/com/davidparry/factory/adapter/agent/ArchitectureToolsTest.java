package com.davidparry.factory.adapter.agent;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.annotation.Tool;

import com.davidparry.factory.adapter.memory.InMemoryMemoryStore;
import com.davidparry.factory.adapter.readiness.ArchitectureMemory;
import com.davidparry.factory.adapter.readiness.SpecMemory;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.testsupport.JsonFixtures;

import static org.assertj.core.api.Assertions.assertThat;

class ArchitectureToolsTest {

    private static final WorkId WORK = new WorkId("tool-work");

    private static final String URL = "https://github.com/acme/widget";

    @Test
    void theToolReadsOneAreaOfTheCheckoutAndRefusesACallWithoutItsWork() throws Exception {
        Path sandbox = Files.createTempDirectory("architecture-tool");
        Path checkout = sandbox.resolve(WORK.value()).resolve("widget");
        Files.createDirectories(checkout);
        Files.writeString(checkout.resolve("Bill.java"), "public record Bill(String id) {}");
        ArchitectureTools tools = new ArchitectureTools(
                new CheckoutSessions(java.util.List.of(), sandbox.toString(), SpecMemory.none(), null, ArchitectureMemory.none()),
                new InMemoryMemoryStore(Clock.systemUTC()), JsonFixtures.codec());
        Tool declared = ArchitectureTools.class
                .getMethod("architecture_area", String.class, String.class, ToolContext.class).getAnnotation(Tool.class);

        assertThat(ArchitectureTools.ID.value()).isEqualTo("architecture-area");
        assertThat(declared.name()).isEqualTo("architecture_area");
        assertThat(tools.architecture_area(URL, "root", null)).isEqualTo("The architecture is not available to this call.");
        assertThat(tools.architecture_area(URL, "root", new ToolContext(Map.of()))).contains("not available");
        assertThat(tools.architecture_area(URL, "root", new ToolContext(Map.of(BoardTools.WORK_KEY, WORK))))
                .contains("not available");
        assertThat(tools.architecture_area("not a url", "root", context())).contains("not a repository");
        assertThat(tools.architecture_area(null, "root", context())).contains("not a repository");
        assertThat(tools.architecture_area(URL, "root", context())).contains("Bill");
        assertThat(tools.architecture_area(URL, null, context())).contains("There is no area");
    }

    private static ToolContext context() {
        return new ToolContext(Map.of(BoardTools.WORK_KEY, WORK.value()));
    }
}
