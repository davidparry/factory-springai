package com.davidparry.factory.domain.agent;

/**
 * How binding a profile rule is, strongest first. A hard constraint is enforced in code by the
 * checks it names, so its text is never sent to a model; the other kinds are sent as instructions.
 */
public enum RuleKind {

    /** Enforced by the checks the rule names; not sent to the model. */
    HARD_CONSTRAINT("Hard constraint"),

    /** A step the agent must take. */
    REQUIRED_PROCEDURE("Required"),

    /** What the agent does unless the request says otherwise. */
    DEFAULT("Default"),

    /** What the agent leans toward when nothing else decides. */
    PREFERENCE("Preference");

    private final String label;

    RuleKind(String label) {
        this.label = label;
    }

    /** The word the rule is introduced with in the prompt, such as {@code Required}. */
    public String label() {
        return this.label;
    }

    /** Whether the rule's text is sent to the model; a hard constraint's is not. */
    public boolean rendered() {
        return this != HARD_CONSTRAINT;
    }

    /** Whether a rule of this kind binds at least as strongly as one of {@code other}. */
    public boolean atLeast(RuleKind other) {
        return ordinal() <= other.ordinal();
    }
}
