@phase6
Feature: Observability
  Each workflow outcome has to be visible in metrics, with low-cardinality labels only.

  @wip
  Scenario: a READY run counts a verdict
    Given requirements "REQ-1" that are ready
    When the requirements are evaluated
    Then the verdict counter for status "READY" increased by 1

  @wip
  Scenario: a clarification round is counted
    Given requirements "REQ-2" that need clarification
    When the requirements are evaluated
    Then the clarification round counter increased by 1
    And the pending evaluation gauge is 1

  Scenario: no meter carries a session identifier
    Given a completed run for "REQ-1"
    When the metrics endpoint is scraped
    Then no application meter carries a session or requirement identifier
