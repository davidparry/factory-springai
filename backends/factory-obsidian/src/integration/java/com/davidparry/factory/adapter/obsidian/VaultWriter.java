package com.davidparry.factory.adapter.obsidian;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.embabel.dice.proposition.Proposition;
import com.embabel.dice.proposition.PropositionStatus;

import com.davidparry.factory.testsupport.WordEmbeddings;

/**
 * The second process in {@link ObsidianTwoProcessesIT}: saves one proposition to warm up, prints
 * {@code ready}, waits for {@code go} on standard input, then saves {@code count} propositions and
 * prints the id of each.
 *
 * <p>Arguments: the factory's folder in the vault, the context, a text prefix, and the count.
 */
public final class VaultWriter {

    static final Instant NOW = Instant.parse("2026-11-25T18:04:05.123456789Z");

    private VaultWriter() {
    }

    public static void main(String[] args) throws IOException {
        ObsidianPropositions propositions = propositions(Path.of(args[0]));
        String context = args[1];
        String prefix = args[2];
        int count = Integer.parseInt(args[3]);
        System.out.println(propositions.save(stated(context + "-warm-up", prefix + "warm-up")).getId());
        System.out.println("ready");
        System.out.flush();
        BufferedReader in = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8));
        if (!"go".equals(in.readLine())) {
            System.exit(2);
        }
        for (int i = 0; i < count; i++) {
            System.out.println(propositions.save(stated(context, prefix + i)).getId());
        }
        System.out.flush();
    }

    static ObsidianPropositions propositions(Path folder) {
        return new ObsidianPropositions(folder, new WordEmbeddings(), Clock.systemUTC());
    }

    static Proposition stated(String context, String subject) {
        return Proposition.create(UUID.randomUUID().toString(), context, "Statement about invoice " + subject, List.of(),
                0.9, 0.0, 0.5, null, List.of("W-" + subject), NOW, NOW, NOW, PropositionStatus.ACTIVE, 0, List.of(), 0,
                Map.of(), null, null, List.of(), NOW, NOW, false);
    }
}
