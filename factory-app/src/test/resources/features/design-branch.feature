@phase5
Feature: Design branch
  A READY verdict produces components, then risks, then a task plan, and every task must cite a
  requirement id a component on the draft cites. A plan that does not trace is sent back once with
  what is wrong, and after its tries the run escalates.

  Scenario: a ready requirement produces a traceable task plan
    Given work "DSN-1" has requirements "Must charge in EUR. AC-1: the charge is in EUR."
    And the judge answers "READY"
    And the design model names the components "Billing"
    When the run for work "DSN-1" starts
    Then the run is "completed"
    And components are produced
    And risks are produced
    And every task traces back to an acceptance criterion

  Scenario: an untraceable task fails its own step
    Given work "DSN-2" has requirements "Must charge in EUR. AC-1: the charge is in EUR."
    And the judge answers "READY"
    And the design model invents a task with no source requirement
    When the run for work "DSN-2" starts
    Then the run is "escalated" for "consecutive-failures"
    And step "design.task-plan" was attempted 3 times
    And step "design.components" was attempted 1 time
    And a guardrail violation is counted for rule "traceability"
