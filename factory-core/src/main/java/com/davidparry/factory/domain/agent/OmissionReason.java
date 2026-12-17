package com.davidparry.factory.domain.agent;

import java.util.Locale;

/** Why a memory a source offered is not in the prompt. */
public enum OmissionReason {

    /** It belongs to a context the work does not run in. */
    OUT_OF_SCOPE,

    /** It no longer holds: replaced, contradicted, contested, stale or withdrawn. */
    RETIRED,

    /** The agent may not use it for what it is, such as advice for an agent whose pack reads no episodes. */
    EFFECT_NOT_PERMITTED,

    /** It was written under another version of the agent's contract. */
    OTHER_CONTRACT,

    /** It only repeats the task, such as the requirements a step was handed. */
    REPEATS_TASK,

    /** It says what a memory already competing says. */
    REPEATS_MEMORY,

    /** It comes from a staged pack block, and the agent is not yet one whose prompts hold staged memory. */
    SHADOW,

    /** It competed for room and was left out to fit the context window. */
    CONTEXT_BUDGET;

    /** The code a manifest's digest uses, such as {@code out-of-scope}. */
    public String code() {
        return name().toLowerCase(Locale.ROOT).replace('_', '-');
    }
}
