@phase2
Feature: Context budget
  Every agent knows the window of the model it calls. Embabel measures each prompt before it is
  sent, and one larger than the window fails the step as context-budget without calling the
  model: nothing is trimmed or compacted to make it fit.

  Scenario: requirements too large for the judge's window fail the run before any call
    Given work "CTX-1" has requirements of 20000 words
    When the run for work "CTX-1" starts
    Then the run is "failed" for "context-budget"
    And the judge was called 0 times
    And a guardrail violation is counted for rule "context-budget"

  Scenario: an answer that overflows the judge's window fails the next round instead of being cut
    Given work "CTX-2" has requirements "Must charge in EUR. AC-1: the charge is in EUR."
    And the judge answers "NEEDS_CLARIFICATION"
    And the run for work "CTX-2" starts
    And the run is "waiting" for "awaiting-answers"
    When an answer of 20000 words arrives for work "CTX-2"
    Then the run is "failed" for "context-budget"
    And the judge was called 1 time
