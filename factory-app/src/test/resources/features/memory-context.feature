@phase2
Feature: Memory contexts
  A run names the contexts it belongs to, such as its product. What people answered in a run that
  completed is promoted to those contexts, so the next run for the same product starts with it and
  a run for another product does not see it.

  Scenario: the next requirement for the same product starts with the answers already given
    Given a run for work "MEM-1" in product "billing" completed after the answer "Q: currency? A: EUR"
    And work "MEM-2" has requirements "Refunds go back to the card. AC-1: the refund reaches the card."
    And the judge answers "NEEDS_CLARIFICATION"
    When the run for work "MEM-2" in product "billing" starts
    Then product "billing" remembers "Q: currency? A: EUR" as a pinned answer
    And the judge's prompt contains "Q: currency? A: EUR" once

  Scenario: a requirement for another product does not see them
    Given a run for work "MEM-3" in product "billing" completed after the answer "Q: retention? A: 90 days"
    And work "MEM-4" has requirements "Search returns invoices. AC-1: an invoice is found by number."
    And the judge answers "NEEDS_CLARIFICATION"
    When the run for work "MEM-4" in product "search" starts
    Then the judge's prompt does not contain "Q: retention? A: 90 days"

  Scenario: a product with many prior answers keeps every one on the board and the prompt names what it leaves out
    Given work "MEM-5" has requirements "Invoices are charged monthly. AC-1: an invoice is charged each month."
    And work "MEM-5" has 20 long prior answers
    And the judge answers "READY", unsure at each step which answers matter
    And the design model names the components "Billing"
    When the run for work "MEM-5" in product "billing" starts
    Then the run is "completed"
    And work "MEM-6" has requirements "Refunds go back to the card. AC-1: the refund reaches the card."
    And the judge answers "NEEDS_CLARIFICATION", unsure at each step which answers matter
    When the run for work "MEM-6" in product "billing" starts
    Then the judge's prompt contains "Q: question 20?"
    And the judge's prompt lists the omitted memory
    And the judge's prompt does not contain "Compacted"
    And no entry on the board of work "MEM-6" is hidden
    And work "MEM-7" has requirements "Search returns invoices. AC-1: an invoice is found by number."
    And the judge answers "NEEDS_CLARIFICATION"
    When the run for work "MEM-7" in product "search" starts
    Then the judge's prompt does not contain "Q: question 20?"

  @phase2
  Scenario: a newer answer to the same question replaces the older one in the prompt and the board keeps both
    Given work "MEM-8" has requirements "Invoices are charged monthly. AC-1: an invoice is charged each month."
    And work "MEM-8" has 4 long prior answers
    And work "MEM-8" has the prior answer "Q: question 1? A: invoices are charged weekly now"
    And the judge answers "NEEDS_CLARIFICATION"
    When the run for work "MEM-8" starts
    Then the judge's prompt contains "Q: question 1? A: invoices are charged weekly now" once
    And the judge's prompt contains "Answers replaced by a newer answer to the same question:" once
    And the judge's prompt does not contain "Q: question 1? A: answer words"
    And the judge's prompt contains "Q: question 4? A: answer words"
    And no entry on the board of work "MEM-8" is hidden
    And the board of work "MEM-8" still holds the prior answer "Q: question 1? A: answer words"
