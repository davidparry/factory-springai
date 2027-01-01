package com.davidparry.factory.domain.agent;

import java.util.Arrays;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Every fixed code that says why a step failed, a model was passed over, a limit stopped a run or a
 * guardrail, such as the prompt screen, fired. The codes are stored on the board, become meter
 * tags, and decide retries and fallback, so each is spelt here once. The one code built on the fly
 * is {@code http-<status>}, for a status that has no better name.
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

    /** The provider read less of the prompt than was sent. */
    CONTEXT_TRUNCATED("context-truncated"),

    /** The model's limits do not allow the call. */
    MODEL_LIMITS("model-limits"),

    EMPTY_OUTPUT("empty-output"),

    SCHEMA_INVALID("schema-invalid"),

    UNPARSEABLE("unparseable"),

    /** The reply stopped at the output limit. */
    OUTPUT_TRUNCATED("output-truncated"),

    UNEXPECTED_FINISH("unexpected-finish"),

    /** The model kept calling tools past the limit. */
    TOOL_LIMIT("tool-limit"),

    /** A tool the step required did not run enough times. */
    TOOL_MINIMUM("tool-minimum"),

    /** A model asked to call a tool that was not offered in this request. */
    UNKNOWN_TOOL("unknown-tool"),

    /**
     * The model asked for a pack tool more times in one call than its pack allows, so the tool did
     * not run and the model was told why in the tool's result.
     */
    TOOL_MAX("tool-max"),

    /** An MCP tool call did not carry the agent that is running the step. */
    MCP_UNVERIFIED("mcp-unverified"),

    /** A guardrail: a reply failed its schema, whether or not a repair then fixed it. */
    SCHEMA("schema"),

    TOKEN_BUDGET("token-budget"),

    /** A request would take an agent's spend on a model, or the model's own, over a dollar limit. */
    COST_BUDGET("cost-budget"),

    STEP_DEADLINE("step-deadline"),

    RUN_DEADLINE("run-deadline"),

    STEP_LIMIT("step-limit"),

    /** Another writer appended to the board first. */
    BOARD_MOVED("board-moved"),

    /** A retry's pause was interrupted. */
    INTERRUPTED("interrupted"),

    /** Every one of an agent's models was passed over or failed in a way another could avoid. */
    NO_MODEL("no-model-available"),

    /** The limits check disabled the model. */
    DISABLED("disabled"),

    /** The provider says it has no such model, so it is not asked again for a while. */
    MISSING("missing"),

    /** The model missed a golden case of the canary, so no agent asks it until a later check passes it. */
    DRIFTED("drifted"),

    /** A call would take the model over a token or cost budget, or its account is at its spend limit. */
    BUDGET("budget"),

    /** The model is cooling down after a failure, so it went after the others. */
    COOLING("cooling"),

    /** The model has spent most of a budget, so it went after the others. */
    NEAR_BUDGET("near-budget"),

    /** Text sent to the factory gives the model instructions: what to answer, or to drop or reveal its own. */
    PROMPT_INJECTION("prompt-injection"),

    /** Text sent to the factory asks for something meant to hurt people or systems. */
    HARMFUL_REQUEST("harmful-request"),

    /** Text sent to the factory is not what the agent that reads it first accepts. */
    OUT_OF_SCOPE("out-of-scope"),

    /** The model that screens text sent to the factory failed, so the text was not let through. */
    SCREEN_UNAVAILABLE("screen-unavailable"),

    /** A person stopped the factory. The pass records this and does not call a model. */
    KILL_SWITCH("kill-switch"),

    /**
     * The traceability report does not cover exactly the component draft's requirement ids, a task
     * cites an id the draft lacks, or there is no draft.
     */
    TRACEABILITY("traceability"),

    /** A READY verdict cited no acceptance criterion, so code made it NEEDS_CLARIFICATION. */
    READY_WITHOUT_CITATION("ready-without-citation"),

    /**
     * A READY verdict was given on acceptance criteria that contradict each other in a form code can
     * read, so code made it NEEDS_CLARIFICATION.
     */
    CONTRADICTORY_CRITERIA("contradictory-criteria"),

    /**
     * The requirements and the answers name no public https repository, so code asks for one before
     * READY can stand.
     */
    REPOSITORY_REQUIRED("repository-required"),

    /**
     * A repository is on the board, or mapped to the work's client id, and the verdict asked for one
     * anyway, so code took that question out rather than send a round back for a URL it holds.
     */
    REPOSITORY_KNOWN("repository-known"),

    /**
     * A verdict asked how to build the request. That question belongs to a later phase, so code
     * took it out. When nothing about the product behavior remained, the verdict is READY and the
     * catalog writes the business requirements.
     */
    DESIGN_DEFERRED("design-deferred"),

    /**
     * The sandbox directory could not be created, or the path is not a writable directory. The
     * catalog step stops before the model is called and before any clone.
     */
    SANDBOX_UNAVAILABLE("sandbox-unavailable"),

    /**
     * The spec server refused a requirement the catalog or technical step wrote, or the catalog did
     * not pass its validation afterwards. What the attempt wrote is taken back, and the step is tried
     * again.
     */
    SPEC_REFUSED("spec-refused"),

    /**
     * The recipes the setup step chose left a unit with a gap project_inspect still reports. What
     * the attempt changed is taken back, and the step is tried again.
     */
    SETUP_INCOMPLETE("setup-incomplete"),

    /**
     * After the setup step's recipes, the unit's build no longer compiles, or a test that passed
     * before fails. What the attempt changed is taken back, and the step is tried again.
     */
    SETUP_BROKE_BUILD("setup-broke-build"),

    /**
     * The tests the unit step wrote did not all fail for the missing production code: one passed,
     * failed for another reason, did not compile or did not run, a step has no definition, or a
     * test that passed before fails. What the attempt wrote is taken back, and the step is tried
     * again.
     */
    TESTS_NOT_RED("tests-not-red"),

    /** The shared judge scored the output below its threshold in every remediation round. */
    JUDGE_REJECTED("judge-rejected"),

    /** The shared judge gave no assessment, so the output is not accepted. */
    JUDGE_UNAVAILABLE("judge-unavailable"),

    /** The run spent the tokens judging may use. */
    JUDGE_BUDGET("judge-budget"),

    /** A runtime check of a step's preconditions, postconditions or transitions failed. */
    RUNTIME_VIOLATION("runtime-violation");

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
