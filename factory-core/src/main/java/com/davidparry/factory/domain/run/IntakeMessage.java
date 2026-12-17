package com.davidparry.factory.domain.run;

import java.util.List;
import java.util.Objects;

import com.davidparry.factory.domain.memory.WorkId;

/**
 * A start or a clarification answer delivered to one work. The text is requirements or an answer.
 * The contexts are the memory contexts the work's run starts with; a run that already started
 * keeps its own. The owner and risk tier are optional: a message that omits them leaves both
 * unset, and the intake fills them from the deployment. {@code application} is the optional
 * locator of the tree the technical design reads. {@code publishTo} names the contexts a start asks
 * its run to add what it learned to; see {@link RunRequest#publishTo()}.
 */
public record IntakeMessage(WorkId work, Kind kind, String text, List<String> contexts, String owner,
        RiskTier riskTier, String application, List<String> publishTo) {

    public enum Kind {
        START, ANSWER
    }

    /** A message that names no owner, no risk tier and no application. */
    public IntakeMessage(WorkId work, Kind kind, String text, List<String> contexts) {
        this(work, kind, text, contexts, null, null, null);
    }

    /** A message that names no application. */
    public IntakeMessage(WorkId work, Kind kind, String text, List<String> contexts, String owner,
            RiskTier riskTier) {
        this(work, kind, text, contexts, owner, riskTier, null);
    }

    /** A message that asks to publish nowhere in particular. */
    public IntakeMessage(WorkId work, Kind kind, String text, List<String> contexts, String owner,
            RiskTier riskTier, String application) {
        this(work, kind, text, contexts, owner, riskTier, application, null);
    }

    public IntakeMessage {
        Objects.requireNonNull(work, "work");
        Objects.requireNonNull(kind, "kind");
        text = text == null ? "" : text;
        contexts = contexts == null ? List.of() : List.copyOf(contexts);
        if (owner != null) {
            owner = owner.trim();
            if (owner.isEmpty()) {
                owner = null;
            }
        }
        application = application == null ? "" : application.strip();
        publishTo = publishTo == null ? List.of() : List.copyOf(publishTo);
    }
}
