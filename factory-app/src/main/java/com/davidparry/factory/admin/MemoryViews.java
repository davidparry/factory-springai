package com.davidparry.factory.admin;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

import com.embabel.agent.core.Context;
import com.embabel.dice.proposition.EntityMention;
import com.embabel.dice.proposition.MentionRole;
import com.embabel.dice.proposition.Proposition;
import com.embabel.dice.proposition.PropositionQuery;
import com.embabel.dice.proposition.PropositionRepository;

import com.davidparry.factory.adapter.pass.FactoryPass;
import com.davidparry.factory.adapter.pass.PriorAnswer;
import com.davidparry.factory.domain.memory.Producer;
import com.davidparry.factory.domain.run.HumanDecision;

/**
 * How the admin API shows a run's blackboard, a memory context and the long-term propositions of
 * contexts. An object's slice is its type's name within its package, such as {@code PriorAnswer} or
 * {@code Stage.Screening}; its type is the class name a context is stored and rewritten with; its
 * producer is the person or context it came from, or the factory pass for everything the run
 * itself added.
 */
final class MemoryViews {

    /** The most propositions one context shows. */
    static final int PROPOSITIONS = 200;

    static final String PROPOSITION = "proposition";

    private final JsonMapper json;

    private final PropositionRepository propositions;

    MemoryViews(JsonMapper json, PropositionRepository propositions) {
        this.json = Objects.requireNonNull(json, "json");
        this.propositions = Objects.requireNonNull(propositions, "propositions");
    }

    /** The objects of a run's blackboard, numbered from 1 in the order they were added. */
    List<AdminController.BoardEntryView> board(List<Object> objects) {
        List<AdminController.BoardEntryView> board = new ArrayList<>();
        for (Object value : objects) {
            board.add(new AdminController.BoardEntryView(board.size() + 1, slice(value), value.getClass().getName(),
                    payload(value), producer(value), false));
        }
        return board;
    }

    /** The objects {@code context} holds, oldest first; none when it does not exist. */
    List<AdminController.ContextEntryView> entries(Context context) {
        if (context == null) {
            return List.of();
        }
        return context.getObjects().stream()
                .map(value -> new AdminController.ContextEntryView(slice(value), value.getClass().getName(),
                        payload(value), producer(value)))
                .toList();
    }

    /** Every proposition of {@code contexts}, newest first within each level, the levels in order. */
    List<AdminController.LevelView> levels(List<String> contexts) {
        Map<Integer, List<AdminController.PropositionView>> byLevel = new TreeMap<>();
        for (String context : contexts) {
            this.propositions.query(PropositionQuery.againstContext(context).orderedByCreated().withLimit(PROPOSITIONS))
                    .forEach(proposition -> byLevel.computeIfAbsent(proposition.getLevel(), level -> new ArrayList<>())
                            .add(proposition(proposition)));
        }
        return byLevel.entrySet().stream()
                .map(level -> new AdminController.LevelView(level.getKey(), level.getValue()))
                .toList();
    }

    /** {@code value}'s type, named within its package, a nested type after the one enclosing it. */
    static String slice(Object value) {
        Class<?> type = value.getClass();
        String within = type.getPackageName().isEmpty() ? type.getName()
                : type.getName().substring(type.getPackageName().length() + 1);
        return within.replace('$', '.');
    }

    static String producer(Object value) {
        if (value instanceof PriorAnswer answer) {
            return answer.producer().toString();
        }
        if (value instanceof HumanDecision) {
            return Producer.human().toString();
        }
        return Producer.agent(FactoryPass.NAME).toString();
    }

    /** {@code value} as JSON, or as its text when it does not write as JSON. */
    String payload(Object value) {
        try {
            return this.json.writeValueAsString(value);
        }
        catch (JacksonException ex) {
            return String.valueOf(value);
        }
    }

    /**
     * Its subject is what its first subject mention resolves to, and its type that mention's type: a
     * question for an answer a person gave, the requirements for a readiness verdict. A proposition
     * that mentions no subject, such as a summary DICE abstracted, is a {@code proposition}.
     */
    static AdminController.PropositionView proposition(Proposition proposition) {
        EntityMention subject = proposition.getMentions().stream()
                .filter(mention -> mention.getRole() == MentionRole.SUBJECT)
                .findFirst()
                .orElse(null);
        String named = subject == null ? "" : subject.getResolvedId() != null ? subject.getResolvedId()
                : subject.getSpan();
        return new AdminController.PropositionView(proposition.getId(), proposition.getContextIdValue(), named,
                proposition.getText(), subject == null ? PROPOSITION : subject.getType(), proposition.getLevel(),
                proposition.getStatus().name().toLowerCase(Locale.ROOT));
    }
}
