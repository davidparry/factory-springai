package com.davidparry.factory.domain.longterm;

import java.time.Instant;
import java.util.List;
import java.util.Objects;

import com.davidparry.factory.domain.memory.BoardView;
import com.davidparry.factory.domain.memory.ContextId;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.Producer;
import com.davidparry.factory.domain.memory.Questions;

/**
 * An answer a person gave becomes a pinned PROCEDURAL proposition with full confidence: it is how
 * things are done here until someone answers differently. Its subject is the question, so a new
 * answer to the same question supersedes the old one. Its authority is a
 * {@link Authority#HUMAN_ANSWER}, which settles the task's question and is not a policy.
 */
public final class AnswerProposer implements Proposer {

    private final LongTermSettings settings;

    public AnswerProposer(LongTermSettings settings) {
        this.settings = Objects.requireNonNull(settings, "settings");
    }

    @Override
    public List<Proposition> propose(BoardView board, ContextId context, Instant now) {
        return board.written(MemoryId.PRIOR_QA).stream()
                .filter(entry -> entry.producer().kind() == Producer.Kind.HUMAN)
                .filter(entry -> !entry.payload().isBlank())
                .map(entry -> Proposition.stated(context, Questions.subjectOf(entry.payload()), entry.payload().strip(),
                        KnowledgeType.PROCEDURAL, 1.0, this.settings.answerImportance(), 0, true,
                        new SourceRef(board.work(), entry.sequence()), entry.producer().toString(), now)
                        .withAuthority(Authority.HUMAN_ANSWER))
                .toList();
    }
}
