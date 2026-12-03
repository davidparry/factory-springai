# ReasonCode

Package `com.davidparry.factory.domain.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/agent/ReasonCode.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/agent/ReasonCode.java).

## The type

Every fixed code that says why a step failed, a limit stopped a run or a guardrail, such as the input screen, fired. The codes are stored on a run's blackboard, become meter tags, and decide retries and fallback, so each is spelt here once. The one code built on the fly is `http-<status>`, for a status that has no better name.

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
- `EMPTY_OUTPUT("empty-output")`
- `SCHEMA_INVALID("schema-invalid")`
- `UNPARSEABLE("unparseable")`
- `TOOL_LIMIT("tool-limit")`: The model kept calling tools past the limit.
- `TOOL_MINIMUM("tool-minimum")`: A tool the step required did not run enough times.
- `MCP_UNVERIFIED("mcp-unverified")`: An MCP tool call did not carry the agent that is running the step.
- `TOKEN_BUDGET("token-budget")`: The run's model calls used up the tokens its budget allows.
- `COST_BUDGET("cost-budget")`: The run's model calls used up the dollars its budget allows.
- `RUN_DEADLINE("run-deadline")`: The run ran past its deadline, the time it waited for people's decisions left out.
- `STEP_LIMIT("step-limit")`: The run took every action its budget allows.
- `BUDGET("budget")`: Every model the step's role may use has used up a token or cost budget, so the call was not sent.
- `PROMPT_INJECTION("prompt-injection")`: Text sent to the factory gives the model instructions: what to answer, or to drop or reveal its own.
- `HARMFUL_REQUEST("harmful-request")`: Text sent to the factory asks for something meant to hurt people or systems.
- `OUT_OF_SCOPE("out-of-scope")`: Text sent to the factory is not what the agent that reads it first accepts.
- `SCREEN_UNAVAILABLE("screen-unavailable")`: The decision service that screens text sent to the factory failed, so the text was not let through.
- `KILL_SWITCH("kill-switch")`: A person stopped the factory.
- `TRACEABILITY("traceability")`: The traceability report does not cover exactly the component draft's requirement ids, a task cites an id the draft lacks, or there is no draft.
- `String code()`: The code as stored and tagged, such as `rate-limited`.
- `static Optional<ReasonCode> of(String code)`: The reason `code` spells; empty for an `http-<status>` code or one an older build stored.
- `String toString()`

## Training

1. What is `ReasonCode` responsible for?
2. Which methods does `ReasonCode` expose?
3. What does the test `everyCodeReadsBackAsItsReason` cover?

### Answers

1. Every fixed code that says why a step failed, a limit stopped a run or a guardrail, such as the input screen, fired.
2. `code`, `of`, `toString`.
3. `everyCodeReadsBackAsItsReason` in [factory-core/src/test/java/com/davidparry/factory/domain/agent/ReasonCodeTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/agent/ReasonCodeTest.java) is the first test of `ReasonCode`. It exercises the behavior named by that method: every code reads back as its reason. Other tests in that file: `codesAreLowerCaseWordsJoinedByHyphens`, `anHttpStatusOrACodeNoReasonSpellsReadsAsNone`, `aFailureIsTheReasonItsCodeSpells`.
