package com.davidparry.factory.backend;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

class BackendSelectionTest {

    @Test
    void withNothingSetEverythingStaysInThisProcess() {
        BackendSelection selection = BackendSelection.from(new MockEnvironment());

        assertThat(selection.choices()).extracting(choice -> choice.component().id() + "=" + choice.backends())
            .containsExactly("board=[memory]", "context=[memory]", "long-term=[memory]", "locks=[memory]", "events=[]",
                    "spend=[memory]", "messages=[local]", "archive=[local]", "secrets=[local]", "screen=[phrases]",
                    "improvement=[memory]", "episodes=[memory]");
        assertThat(selection.choices()).extracting(BackendChoice::source).containsOnly(BackendChoice.DEFAULT);
        assertThat(selection.inUse()).containsExactly("memory", "local", "phrases");
    }

    @Test
    void thePartKeyWinsOverTheSharedMemoryKey() {
        BackendSelection selection = BackendSelection.from(new MockEnvironment()
            .withProperty("factory.memory.backend", "jdbc")
            .withProperty("factory.memory.locks.backend", "memory")
            .withProperty("factory.memory.long-term.backend", "mongodb"));

        assertThat(selection.choice(BackendComponent.BOARD))
            .isEqualTo(new BackendChoice(BackendComponent.BOARD, List.of("jdbc"), "factory.memory.backend"));
        assertThat(selection.choice(BackendComponent.CONTEXT).backend()).isEqualTo("jdbc");
        assertThat(selection.choice(BackendComponent.LONG_TERM))
            .isEqualTo(new BackendChoice(BackendComponent.LONG_TERM, List.of("mongodb"), "factory.memory.long-term.backend"));
        assertThat(selection.choice(BackendComponent.LOCKS))
            .isEqualTo(new BackendChoice(BackendComponent.LOCKS, List.of("memory"), "factory.memory.locks.backend"));
        assertThat(selection.choice(BackendComponent.SPEND).backend()).isEqualTo("memory");
    }

    /** A stack whose memory backend keeps no episodes still starts, with them in this process. */
    @Test
    void episodesReadOnlyTheirOwnKey() {
        assertThat(BackendSelection.from(new MockEnvironment().withProperty("factory.memory.backend", "jdbc"))
                .choice(BackendComponent.EPISODES)).isEqualTo(new BackendChoice(BackendComponent.EPISODES,
                        List.of("memory"), BackendChoice.DEFAULT));
        assertThat(BackendSelection.from(new MockEnvironment().withProperty("factory.memory.episodes.backend", "jdbc"))
                .choice(BackendComponent.EPISODES)).isEqualTo(new BackendChoice(BackendComponent.EPISODES,
                        List.of("jdbc"), "factory.memory.episodes.backend"));
    }

    @Test
    void messagesArchiveAndSecretsFallBackToTheCloud() {
        BackendSelection selection = BackendSelection.from(new MockEnvironment().withProperty("factory.cloud", "aws")
            .withProperty("factory.messages.backend", "kafka"));

        assertThat(selection.choice(BackendComponent.MESSAGES))
            .isEqualTo(new BackendChoice(BackendComponent.MESSAGES, List.of("kafka"), "factory.messages.backend"));
        assertThat(selection.choice(BackendComponent.ARCHIVE))
            .isEqualTo(new BackendChoice(BackendComponent.ARCHIVE, List.of("aws"), "factory.cloud"));
        assertThat(selection.choice(BackendComponent.SECRETS).backend()).isEqualTo("aws");
        assertThat(selection.choice(BackendComponent.BOARD).backend()).isEqualTo("memory");
    }

    @Test
    void namesAreTrimmedAndLowerCasedAndABlankKeyIsSkipped() {
        BackendSelection selection = BackendSelection.from(new MockEnvironment()
            .withProperty("factory.memory.board.backend", "  ")
            .withProperty("factory.memory.backend", " JDBC ")
            .withProperty("factory.spend.backend", "DynamoDB"));

        assertThat(selection.choice(BackendComponent.BOARD))
            .isEqualTo(new BackendChoice(BackendComponent.BOARD, List.of("jdbc"), "factory.memory.backend"));
        assertThat(selection.choice(BackendComponent.SPEND).backend()).isEqualTo("dynamodb");
    }

    @Test
    void eventsListEveryPublisherOnce() {
        BackendSelection selection = BackendSelection.from(new MockEnvironment()
            .withProperty("factory.memory.events.backends", "kafka, Redis,kafka,"));

        assertThat(selection.choice(BackendComponent.EVENTS)).isEqualTo(
                new BackendChoice(BackendComponent.EVENTS, List.of("kafka", "redis"), "factory.memory.events.backends"));
        assertThat(selection.inUse()).contains("kafka", "redis");
    }

    @Test
    void aChoiceMatchesItsBackendAndANegationMatchesTheRest() {
        BackendChoice board = new BackendChoice(BackendComponent.BOARD, List.of("jdbc"), "factory.memory.backend");
        BackendChoice events = new BackendChoice(BackendComponent.EVENTS, List.of(), BackendChoice.DEFAULT);

        assertThat(board.matches("jdbc")).isTrue();
        assertThat(board.matches(" JDBC")).isTrue();
        assertThat(board.matches("memory")).isFalse();
        assertThat(board.matches("!memory")).isTrue();
        assertThat(board.matches("!jdbc")).isFalse();
        assertThat(events.matches("kafka")).isFalse();
        assertThat(events.matches("!kafka")).isTrue();
    }

    @Test
    void onlyEventsTakeAList() {
        assertThatIllegalArgumentException()
            .isThrownBy(() -> new BackendChoice(BackendComponent.BOARD, List.of("jdbc", "memory"), "x"))
            .withMessageContaining("board takes exactly one backend");
        assertThatIllegalStateException()
            .isThrownBy(() -> new BackendChoice(BackendComponent.EVENTS, List.of("kafka"), "x").backend())
            .withMessageContaining("events takes a list");
    }
}
