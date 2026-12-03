package com.davidparry.factory.adapter.obsidian;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import tools.jackson.databind.json.JsonMapper;

import com.embabel.dice.proposition.Proposition;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Another JVM saves into the same context while this one does: the file lock keeps every note whole
 * and the embeddings of both writers.
 */
class ObsidianTwoProcessesIT {

    private static final int EACH = 60;

    private static final String CONTEXT = "billing";

    @TempDir
    Path vault;

    @Test
    void twoProcessesSavingAtOnceLeaveEveryNoteReadable() throws Exception {
        Path folder = this.vault.resolve("factory");
        Process writer = new ProcessBuilder(Path.of(System.getProperty("java.home"), "bin", "java").toString(), "-cp",
                System.getProperty("java.class.path"), VaultWriter.class.getName(), folder.toString(), CONTEXT,
                "theirs-", Integer.toString(EACH))
            .redirectError(ProcessBuilder.Redirect.INHERIT)
            .start();
        List<String> ids = new ArrayList<>();
        try (BufferedReader out = writer.inputReader(StandardCharsets.UTF_8);
                Writer in = writer.outputWriter(StandardCharsets.UTF_8)) {
            ids.add(out.readLine());
            assertThat(out.readLine()).isEqualTo("ready");
            ObsidianPropositions propositions = VaultWriter.propositions(folder);
            ids.add(propositions.save(VaultWriter.stated(CONTEXT + "-warm-up", "ours-warm-up")).getId());

            in.write("go\n");
            in.flush();
            for (int i = 0; i < EACH; i++) {
                ids.add(propositions.save(VaultWriter.stated(CONTEXT, "ours-" + i)).getId());
            }
            out.lines().forEach(ids::add);
        }
        finally {
            if (!writer.waitFor(60, TimeUnit.SECONDS)) {
                writer.destroyForcibly();
            }
        }

        assertThat(writer.exitValue()).as("the second process's exit code").isZero();
        assertThat(ids).hasSize(2 * EACH + 2).doesNotHaveDuplicates();
        List<Proposition> stored = VaultWriter.propositions(folder).findByContextIdValue(CONTEXT);
        assertThat(stored).extracting(Proposition::getId).hasSize(2 * EACH).isSubsetOf(ids);
        assertThat(JsonMapper.shared().readTree(Files.readString(folder.resolve(".factory/embeddings/billing.json")))
            .size()).as("embeddings from both processes").isEqualTo(2 * EACH);
        try (Stream<Path> notes = Files.list(folder.resolve(CONTEXT))) {
            assertThat(notes.toList()).hasSize(2 * EACH).allSatisfy(ObsidianTwoProcessesIT::isWhole);
        }
    }

    private static void isWhole(Path note) {
        try {
            Proposition proposition = ObsidianNotes.read(Files.readString(note));
            assertThat(note.getFileName()).hasToString(proposition.getId() + ".md");
        }
        catch (IOException ex) {
            throw new IllegalStateException("The note could not be read", ex);
        }
    }
}
