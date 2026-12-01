package com.davidparry.factory.adapter.obsidian;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.Instant;

import com.davidparry.factory.domain.longterm.KnowledgeType;
import com.davidparry.factory.domain.longterm.Proposition;
import com.davidparry.factory.domain.longterm.SourceRef;
import com.davidparry.factory.domain.memory.ContextId;
import com.davidparry.factory.domain.memory.WorkId;

/**
 * The second process in {@link ObsidianTwoProcessesIT}: saves one proposition to warm up, prints
 * {@code ready}, waits for {@code go} on standard input, then saves {@code count} propositions and
 * prints each id it was given.
 *
 * <p>Arguments: the factory's folder in the vault, the context, a subject prefix, and the count.
 */
public final class VaultWriter {

    static final Instant NOW = Instant.parse("2026-11-25T18:04:05.123456789Z");

    private VaultWriter() {
    }

    public static void main(String[] args) throws IOException {
        ObsidianPropositionRepository repository = new ObsidianPropositionRepository(Path.of(args[0]));
        String context = args[1];
        String prefix = args[2];
        int count = Integer.parseInt(args[3]);
        System.out.println(repository.save(stated(context + "-warm-up", prefix + "warm-up")).id());
        System.out.println("ready");
        System.out.flush();
        BufferedReader in = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8));
        if (!"go".equals(in.readLine())) {
            System.exit(2);
        }
        for (int i = 0; i < count; i++) {
            System.out.println(repository.save(stated(context, prefix + i)).id());
        }
        System.out.flush();
    }

    static Proposition stated(String context, String subject) {
        return Proposition.stated(new ContextId(context), subject, "Statement about " + subject,
                KnowledgeType.SEMANTIC, 0.9, 0.5, 0, false, new SourceRef(new WorkId("W-" + subject), 1),
                "human:human", NOW);
    }
}
