@phase2
Feature: Context budget
  Every agent knows the window of the model it calls. Its fixed prompt is measured once, and the
  memory it reads is fitted into what is left, by priority, before anything is sent.

  Scenario: prior answers that overflow the judge's window are cut and the cut is named
    Given work "CTX-1" has requirements "Must charge in EUR. AC-1: the charge is in EUR."
    And work "CTX-1" has 40 long prior answers
    And the memory selector is unsure which answers matter
    And the judge answers "READY"
    When the readiness step runs for work "CTX-1"
    Then the judge's prompt holds the newest answer but not the oldest
    And the judge's prompt lists the omitted memory
    And the context tokens are recorded for step "readiness" with outcome "fallback"

  Scenario: requirements too large for the judge's window are refused before any call
    Given work "CTX-2" has requirements of 60000 words
    When the readiness step runs for work "CTX-2"
    Then the step is refused for "context-budget" without calling the model
    And a guardrail violation is counted for rule "context-budget"
