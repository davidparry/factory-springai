Feature: Spec reading
  list_requirements lists every requirement with the file it lives in, and get_requirement shows one with
  where its scenario, steps, test and code go, so every next action starts from the spec. The scenarios are
  the spec harness's spec_reading feature, run against this server over MCP.

  Scenario: Listing requirements shows ids, titles, and statuses
    Given a valid pending requirement "REQ-001"
    And an implemented requirement "REQ-002" with a scenario tagged in its feature file
    When the requirements are listed
    Then 2 requirements are listed
    And the listing has "REQ-001" titled "A title" with status "pending"
    And the listing has "REQ-002" titled "A title" with status "implemented"

  Scenario: Listing names the spec file each requirement lives in
    Given a valid pending requirement "REQ-001"
    When the requirements are listed
    Then the listing puts "REQ-001" in "requirements/requirements.json"

  # The spec tool named the workshop kata's classes whatever the project, and the factory's agents were
  # given those answers, so the locations are kept as it gave them.
  Scenario: Showing a requirement enriches it with locations and a workflow hint
    Given a valid pending requirement "REQ-001"
    When the requirement "REQ-001" is shown
    Then the shown requirement has id "REQ-001" and status "pending"
    And the shown requirement points at steps "kata/src/test/java/com/davidparry/workshop/kata/StringCalculatorSteps.java", tests "kata/src/test/java/com/davidparry/workshop/kata/StringCalculatorTest.java", and production "kata/src/main/java/com/davidparry/workshop/kata/StringCalculator.java"
    And the shown feature location is "features/x.feature"
    And the shown workflow hint mentions "@REQ-001"

  Scenario: Showing an unknown id points to list_requirements
    Given a valid pending requirement "REQ-001"
    When showing the requirement "REQ-999" fails
    Then the spec reading error is "No requirement with id 'REQ-999'. Call list_requirements to see valid ids."
