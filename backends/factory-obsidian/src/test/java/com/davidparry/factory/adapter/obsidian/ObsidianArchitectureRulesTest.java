package com.davidparry.factory.adapter.obsidian;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import org.junit.jupiter.api.Test;

import com.davidparry.factory.adapter.obsidian.fixture.LogsANote;
import com.davidparry.factory.adapter.obsidian.fixture.ParsesYamlBesideTheCodec;
import com.davidparry.factory.adapter.obsidian.fixture.WritesBesideTheVault;

import static org.assertj.core.api.Assertions.assertThat;

class ObsidianArchitectureRulesTest {

    @Test
    void writingANoteBesideTheVaultIsRefused() {
        JavaClasses module = new ClassFileImporter().importClasses(WritesBesideTheVault.class);

        assertThat(ObsidianArchitectureTest.onlyTheVaultChangesTheVault.evaluate(module).getFailureReport().getDetails())
            .singleElement()
            .satisfies(detail -> assertThat(detail).contains(WritesBesideTheVault.class.getName())
                .contains("java.nio.file.Files.writeString("));
    }

    @Test
    void readingYamlBesideTheCodecIsRefused() {
        JavaClasses module = new ClassFileImporter().importClasses(ParsesYamlBesideTheCodec.class);

        assertThat(ObsidianArchitectureTest.onlyTheNotesCodecUsesYaml.evaluate(module).getFailureReport().getDetails())
            .isNotEmpty()
            .allSatisfy(detail -> assertThat(detail).contains(ParsesYamlBesideTheCodec.class.getName())
                .contains("tools.jackson.dataformat.yaml"));
    }

    @Test
    void aCodecThatLogsIsRefused() {
        JavaClasses codec = new ClassFileImporter().importClasses(LogsANote.class);

        assertThat(ObsidianArchitectureTest.touchesNeitherDiskNorLogs(LogsANote.class).evaluate(codec)
            .getFailureReport().getDetails())
            .isNotEmpty()
            .allSatisfy(detail -> assertThat(detail).contains(LogsANote.class.getName()).contains("org.slf4j"));
    }

    @Test
    void aCodecThatReachesTheDiskIsRefused() {
        JavaClasses codec = new ClassFileImporter().importClasses(WritesBesideTheVault.class);

        assertThat(ObsidianArchitectureTest.touchesNeitherDiskNorLogs(WritesBesideTheVault.class).evaluate(codec)
            .getFailureReport().getDetails())
            .isNotEmpty()
            .allSatisfy(detail -> assertThat(detail).contains(WritesBesideTheVault.class.getName())
                .contains("java.nio.file"));
    }
}
