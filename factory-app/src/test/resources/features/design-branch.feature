@phase5
Feature: Design branch
  A READY verdict produces components, then risks, then a task plan, and every task must cite a
  requirement id a component on the draft cites.

  Scenario: a ready requirement produces a traceable task plan
    Given a READY verdict for "REQ-1" citing "AC-1"
    When the design branch runs
    Then components are produced
    And risks are produced
    And every task traces back to an acceptance criterion

  Scenario: an untraceable task fails its own step
    Given a READY verdict for "REQ-2" citing "AC-1"
    And the design model will invent a task with no source requirement
    When the design branch runs
    Then the task plan step fails traceability
    And 2 guardrail violations are counted for rule "traceability" on step "design.task-plan"
    And a guardrail violation is counted for rule "traceability" on step "run"
