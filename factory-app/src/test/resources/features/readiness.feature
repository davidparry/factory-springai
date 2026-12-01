@phase3
Feature: Readiness verdict
  The decision model proposes a verdict; code decides. READY needs a cited acceptance criterion
  and no open blocking questions, and anything ambiguous falls back to NEEDS_CLARIFICATION.

  Scenario: complete requirements are ready
    Given requirements "REQ-1" with acceptance criteria "AC-1, AC-2"
    And the decision model will answer READY citing AC-1
    When the requirements are evaluated
    Then the verdict is READY
    And the verdict cites "AC-1"

  Scenario: ambiguous requirements need clarification
    Given requirements "REQ-2" with acceptance criteria "AC-1"
    And the decision model will answer NEEDS_CLARIFICATION missing "retention period"
    When the requirements are evaluated
    Then the verdict is NEEDS_CLARIFICATION
    And "retention period" is listed as missing

  @wip
  Scenario: contradictory requirements never return READY
    Given requirements "REQ-3" whose acceptance criteria contradict each other
    And the decision model will answer READY citing AC-1
    When the requirements are evaluated
    Then the verdict is NEEDS_CLARIFICATION

  @wip
  Scenario: READY without a citation is downgraded by code, not by the model
    Given requirements "REQ-4" with acceptance criteria "AC-1"
    And the decision model will answer READY citing nothing
    When the requirements are evaluated
    Then the verdict is NEEDS_CLARIFICATION
    And a guardrail violation is counted for rule "ready-without-citation"
