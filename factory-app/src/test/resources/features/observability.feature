@phase6
Feature: Observability
  Each workflow outcome has to be visible in metrics, with low-cardinality labels only: the
  factory's meters for steps, guardrails and run states, and Embabel's for model calls, tokens and
  cost.

  Scenario: a READY run counts its readiness attempt and its completion
    Given work "OBS-1" has requirements "Must charge in EUR. AC-1: the charge is in EUR."
    And the judge answers "READY"
    And the design model names the components "Billing"
    When the run for work "OBS-1" starts
    Then the run is "completed"
    And 1 attempt at step "readiness" is counted with outcome "succeeded"
    And the run status "completed" is counted
    And Embabel counts 4 requests to model "claude-sonnet-5-5"

  Scenario: a clarification round is counted
    Given work "OBS-2" has requirements "Must keep invoices. AC-1: invoices are kept."
    And the judge answers "NEEDS_CLARIFICATION"
    When the run for work "OBS-2" starts
    Then the run is "waiting" for "awaiting-answers"
    And the run status "waiting" is counted

  Scenario: no meter carries a session identifier
    Given work "OBS-3" has requirements "Must charge in EUR. AC-1: the charge is in EUR."
    And the judge answers "READY"
    And the design model names the components "Billing"
    And the run for work "OBS-3" has completed
    When the metrics endpoint is scraped
    Then no application meter carries a session or requirement identifier
