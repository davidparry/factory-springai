package com.davidparry.factory.specmcp.tools;

import java.nio.file.Path;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.davidparry.factory.specmcp.catalog.Acceptance;
import com.davidparry.factory.specmcp.catalog.Decomposition;
import com.davidparry.factory.specmcp.catalog.Requirement;

import static com.davidparry.factory.specmcp.tools.Project.actionable;
import static com.davidparry.factory.specmcp.tools.Project.ask;
import static com.davidparry.factory.specmcp.tools.Project.child;
import static org.assertj.core.api.Assertions.assertThat;

class SpecMarkTest {

    @TempDir
    Path dir;

    Project project;

    @BeforeEach
    void project() {
        this.project = new Project(this.dir);
    }

    private void phase(String phase) {
        this.project.text(".spec/state.json", """
                {"instructions": "", "currentSession": "s1", "sessions": {"s1": {"entries": [{"phase": "%s"}]}}}
                """.formatted(phase));
    }

    private Map<String, Object> mark(String id) {
        return this.project.ok("requirement_mark_implemented", Map.of("id", id));
    }

    private String refused(String id) {
        return this.project.refused("requirement_mark_implemented", Map.of("id", id));
    }

    @Test
    void onlyAGreenRunAllowsItAndARefusalWritesNothing() {
        this.project.catalog(actionable("REQ-001", "Pay by card"));
        String before = this.project.read("requirements/requirements.json");
        assertThat(refused("REQ-001")).isEqualTo("Requirements are only marked implemented on GREEN (current phase: "
                + "START). Run the tests and make them pass first.");
        phase("RED");
        assertThat(refused("REQ-001")).isEqualTo("Requirements are only marked implemented on GREEN (current phase: "
                + "RED). Run the tests and make them pass first.");
        assertThat(this.project.read("requirements/requirements.json")).isEqualTo(before);
    }

    @Test
    void anUnknownIdIsRefusedWithTheToolThatListsThem() {
        phase("GREEN");
        this.project.catalog(actionable("REQ-001", "Pay by card"));
        assertThat(refused("REQ-404")).isEqualTo("No requirement with id 'REQ-404'. Call list_requirements to see valid ids.");
    }

    @Test
    void aRequirementNeedsATaggedScenarioAndNamesTheFirstFileCarryingIt() {
        phase("GREEN");
        this.project.catalog(actionable("REQ-001", "Pay by card"));
        assertThat(refused("REQ-001")).isEqualTo("No scenario is tagged @REQ-001 - implemented requirements need an "
                + "executable scenario. Add one with spec scenario add, then mark REQ-001 implemented.");
        this.project.text("features/a.feature", "Feature: A\n  Scenario: Other\n    Given a\n")
            .text("features/b.feature", "Feature: B\n  @REQ-001\n  Scenario: Pay\n    Given a\n")
            .text("features/c.feature", "@REQ-001\nFeature: C\n  Scenario: Pay\n    Given a\n");
        Map<String, Object> reply = mark("REQ-001");
        assertThat(reply).containsExactly(Map.entry("id", "REQ-001"), Map.entry("status", "implemented"),
                Map.entry("written", true), Map.entry("nextStep", "Run validate - it checks the @REQ-001 scenario exists."));
        Requirement marked = this.project.requirement("REQ-001");
        assertThat(marked.status).isEqualTo("implemented");
        assertThat(marked.featureFile).isEqualTo("features/b.feature");
    }

    @Test
    void anAskWaitsUntilItIsReadyAndEveryRequirementItDerivesIsDelivered() {
        phase("GREEN");
        Requirement child = child("REQ-001", "Pay by card", "ASK-001", Acceptance.By.AUTOMATIC);
        Requirement ask = ask("ASK-001", Decomposition.Mode.AUTOMATIC, "REQ-001");
        this.project.catalog(ask, child);
        assertThat(refused("ASK-001")).isEqualTo("ASK-001 is not ready for implementation (the decomposition is still "
                + "open), so it cannot be implemented.");
        ask.decomposition.state = Decomposition.State.COMPLETE;
        this.project.catalog(ask, child);
        assertThat(refused("ASK-001")).isEqualTo("ASK-001 is implemented when every derived requirement is, and "
                + "REQ-001 is still pending. Deliver it first (spec deliver REQ-001).");
        child.status = "implemented";
        this.project.catalog(ask, child);
        assertThat(mark("ASK-001")).containsExactly(Map.entry("id", "ASK-001"), Map.entry("status", "implemented"),
                Map.entry("written", true),
                Map.entry("nextStep", "Run validate - it checks every requirement derived from ASK-001 is implemented."));
        assertThat(this.project.requirement("ASK-001").status).isEqualTo("implemented");
    }
}
