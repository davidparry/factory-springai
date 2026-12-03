package com.davidparry.factory.domain.agent;

import java.util.Arrays;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Every fixed code that says why a step failed, a limit stopped a run or a guardrail, such as the
 * input screen, fired. The codes are stored on a run's blackboard, become meter tags, and decide
 * retries and fallback, so each is spelt here once. The one code built on the fly is
 * {@code http-<status>}, for a status that has no better name.
 */
public enum ReasonCode {

    /** The provider asked callers to slow down. */
    RATE_LIMITED("rate-limited"),

    PROVIDER_UNAVAILABLE("provider-unavailable"),

    PROVIDER_UNREACHABLE("provider-unreachable"),

    TIMEOUT("timeout"),

    IO("io"),

    /** The provider rejected the API key. */
    UNAUTHORIZED("unauthorized"),

    /** The provider has no such model. */
    NOT_FOUND("not-found"),

    /** The account cannot spend more until its limit resets or is raised. */
    SPEND_LIMIT("spend-limit"),

    BAD_REQUEST("bad-request"),

    /** The provider refused the call without saying why. */
    REJECTED("rejected"),

    /** The provider declined to answer, for safety or policy. */
    REFUSED("refused"),

    /** Neither what the attempt threw nor any of its causes is a failure the classifier knows. */
    UNEXPECTED("unexpected"),

    /** The request does not fit the model's window. */
    CONTEXT_BUDGET("context-budget"),

    EMPTY_OUTPUT("empty-output"),

    SCHEMA_INVALID("schema-invalid"),

    UNPARSEABLE("unparseable"),

    /** The model kept calling tools past the limit. */
    TOOL_LIMIT("tool-limit"),

    /** A tool the step required did not run enough times. */
    TOOL_MINIMUM("tool-minimum"),

    /** An MCP tool call did not carry the agent that is running the step. */
    MCP_UNVERIFIED("mcp-unverified"),

    /** The run's model calls used up the tokens its budget allows. */
    TOKEN_BUDGET("token-budget"),

    /** The run's model calls used up the dollars its budget allows. */
    COST_BUDGET("cost-budget"),

    /** The run ran past its deadline, the time it waited for people's decisions left out. */
    RUN_DEADLINE("run-deadline"),

    /** The run took every action its budget allows. */
    STEP_LIMIT("step-limit"),

    /** Every model the step's role may use has used up a token or cost budget, so the call was not sent. */
    BUDGET("budget"),

    /** Text sent to the factory gives the model instructions: what to answer, or to drop or reveal its own. */
    PROMPT_INJECTION("prompt-injection"),

    /** Text sent to the factory asks for something meant to hurt people or systems. */
    HARMFUL_REQUEST("harmful-request"),

    /** Text sent to the factory is not what the agent that reads it first accepts. */
    OUT_OF_SCOPE("out-of-scope"),

    /** The decision service that screens text sent to the factory failed, so the text was not let through. */
    SCREEN_UNAVAILABLE("screen-unavailable"),

    /** A person stopped the factory. The pass records this and does not call a model. */
    KILL_SWITCH("kill-switch"),

    /**
     * The traceability report does not cover exactly the component draft's requirement ids, a task
     * cites an id the draft lacks, or there is no draft.
     */
    TRACEABILITY("traceability");

    private static final Map<String, ReasonCode> BY_CODE = Arrays.stream(values())
            .collect(Collectors.toUnmodifiableMap(ReasonCode::code, Function.identity()));

    private final String code;

    ReasonCode(String code) {
        this.code = code;
    }

    /** The code as stored and tagged, such as {@code rate-limited}. */
    public String code() {
        return this.code;
    }

    /** The reason {@code code} spells; empty for an {@code http-<status>} code or one an older build stored. */
    public static Optional<ReasonCode> of(String code) {
        return Optional.ofNullable(code == null ? null : BY_CODE.get(code));
    }

    @Override
    public String toString() {
        return this.code;
    }
}
