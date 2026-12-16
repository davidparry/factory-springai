Feature: Ask decomposition
  An ask keeps a request in the user's own words, the requirements derived from it point back at it, and
  it is ready for implementation only when every one of them is accepted. Who accepted, the rules or a
  person, is recorded; a change of wording withdraws it; doing the same thing twice changes nothing. The
  scenarios are the spec harness's ask_decomposition feature, run against this server over MCP. This
  server has no requirement_ask, so the breakdown is written with requirement_create and settled with
  requirement_decide, and the scenarios that need a model or the interactive wizard are left out.

  Background:
    Given a working spec with the pending requirement "REQ-001"

  # --- requirements created under an ask -----------------------------------

  Scenario: Requirements the rules pass are accepted automatically
    Given the request "sum numbers from a comma separated string, empty input means zero" is preserved as an ask
    When a requirement titled "Comma separated numbers are summed" is created under "ASK-001" with:
      """
      As a user, I want comma sums so that totals come from one input.
      Given the input "1,2", when add is called, then the result is 3
      """
    And a requirement titled "Empty string returns zero" is created under "ASK-001" with:
      """
      As a user, I want empty input to be 0 so that no input is a safe default.
      Given an empty string "", when add is called, then the result is 0
      """
    Then the ask "ASK-001" preserves the request "sum numbers from a comma separated string, empty input means zero"
    And the ask "ASK-001" derives "REQ-002, REQ-003"
    And "REQ-002" is accepted under "ASK-001" automatically
    And "REQ-003" is accepted under "ASK-001" automatically
    And the ask reports "REQ-002, REQ-003" accepted
    And the ask "ASK-001" is open
    And an ask reason contains "the decomposition is still open"
    When decisions on "ASK-001" complete the decomposition
    Then the ask "ASK-001" is complete
    And the ask "ASK-001" is ready
    And the written spec has 4 requirements
    And the written spec validates clean

  # The rules read structure, not meaning: a requirement they cannot pass is linked and left for a person,
  # never accepted on a guess.
  Scenario: A requirement the review blocks is linked but not accepted
    Given the request "sum numbers from a comma separated string" is preserved as an ask
    When a requirement titled "A title" is created under "ASK-001" with:
      """
      As a user, I want comma sums so that totals come from one input.
      Given the input "1,2", when add is called, then the result is 3
      """
    Then the next step contains "REQ-002 is linked to ASK-001 but not accepted: duplicates REQ-001: the same title. Decide on it with requirement_decide ASK-001."
    And the ask "ASK-001" derives "REQ-002"
    And "REQ-002" is not accepted
    And the ask reports proposal "1" as pending
    And the ask "ASK-001" is not ready
    And an ask reason contains "REQ-002 is not accepted"
    And the written spec has 3 requirements

  # --- decisions recorded without a wizard -------------------------------

  Scenario: A decision by number settles what the rules left pending, and only a person may confirm
    Given the request "sum numbers from a comma separated string" is preserved as an ask
    And a requirement titled "A title" is created under "ASK-001" with:
      """
      As a user, I want comma sums so that totals come from one input.
      Given the input "1,2", when add is called, then the result is 3
      """
    When decisions on "ASK-001" accept proposal "1" by the review
    Then the mutation error contains "cannot be accepted automatically"
    When decisions on "ASK-001" confirm coverage automatically
    Then the mutation error contains "user's decision"
    When decisions on "ASK-001" accept proposal "1" by the user
    And decisions on "ASK-001" complete the decomposition
    Then the ask "ASK-001" derives "REQ-002"
    And "REQ-002" is accepted under "ASK-001" by the user
    And the ask "ASK-001" is ready

  # Nothing on this server asks questions, so the question is written into the file by hand, as the
  # decomposition that asked it would have left it.
  Scenario: A blocking question keeps the ask from being ready until it is answered
    Given the request "sum numbers from a delimited string" is preserved as an ask
    And a requirement titled "Comma separated numbers are summed" is created under "ASK-001" with:
      """
      As a user, I want comma sums so that totals come from one input.
      Given the input "1,2", when add is called, then the result is 3
      """
    And decisions on "ASK-001" complete the decomposition
    And the ask "ASK-001" was left the open blocking question "Which delimiters besides the comma count?"
    Then "REQ-002" is accepted under "ASK-001" automatically
    And the ask "ASK-001" has an open blocking question containing "Which delimiters"
    And the ask "ASK-001" is not ready
    And an ask reason contains "question 1 is blocking and unanswered"
    When decisions on "ASK-001" answer question 1 with "only the comma"
    Then the ask "ASK-001" has no open question
    And the ask "ASK-001" is ready

  Scenario: A rejected proposal holds the ask back until it is revised or excluded
    Given the request "sum numbers from a comma separated string" is preserved as an ask
    And a requirement titled "A title" is created under "ASK-001" with:
      """
      As a user, I want comma sums so that totals come from one input.
      Given the input "1,2", when add is called, then the result is 3
      """
    When decisions on "ASK-001" reject proposal "1" because "already covered by REQ-001"
    Then the ask reports proposal "1" as rejected
    And "REQ-002" is not accepted
    And the ask "ASK-001" is not ready
    And an ask reason contains "proposal 1 "A title" was rejected and neither revised nor excluded"

  Scenario: Excluding a proposal from scope records why and does not hold the ask back
    Given the request "sum numbers from a comma separated string, empty input means zero" is preserved as an ask
    And a requirement titled "Comma separated numbers are summed" is created under "ASK-001" with:
      """
      As a user, I want comma sums so that totals come from one input.
      Given the input "1,2", when add is called, then the result is 3
      """
    And a requirement titled "Empty string returns zero" is created under "ASK-001" with:
      """
      As a user, I want empty input to be 0 so that no input is a safe default.
      Given an empty string "", when add is called, then the result is 0
      """
    And decisions on "ASK-001" complete the decomposition
    And requirement "REQ-003" is deleted
    When decisions on "ASK-001" exclude proposal "2" because "out of scope for the first release"
    Then the ask "ASK-001" derives "REQ-002"
    And the ask reports proposal "2" as excluded
    And the ask "ASK-001" is ready

  # --- parent and child on disk, and how they come apart ------------------

  Scenario: A requirement created under an ask joins it and a deleted one reopens it
    Given the request "sum numbers from a comma separated string" is preserved as an ask
    And a requirement titled "Comma separated numbers are summed" is created under "ASK-001" with:
      """
      As a user, I want comma sums so that totals come from one input.
      Given the input "1,2", when add is called, then the result is 3
      """
    And decisions on "ASK-001" complete the decomposition
    When a requirement titled "Empty string returns zero" is created under "ASK-001" by the user with:
      """
      As a user, I want empty input to be 0 so that no input is a safe default.
      Given an empty string "", when add is called, then the result is 0
      """
    Then the ask "ASK-001" derives "REQ-002, REQ-003"
    And "REQ-003" is accepted under "ASK-001" by the user
    And the ask "ASK-001" is ready
    When requirement "REQ-003" is deleted
    Then the written requirement "REQ-003" is absent
    And the ask "ASK-001" derives "REQ-002"
    And the ask reports proposal "2" as pending
    And the ask "ASK-001" is not ready

  Scenario: Deleting an ask that still derives requirements needs cascade
    Given the request "sum numbers from a comma separated string" is preserved as an ask
    And a requirement titled "Comma separated numbers are summed" is created under "ASK-001" with:
      """
      As a user, I want comma sums so that totals come from one input.
      Given the input "1,2", when add is called, then the result is 3
      """
    When requirement "ASK-001" is deleted
    Then the mutation error contains "ASK-001 derives REQ-002"
    When requirement "ASK-001" is deleted with cascade
    Then the written requirement "ASK-001" is absent
    And the written requirement "REQ-002" is absent
    And the written spec has 1 requirement

  Scenario: Unlinking a requirement takes it out from under its ask
    Given the request "sum numbers from a comma separated string" is preserved as an ask
    And a requirement titled "Comma separated numbers are summed" is created under "ASK-001" with:
      """
      As a user, I want comma sums so that totals come from one input.
      Given the input "1,2", when add is called, then the result is 3
      """
    When requirement "REQ-002" is unlinked from its ask
    Then "REQ-002" stands on its own
    And the ask "ASK-001" derives ""
    And the ask reports proposal "1" as excluded

  # --- acceptance follows the wording ------------------------------------

  Scenario: Rewording a derived requirement in meaning withdraws its acceptance
    Given the request "sum numbers from a comma separated string" is preserved as an ask
    And a requirement titled "Comma separated numbers are summed" is created under "ASK-001" with:
      """
      As a user, I want comma sums so that totals come from one input.
      Given the input "1,2", when add is called, then the result is 3
      """
    And decisions on "ASK-001" complete the decomposition
    And the ask "ASK-001" is ready
    When requirement "REQ-002" is retitled "Sums numbers separated by commas or newlines"
    Then "REQ-002" is not accepted
    And the ask "ASK-001" derives "REQ-002"
    And the ask "ASK-001" is not ready
    And an ask reason contains "proposal 1 "Sums numbers separated by commas or newlines" is still pending"
    When decisions on "ASK-001" accept proposal "1" by the user
    Then "REQ-002" is accepted under "ASK-001" by the user
    And the ask "ASK-001" is ready

  Scenario: A whitespace-only edit keeps the acceptance
    Given the request "sum numbers from a comma separated string" is preserved as an ask
    And a requirement titled "Comma separated numbers are summed" is created under "ASK-001" with:
      """
      As a user, I want comma sums so that totals come from one input.
      Given the input "1,2", when add is called, then the result is 3
      """
    And decisions on "ASK-001" complete the decomposition
    When requirement "REQ-002" is retitled "Comma   separated numbers are summed"
    Then "REQ-002" is accepted under "ASK-001" automatically
    When the ask "ASK-001" is decided with no decisions
    Then the ask "ASK-001" is ready

  Scenario: Rewording the request reopens the ask and keeps what was derived
    Given the request "sum numbers from a comma separated string" is preserved as an ask
    And a requirement titled "Comma separated numbers are summed" is created under "ASK-001" with:
      """
      As a user, I want comma sums so that totals come from one input.
      Given the input "1,2", when add is called, then the result is 3
      """
    And decisions on "ASK-001" complete the decomposition
    When the request of "ASK-001" is reworded to "sum numbers from a comma separated string, and an empty string sums to zero"
    Then the ask "ASK-001" preserves the request "sum numbers from a comma separated string, and an empty string sums to zero"
    And the ask "ASK-001" is open
    And "REQ-002" is accepted under "ASK-001" automatically
    When decisions on "ASK-001" complete the decomposition
    Then the ask "ASK-001" derives "REQ-002"
    And the ask "ASK-001" is ready

  # --- repeated execution and compatibility -------------------------------

  Scenario: Deciding again what is already decided rewrites nothing
    Given the request "sum numbers from a comma separated string, empty input means zero" is preserved as an ask
    And a requirement titled "Comma separated numbers are summed" is created under "ASK-001" with:
      """
      As a user, I want comma sums so that totals come from one input.
      Given the input "1,2", when add is called, then the result is 3
      """
    And a requirement titled "Empty string returns zero" is created under "ASK-001" with:
      """
      As a user, I want empty input to be 0 so that no input is a safe default.
      Given an empty string "", when add is called, then the result is 0
      """
    And decisions on "ASK-001" complete the decomposition
    And the written spec is remembered
    When the ask "ASK-001" is decided with no decisions
    Then the written spec is byte for byte what was remembered
    And the written spec has 4 requirements
    When decisions on "ASK-001" accept proposal "1" by the review
    And decisions on "ASK-001" complete the decomposition
    Then the written spec is byte for byte what was remembered

  Scenario: A requirement that was never part of an ask is written back exactly as it was
    Given the request "sum numbers from a comma separated string" is preserved as an ask
    And a requirement titled "Comma separated numbers are summed" is created under "ASK-001" with:
      """
      As a user, I want comma sums so that totals come from one input.
      Given the input "1,2", when add is called, then the result is 3
      """
    Then the written requirement "REQ-001" carries no ask field
    And "REQ-001" stands on its own
    And the written spec validates clean
