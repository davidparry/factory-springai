# ReasonCode

Package `com.davidparry.factory.domain.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/agent/ReasonCode.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/agent/ReasonCode.java).

## The type

Every fixed code that says why a step failed, a model was passed over, a limit stopped a run or a guardrail, such as the prompt screen, fired. The codes are stored on the board, become meter tags, and decide retries and fallback, so each is spelt here once. The one code built on the fly is `http-<status>`, for a status that has no better name.

Public surface:

- `RATE_LIMITED("rate-limited")`: The provider asked callers to slow down.
- `PROVIDER_UNAVAILABLE("provider-unavailable")`
- `PROVIDER_UNREACHABLE("provider-unreachable")`
- `TIMEOUT("timeout")`
- `IO("io")`
- `UNAUTHORIZED("unauthorized")`: The provider rejected the API key.
- `NOT_FOUND("not-found")`: The provider has no such model.
- `SPEND_LIMIT("spend-limit")`: The account cannot spend more until its limit resets or is raised.
- `BAD_REQUEST("bad-request")`
- `REJECTED("rejected")`: The provider refused the call without saying why.
- `REFUSED("refused")`: The provider declined to answer, for safety or policy.
- `UNEXPECTED("unexpected")`: Neither what the attempt threw nor any of its causes is a failure the classifier knows.
- `CONTEXT_BUDGET("context-budget")`: The request does not fit the model's window.
- `CONTEXT_TRUNCATED("context-truncated")`: The provider read less of the prompt than was sent.
- `MODEL_LIMITS("model-limits")`: The model's limits do not allow the call.
- `EMPTY_OUTPUT("empty-output")`
- `SCHEMA_INVALID("schema-invalid")`
- `UNPARSEABLE("unparseable")`
- `OUTPUT_TRUNCATED("output-truncated")`: The reply stopped at the output limit.
- `UNEXPECTED_FINISH("unexpected-finish")`
- `TOOL_LIMIT("tool-limit")`: The model kept calling tools past the limit.
- `TOOL_MINIMUM("tool-minimum")`: A tool the step required did not run enough times.
- `UNKNOWN_TOOL("unknown-tool")`: A model asked to call a tool that was not offered in this request.
- `TOOL_MAX("tool-max")`: The model asked for a pack tool more times in one call than its pack allows, so the tool did not run and the model was told why in the tool's result.
- `MCP_UNVERIFIED("mcp-unverified")`: An MCP tool call did not carry the agent that is running the step.
- `SCHEMA("schema")`: A guardrail: a reply failed its schema, whether or not a repair then fixed it.
- `TOKEN_BUDGET("token-budget")`
- `COST_BUDGET("cost-budget")`: A request would take an agent's spend on a model, or the model's own, over a dollar limit.
- `STEP_DEADLINE("step-deadline")`
- `RUN_DEADLINE("run-deadline")`
- `STEP_LIMIT("step-limit")`
- `BOARD_MOVED("board-moved")`: Another writer appended to the board first.
- `INTERRUPTED("interrupted")`: A retry's pause was interrupted.
- `NO_MODEL("no-model-available")`: Every one of an agent's models was passed over or failed in a way another could avoid.
- `DISABLED("disabled")`: The limits check disabled the model.
- `MISSING("missing")`: The provider says it has no such model, so it is not asked again for a while.
- `DRIFTED("drifted")`: The model missed a golden case of the canary, so no agent asks it until a later check passes it.
- `BUDGET("budget")`: A call would take the model over a token or cost budget, or its account is at its spend limit.
- `COOLING("cooling")`: The model is cooling down after a failure, so it went after the others.
- `NEAR_BUDGET("near-budget")`: The model has spent most of a budget, so it went after the others.
- `PROMPT_INJECTION("prompt-injection")`: Text sent to the factory gives the model instructions: what to answer, or to drop or reveal its own.
- `HARMFUL_REQUEST("harmful-request")`: Text sent to the factory asks for something meant to hurt people or systems.
- `OUT_OF_SCOPE("out-of-scope")`: Text sent to the factory is not what the agent that reads it first accepts.
- `SCREEN_UNAVAILABLE("screen-unavailable")`: The model that screens text sent to the factory failed, so the text was not let through.
- `KILL_SWITCH("kill-switch")`: A person stopped the factory.
- `TRACEABILITY("traceability")`: The traceability report does not cover exactly the component draft's requirement ids, a task cites an id the draft lacks, or there is no draft.
- `READY_WITHOUT_CITATION("ready-without-citation")`: A READY verdict cited no acceptance criterion, so code made it NEEDS_CLARIFICATION.
- `CONTRADICTORY_CRITERIA("contradictory-criteria")`: A READY verdict was given on acceptance criteria that contradict each other in a form code can read, so code made it NEEDS_CLARIFICATION.
- `REPOSITORY_REQUIRED("repository-required")`: The requirements and the answers name no public https repository, so code asks for one before READY can stand.
- `REPOSITORY_KNOWN("repository-known")`: A repository is on the board, or mapped to the work's client id, and the verdict asked for one anyway, so code took that question out rather than send a round back for a URL it holds.
- `DESIGN_DEFERRED("design-deferred")`: A verdict asked how to build the request.
- `SANDBOX_UNAVAILABLE("sandbox-unavailable")`: The sandbox directory could not be created, or the path is not a writable directory.
- `SPEC_REFUSED("spec-refused")`: The spec server refused a requirement the catalog or technical step wrote, or the catalog did not pass its validation afterwards.
- `SETUP_INCOMPLETE("setup-incomplete")`: The recipes the setup step chose left a unit with a gap project_inspect still reports.
- `SETUP_BROKE_BUILD("setup-broke-build")`: After the setup step's recipes, the unit's build no longer compiles, or a test that passed before fails.
- `TESTS_NOT_RED("tests-not-red")`: The tests the unit step wrote did not all fail for the missing production code: one passed, failed for another reason, did not compile or did not run, a step has no definition, or a test that passed before fails.
- `JUDGE_REJECTED("judge-rejected")`: The shared judge scored the output below its threshold in every remediation round.
- `JUDGE_UNAVAILABLE("judge-unavailable")`: The shared judge gave no assessment, so the output is not accepted.
- `JUDGE_BUDGET("judge-budget")`: The run spent the tokens judging may use.
- `RUNTIME_VIOLATION("runtime-violation")`: A runtime check of a step's preconditions, postconditions or transitions failed.
- `String code()`: The code as stored and tagged, such as `rate-limited`.
- `static Optional<ReasonCode> of(String code)`: The reason `code` spells; empty for an `http-<status>` code or one an older build stored.
- `String toString()`

## Training

1. What is `ReasonCode` responsible for?
2. Which methods does `ReasonCode` expose?
3. What does the test `everyCodeReadsBackAsItsReason` cover?

### Answers

1. Every fixed code that says why a step failed, a model was passed over, a limit stopped a run or a guardrail, such as the prompt screen, fired.
2. `code`, `of`, `toString`.
3. `everyCodeReadsBackAsItsReason` in [factory-core/src/test/java/com/davidparry/factory/domain/agent/ReasonCodeTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/agent/ReasonCodeTest.java) is the first test of `ReasonCode`. It exercises the behavior named by that method: every code reads back as its reason. Other tests in that file: `codesAreLowerCaseWordsJoinedByHyphens`, `anHttpStatusOrACodeNoReasonSpellsReadsAsNone`, `aFailureIsTheReasonItsCodeSpells`.
