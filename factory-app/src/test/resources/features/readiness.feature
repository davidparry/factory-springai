@phase3
Feature: Readiness verdict
  The judge proposes a verdict in its schema; code decides. READY needs a cited acceptance
  criterion and no open blocking questions, and a READY verdict that cites nothing is downgraded to
  NEEDS_CLARIFICATION by code, not by the model.

  Scenario: complete requirements are ready
    Given work "RDY-1" has requirements "Must charge in EUR. AC-1: the charge is in EUR. AC-2: the receipt shows EUR."
    And the judge answers "READY" citing "AC-1"
    And the design model names the components "Billing"
    When the run for work "RDY-1" starts
    Then the run is "completed"
    And the verdict is "READY"
    And the verdict cites "AC-1"

  Scenario: ambiguous requirements need clarification
    Given work "RDY-2" has requirements "Must keep invoices. AC-1: invoices are kept."
    And the judge answers "NEEDS_CLARIFICATION" missing "retention period"
    When the run for work "RDY-2" starts
    Then the run is "waiting" for "awaiting-answers"
    And the verdict is "NEEDS_CLARIFICATION"
    And "retention period" is asked about

  Scenario: READY without a citation is downgraded by code, not by the model
    Given work "RDY-4" has requirements "Must keep invoices. AC-1: invoices are kept."
    And the judge answers "READY" citing nothing
    When the run for work "RDY-4" starts
    Then the run is "waiting" for "awaiting-answers"
    And the verdict is "NEEDS_CLARIFICATION"
    And "cited acceptance criterion" is asked about

  @wip
  Scenario: contradictory requirements never return READY
    Given work "RDY-3" has requirements whose acceptance criteria contradict each other
    And the judge answers "READY" citing "AC-1"
    When the run for work "RDY-3" starts
    Then the verdict is "NEEDS_CLARIFICATION"
