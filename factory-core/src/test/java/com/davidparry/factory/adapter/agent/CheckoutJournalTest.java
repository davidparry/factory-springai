package com.davidparry.factory.adapter.agent;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermissions;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CheckoutJournalTest {

    private static final String TEST = "src/test/java/com/shop/CartTest.java";

    private static final String PROPERTIES = "src/test/resources/junit-platform.properties";

    private static final String RUNNER = "src/test/java/com/shop/cucumber/RunCucumberTest.java";

    @TempDir
    private Path checkout;

    @TempDir
    private Path journals;

    @Test
    void aChangedFileIsRestoredFromItsFirstCopyAndANewOneIsRemoved() throws IOException {
        write("pom.xml", "<project/>");
        CheckoutJournal journal = CheckoutJournal.open(this.checkout, folder());

        journal.note("pom.xml");
        write("pom.xml", "<project><!-- cucumber --></project>");
        journal.note("pom.xml");
        journal.note(TEST);
        write(TEST, "class CartTest {}");
        journal.undo();

        assertThat(read("pom.xml")).isEqualTo("<project/>");
        assertThat(this.checkout.resolve(TEST)).doesNotExist();
        assertThat(folder()).as("taking the step back removes its journal").doesNotExist();
        write(TEST, "class CartTest {}");
        journal.undo();
        assertThat(this.checkout.resolve(TEST)).as("an undo takes back only what was noted since").exists();
    }

    @Test
    void aJournalOpenedAgainFromItsFolderTakesBackWhatTheFirstOneNoted() throws IOException {
        write("pom.xml", "<project/>");
        write("mvnw", "#!/bin/sh\n");
        Files.setPosixFilePermissions(this.checkout.resolve("mvnw"), PosixFilePermissions.fromString("rwxr-xr-x"));
        CheckoutJournal first = CheckoutJournal.open(this.checkout, folder());
        first.note("pom.xml");
        first.note("mvnw");
        write("pom.xml", "<project><!-- cucumber --></project>");
        write("mvnw", "changed");
        Files.setPosixFilePermissions(this.checkout.resolve("mvnw"), PosixFilePermissions.fromString("rw-r--r--"));
        write(RUNNER, "class RunCucumberTest {}");
        first.changed(RUNNER);
        write("README.md", "written after the journal began");

        CheckoutJournal reopened = CheckoutJournal.open(this.checkout, folder());
        reopened.changed("README.md");
        reopened.undo();

        assertThat(read("pom.xml")).isEqualTo("<project/>");
        assertThat(read("mvnw")).isEqualTo("#!/bin/sh\n");
        assertThat(this.checkout.resolve("mvnw")).as("a copy keeps the file's permissions").isExecutable();
        assertThat(this.checkout.resolve(RUNNER)).doesNotExist();
        assertThat(this.checkout.resolve("README.md")).as("the files listed are those the journal began with")
                .doesNotExist();
        assertThat(folder()).doesNotExist();
        CheckoutJournal.open(this.checkout, folder()).undo();
        assertThat(read("pom.xml")).as("a journal that noted nothing takes nothing back").isEqualTo("<project/>");
        assertThat(folder()).doesNotExist();
    }

    @Test
    void droppingAJournalKeepsWhatTheWritesLeft() throws IOException {
        write("pom.xml", "<project/>");
        CheckoutJournal journal = CheckoutJournal.open(this.checkout, folder());
        journal.note("pom.xml");
        write("pom.xml", "changed");
        Path step = folder().getParent();

        CheckoutJournal.drop(step);
        CheckoutJournal.drop(step);

        assertThat(read("pom.xml")).isEqualTo("changed");
        assertThat(step).doesNotExist();
    }

    @Test
    void everyFileUnderADirectoryIsCopiedAndAReportedFileIsNewOnlyWhenTheCheckoutLackedIt() throws IOException {
        write(PROPERTIES, "a=1\n");
        write("src/test/resources/features/cart.feature", "Feature: Cart\n");
        write("README.md", "shop");
        write("target/classes/Cart.class", "old");
        CheckoutJournal journal = CheckoutJournal.open(this.checkout, folder());

        journal.noteTree("src/test/resources");
        journal.noteTree("src/main/resources");
        journal.noteTree("README.md");
        write(PROPERTIES, "a=1\nb=2\n");
        write("src/test/resources/features/cart.feature", "Feature: Basket\n");
        write(RUNNER, "class RunCucumberTest {}");
        write("README.md", "changed");
        write("target/classes/Cart.class", "new");
        journal.changed(PROPERTIES);
        journal.changed(RUNNER);
        journal.changed("README.md");
        journal.changed("target/classes/Cart.class");
        journal.undo();

        assertThat(read(PROPERTIES)).isEqualTo("a=1\n");
        assertThat(read("src/test/resources/features/cart.feature")).isEqualTo("Feature: Cart\n");
        assertThat(this.checkout.resolve(RUNNER)).doesNotExist();
        assertThat(read("README.md")).as("a file the checkout had and nothing copied is left as it is")
                .isEqualTo("changed");
        assertThat(this.checkout.resolve("target/classes/Cart.class")).as("build output is not listed").doesNotExist();
    }

    @Test
    void aPathOutsideTheCheckoutABlankOneOrADirectoryIsLeftAlone(@TempDir Path elsewhere) throws IOException {
        Path secret = elsewhere.resolve("secret.txt");
        Files.writeString(secret, "kept");
        CheckoutJournal journal = CheckoutJournal.open(this.checkout, folder());

        journal.note(null);
        journal.note(" ");
        journal.note(".");
        journal.note("bad\0name");
        journal.note(secret.toString());
        journal.note("../" + elsewhere.getFileName() + "/secret.txt");
        journal.noteTree("..");
        journal.changed("../outside.txt");
        Files.createDirectories(this.checkout.resolve("src/test/java"));
        journal.changed("src/test/java");
        Files.writeString(secret, "changed");
        journal.undo();

        assertThat(Files.readString(secret)).isEqualTo("changed");
        assertThat(this.checkout.resolve("src/test/java")).as("a directory is never removed").isDirectory();
    }

    @Test
    void aCheckoutThatIsNotThereListsNothingAndOneNamedLikeBuildOutputIsStillListed() throws IOException {
        Path absent = this.checkout.resolve("absent");
        CheckoutJournal missing = CheckoutJournal.open(absent, folder());
        Files.createDirectories(absent);
        Files.writeString(absent.resolve("pom.xml"), "<project/>");
        missing.changed("pom.xml");
        missing.undo();
        assertThat(absent.resolve("pom.xml")).doesNotExist();

        write("build/pom.xml", "<project/>");
        CheckoutJournal named = CheckoutJournal.open(this.checkout.resolve("build"), folder());
        named.changed("pom.xml");
        named.undo();
        assertThat(this.checkout.resolve("build/pom.xml")).exists();
    }

    @Test
    void aWriteThatCannotBeTakenBackFailsNamingTheFileAndKeepsTheJournal() throws IOException {
        write(PROPERTIES, "a=1\n");
        CheckoutJournal journal = CheckoutJournal.open(this.checkout, folder());
        journal.note(PROPERTIES);
        Files.delete(this.checkout.resolve(PROPERTIES));
        Files.delete(this.checkout.resolve("src/test/resources"));
        Files.writeString(this.checkout.resolve("src/test/resources"), "a file where the directory was");

        assertThatThrownBy(journal::undo).isInstanceOf(UncheckedIOException.class)
                .hasMessage("Could not take back the write of " + this.checkout.resolve(PROPERTIES));
        assertThat(folder()).as("a later take back tries again").isDirectory();
    }

    @Test
    void deliveryJournalRejectsEscapingPathsAndRestoresOtherFilesAfterRollbackFailures(@TempDir Path outside)
            throws IOException {
        Path victim = Files.writeString(outside.resolve("file"), "external");
        CheckoutJournal journal = CheckoutJournal.open(this.checkout, folder());
        assertThatThrownBy(() -> journal.noteDelivery(victim)).isInstanceOf(IOException.class)
                .hasMessage("path escapes the checkout");
        write("kept", "before");
        journal.noteDelivery(Path.of("kept"));
        write("kept", "changed");
        for (String location : new String[] { "one", "two" }) {
            write(location + "/file", "before");
            journal.noteDelivery(Path.of(location, "file"));
            Path parent = this.checkout.resolve(location);
            Files.move(parent, parent.resolveSibling(location + "-moved"));
            Files.createSymbolicLink(parent, outside);
        }

        assertThatThrownBy(journal::undo).isInstanceOf(UncheckedIOException.class)
                .satisfies(failure -> assertThat(failure.getSuppressed()).hasSize(1));
        assertThat(read("kept")).isEqualTo("before");
        assertThat(Files.readString(victim)).isEqualTo("external");
        assertThat(folder()).isDirectory();
    }

    @Test
    void aJournalThatCannotBeKeptFailsNamingItsFolder() throws IOException {
        Files.writeString(this.journals.resolve("tests.unit_1"), "a file where the step's folder goes");

        assertThatThrownBy(() -> CheckoutJournal.open(this.checkout, folder())).isInstanceOf(UncheckedIOException.class)
                .hasMessage("Could not keep a journal in " + folder());
    }

    private Path folder() {
        return this.journals.resolve("tests.unit_1").resolve("shop");
    }

    private void write(String path, String content) throws IOException {
        Path file = this.checkout.resolve(path);
        Files.createDirectories(file.getParent());
        Files.writeString(file, content);
    }

    private String read(String path) throws IOException {
        return Files.readString(this.checkout.resolve(path));
    }
}
