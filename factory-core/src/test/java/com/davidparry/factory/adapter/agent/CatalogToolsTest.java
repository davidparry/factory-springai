package com.davidparry.factory.adapter.agent;

import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class CatalogToolsTest {

    @Test
    void theToolsWriteTheCatalogAndReportAFileThatCannotBeReadOrWritten() throws Exception {
        Path checkout = Files.createTempDirectory("catalog-tools").resolve("petstore-factory");
        Files.createDirectories(checkout);
        CatalogTools tools = new CatalogTools(checkout);

        assertThat(tools.listRequirements()).isEqualTo("The catalog has no requirements.");
        assertThat(checkout.resolve("requirements").resolve("requirements.json")).doesNotExist();
        assertThat(tools.requirementAsk("Refunds are audited.")).contains("ASK-001 recorded.");
        assertThat(tools.validateSpec()).isEqualTo("valid");
        assertThat(tools.requirementCreate("Refunds",
                "As an auditor, I want the refund recorded, so that the ledger stays correct.",
                "Given a refund, when it is audited, then the result is 1\nGiven an empty refund, when it is audited, then it is refused"))
                        .contains("REQ-001 recorded.").contains("clean");
        assertThat(tools.refineRequirement("REQ-001")).isEqualTo("clean");
        assertThat(tools.requirementReword("REQ-001", "Audited refunds", "", "")).contains("REQ-001 reworded.");
        assertThat(tools.requirementDecide()).isEqualTo("ASK-001 is ready.");
        assertThat(tools.listRequirements()).contains("REQ-001 requirement pending Audited refunds");

        Path unreadable = Files.createTempDirectory("catalog-bad").resolve("widget");
        Files.createDirectories(unreadable.resolve("requirements"));
        Files.writeString(unreadable.resolve("requirements").resolve("requirements.json"), "[]");
        CatalogTools broken = new CatalogTools(unreadable);
        assertThat(broken.requirementAsk("Refunds are audited.")).contains("could not be read");

        Path blocked = Files.createTempDirectory("catalog-blocked").resolve("widget");
        Files.createDirectories(blocked.resolve("requirements"));
        Files.createDirectory(blocked.resolve("requirements").resolve("requirements.json"));
        CatalogTools directory = new CatalogTools(blocked);
        assertThat(directory.requirementAsk("Refunds are audited.")).contains("could not be written");
    }
}
