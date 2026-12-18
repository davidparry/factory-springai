package com.davidparry.factory.specmcp.features;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermission;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.davidparry.factory.specmcp.catalog.SpecException;
import com.davidparry.factory.specmcp.rules.Validator;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ProjectFeaturesTest {

    private static final String PAY = "Feature: Pay\n  @REQ-001\n  Scenario: By card\n    Given a cart\n";

    @TempDir
    Path dir;

    Path root;

    ProjectFeatures features;

    @BeforeEach
    void project() throws IOException {
        this.root = Files.createDirectories(this.dir.resolve("project")).toRealPath();
        this.features = new ProjectFeatures(this.root);
    }

    private Path write(String path, String content) throws IOException {
        Path file = this.root.resolve(path);
        Files.createDirectories(file.getParent());
        return Files.writeString(file, content);
    }

    @Test
    void everyFeatureFileOutsideBuildOutputAndHiddenDirectoriesIsListedInPathOrder() throws IOException {
        write("features/pay.feature", PAY);
        write("features/a/refund.feature", "Feature: Refund\n");
        write("features-old/ship.feature", "Feature: Ship\n");
        write("target/copied.feature", PAY);
        write(".hidden/secret.feature", PAY);
        write("features/notes.txt", "not a feature");
        Files.createSymbolicLink(this.root.resolve("features/linked.feature"), this.root.resolve("features/pay.feature"));
        assertThat(this.features.list()).containsExactly(new FeatureSummary("features/a/refund.feature", "Refund", 0),
                new FeatureSummary("features/pay.feature", "Pay", 1), new FeatureSummary("features-old/ship.feature", "Ship", 0));
    }

    @Test
    void aDirectoryThatCannotBeListedHoldsNoFeatures() throws IOException {
        write("features/pay.feature", PAY);
        Path locked = Files.createDirectories(this.root.resolve("locked"));
        Files.setPosixFilePermissions(locked, Set.of());
        try {
            assertThat(this.features.list()).extracting(FeatureSummary::path).containsExactly("features/pay.feature");
        }
        finally {
            Files.setPosixFilePermissions(locked, Set.of(PosixFilePermission.OWNER_READ, PosixFilePermission.OWNER_WRITE,
                    PosixFilePermission.OWNER_EXECUTE));
        }
    }

    @Test
    void aFileThatCannotBeReadFailsTheListAndTheRead() throws IOException {
        Files.write(write("features/broken.feature", ""), new byte[] { (byte) 0xC3, (byte) 0x28 });
        assertThatThrownBy(this.features::list).isInstanceOf(SpecException.class)
            .hasMessage("features/broken.feature: not readable - stream did not contain valid UTF-8");
        assertThatThrownBy(() -> this.features.read("features/broken.feature"))
            .hasMessage("features/broken.feature: not readable - stream did not contain valid UTF-8");
    }

    @Test
    void onlyAFileInsideTheProjectCanBeRead() throws IOException {
        write("features/pay.feature", PAY);
        assertThat(this.features.read("features/../features/pay.feature").name()).isEqualTo("Pay");
        assertThatThrownBy(() -> this.features.read("features")).isInstanceOf(SpecException.class)
            .hasMessage("features: no such feature file. Call feature list to see valid paths.");
        assertThatThrownBy(() -> this.features.read("../outside.feature"))
            .hasMessage("../outside.feature: no such feature file. Call feature list to see valid paths.");
    }

    @Test
    void thePathsListUnparsedAndTheStepsOfOneFileReadAsCucumberRunsThem() throws IOException {
        write("features/pay.feature", PAY);
        write("features/bad.feature", "not a feature\n");
        Files.write(write("features/broken.feature", ""), new byte[] { (byte) 0xC3, (byte) 0x28 });
        assertThat(this.features.paths()).containsExactly("features/bad.feature", "features/broken.feature",
                "features/pay.feature");
        assertThat(this.features.pickleSteps("features/pay.feature"))
            .containsExactly(new Gherkin.PickleStep("By card", "a cart"));
        assertThatThrownBy(() -> this.features.pickleSteps("features/bad.feature")).isInstanceOf(SpecException.class)
            .hasMessageStartingWith("features/bad.feature: not valid Gherkin - ");
        assertThatThrownBy(() -> this.features.pickleSteps("features/broken.feature"))
            .hasMessage("features/broken.feature: not readable - stream did not contain valid UTF-8");
        assertThatThrownBy(() -> this.features.pickleSteps("features/gone.feature"))
            .hasMessage("features/gone.feature: no such feature file. Call feature list to see valid paths.");
    }

    @Test
    void aTagCountsWhenTheParserFindsItOrForValidationAnywhereInTheText() throws IOException {
        write("features/pay.feature", PAY);
        write("features/bad.feature", "@REQ-002\nnot a feature\n");
        Files.createDirectories(this.root.resolve("features/folder.feature"));
        assertThat(this.features.hasTag("features/pay.feature", "@REQ-001")).isTrue();
        assertThat(this.features.hasTag("features/pay.feature", "@REQ-009")).isFalse();
        assertThat(this.features.hasTag("features/bad.feature", "@REQ-002")).isFalse();
        Validator.FeatureFiles textual = this.features.textual();
        assertThat(textual.exists("features/bad.feature")).isTrue();
        assertThat(textual.hasTag("features/bad.feature", "@REQ-002")).isTrue();
        assertThat(textual.hasTag("features/folder.feature", "@REQ-002")).isFalse();
        assertThat(textual.hasTag("../outside.feature", "@REQ-002")).isFalse();
    }
}
