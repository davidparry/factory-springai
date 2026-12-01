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

import com.davidparry.factory.domain.longterm.Proposition;
import com.davidparry.factory.domain.longterm.PropositionQuery;
import com.davidparry.factory.domain.memory.ContextId;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Another JVM saves into the same context while this one does: the file lock keeps every id unique,
 * the access times of both writers, and every note whole.
 */
class ObsidianTwoProcessesIT {

    private static final int EACH = 60;

    private static final String CONTEXT = "billing";

    @TempDir
    Path vault;

    @Test
    void twoProcessesSavingAtOnceGetUniqueIdsAndLeaveEveryNoteReadable() throws Exception {
        Path folder = this.vault.resolve("factory");
        Process writer = new ProcessBuilder(Path.of(System.getProperty("java.home"), "bin", "java").toString(), "-cp",
                System.getProperty("java.class.path"), VaultWriter.class.getName(), folder.toString(), CONTEXT,
                "theirs-", Integer.toString(EACH))
            .redirectError(ProcessBuilder.Redirect.INHERIT)
            .start();
        List<java.util.UUID> ids = new ArrayList<>();
        try (BufferedReader out = writer.inputReader(StandardCharsets.UTF_8);
                Writer in = writer.outputWriter(StandardCharsets.UTF_8)) {
            ids.add(java.util.UUID.fromString(out.readLine()));
            assertThat(out.readLine()).isEqualTo("ready");
            ObsidianPropositionRepository repository = new ObsidianPropositionRepository(folder);
            ids.add(repository.save(VaultWriter.stated(CONTEXT + "-warm-up", "ours-warm-up")).id());

            in.write("go\n");
            in.flush();
            for (int i = 0; i < EACH; i++) {
                ids.add(repository.save(VaultWriter.stated(CONTEXT, "ours-" + i)).id());
            }
            out.lines().map(java.util.UUID::fromString).forEach(ids::add);
        }
        finally {
            if (!writer.waitFor(60, TimeUnit.SECONDS)) {
                writer.destroyForcibly();
            }
        }

        assertThat(writer.exitValue()).as("the second process's exit code").isZero();
        assertThat(ids).hasSize(2 * EACH + 2).doesNotHaveDuplicates();
        List<Proposition> stored = new ObsidianPropositionRepository(folder)
            .query(PropositionQuery.forContext(new ContextId(CONTEXT)).withLimit(10 * EACH), VaultWriter.NOW);
        assertThat(stored).hasSize(2 * EACH);
        assertThat(JsonMapper.shared().readTree(Files.readString(folder.resolve(".factory/accessed/billing.json")))
            .size()).as("access times from both processes").isEqualTo(2 * EACH);
        try (Stream<Path> notes = Files.list(folder.resolve(CONTEXT))) {
            assertThat(notes.toList()).hasSize(2 * EACH).allSatisfy(ObsidianTwoProcessesIT::isWhole);
        }
    }

    private static void isWhole(Path note) {
        try {
            Proposition proposition = ObsidianNotes.read(Files.readString(note));
            assertThat(note.getFileName()).hasToString(proposition.id() + ".md");
        }
        catch (IOException ex) {
            throw new IllegalStateException("The note could not be read", ex);
        }
    }
}
