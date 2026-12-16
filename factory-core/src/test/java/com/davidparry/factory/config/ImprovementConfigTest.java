package com.davidparry.factory.config;

import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.domain.improvement.FileEdit;

import static org.assertj.core.api.Assertions.assertThat;

class ImprovementConfigTest {

    private static final List<FileEdit> EDITS = List.of(new FileEdit(
            "factory-core/src/main/java/com/davidparry/factory/domain/improvement/FileEdit.java",
            "package com.davidparry.factory.domain.improvement;\n"));

    @Test
    void aWorkspaceInsideTheRepositoryAndAnEmptyOrMissingOneAllReadTheRepository() {
        ImprovementProperties properties = new ImprovementProperties();

        assertThat(new ImprovementConfig().localChanges(properties).preview(EDITS))
                .contains("-public record FileEdit(String path, String content) {");
        properties.getGit().setWorkspace(null);
        assertThat(new ImprovementConfig().localChanges(properties).preview(EDITS))
                .contains("-public record FileEdit(String path, String content) {");
        properties.getGit().setWorkspace(Path.of("src").toAbsolutePath().toString());
        assertThat(new ImprovementConfig().localChanges(properties).preview(EDITS))
                .contains("-public record FileEdit(String path, String content) {");
    }
}
