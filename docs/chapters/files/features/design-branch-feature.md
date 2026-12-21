# design-branch.feature

Cucumber feature in `factory-app`. Source: [factory-app/src/test/resources/features/design-branch.feature](../../../../factory-app/src/test/resources/features/design-branch.feature).

## The file

A READY verdict produces components, then risks, then a task plan, and every task must cite a requirement id a component on the draft cites. When the run wrote a requirement in a checkout, the design review then reads the draft and the plan against the product: it approves them, or sends the components, or the task plan alone, back for a round that is told what it found. A last round that still asks for changes waits for a person, and the technical design is told every finding.

Tags: `@phase5`.

Scenarios:

- a ready requirement produces a traceable task plan
- an untraceable task fails its own step
- the design review approves a design that fits the product, and the technical design follows
- a component the product already has sends the components back, with the draft and the finding
- task findings alone send only the task plan back
- a last design round that still asks for changes waits for a person, whose approval lets it stand

## Training

1. What behavior does `design-branch.feature` specify?
2. Which scenarios does `design-branch.feature` hold?
3. Which classes run its steps?

### Answers

1. A READY verdict produces components, then risks, then a task plan, and every task must cite a requirement id a component on the draft cites.
2. "a ready requirement produces a traceable task plan", "an untraceable task fails its own step", "the design review approves a design that fits the product, and the technical design follows", "a component the product already has sends the components back, with the draft and the finding", "task findings alone send only the task plan back" and "a last design round that still asks for changes waits for a person, whose approval lets it stand".
3. [DesignReviewSteps](../../../../factory-app/src/test/java/com/davidparry/factory/cucumber/DesignReviewSteps.java), [GuardrailSteps](../../../../factory-app/src/test/java/com/davidparry/factory/cucumber/GuardrailSteps.java), [HumanReviewSteps](../../../../factory-app/src/test/java/com/davidparry/factory/cucumber/HumanReviewSteps.java), [TestBranchSteps](../../../../factory-app/src/test/java/com/davidparry/factory/cucumber/TestBranchSteps.java) and [WorkflowSteps](../../../../factory-app/src/test/java/com/davidparry/factory/cucumber/WorkflowSteps.java) hold its step definitions, and [RunCucumberTest](../../../../factory-app/src/test/java/com/davidparry/factory/cucumber/RunCucumberTest.java) runs it.
