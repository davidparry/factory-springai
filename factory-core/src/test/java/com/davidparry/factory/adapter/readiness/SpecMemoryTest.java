package com.davidparry.factory.adapter.readiness;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.adapter.memory.InMemoryContextLocks;
import com.davidparry.factory.adapter.memory.InMemoryMemoryStore;
import com.davidparry.factory.adapter.memory.InMemoryPropositionRepository;
import com.davidparry.factory.domain.longterm.GateAdmissionPolicy;
import com.davidparry.factory.domain.longterm.MemoryAdmissionService;
import com.davidparry.factory.domain.longterm.LongTermSettings;
import com.davidparry.factory.domain.longterm.Proposition;
import com.davidparry.factory.domain.longterm.PropositionStatus;
import com.davidparry.factory.domain.memory.BoardView;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.Producer;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.readiness.RequirementsProposer;
import com.davidparry.factory.domain.readiness.SpecCheckpoint;
import com.davidparry.factory.testsupport.JsonFixtures;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SpecMemoryTest {

    private static final WorkId WORK = new WorkId("1de6bcdb-0467-41ae-83b3-8edde109bb7c");

    private final InMemoryPropositionRepository propositions = new InMemoryPropositionRepository();

    private final SpecMemory memory = new SpecMemory(this.propositions,
            new MemoryAdmissionService(this.propositions, new GateAdmissionPolicy(LongTermSettings.defaults()), new InMemoryContextLocks()),
            Clock.fixed(Instant.parse("2026-12-07T12:00:00Z"), java.time.ZoneOffset.UTC));

    @Test
    void aValidCatalogPinsTheHashBranchVersionAndCommitAndASecondAcceptanceSupersedesIt() throws Exception {
        Path checkout = repository();
        BoardView board = board();
        assertThat(this.memory.drift("petstore-factory", catalog(checkout))).isEmpty();

        this.memory.pin(board, checkout, "https://github.com/davidparry/petstore-factory", "petstore-factory");
        Proposition first = active();
        assertThat(first.text()).contains("content-hash: " + SpecCheckpoint.hash(Files.readAllBytes(catalog(checkout))))
                .contains("branch: factory/" + WORK.value())
                .contains("version: 1")
                .contains("commit: ");
        assertThat(this.memory.drift("petstore-factory", catalog(checkout))).isEmpty();

        Files.writeString(catalog(checkout), """
                {"requirements":[{"acceptanceCriteria":["the name is replaced twice"]}]}
                """);
        this.memory.pin(board, checkout, "https://github.com/davidparry/petstore-factory", "petstore-factory");

        List<Proposition> stored = this.propositions.findBySubject(RequirementsProposer.APPLICATION, "spec:petstore-factory");
        assertThat(stored).hasSize(2);
        assertThat(stored.getFirst().status()).isEqualTo(PropositionStatus.SUPERSEDED);
        assertThat(stored.getFirst().text()).contains("version: 1");
        Proposition second = active();
        assertThat(second.text()).contains("version: 2");
        assertThat(second.status()).isEqualTo(PropositionStatus.ACTIVE);

        String recorded = SpecCheckpoint.parse(second.text()).contentHash();
        Files.writeString(catalog(checkout), "{\"requirements\":[]}");
        assertThat(this.memory.drift("petstore-factory", catalog(checkout)).orElseThrow())
                .contains(catalog(checkout).toString())
                .contains(recorded)
                .contains("branch: factory/" + WORK.value())
                .contains("version: 2")
                .contains("commit: ");
    }

    @Test
    void aSplitCatalogIsPinnedOverEveryFileSoAChangeToAnIncludedFileIsDrift() throws Exception {
        Path checkout = repository();
        Files.writeString(catalog(checkout), """
                {"includes":["checkout/card-payment.json"],"requirements":[{"acceptanceCriteria":["the name is replaced"]}]}
                """);
        Path area = catalog(checkout).resolveSibling("checkout").resolve("card-payment.json");
        Files.createDirectories(area.getParent());
        Files.writeString(area, "{\"requirements\":[{\"acceptanceCriteria\":[\"the card is charged\"]}]}");

        this.memory.pin(board(), checkout, "https://github.com/davidparry/petstore-factory", "petstore-factory");

        String recorded = SpecCheckpoint.parse(active().text()).contentHash();
        assertThat(recorded).isEqualTo(SpecCheckpoint.treeHash(catalog(checkout)))
                .isNotEqualTo(SpecCheckpoint.hash(Files.readAllBytes(catalog(checkout))));
        assertThat(this.memory.drift("petstore-factory", catalog(checkout))).isEmpty();
        Files.writeString(area, "{\"requirements\":[{\"acceptanceCriteria\":[\"the card is charged twice\"]}]}");
        assertThat(this.memory.drift("petstore-factory", catalog(checkout)).orElseThrow()).contains("no longer matches")
                .contains(recorded);
    }

    @Test
    void aMissingFileAndAPassWithoutMemoryDoNotWrite() throws Exception {
        Path checkout = Files.createTempDirectory("spec-empty");
        assertThat(this.memory.drift("petstore-factory", catalog(checkout))).isEmpty();
        this.memory.pin(board(), checkout, "https://github.com/davidparry/petstore-factory", "petstore-factory");
        assertThat(this.propositions.findBySubject(RequirementsProposer.APPLICATION, "spec:petstore-factory")).isEmpty();

        SpecMemory.none().pin(board(), checkout, "https://github.com/acme/widget", "widget");
        assertThat(SpecMemory.none().drift("widget", catalog(checkout))).isEmpty();
    }

    @Test
    void aCatalogFileThatCannotBeReadIsNotMeasuredForDrift() throws Exception {
        Path checkout = repository();
        this.memory.pin(board(), checkout, "https://github.com/davidparry/petstore-factory", "petstore-factory");
        Files.setPosixFilePermissions(catalog(checkout), Set.of());

        assertThatThrownBy(() -> this.memory.drift("petstore-factory", catalog(checkout)))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining(catalog(checkout).toString());
    }

    private Proposition active() {
        return this.propositions.findBySubject(RequirementsProposer.APPLICATION, "spec:petstore-factory").stream()
                .filter(proposition -> proposition.status() == PropositionStatus.ACTIVE)
                .reduce((first, second) -> second)
                .orElseThrow();
    }

    private static Path catalog(Path checkout) {
        return checkout.resolve("requirements").resolve("requirements.json");
    }

    private static Path repository() throws Exception {
        Path checkout = Files.createTempDirectory("spec-memory");
        Process init = new ProcessBuilder("git", "init").directory(checkout.toFile()).start();
        if (init.waitFor() != 0) {
            throw new IllegalStateException("git init failed");
        }
        Files.createDirectories(catalog(checkout).getParent());
        Files.writeString(catalog(checkout), """
                {"requirements":[{"acceptanceCriteria":["the name is replaced"]}]}
                """);
        return checkout;
    }

    private static BoardView board() {
        InMemoryMemoryStore memory = new InMemoryMemoryStore(Clock.systemUTC());
        memory.append(WORK, memory.head(WORK), Producer.source("requirements-fetcher"),
                List.of(JsonFixtures.codec().entry(MemoryId.REQUIREMENTS, "AC-1: the name is replaced.")));
        return new BoardView(memory, JsonFixtures.codec(), WORK);
    }
}
