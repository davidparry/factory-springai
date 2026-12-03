@phase2
Feature: Memory contexts
  A run names the contexts it belongs to, such as its product. What people answered in a run that
  completed is copied to those contexts and learned as propositions in DICE, so the next run for
  the same product starts with it and a run for another product does not see it.

  Scenario: the next requirement for the same product starts with the answers already given
    Given a run for work "MEM-1" in product "billing" completed after the answer "Q: currency? A: EUR"
    And work "MEM-2" has requirements "Refunds go back to the card. AC-1: the refund reaches the card."
    And the judge answers "NEEDS_CLARIFICATION"
    When the run for work "MEM-2" in product "billing" starts
    Then product "billing" remembers "Q: currency? A: EUR"
    And the judge's prompt lists "Q: currency? A: EUR" as an earlier answer

  Scenario: a requirement for another product does not see them
    Given a run for work "MEM-3" in product "billing" completed after the answer "Q: retention? A: 90 days"
    And work "MEM-4" has requirements "Search returns invoices. AC-1: an invoice is found by number."
    And the judge answers "NEEDS_CLARIFICATION"
    When the run for work "MEM-4" in product "search" starts
    Then the judge's prompt does not contain "Q: retention? A: 90 days"
