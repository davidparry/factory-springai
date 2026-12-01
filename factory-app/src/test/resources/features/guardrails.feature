@phase2
Feature: Guardrails
  Every LLM call is bounded: which tools it may call, how often it must and may call them, how
  many tokens it may spend, and how many times a malformed answer may be retried.

  Scenario: a step that must call a tool but does not is a violation
    Given the decision step requires at least 1 call to the "board" tool
    And the model answers without calling any tool until it is reminded
    When the step runs
    Then the model is nudged once to call the required tool
    And a guardrail violation is counted for rule "tool-minimum"

  @wip
  Scenario: exceeding the per-tool cap returns an error the model can recover from
    Given the decision step allows at most 2 calls to "searchRequirements"
    And the model calls "searchRequirements" 3 times
    When the step runs
    Then the third call returns an error response instead of throwing
    And a guardrail violation is counted for rule "tool-max"

  Scenario: a step that exceeds its token budget is stopped
    Given the session token budget is 1000 tokens
    And the model has already spent 950 tokens
    When a step that needs 200 tokens runs
    Then the step is refused
    And a guardrail violation is counted for rule "token-budget"

  Scenario: schema retries are bounded
    Given the model returns output that does not match the schema
    When the step runs
    Then the model is retried at most 3 times
    And the schema error is fed back to the model each time
    And a guardrail violation is counted for rule "schema"
    And 3 schema retries are counted for step "readiness"
