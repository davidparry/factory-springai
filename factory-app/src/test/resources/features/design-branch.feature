@phase5
Feature: Design branch
  A READY verdict produces components, then risks, then a task plan, and every task must cite a
  requirement id a component on the draft cites. When the run wrote a requirement in a checkout,
  the design review then reads the draft and the plan against the product: it approves them, or
  sends the components, or the task plan alone, back for a round that is told what it found. A last
  round that still asks for changes waits for a person, and the technical design is told every
  finding.

  Scenario: a ready requirement produces a traceable task plan
    Given a READY verdict for "REQ-1" citing "AC-1"
    When the design branch runs
    Then components are produced
    And risks are produced
    And every task traces back to an acceptance criterion

  Scenario: an untraceable task fails its own step
    Given a READY verdict for "REQ-2" citing "AC-1"
    And the design model will invent a task with no source requirement
    When the design branch runs
    Then the task plan step fails traceability
    And 2 guardrail violations are counted for rule "traceability" on step "design.task-plan"
    And a guardrail violation is counted for rule "traceability" on step "run"

  Scenario: the design review approves a design that fits the product, and the technical design follows
    Given a READY verdict for "DRV-1" citing "AC-1"
    And this run wrote "REQ-101" in the petstore checkout
    When the design branch runs
    Then the run is "completed"
    And the design review approved round 1
    And step "design.components" was attempted 1 time
    And step "design.technical" was attempted 1 time
    And the technical design gained no architecture review

  Scenario: a component the product already has sends the components back, with the draft and the finding
    Given a READY verdict for "DRV-2" citing "AC-1"
    And this run wrote "REQ-102" in the petstore checkout
    And the design review finds a component the product already has, then approves the components drawn again
    When the design branch runs
    Then the run is "completed"
    And step "design.components" was attempted 2 times
    And step "design.task-plan" was attempted 2 times
    And step "architecture.design-review" was attempted 2 times
    And the design review approved round 2
    And the second components prompt holds the earlier draft and what the review found
    And the technical design was told what the review of round 1 found, which round 2 changed

  Scenario: task findings alone send only the task plan back
    Given a READY verdict for "DRV-3" citing "AC-1"
    And this run wrote "REQ-103" in the petstore checkout
    And the design review finds a task that is not tied to its criterion, then approves the new plan
    When the design branch runs
    Then the run is "completed"
    And step "design.components" was attempted 1 time
    And step "design.task-plan" was attempted 2 times
    And the second task plan prompt holds the earlier plan and what the review found

  Scenario: a last design round that still asks for changes waits for a person, whose approval lets it stand
    Given pack "architecture.design-review" asks a person
    And a READY verdict for "DRV-4" citing "AC-1"
    And this run wrote "REQ-104" in the petstore checkout
    And the design review finds a task that is not tied to its criterion in every round
    When the design branch runs
    Then the run is "waiting" for "awaiting-approval"
    And step "architecture.design-review" was attempted 2 times
    And step "design.technical" was attempted 0 times
    And a link for work "DRV-4" reaches inbox "local"
    When the person opens the link
    Then the page is open and titled "Review the architecture.design-review output"
    And the page says "still asks for changes on <strong>DRV-4</strong>"
    And the page offers "approve, needs-info, reject"
    When the person answers "approve"
    Then the answer is accepted
    And the run for work "DRV-4" becomes "completed"
    And the technical design was told what each round found, the last of which a person let stand
