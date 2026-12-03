@phase2
Feature: Human review
  A rule in an agent's pack stops the run for a person: after so many failed tries, or to review
  what the agent produced. The run waits on Embabel's awaitable, the person gets a link, the page
  shows what happened and a form, and their answer, always JSON the form allows, is written to the
  run's blackboard and decides how the run goes on.

  Scenario: a step that fails verification three times waits for a person, who sends it back with a note
    Given pack "design.components" asks a person
    And work "HUM-1" has requirements "Must charge in EUR. AC-1: the charge is in EUR."
    And the judge answers "READY"
    And the design model cites a requirement that is not there 6 times
    When the run for work "HUM-1" starts
    Then the run is "waiting" for "awaiting-decision"
    And step "design.components" was attempted 3 times
    And a link for work "HUM-1" reaches inbox "local"
    When the person opens the link
    Then the page is open and titled "Decide how design.components goes on"
    And the page says "after 3 failed tries in a row"
    And the page offers "proceed, needs-info, reject"
    Given the design model names the components "Billing"
    When the person answers "needs-info" with the comment "Cite AC-1, the only requirement."
    Then the answer is accepted
    And the run for work "HUM-1" becomes "completed"
    And the design model was asked again with the note "Cite AC-1, the only requirement."
    And the person's decision for work "HUM-1" is "needs-info"

  Scenario: a review rule holds the run until a person approves the output, once
    Given pack "design.risks" asks a person
    And work "HUM-2" has requirements "Must charge in EUR. AC-1: the charge is in EUR."
    And the judge answers "READY"
    And the design model names the components "Billing"
    When the run for work "HUM-2" starts
    Then the run is "waiting" for "awaiting-approval"
    And a link for work "HUM-2" reaches inbox "local"
    When the person opens the link
    Then the page is open and titled "Review the design.risks output"
    And the page says "a charge in the wrong currency"
    When the person answers "approve"
    Then the answer is accepted
    And the run for work "HUM-2" becomes "completed"
    When the person sends the same answer again
    Then the answer stands as it was recorded
    When the person answers "reject"
    Then the answer is refused with 409 "answered"

  Scenario: an answer the form does not allow is refused, and a rejection fails the run
    Given pack "design.components" asks a person
    And work "HUM-3" has requirements "Must keep a ledger. AC-1: every charge is in the ledger."
    And the judge answers "READY"
    And the design model names the components "Ledger"
    When the run for work "HUM-3" starts
    Then the run is "waiting" for "awaiting-approval"
    And a link for work "HUM-3" reaches inbox "local"
    When the person opens the link
    Then the page says "named <strong>Ledger</strong> on <strong>HUM-3</strong>"
    When the person answers "needs-info" without a comment
    Then the answer is refused with 422 "invalid" at "/comment"
    And the run for work "HUM-3" is still "waiting"
    When the person answers "reject"
    Then the answer is accepted
    And the run for work "HUM-3" becomes "failed" for "rejected-by-person"
