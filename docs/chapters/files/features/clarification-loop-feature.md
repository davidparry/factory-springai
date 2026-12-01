# clarification-loop.feature

Cucumber feature in `factory-app`. Source: [factory-app/src/test/resources/features/clarification-loop.feature](../../../../factory-app/src/test/resources/features/clarification-loop.feature).

## The file

Questions go out, answers come back into memory, and the loop is bounded so a stubborn requirement escalates to a human instead of burning budget.

Tags: `@phase4`.

Scenarios:

- questions are sent when the verdict needs clarification `@wip`
- answers resume the run
- a question already asked is not asked twice `@wip`
- the loop escalates instead of running forever

## Training

1. What behavior does `clarification-loop.feature` specify?
2. Which scenarios does `clarification-loop.feature` hold?
3. Which classes run its steps?

### Answers

1. Questions go out, answers come back into memory, and the loop is bounded so a stubborn requirement escalates to a human instead of burning budget.
2. "questions are sent when the verdict needs clarification", "answers resume the run", "a question already asked is not asked twice" and "the loop escalates instead of running forever".
3. [ReadinessSteps](../../../../factory-app/src/test/java/com/davidparry/factory/cucumber/ReadinessSteps.java) holds its step definitions, and [RunCucumberTest](../../../../factory-app/src/test/java/com/davidparry/factory/cucumber/RunCucumberTest.java) runs it. Its filter `not @wip` leaves out the scenarios tagged `@wip`. 6 steps match no step definition yet.
