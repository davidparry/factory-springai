# intake.feature

Cucumber feature in `factory-app`. Source: [factory-app/src/test/resources/features/intake.feature](../../../../factory-app/src/test/resources/features/intake.feature).

## The file

Work arrives as an application event, or as an Alertmanager webhook for health and guardrail alerts. Both are authenticated and both are idempotent on fingerprint.

Tags: `@phase6`, `@wip`.

Scenarios:

- an application event is accepted and enqueued
- a redelivered alert is ignored
- an unauthenticated webhook is rejected

## Training

1. What behavior does `intake.feature` specify?
2. Which scenarios does `intake.feature` hold?
3. Which classes run its steps?

### Answers

1. Work arrives as an application event, or as an Alertmanager webhook for health and guardrail alerts.
2. "an application event is accepted and enqueued", "a redelivered alert is ignored" and "an unauthenticated webhook is rejected".
3.  hold its step definitions, and [RunCucumberTest](../../../../factory-app/src/test/java/com/davidparry/factory/cucumber/RunCucumberTest.java) runs it. Its filter `not @wip` leaves out this whole feature, which is tagged `@wip`. 12 steps match no step definition yet.
