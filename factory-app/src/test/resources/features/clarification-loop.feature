@phase4
Feature: Clarification loop
  Questions go out, answers come back into memory, and the loop is bounded so a stubborn
  requirement escalates to a human instead of burning budget.

  @wip
  Scenario: questions are sent when the verdict needs clarification
    Given requirements "REQ-2" that need clarification about "retention period"
    When the requirements are evaluated
    Then at most 5 questions are published
    And the run is paused awaiting answers

  Scenario: answers resume the run
    Given a run paused on "REQ-2" awaiting answers
    When the answer "retain for 90 days" arrives
    Then the answer is written to memory
    And the requirements are evaluated again

  @wip
  Scenario: a question already asked is not asked twice
    Given a run paused on "REQ-2" that already asked about "retention period"
    When the decision model asks about "retention period" again
    Then no duplicate question is published

  Scenario: the loop escalates instead of running forever
    Given a run on "REQ-5" that has asked for answers in 2 clarification rounds
    And the decision model will answer NEEDS_CLARIFICATION missing "retention period"
    When the answer "still undecided" arrives
    Then the run is escalated to a human
    And no further question is published
