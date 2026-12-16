@phase2
Feature: Guardrails
  Every LLM call is bounded: which tools it may call, how often it must and may call them, how
  many tokens it may spend, how many times a malformed answer may be retried, and what its step's
  guard requires of an answer before it is kept.

  Scenario: a step that must call a tool but does not is a violation
    Given the decision step requires at least 1 call to the "board" tool
    And the model answers without calling any tool until it is reminded
    When the step runs
    Then the model is nudged once to call the required tool
    And a guardrail violation is counted for rule "tool-minimum"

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

  Scenario: a numbered criterion that takes an id the requirements give other text is refused
    Given the requirements of work "GRD-catalog" say:
      """
      AC-1: Given a charge, when it is made, then it is in EUR.
      AC-2: Given an order, when it is paid, then a receipt is emailed.
      """
    And the decision model answers:
      """
      {"criteria":[{"id":"AC-1","text":"Given a charge, when it is made, then it is in EUR."},{"id":"","text":"Given a refund, when it is paid, then it is in USD."}],"overlaps":[]}
      """
    When the "requirements.catalog" step runs on work "GRD-catalog"
    Then the step's answer is refused with "AC-2 already names other text in the requirements"
    And a guardrail violation is counted for rule "schema-invalid" on step "requirements.catalog"

  Scenario: a risk that names no component or requirement is refused
    Given the requirements of work "GRD-risks" say:
      """
      AC-1: The charge is in EUR.
      """
    And the design model answers:
      """
      {"risks":["Scope creep"]}
      """
    When the "design.risks" step runs on work "GRD-risks"
    Then the step's answer is refused with "names no component or requirement; name one of AC-1"
    And a guardrail violation is counted for rule "schema-invalid" on step "design.risks"

  Scenario: a survey that writes no narrative is refused
    Given the design model answers:
      """
      {"narrative":" "}
      """
    When the "architecture.survey" step runs on work "GRD-survey"
    Then the step's answer is refused with "the survey read an index of the checkout and wrote no narrative"
    And a guardrail violation is counted for rule "schema-invalid" on step "architecture.survey"
