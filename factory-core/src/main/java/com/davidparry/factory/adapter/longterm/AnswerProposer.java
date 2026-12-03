package com.davidparry.factory.adapter.longterm;

import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

import com.embabel.agent.core.AgentProcess;
import com.embabel.dice.proposition.EntityMention;
import com.embabel.dice.proposition.MentionRole;
import com.embabel.dice.proposition.Proposition;
import com.embabel.dice.proposition.PropositionStatus;

import com.davidparry.factory.adapter.pass.PriorAnswer;

/**
 * Each answer a person gave the run becomes a pinned proposition with full confidence: it is how
 * things are done here until someone answers differently. It mentions the question it answers,
 * written {@code Q: ... A: ...}, so DICE weighs a later answer to that question against it.
 */
public final class AnswerProposer implements Proposer {

    static final String QUESTION = "Question";

    private final double importance;

    /** @param importance how much an answer counts for against other propositions, in [0, 1] */
    public AnswerProposer(double importance) {
        this.importance = importance;
    }

    @Override
    public List<Proposition> propose(AgentProcess process, String context, Instant now) {
        return process.objectsOfType(PriorAnswer.class).stream()
                .filter(PriorAnswer::fromPerson)
                .map(answer -> answer.text().strip())
                .filter(text -> !text.isEmpty())
                .distinct()
                .map(text -> Proposition.create(UUID.randomUUID().toString(), context, text, List.of(mention(text)), 1.0,
                        0.0, this.importance, "A person answered run " + process.getId(), List.of(process.getId()), now,
                        now, now, PropositionStatus.ACTIVE, 0, List.of(), 0, Map.of(), null, null, List.of(), now, now,
                        true))
                .toList();
    }

    /** The question {@code answer} answers, as an entity every wording of that question resolves to. */
    static EntityMention mention(String answer) {
        String question = question(answer);
        String id = "qa:" + question.replaceAll("\\s+", " ").replaceAll("[\\s?.!]+$", "").toLowerCase(Locale.ROOT);
        return new EntityMention(question, QUESTION, id, MentionRole.SUBJECT, Map.of());
    }

    /** What comes before {@code A:}, without a leading {@code Q:}; the whole text when there is no {@code A:}. */
    static String question(String answer) {
        int at = answer.indexOf("A:");
        String question = at > 0 ? answer.substring(0, at) : answer;
        return question.replaceFirst("^\\s*Q:\\s*", "").strip();
    }
}
