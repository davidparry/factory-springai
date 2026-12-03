@phase2
Feature: Retries and resume
  A failed step is classified: a provider outage or an unusable answer is retried by Embabel's
  action retry, after its backoff, and anything else stops the run. Every attempt is written to the
  run's blackboard. A run is checkpointed to the board backend when it waits for a person, so it
  survives a restart and goes on from where it waited; a run stopped by a restart before it ever
  waited has no checkpoint, and its next start begins it again.

  Scenario: a provider outage is retried and the run completes
    Given work "RTY-1" has requirements "Must charge in EUR. AC-1: the charge is in EUR."
    And the judge's provider is unavailable once, then the judge answers "READY"
    And the design model names the components "Billing"
    When the run for work "RTY-1" starts
    Then the run is "completed"
    And step "readiness" was attempted 2 times
    And 1 attempt at step "readiness" is counted with outcome "transient"
    And the run status "completed" is counted

  Scenario: a run waiting for answers goes on after a restart from its checkpoint
    Given work "RTY-2" has requirements "Must charge in EUR. AC-1: the charge is in EUR."
    And the judge answers "NEEDS_CLARIFICATION"
    And the run for work "RTY-2" starts
    And the run is "waiting" for "awaiting-answers"
    And the factory restarts
    And the judge answers "READY"
    And the design model names the components "Billing"
    When the answer "Q: currency? A: EUR" arrives for work "RTY-2"
    Then the run is "completed"
    And the judge was called 2 times
    And step "readiness" was attempted 2 times

  Scenario: a run stopped by a restart before it waited starts over
    Given work "RTY-3" has requirements "Must charge in EUR. AC-1: the charge is in EUR."
    And the judge answers "READY"
    And the run for work "RTY-3" was stopped by a restart as "design.components" began
    And the judge answers "READY"
    And the design model names the components "Billing"
    When the run for work "RTY-3" starts
    Then the run is "completed"
    And the judge was called 2 times
    And step "readiness" was attempted 1 time
