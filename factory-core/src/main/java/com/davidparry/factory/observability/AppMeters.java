package com.davidparry.factory.observability;

import java.util.Set;

import io.micrometer.core.instrument.Tags;

/**
 * Names of the meters this application owns, and the only tag keys they may carry.
 *
 * <p>Spring AI's own meters ({@code gen_ai.client.operation}, {@code spring.ai.tool}, ...) are
 * asserted separately in {@code MeterNamesTest} so a Spring AI upgrade that renames them fails the
 * build instead of silently blanking a dashboard.
 */
public final class AppMeters {

    /**
     * The prefix of every meter this application registers; the cardinality filter checks only
     * meters that have it.
     */
    public static final String PREFIX = "app.ai.";

    /**
     * Rules enforced in code that fired, tagged by {@link #guardrailTags}: {@link #REFUSED} when one
     * stopped a call, rejected a reply or stopped a run, {@link #CORRECTED} when one changed a reply
     * that was then kept, and {@code disabled} or {@code mismatch} when a model's profile disagrees
     * with its provider.
     */
    public static final String GUARDRAIL_VIOLATION = PREFIX + "guardrail.violation";
    /** Repair rounds of replies that failed their schema, by step. */
    public static final String SCHEMA_RETRY = PREFIX + "schema.retry";
    /** Readiness verdicts that passed the guard and reached the board, by status. */
    public static final String VERDICT = PREFIX + "verdict";
    /** Times a run started waiting for answers to its readiness verdict's questions. */
    public static final String CLARIFICATION_ROUND = PREFIX + "clarification.round";
    /** Works whose runs wait for answers before their requirements are evaluated again: a gauge. */
    public static final String REQUIREMENTS_PENDING_EVALUATION = PREFIX + "requirements.pending.evaluation";
    /** Board writes, by step and outcome: {@code appended}, {@code hidden} or {@code conflict}. */
    public static final String MEMORY_WRITE = PREFIX + "memory.write";
    /** Board changes handed to a publisher, by backend and outcome: {@code sent} or {@code failed}. */
    public static final String MEMORY_EVENT = PREFIX + "memory.event";
    /** Estimated prompt tokens per call, by step, model and how the memory was chosen. */
    public static final String CONTEXT_TOKENS = PREFIX + "context.tokens";
    /**
     * Attempts at a run's steps, by step and outcome: {@code succeeded}, or the failure's kind:
     * {@code transient}, {@code conflict}, {@code semantic} or {@code fatal}.
     */
    public static final String STEP_ATTEMPT = PREFIX + "step.attempt";
    /** Run status changes, by the status entered. */
    public static final String RUN_STATUS = PREFIX + "run.status";
    /**
     * The time each pass spent screening the run's text, by outcome: {@code allowed}, or the reason
     * the screen refused a text for. A text the screen's model judged in this process on an earlier
     * pass takes no time while it is among the 1,024 texts screened most recently.
     */
    public static final String SCREEN = PREFIX + "screen";
    /**
     * What each of an agent's models did with a call, by step, model and outcome: served,
     * skipped-&lt;reason&gt; or failed-&lt;reason&gt;. Shows how often a category falls back, and to what.
     */
    public static final String MODEL_ROUTE = PREFIX + "model.route";
    /**
     * US dollars spent on calls, by step and model, at the list prices in each model's profile.
     * Models without prices are not counted; local ones count at 0.
     */
    public static final String MODEL_COST = PREFIX + "model.cost";
    /**
     * Tokens calls read and wrote, by step, model and type: {@code input} read fresh,
     * {@code cache_read} and {@code cache_write} from and to the provider's prompt cache, and
     * {@code output}. A model's cache hit rate is its cache_read over the three prompt types.
     */
    public static final String MODEL_TOKENS = PREFIX + "model.tokens";
    /** An observation of one pass of a run, timed by the status it left the run in. */
    public static final String RUN = PREFIX + "run";
    /** An observation of one step, all its attempts included, timed by step and how the step ended. */
    public static final String STEP = PREFIX + "step";
    /** An observation of one call on a model, repairs and tool rounds included, timed by step and model. */
    public static final String MODEL_CALL = PREFIX + "model.call";
    /**
     * MCP tool calls, by step, tool and outcome: {@code traced}, {@code unverified} or
     * {@code failed}. The call id stays in the log; it is not a tag.
     */
    public static final String MCP_CALL = PREFIX + "mcp.call";
    /**
     * The time MCP tool calls that reached their server took, by step, tool and outcome:
     * {@code traced} or {@code failed}. An unverified call is refused before it is sent.
     */
    public static final String MCP_CALL_DURATION = PREFIX + "mcp.call.duration";
    /**
     * Requests a pack's rules opened for a person, by step, type ({@code review} or {@code failure})
     * and rule ({@code always}, {@code output}, {@code failed} or {@code tries}).
     */
    public static final String HUMAN_REQUEST = PREFIX + "human.request";
    /** Decisions people recorded, by type and outcome: approve, proceed, needs-info or reject. */
    public static final String HUMAN_DECISION = PREFIX + "human.decision";
    /**
     * Notices about requests, by type (the inbox's: slack, teams, email, webhook, status-topic or
     * memory), outcome ({@code delivered} or {@code failed}) and error, such as {@code http-429}.
     */
    public static final String HUMAN_NOTICE = PREFIX + "human.notice";
    /** How long each request waited for its decision, by type and outcome. */
    public static final String HUMAN_WAIT = PREFIX + "human.wait";
    /**
     * Canary checks of readiness's models, by model and outcome: {@code passed}, {@code failed},
     * {@code error} or {@code skipped}. A failed check cools the model down.
     */
    public static final String CANARY = PREFIX + "canary";
    /** Outputs a judge scored, by step and outcome: {@code accepted} or {@code rejected}. */
    public static final String JUDGED = PREFIX + "judged";
    /** Outputs a judge could not score, by step and the reason code. */
    public static final String UNJUDGED = PREFIX + "unjudged";
    /** Security reviews, by the checkpoint and whether a critical finding blocks the run. */
    public static final String SECURITY_REVIEW = PREFIX + "security.review";
    /** Runtime checks that failed, by their class and severity. */
    public static final String VIOLATION = PREFIX + "violation";

    /**
     * Tag keys allowed on {@link #PREFIX} meters. Anything carrying a session id, a requirement id
     * or prompt text is unbounded and would blow up Prometheus cardinality, so the set is a
     * closed allow-list rather than a deny-list. {@code error} is the exception's class, which
     * Micrometer adds to an observation's timer, {@code type} one of {@link #MODEL_TOKENS}' four, and
     * {@code backend} the name of a packaged backend.
     */
    public static final Set<String> ALLOWED_TAG_KEYS = Set.of("application", "cloud", "rule", "step", "tool", "status",
            "outcome", "model", "error", "type", "backend");

    /**
     * The value of a tag that does not apply to the event, such as the step of a model-limits check
     * or the model of an unverified MCP call.
     */
    public static final String NONE = "none";

    /**
     * The {@link #GUARDRAIL_VIOLATION} outcome when the rule stopped a call, rejected its reply or
     * stopped a run.
     */
    public static final String REFUSED = "refused";

    /**
     * The {@link #GUARDRAIL_VIOLATION} outcome when the rule changed a reply, such as a READY verdict
     * made NEEDS_CLARIFICATION, and the changed reply was kept.
     */
    public static final String CORRECTED = "corrected";

    private AppMeters() {
    }

    /** The tags of a {@link #GUARDRAIL_VIOLATION} that did not fire on a tool call. */
    public static Tags guardrailTags(String rule, String step, String model, String outcome) {
        return guardrailTags(rule, step, model, null, outcome);
    }

    /**
     * The tags of a {@link #GUARDRAIL_VIOLATION}: the rule, the step, model and pack tool it fired
     * on, and what it did. Every caller tags through here, so each series has the same keys and a
     * query can filter or group by any of them; a step, model or tool that does not apply is
     * {@link #NONE}.
     */
    public static Tags guardrailTags(String rule, String step, String model, String tool, String outcome) {
        return Tags.of("rule", rule, "step", orNone(step), "model", orNone(model), "tool", orNone(tool), "outcome",
                outcome);
    }

    private static String orNone(String value) {
        return value == null || value.isBlank() ? NONE : value;
    }
}
