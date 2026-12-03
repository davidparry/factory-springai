@phase2
Feature: Guardrails
  Every model call is bounded: which tools it may call, how often it must and may call them, how
  many tokens the run may spend, and how often a reply that breaks its schema is sent back. A try
  that breaks a bound fails, and Embabel's action retry tries the step again.

  Scenario: a step that must call a tool but does not fails its try, and the retry calls it
    Given pack "design.components" must call the "board" tool at least once
    And work "GRD-1" has requirements "Must charge in EUR. AC-1: the charge is in EUR."
    And the judge answers "READY"
    And the design model names the components "Billing" without calling a tool
    And the design model reads the board before it names the components "Billing"
    When the run for work "GRD-1" starts
    Then the run is "completed"
    And step "design.components" was attempted 2 times
    And a guardrail violation is counted for rule "tool-minimum"

  Scenario: a step that calls a tool more often than its cap fails its try
    Given work "GRD-2" has requirements "Must charge in EUR. AC-1: the charge is in EUR."
    And the judge answers "READY"
    And the design model reads the board 6 times
    And the design model names the components "Billing"
    When the run for work "GRD-2" starts
    Then the run is "completed"
    And step "design.components" was attempted 2 times
    And a guardrail violation is counted for rule "tool-limit"

  Scenario: a run that has used its token budget stops before its next step
    Given work "GRD-3" has requirements "Must charge in EUR. AC-1: the charge is in EUR."
    And the judge answers "READY" using 600000 prompt and 1000 completion tokens
    When the run for work "GRD-3" starts
    Then the run is "terminated" for "token-budget"
    And Anthropic was not called
    And a guardrail violation is counted for rule "token-budget"
    And the run status "terminated" is counted

  Scenario: a reply that breaks its schema is sent back once with what is wrong, and its tries are bounded
    Given work "GRD-4" has requirements "Must charge in EUR. AC-1: the charge is in EUR."
    And the judge answers "READY"
    And the design model cites a requirement that is not there 6 times
    When the run for work "GRD-4" starts
    Then the run is "escalated" for "consecutive-failures"
    And step "design.components" was attempted 3 times
    And Anthropic was called 6 times
    And every second design prompt tells the model "AC-9"
    And 3 schema retries are counted for step "design.components"
