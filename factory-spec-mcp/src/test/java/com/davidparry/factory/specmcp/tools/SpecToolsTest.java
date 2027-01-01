package com.davidparry.factory.specmcp.tools;

import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.davidparry.factory.specmcp.catalog.Acceptance;
import com.davidparry.factory.specmcp.catalog.Decomposition;
import com.davidparry.factory.specmcp.catalog.Requirement;

import io.modelcontextprotocol.spec.McpSchema.Tool;

import static com.davidparry.factory.specmcp.tools.Project.actionable;
import static com.davidparry.factory.specmcp.tools.Project.ask;
import static com.davidparry.factory.specmcp.tools.Project.bare;
import static com.davidparry.factory.specmcp.tools.Project.child;
import static com.davidparry.factory.specmcp.tools.Project.question;
import static org.assertj.core.api.Assertions.assertThat;

class SpecToolsTest {

    @TempDir
    Path dir;

    Project project;

    @BeforeEach
    void project() {
        this.project = new Project(this.dir);
    }

    @Test
    void theCatalogToolsKeepTheRecordedOrderAndTheProjectToolsFollow() {
        assertThat(SpecTools.definitions()).extracting(Tool::name).containsExactly("list_requirements", "get_requirement",
                "feature_list", "feature_read", "validate_spec", "refine_requirement", "requirement_create",
                "requirement_reword", "requirement_update", "requirement_delete", "requirement_decide",
                "requirement_mark_implemented", "include_add", "project_root", "get_tdd_state", "project_inspect",
                "step_definitions_find", "test_setup_apply", "feature_create", "scenario_add", "scenario_update",
                "scenario_delete", "test_source_write", "stub_write", "run_tests", "source_outline", "source_read",
                "stub_methods_add", "security_inspect");
        assertThat(this.project.tools.specifications()).hasSize(29);
        assertThat(new SpecTools(this.project.root).specifications()).hasSize(29);
    }

    @Test
    void anUnknownToolOrAMalformedCallIsRefusedAsAResult() {
        this.project.catalog(actionable("REQ-001", "Pay by card"));
        assertThat(this.project.refused("nope", Map.of())).isEqualTo("No tool named nope.");
        assertThat(this.project.refused("get_requirement", null)).isEqualTo("missing field `id`");
        assertThat(this.project.refused("get_requirement", Map.of("id", 5)))
            .startsWith("The get_requirement tool failed: java.lang.ClassCastException");
        Map<String, Object> nulls = new HashMap<>();
        nulls.put("id", "REQ-001");
        nulls.put("title", null);
        assertThat(this.project.ok("requirement_reword", nulls)).containsEntry("title", "Pay by card");
    }

    @Test
    void aReadyAskTellsHowToDeliverItAndAnOpenOneWhatIsOpen() {
        Requirement ready = ask("ASK-001", Decomposition.Mode.AUTOMATIC, "REQ-001");
        ready.decomposition.state = Decomposition.State.COMPLETE;
        Requirement open = ask("ASK-002", Decomposition.Mode.AUTOMATIC);
        open.proposals = List.of(bare(1, "Refund the card"));
        open.questions = List.of(question(1, "Which cards?", true), question(2, "Refunds?", false));
        open.questions.get(1).answer = "No";
        this.project.catalog(ready, child("REQ-001", "Pay by card", "ASK-001", Acceptance.By.AUTOMATIC), open);
        Map<String, Object> readyAsk = this.project.ok("get_requirement", Map.of("id", "ASK-001"));
        assertThat(readyAsk).containsEntry("ready", true).doesNotContainKeys("reasons", "pending", "openQuestions")
            .containsEntry("workflowHint", "This ask is ready: deliver its derived requirements (REQ-001) one by one, "
                    + "each through its own scenario. spec deliver marks the ask implemented once the last of them lands; "
                    + "spec mark-implemented does the same by hand.");
        Map<String, Object> openAsk = this.project.ok("get_requirement", Map.of("id", "ASK-002"));
        assertThat(openAsk).containsEntry("ready", false).containsEntry("pending", List.of(1))
            .containsEntry("openQuestions", List.of("1: Which cards?"));
        assertThat(this.project.ok("get_requirement", Map.of("id", "REQ-001"))).containsEntry("acceptedBy", "automatic")
            .containsEntry("parent", "ASK-001").doesNotContainKey("ready");
    }

    @Test
    void validationReportsAnUnreadableCatalogAsItsOneIssue() {
        assertThat(this.project.ok("validate_spec", Map.of())).containsEntry("valid", false)
            .containsEntry("issues", List.of("spec: requirements.json is not readable - No such file or directory (os error 2)"));
    }

    @Test
    void aStructuralIssueIsRepairedInTheFileAndTheRestByRewording() {
        this.project.catalog(actionable("REQ-001", "Pay by card"), actionable("REQ-001", "Pay by card"));
        Map<String, Object> structural = this.project.ok("validate_spec", Map.of());
        assertThat((String) structural.get("nextStep")).startsWith("A duplicate id is catalog structure")
            .endsWith("Validate again once the file is fixed.");
        Requirement untitled = actionable("REQ-002", "");
        this.project.catalog(actionable("REQ-001", "Pay by card"), actionable("REQ-001", "Pay by card"), untitled);
        assertThat((String) this.project.ok("validate_spec", Map.of()).get("nextStep"))
            .endsWith("Call requirement_reword for the remaining wording issues - never edit the requirements file by hand for those.");
    }

    @Test
    void anUnknownIdIsRefusedWithWhereToFindTheValidOnes() {
        this.project.catalog(actionable("REQ-001", "Pay by card"));
        assertThat(this.project.refused("refine_requirement", Map.of("id", "REQ-404")))
            .isEqualTo("No requirement with id 'REQ-404'. Call list_requirements to see valid ids.");
        assertThat(this.project.refused("requirement_update", Map.of("id", "REQ-404", "title", "x")))
            .isEqualTo("No requirement with id 'REQ-404'. Call list_requirements to see valid ids.");
    }

    @Test
    void relativeIncludesWalkUpAndDownBetweenCatalogDirectories() {
        assertThat(SpecWrites.relativeTo("", "payments.json")).isEqualTo("payments.json");
        assertThat(SpecWrites.relativeTo("teams", "payments.json")).isEqualTo("../payments.json");
        assertThat(SpecWrites.relativeTo("teams", "teams/cards/visa.json")).isEqualTo("cards/visa.json");
        assertThat(SpecWrites.relativeTo("teams/cards", "teams")).isEqualTo("..");
    }
}
