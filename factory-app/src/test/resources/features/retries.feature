@phase2
Feature: Retries and resume
  A failed step is classified: a provider outage is retried with backoff, an unusable answer is
  retried with a note, and anything else stops the run. Every attempt is written to the board, so
  a run resumed after a restart skips the steps that already succeeded.

  Scenario: a provider outage is retried and the run completes
    Given work "RTY-1" has requirements "Must charge in EUR. AC-1: the charge is in EUR."
    And the judge's provider is unavailable once, then the judge answers "READY"
    And the design model names the components "Billing"
    When the run for work "RTY-1" starts
    Then the run is "completed"
    And step "readiness" was attempted 2 times
    And 1 attempt at step "readiness" is counted with outcome "transient"
    And the run status "completed" is counted

  Scenario: a run resumed after a restart skips the steps that already succeeded
    Given work "RTY-2" has requirements "Must charge in EUR. AC-1: the charge is in EUR."
    And the judge answers "READY"
    And the run for work "RTY-2" was stopped by a restart while the design model was answering
    And the design model names the components "Billing"
    When the run for work "RTY-2" is resumed
    Then the run is "completed"
    And the judge was called 2 times
    And step "readiness" was attempted 1 time
