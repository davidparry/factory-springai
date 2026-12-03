@phase4
Feature: Clarification loop
  Questions go out, the run waits for its answers, an answer comes back onto the run's blackboard,
  and the loop is bounded so a stubborn requirement escalates to a human instead of burning budget.

  Scenario: questions are asked when the verdict needs clarification
    Given work "CLR-1" has requirements "Must keep invoices. AC-1: invoices are kept."
    And the judge answers "NEEDS_CLARIFICATION" missing "retention period"
    When the run for work "CLR-1" starts
    Then the run is "waiting" for "awaiting-answers"
    And "retention period" is asked about

  Scenario: answers resume the run
    Given work "CLR-2" has requirements "Must keep invoices. AC-1: invoices are kept."
    And the judge answers "NEEDS_CLARIFICATION" missing "retention period"
    And the run for work "CLR-2" starts
    And the judge answers "READY"
    And the design model names the components "Archive"
    When the answer "retain for 90 days" arrives for work "CLR-2"
    Then the run is "completed"
    And the run's blackboard holds the answer "retain for 90 days"
    And the judge was called 2 times
    And the judge's prompt contains "retain for 90 days"

  @wip
  Scenario: a question already asked is not asked twice
    Given work "CLR-4" has requirements "Must keep invoices. AC-1: invoices are kept."
    And the judge answers "NEEDS_CLARIFICATION" missing "retention period" 2 times
    And the run for work "CLR-4" starts
    When the answer "not sure yet" arrives for work "CLR-4"
    Then "retention period" was asked about once

  Scenario: the loop escalates instead of running forever
    Given work "CLR-3" has requirements "Must keep invoices. AC-1: invoices are kept."
    And the judge answers "NEEDS_CLARIFICATION" missing "retention period" 3 times
    And the run for work "CLR-3" starts
    And the answer "maybe a year" arrives for work "CLR-3"
    When the answer "still undecided" arrives for work "CLR-3"
    Then the run is "escalated" for "clarification-rounds"
    And the judge was called 3 times
    And the run waited for answers 2 times
