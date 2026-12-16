package com.davidparry.factory.domain.readiness;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.domain.readiness.SpecCheckpoint.Point;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SpecCheckpointTest {

    @Test
    void aCatalogFileBecomesNumberedLinesAndACommitOnTheFactoryBranch() throws Exception {
        Path checkout = Files.createTempDirectory("spec-checkout");
        git(checkout, "init");
        Path catalog = checkout.resolve("requirements").resolve("requirements.json");
        Files.createDirectories(catalog.getParent());
        Files.writeString(catalog, """
                {"requirements":[{"type":"ask_requirement","acceptanceCriteria":["Given the ask, when it is checked, then it is refused"]},{"acceptanceCriteria":["AC-1: already written","the name is replaced",""]}]}
                """);

        assertThat(SpecCheckpoint.lines(catalog)).containsExactly("AC-1: already written", "AC-2: the name is replaced");
        assertThat(SpecCheckpoint.lines(checkout.resolve("missing.json"))).isEmpty();

        String hash = SpecCheckpoint.hash(Files.readAllBytes(catalog));
        Point point = SpecCheckpoint.commit(checkout, catalog, "https://github.com/davidparry/petstore-factory",
                "1de6bcdb-0467-41ae-83b3-8edde109bb7c", 1, hash);

        assertThat(point.branch()).isEqualTo("factory/1de6bcdb-0467-41ae-83b3-8edde109bb7c");
        assertThat(point.version()).isEqualTo("1");
        assertThat(point.contentHash()).isEqualTo(hash);
        assertThat(point.commit()).hasSize(40);
        assertThat(SpecCheckpoint.parse(SpecCheckpoint.text(point))).isEqualTo(point);

        Point again = SpecCheckpoint.commit(checkout, catalog, "https://github.com/davidparry/petstore-factory",
                "1de6bcdb-0467-41ae-83b3-8edde109bb7c", 1, hash);
        assertThat(again.commit()).isEqualTo(point.commit());
    }

    @Test
    void onlyTheCriteriaOfRequirementsAddedOrRewordedSinceAreLinedUpAndEachKeepsItsPlaceInTheCatalog()
            throws Exception {
        Path folder = Files.createTempDirectory("spec-lines").resolve("requirements");
        Files.createDirectories(folder.resolve("checkout"));
        Path catalog = folder.resolve("requirements.json");
        Files.writeString(catalog, root("", "Refunds"));
        List<SpecDocument.Entry> before = SpecDocument.load(catalog).entries();

        assertThat(SpecCheckpoint.lines(catalog, before)).as("nothing changed since").isEmpty();

        Files.writeString(folder.resolve("checkout").resolve("card-payment.json"), """
                {"requirements":[
                 {"id":"ASK-002","type":"ask_requirement","title":"Cards are charged","request":"Cards are charged.",
                  "derived":["REQ-002"]},
                 {"id":"REQ-002","title":"Card charge","parent":"ASK-002",
                  "story":"As a shopper, I want my card charged, so that the order is paid.",
                  "acceptanceCriteria":["Given a card, when it is charged, then the result is 1",
                   "Given an empty card, when it is charged, then it is refused"]}]}
                """);
        Files.writeString(catalog, root("\"includes\":[\"checkout/card-payment.json\"],", "Refunds"));

        assertThat(SpecCheckpoint.lines(catalog, before)).containsExactly(
                "AC-3: Given a card, when it is charged, then the result is 1",
                "AC-4: Given an empty card, when it is charged, then it is refused");
        assertThat(SpecCheckpoint.lines(catalog)).containsExactly(
                "AC-1: Given a refund, when it is audited, then the result is 1", "AC-9: a refund is logged",
                "AC-3: Given a card, when it is charged, then the result is 1",
                "AC-4: Given an empty card, when it is charged, then it is refused");

        Files.writeString(catalog, root("\"includes\":[\"checkout/card-payment.json\"],", "Audited refunds"));
        assertThat(SpecCheckpoint.lines(catalog, before)).startsWith(
                "AC-1: Given a refund, when it is audited, then the result is 1", "AC-9: a refund is logged");

        Files.writeString(catalog, "[]");
        assertThatThrownBy(() -> SpecCheckpoint.lines(catalog, before)).isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Could not read");
    }

    @Test
    void aCatalogWithoutIncludesHashesAsItsBytesAndOneWithIncludesHashesEveryFile() throws Exception {
        Path folder = Files.createTempDirectory("spec-hash").resolve("requirements");
        Files.createDirectories(folder);
        Path catalog = folder.resolve("requirements.json");
        Files.writeString(catalog, "{\"requirements\":[]}");

        assertThat(SpecCheckpoint.treeHash(catalog)).isEqualTo(SpecCheckpoint.hash(Files.readAllBytes(catalog)));
        Files.writeString(catalog, "not json");
        assertThat(SpecCheckpoint.treeHash(catalog)).as("a root that cannot be read still has bytes")
                .isEqualTo(SpecCheckpoint.hash(Files.readAllBytes(catalog)));

        Files.writeString(catalog, "{\"includes\":[\"billing.json\"],\"requirements\":[]}");
        Path billing = folder.resolve("billing.json");
        Files.writeString(billing, "{\"requirements\":[]}");
        String tree = SpecCheckpoint.treeHash(catalog);

        assertThat(tree).isNotEqualTo(SpecCheckpoint.hash(Files.readAllBytes(catalog))).hasSize(64);
        Files.writeString(billing, "{\"requirements\":[],\"proposals\":[]}");
        String changed = SpecCheckpoint.treeHash(catalog);
        assertThat(changed).as("an included file changed").isNotEqualTo(tree);
        Files.delete(billing);
        assertThat(SpecCheckpoint.treeHash(catalog)).as("an included file is gone").isNotEqualTo(changed)
                .isNotEqualTo(tree);
        assertThatThrownBy(() -> SpecCheckpoint.treeHash(folder.resolve("missing.json")))
                .isInstanceOf(java.io.IOException.class);
    }

    @Test
    void aCheckoutThatIsNotARepositoryAndARecordMissingAFieldAreRefused() throws Exception {
        Path directory = Files.createTempDirectory("not-a-repo");
        assertThatThrownBy(() -> SpecCheckpoint.commit(directory, directory, "https://github.com/acme/widget", "work",
                1, "abc")).isInstanceOf(IllegalStateException.class);

        assertThatThrownBy(() -> SpecCheckpoint.parse("checkout: /tmp\n")).isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("catalog");

        Path unreadable = Files.createTempFile("catalog", ".json");
        Files.writeString(unreadable, "{}");
        Files.setPosixFilePermissions(unreadable, java.util.Set.of());
        try {
            assertThatThrownBy(() -> SpecCheckpoint.lines(unreadable)).isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("Could not read");
        }
        finally {
            Files.setPosixFilePermissions(unreadable, java.util.Set.of(java.nio.file.attribute.PosixFilePermission.OWNER_READ,
                    java.nio.file.attribute.PosixFilePermission.OWNER_WRITE));
        }
    }

    @Test
    void aCommitTheRepositoryRefusesIsReported() throws Exception {
        Path checkout = Files.createTempDirectory("spec-gpg");
        git(checkout, "init");
        git(checkout, "config", "commit.gpgsign", "true");
        Files.writeString(checkout.resolve("note.txt"), "sign this");
        Path catalog = checkout.resolve("requirements.json");
        Files.writeString(catalog, "{}");

        assertThatThrownBy(() -> SpecCheckpoint.commit(checkout, catalog, "https://github.com/acme/widget", "work", 1,
                "abc")).isInstanceOf(IllegalStateException.class).hasMessageContaining("commit");
    }

    @Test
    void anInterruptedCheckoutIsRefused() throws Exception {
        Path directory = Files.createTempDirectory("interrupted");
        Thread.currentThread().interrupt();
        try {
            assertThatThrownBy(() -> SpecCheckpoint.commit(directory, directory, "https://github.com/acme/widget",
                    "work", 1, "abc")).isInstanceOf(IllegalStateException.class).hasMessageContaining("interrupted");
        }
        finally {
            Thread.interrupted();
        }
    }

    @Test
    void aLineWithoutAColonIsSkippedAndABlankFieldIsRefused() {
        String text = SpecCheckpoint.text(new SpecCheckpoint.Point("/w", "/w/requirements/requirements.json",
                "https://github.com/acme/widget", "abc", "factory/work", "1", "deadbeef"));

        assertThat(SpecCheckpoint.parse("a line that records nothing\n" + text).commit()).isEqualTo("deadbeef");
        assertThatThrownBy(() -> SpecCheckpoint.parse(text.replace("commit: deadbeef", "commit:    ")))
                .isInstanceOf(IllegalArgumentException.class).hasMessage("A spec record needs commit");
    }

    @Test
    void aCheckoutDirectoryThatIsNotThereCannotRunGit() {
        Path missing = Path.of(System.getProperty("java.io.tmpdir"), "no-checkout-" + UUID.randomUUID());

        assertThatThrownBy(() -> SpecCheckpoint.commit(missing, missing.resolve("requirements.json"),
                "https://github.com/acme/widget", "work", 1, "abc")).isInstanceOf(IllegalStateException.class)
                .hasMessage("Could not run git");
    }

    /** A root catalog holding one ask and one requirement titled {@code title}, with {@code includes} before them. */
    private static String root(String includes, String title) {
        return "{\"project\":\"petstore-factory\"," + includes + "\"requirements\":["
                + "{\"id\":\"ASK-001\",\"type\":\"ask_requirement\",\"title\":\"Refunds are audited\","
                + "\"request\":\"Refunds are audited.\",\"derived\":[\"REQ-001\"]},"
                + "{\"id\":\"REQ-001\",\"title\":\"" + title + "\",\"parent\":\"ASK-001\","
                + "\"story\":\"As an auditor, I want the refund recorded, so that the ledger stays correct.\","
                + "\"acceptanceCriteria\":[\"Given a refund, when it is audited, then the result is 1\","
                + "\"AC-9: a refund is logged\"]}]}";
    }

    private static void git(Path directory, String... args) throws Exception {
        String[] command = new String[args.length + 1];
        command[0] = "git";
        System.arraycopy(args, 0, command, 1, args.length);
        Process process = new ProcessBuilder(command).directory(directory.toFile()).start();
        assertThat(process.waitFor()).isZero();
    }
}
