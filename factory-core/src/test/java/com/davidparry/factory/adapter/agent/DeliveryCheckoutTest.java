package com.davidparry.factory.adapter.agent;

import java.io.IOException;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import com.davidparry.factory.domain.agent.StepFailureException;
import com.davidparry.factory.domain.testing.ProjectFacts;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DeliveryCheckoutTest {

    @TempDir
    private Path sandbox;

    @Test
    void refusesAFileInPlaceOfTheSessionDirectory() throws IOException {
        Files.writeString(this.sandbox.resolve("session"), "not a directory");

        assertThatThrownBy(() -> DeliveryCheckout.root(this.sandbox, "session", "checkout"))
                .isInstanceOf(StepFailureException.class).hasMessageContaining("not a real directory");
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"../Cart.java", "src/Cart\u007f.java"})
    void refusesPathsWithNoValueAnEscapingParentOrAControlCharacter(String path) {
        assertThatThrownBy(() -> DeliveryCheckout.relative(path))
                .isInstanceOf(StepFailureException.class).hasMessageContaining("canonical relative path");
    }

    @Test
    void refusesGeneratedOutputEvenIfItMatchesAnInspectedProductionRoot() {
        ProjectFacts.Unit unit = unit(".", "pom.xml", new ProjectFacts.Layout(
                List.of("target/generated-sources"), List.of(), List.of(), "", ""));

        assertThatThrownBy(() -> DeliveryCheckout.production(checkout(unit), new ProjectFacts.Target("shop", unit),
                "target/generated-sources/Generated.java"))
                .isInstanceOf(StepFailureException.class).hasMessageContaining("production roots");
    }

    @ParameterizedTest
    @ValueSource(strings = {"sources/tests/Cart.java", "sources/test-data/Cart.java", "sources/features/Cart.java"})
    void refusesProductionPathsThatOverlapAnotherUnitsTestInputs(String path) {
        ProjectFacts.Unit production = unit(".", "pom.xml",
                new ProjectFacts.Layout(List.of("sources"), List.of(), List.of(), "", ""));
        ProjectFacts.Unit checks = unit("checks", "checks/pom.xml", new ProjectFacts.Layout(List.of(),
                List.of("sources/tests"), List.of("sources/test-data"), "sources/features", ""));

        assertThatThrownBy(() -> DeliveryCheckout.production(checkout(production, checks),
                new ProjectFacts.Target("shop", production), path))
                .isInstanceOf(StepFailureException.class).hasMessageContaining("production roots");
    }

    @Test
    void aJavaSuffixedRootIsADirectoryNotAnEditableSource() {
        String root = "sources/Production.java";
        ProjectFacts.Unit unit = unit(".", "pom.xml",
                new ProjectFacts.Layout(List.of(root), List.of(), List.of(), "", ""));
        ProjectFacts.Checkout checkout = checkout(unit);
        ProjectFacts.Target target = new ProjectFacts.Target("shop", unit);

        assertThatThrownBy(() -> DeliveryCheckout.production(checkout, target, root))
                .isInstanceOf(StepFailureException.class).hasMessageContaining("production roots");
        assertThat(DeliveryCheckout.production(checkout, target, root + "/Cart.java"))
                .isEqualTo(Path.of(root, "Cart.java"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"checkout/sub/../Cart.java", "outside/Cart.java", "checkout"})
    void refusesNonNormalizedOutsideAndCheckoutRootPathsBeforeTraversingParents(String path) {
        Path root = this.sandbox.resolve("checkout");

        assertThatThrownBy(() -> DeliveryCheckout.checkParents(root, this.sandbox.resolve(path)))
                .isInstanceOf(IOException.class).hasMessage("path escapes the checkout");
    }

    @Test
    void refusesAnAbsoluteFileWhoseRealPathDiffersFromItsSpelling() throws IOException {
        Path actual = Files.createDirectory(this.sandbox.resolve("actual"));
        Path checkout = Files.createDirectory(actual.resolve("checkout"));
        Files.writeString(checkout.resolve("Cart.java"), "class Cart {}");
        Path alias = Files.createSymbolicLink(this.sandbox.resolve("alias"), actual).resolve("checkout");
        Path path = Path.of("Cart.java");

        assertThat(DeliveryCheckout.checkedFile(alias, path)).isEqualTo(alias.resolve(path));
        assertThatThrownBy(() -> DeliveryCheckout.checkedFile(alias, alias.resolve(path)))
                .isInstanceOf(StepFailureException.class).hasMessageContaining("canonical regular file");
    }

    @Test
    void replacesAFileOnAFileSystemWithoutPosixPermissions() throws IOException {
        try (var archive = FileSystems.newFileSystem(this.sandbox.resolve("checkout.zip"), Map.of("create", "true"))) {
            Path root = archive.getPath("/");
            Path file = Files.writeString(root.resolve("Cart.java"), "class OldCart {}");

            DeliveryCheckout.replace(root, root.relativize(file), "class Cart {}");

            assertThat(Files.readString(file)).isEqualTo("class Cart {}");
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"output-link", ".DS_Store"})
    void refusesALinkToExcludedOutputInsideTheCheckout(String link) throws IOException {
        Path root = this.sandbox.toRealPath();
        Path output = Files.createDirectory(root.resolve("target"));
        Files.writeString(output.resolve("generated.txt"), "generated");
        Files.createSymbolicLink(root.resolve(link), Path.of("target", "generated.txt"));
        ProjectFacts facts = new ProjectFacts(List.of(checkout()));

        assertThatThrownBy(() -> DeliveryCheckout.fingerprint(Map.of("shop", root), facts))
                .isInstanceOf(StepFailureException.class).hasMessageContaining("links outside the working inputs");
    }

    @Test
    void refusesALinkThatWouldReadExcludedFinderMetadata() throws IOException {
        Path root = this.sandbox.toRealPath();
        Files.writeString(root.resolve(".DS_Store"), "Finder state");
        Files.createSymbolicLink(root.resolve("metadata-link"), Path.of(".DS_Store"));
        ProjectFacts facts = new ProjectFacts(List.of(checkout()));

        assertThatThrownBy(() -> DeliveryCheckout.fingerprint(Map.of("shop", root), facts))
                .isInstanceOf(StepFailureException.class).hasMessageContaining("links outside the working inputs");
    }

    @Test
    void creatingAndUpdatingFinderMetadataDoesNotInvalidateTheSnapshot() throws IOException {
        Path root = this.sandbox.toRealPath();
        Path source = Files.createDirectories(root.resolve("src"));
        Files.writeString(source.resolve("Cart.java"), "class Cart {}");
        Map<String, Path> roots = Map.of("shop", root);
        ProjectFacts facts = new ProjectFacts(List.of(checkout()));
        String before = DeliveryCheckout.fingerprint(roots, facts);

        Path metadata = Files.writeString(root.resolve(".DS_Store"), "Finder state");
        Path nested = Files.writeString(source.resolve(".DS_Store"), "nested Finder state");
        assertThat(DeliveryCheckout.fingerprint(roots, facts)).isEqualTo(before);

        Files.writeString(metadata, "updated state");
        Files.writeString(nested, "updated nested state");
        assertThat(DeliveryCheckout.fingerprint(roots, facts)).isEqualTo(before);
    }

    @ParameterizedTest
    @ValueSource(strings = {"pom.xml", "src/main/Cart.java", "src/test/CartTest.java",
            ".DS_Store/input.txt", "src/.DS_Store.fixture"})
    void finderMetadataExclusionDoesNotHideOtherInputs(String path) throws IOException {
        Path root = this.sandbox.toRealPath();
        Path input = root.resolve(path);
        Files.createDirectories(input.getParent());
        Files.writeString(input, "before");
        Map<String, Path> roots = Map.of("shop", root);
        ProjectFacts facts = new ProjectFacts(List.of(checkout()));
        String before = DeliveryCheckout.fingerprint(roots, facts);

        Files.writeString(input, "after");

        assertThat(DeliveryCheckout.fingerprint(roots, facts)).isNotEqualTo(before);
    }

    @Test
    @EnabledOnOs({OS.LINUX, OS.MAC})
    void fingerprintSeesExecutableBitChangesEvenWithoutABuildManifest() throws IOException {
        Path root = this.sandbox.toRealPath();
        Path script = Files.writeString(root.resolve("check"), "test task");
        Files.setPosixFilePermissions(script, PosixFilePermissions.fromString("rw-------"));
        Map<String, Path> roots = Map.of("shop", root);
        ProjectFacts.Unit unit = unit(".", "", new ProjectFacts.Layout(List.of(), List.of(), List.of(), "", ""));
        ProjectFacts facts = new ProjectFacts(List.of(checkout(unit)));
        String before = DeliveryCheckout.fingerprint(roots, facts);

        Files.setPosixFilePermissions(script, PosixFilePermissions.fromString("rwx------"));

        assertThat(DeliveryCheckout.fingerprint(roots, facts)).isNotEqualTo(before);
    }

    @Test
    void aLinkToAWorkingInputIsHashed() throws IOException {
        Path root = this.sandbox.toRealPath();
        Path source = Files.createDirectories(root.resolve("src"));
        Files.writeString(source.resolve("Cart.java"), "class Cart {}");
        Files.createSymbolicLink(root.resolve("alias.java"), Path.of("src", "Cart.java"));
        Map<String, Path> roots = Map.of("shop", root);
        ProjectFacts facts = new ProjectFacts(List.of(checkout()));

        assertThat(DeliveryCheckout.fingerprint(roots, facts)).isNotBlank();
    }

    @Test
    void aLinkToAFinderMetadataDirectoryIsHashed() throws IOException {
        Path root = this.sandbox.toRealPath();
        Files.createDirectory(root.resolve(".DS_Store"));
        Files.createSymbolicLink(root.resolve("meta"), Path.of(".DS_Store"));
        ProjectFacts facts = new ProjectFacts(List.of(checkout()));

        assertThat(DeliveryCheckout.fingerprint(Map.of("shop", root), facts)).isNotBlank();
    }

    @Test
    void finderMetadataNeedsAFileName() throws Exception {
        var method = DeliveryCheckout.class.getDeclaredMethod("finderMetadata", Path.class);
        method.setAccessible(true);
        assertThat(method.invoke(null, Path.of("/"))).isEqualTo(false);
        assertThat(method.invoke(null, Path.of(".DS_Store"))).isEqualTo(true);
        assertThat(method.invoke(null, Path.of("Cart.java"))).isEqualTo(false);
    }

    @Test
    void aDirectoryNamedAsADeliveryInputIsRefused() throws IOException {
        Path root = this.sandbox.toRealPath();
        Files.createDirectory(root.resolve("src"));
        ProjectFacts facts = new ProjectFacts(List.of(checkout()));

        assertThat(DeliveryCheckout.fingerprint(Map.of("shop", root), facts)).isNotBlank();
    }

    private static ProjectFacts.Checkout checkout(ProjectFacts.Unit... units) {
        return new ProjectFacts.Checkout("shop", "", "", List.of(units), "");
    }

    private static ProjectFacts.Unit unit(String id, String manifest, ProjectFacts.Layout layout) {
        return new ProjectFacts.Unit(id, "maven", List.of("java"),
                new ProjectFacts.Build(manifest, "mvn", true, List.of()), "", List.of(), List.of(), List.of(), layout,
                List.of(), List.of(), true);
    }
}
