package com.davidparry.factory.domain.readiness;

import java.time.Clock;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.adapter.memory.InMemoryMemoryStore;
import com.davidparry.factory.domain.assurance.SecurityEvidence;
import com.davidparry.factory.domain.memory.BoardView;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.readiness.RepositoryUrls.Found;
import com.davidparry.factory.domain.testing.ProjectFacts;
import com.davidparry.factory.domain.testing.TestRun;
import com.davidparry.factory.testsupport.JsonFixtures;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SessionRepositoriesTest {

    private static final Found PETSTORE = new Found("https://github.com/davidparry/petstore-factory",
            "petstore-factory");

    private final BoardView board = new BoardView(new InMemoryMemoryStore(Clock.systemUTC()), JsonFixtures.codec(),
            new WorkId("REQ-9"));

    @Test
    void withoutAGitServerNothingIsCheckedOutAndNoClientProjectIsMapped() {
        assertThat(SessionRepositories.NONE.prepare(this.board)).isEmpty();
        assertThat(SessionRepositories.NONE.projects(this.board))
                .as("a checkout that reaches no client server maps no project").isEmpty();
        assertThat(SessionRepositories.NONE.existing(this.board)).as("no catalog, nothing an overlap can name")
                .isEmpty();
        assertThat(SessionRepositories.NONE.securityEvidence(this.board)).isEqualTo(SecurityEvidence.NONE);
    }

    @Test
    void withoutAGitServerNothingIsWrittenAndNothingWaitsForAPersonsConfirmation() {
        assertThat(SessionRepositories.NONE.write(this.board,
                new CatalogDraft(List.of(new CatalogDraft.Criterion("AC-1", "Given a, when b, then c"))))).isEmpty();
        assertThat(SessionRepositories.NONE.unconfirmed(this.board)).isEmpty();
        assertThat(SessionRepositories.NONE.confirm(this.board)).as("nothing is held back").isEmpty();
    }

    @Test
    void aHostWithoutCheckoutSupportCannotEditOrVerifyDelivery() {
        var unit = new ProjectFacts.Unit(".", "maven", null, null, null, null, null, null, null, null, null, false);
        assertThat(SessionRepositories.NONE.verifyDelivery(this.board, new ProjectFacts.Target("shop", unit)))
                .isEqualTo(TestRun.unverified("shop", ".", TestRun.BUILD, List.of("no spec server verifies delivery")));
        assertThatThrownBy(() -> SessionRepositories.NONE.applyDelivery(this.board, null))
                .isInstanceOf(UnsupportedOperationException.class);
        assertThatThrownBy(() -> SessionRepositories.NONE.reviseRequirement(this.board, null))
                .isInstanceOf(UnsupportedOperationException.class);
        assertThatThrownBy(() -> SessionRepositories.NONE.markDelivered(this.board, List.of()))
                .isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void aCheckoutThatReadsTheClientServerAnswersWithItsProjects() {
        SessionRepositories mapped = new SessionRepositories() {

            @Override
            public Optional<String> prepare(BoardView board) {
                return Optional.empty();
            }

            @Override
            public List<Found> projects(BoardView board) {
                return List.of(PETSTORE);
            }
        };

        assertThat(mapped.projects(this.board)).containsExactly(PETSTORE);
    }
}
