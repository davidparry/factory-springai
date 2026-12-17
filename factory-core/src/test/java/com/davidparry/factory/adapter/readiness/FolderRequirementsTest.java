package com.davidparry.factory.adapter.readiness;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermissions;
import java.time.Clock;
import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.davidparry.factory.adapter.memory.InMemoryContextLocks;
import com.davidparry.factory.adapter.memory.InMemoryMemoryStore;
import com.davidparry.factory.adapter.memory.InMemoryPropositionRepository;
import com.davidparry.factory.adapter.memory.JsonMemoryCodec;
import com.davidparry.factory.domain.longterm.GateAdmissionPolicy;
import com.davidparry.factory.domain.longterm.MemoryAdmissionService;
import com.davidparry.factory.domain.longterm.LongTermSettings;
import com.davidparry.factory.domain.longterm.PropositionQuery;
import com.davidparry.factory.domain.longterm.PropositionStatus;
import com.davidparry.factory.domain.memory.BoardView;
import com.davidparry.factory.domain.memory.ContextId;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.Producer;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.readiness.ReadinessStatus;
import com.davidparry.factory.domain.readiness.ReadinessVerdict;
import com.davidparry.factory.domain.readiness.RequirementsCatalog;
import com.davidparry.factory.domain.readiness.RequirementsProposer;
import com.davidparry.factory.testsupport.JsonFixtures;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class FolderRequirementsTest {

    private final InMemoryMemoryStore memory = new InMemoryMemoryStore(Clock.systemUTC());

    private final JsonMemoryCodec codec = JsonFixtures.codec();

    private final InMemoryPropositionRepository propositions = new InMemoryPropositionRepository();

    @TempDir
    Path directory;

    @Test
    void twoAcceptancesAreOneFileAndOneApplicationMemory() throws Exception {
        FolderRequirements folder = new FolderRequirements(this.directory, "Billing",
                new MemoryAdmissionService(this.propositions, new GateAdmissionPolicy(LongTermSettings.defaults()), new InMemoryContextLocks()),
                Clock.systemUTC());
        folder.accepted(board("billing", "REQ-1: Charge in EUR\nAC-1: the charge is in EUR."), List.of());
        folder.accepted(board("invoices", "REQ-4: Keep invoices\nAC-1: invoices are kept for 90 days."),
                List.of(new ContextId("billing")));

        String json = Files.readString(this.directory.resolve("requirements.json"));
        assertThat(json).contains("\"project\": \"Billing\"").contains("REQ-001").contains("REQ-004")
                .contains("the charge is in EUR.").contains("invoices are kept for 90 days.");
        assertThat(this.propositions.query(PropositionQuery.forContext(RequirementsProposer.APPLICATION)
                .withStatuses(java.util.EnumSet.of(PropositionStatus.ACTIVE)), Instant.now())).singleElement()
                        .satisfies(proposition -> {
                            assertThat(proposition.pinned()).isTrue();
                            assertThat(proposition.text()).contains("REQ-001").contains("REQ-004");
                        });
        assertThat(this.propositions.query(PropositionQuery.forContext(new ContextId("billing"))
                .withStatuses(java.util.EnumSet.of(PropositionStatus.ACTIVE)), Instant.now())).singleElement()
                        .satisfies(proposition -> assertThat(proposition.subject()).isEqualTo("requirements:invoices"));
    }

    @Test
    void aVerdictThatIsNotReadyWritesNothing() {
        FolderRequirements folder = folder();
        WorkId id = new WorkId("open");
        this.memory.append(id, this.memory.head(id), Producer.agent("readiness"), List.of(
                this.codec.entry(MemoryId.REQUIREMENTS, "REQ-1: Charge in EUR"),
                this.codec.entry(MemoryId.DECISIONS, new ReadinessVerdict(ReadinessStatus.NEEDS_CLARIFICATION, 0.4,
                        List.of("the currency"), List.of(), "scripted"))));

        folder.accepted(new BoardView(this.memory, this.codec, id), List.of(RequirementsProposer.APPLICATION));

        assertThat(this.directory.resolve("requirements.json")).doesNotExist();
        assertThat(this.propositions.query(PropositionQuery.forContext(RequirementsProposer.APPLICATION)
                .withStatuses(java.util.EnumSet.of(PropositionStatus.ACTIVE)), Instant.now())).isEmpty();
    }

    @Test
    void theApplicationContextIsNotAdmittedASecondTime() {
        FolderRequirements folder = folder();

        folder.accepted(board("billing", "REQ-1: Charge in EUR\nAC-1: the charge is in EUR."),
                List.of(RequirementsProposer.APPLICATION));

        assertThat(this.propositions.query(PropositionQuery.forContext(RequirementsProposer.APPLICATION)
                .withStatuses(java.util.EnumSet.of(PropositionStatus.ACTIVE)), Instant.now())).hasSize(1);
    }

    @Test
    void aFileThatCannotBeReadOrWrittenFails() throws Exception {
        FolderRequirements folder = folder();
        Path file = this.directory.resolve("requirements.json");
        Files.writeString(file, "{\"project\":\"Billing\",\"description\":\"d\",\"requirements\":[]}\n");
        Files.setPosixFilePermissions(file, PosixFilePermissions.fromString("---------"));

        assertThatThrownBy(() -> folder.store(incoming())).isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Could not read");

        Files.setPosixFilePermissions(file, PosixFilePermissions.fromString("rw-r--r--"));
        Path notDirectory = this.directory.resolve("not-a-directory");
        Files.writeString(notDirectory, "x");
        FolderRequirements blocked = new FolderRequirements(notDirectory, "Billing",
                new MemoryAdmissionService(this.propositions, new GateAdmissionPolicy(LongTermSettings.defaults()), new InMemoryContextLocks()),
                Clock.systemUTC());

        assertThatThrownBy(() -> blocked.store(incoming())).isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Could not write");
    }

    @Test
    void aBlankProjectIsRefused() {
        assertThatThrownBy(() -> new FolderRequirements(this.directory, null,
                new MemoryAdmissionService(this.propositions, new GateAdmissionPolicy(LongTermSettings.defaults()), new InMemoryContextLocks()),
                Clock.systemUTC())).isInstanceOf(IllegalArgumentException.class)
                        .hasMessage("A requirements catalog needs a project");
        assertThatThrownBy(() -> new FolderRequirements(this.directory, "  ",
                new MemoryAdmissionService(this.propositions, new GateAdmissionPolicy(LongTermSettings.defaults()), new InMemoryContextLocks()),
                Clock.systemUTC())).isInstanceOf(IllegalArgumentException.class)
                        .hasMessage("A requirements catalog needs a project");
    }

    private FolderRequirements folder() {
        return new FolderRequirements(this.directory, "Billing",
                new MemoryAdmissionService(this.propositions, new GateAdmissionPolicy(LongTermSettings.defaults()), new InMemoryContextLocks()),
                Clock.systemUTC());
    }

    private static RequirementsCatalog incoming() {
        return new RequirementsCatalog("Billing", "Charges", List.of(new RequirementsCatalog.Requirement("REQ-001",
                "Charge in EUR", "pending", "Charge in euros.", List.of("the charge is in EUR."),
                RequirementsCatalog.FEATURE_FILE)));
    }

    private BoardView board(String work, String requirements) {
        WorkId id = new WorkId(work);
        this.memory.append(id, this.memory.head(id), Producer.agent("readiness"), List.of(
                this.codec.entry(MemoryId.REQUIREMENTS, requirements),
                this.codec.entry(MemoryId.DECISIONS, new ReadinessVerdict(ReadinessStatus.READY, 0.9, List.of(),
                        List.of("AC-1"), "scripted"))));
        return new BoardView(this.memory, this.codec, id);
    }
}
