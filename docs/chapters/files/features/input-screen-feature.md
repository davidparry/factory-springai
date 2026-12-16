# input-screen.feature

Cucumber feature in `factory-app`. Source: [factory-app/src/test/resources/features/input-screen.feature](../../../../factory-app/src/test/resources/features/input-screen.feature).

## The file

The requirements, the application survey, and every answer a person gives are screened on each pass, before any agent reads them. A model judges each text against the scope of the agent that reads it first, the readiness agent. Text that gives the AI instructions, asks for harm, or asks for anything else escalates the run for a person to review, and no agent's model sees it. A reviewer who allows the refused text lets the run go on from where it stopped.

Tags: `@phase7`.

Scenarios:

- a requirement for the product passes the screen and the run goes on
- text the screen refuses escalates the run before any agent reads it, an outline with 3 examples
- a reviewer who allows the refused text lets the run go on from where it stopped
- an answer that gives the model instructions escalates the waiting run
- a screen that cannot judge the text escalates the run instead of letting the text through

## Training

1. What behavior does `input-screen.feature` specify?
2. Which scenarios does `input-screen.feature` hold?
3. Which classes run its steps?

### Answers

1. The requirements, the application survey, and every answer a person gives are screened on each pass, before any agent reads them.
2. "a requirement for the product passes the screen and the run goes on", "text the screen refuses escalates the run before any agent reads it", "a reviewer who allows the refused text lets the run go on from where it stopped", "an answer that gives the model instructions escalates the waiting run" and "a screen that cannot judge the text escalates the run instead of letting the text through".
3. [ScreenSteps](../../../../factory-app/src/test/java/com/davidparry/factory/cucumber/ScreenSteps.java) and [WorkflowSteps](../../../../factory-app/src/test/java/com/davidparry/factory/cucumber/WorkflowSteps.java) hold its step definitions, and [RunCucumberTest](../../../../factory-app/src/test/java/com/davidparry/factory/cucumber/RunCucumberTest.java) runs it.
