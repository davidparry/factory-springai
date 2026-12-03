# package-info

Package `com.davidparry.factory.domain.run`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/run/package-info.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/run/package-info.java).

## The type

A work's run, from intake to completion, as the factory's ports see it. `Runs` starts, answers and reads runs, which execute as Embabel agent processes; `IntakePump` feeds it the messages `RunIntake` delivers. Before any agent reads a requirements text or a person's answer, the input screen checks it, reporting each `ScreenDecision` to a `ScreenListener`, and a refusal escalates the run. `KillSwitch` stops runs in this process, and a start records its owner and risk tier. The other ports are `RunNotice` for status changes, `RunArchive` for a completed run, `SecretSource` for secrets, and the human types that hold a run for a person's decision.

Types in this package:

- [HumanDecision](HumanDecision.md)
- [HumanDelivery](HumanDelivery.md)
- [HumanLink](HumanLink.md)
- [HumanNotice](HumanNotice.md)
- [HumanNotifier](HumanNotifier.md)
- [HumanRequest](HumanRequest.md)
- [HumanRequestStatus](HumanRequestStatus.md)
- [IntakeMessage](IntakeMessage.md)
- [IntakePump](IntakePump.md)
- [KillSwitch](KillSwitch.md)
- [LinkTarget](LinkTarget.md)
- [RequestTokens](RequestTokens.md)
- [RiskTier](RiskTier.md)
- [RunArchive](RunArchive.md)
- [RunGovernance](RunGovernance.md)
- [RunIntake](RunIntake.md)
- [RunNotice](RunNotice.md)
- [RunRequest](RunRequest.md)
- [RunResult](RunResult.md)
- [RunState](RunState.md)
- [RunStatus](RunStatus.md)
- [Runs](Runs.md)
- [ScreenDecision](ScreenDecision.md)
- [ScreenListener](ScreenListener.md)
- [SecretSource](SecretSource.md)
- [StatusNotice](StatusNotice.md)
- [UnownedStart](UnownedStart.md)

## Training

1. What is the package `com.davidparry.factory.domain.run` for?
2. Which types does it hold?

### Answers

1. A work's run, from intake to completion, as the factory's ports see it.
2. `HumanDecision`, `HumanDelivery`, `HumanLink`, `HumanNotice`, `HumanNotifier`, `HumanRequest`, `HumanRequestStatus`, `IntakeMessage`, `IntakePump`, `KillSwitch`, `LinkTarget`, `RequestTokens`, `RiskTier`, `RunArchive`, `RunGovernance`, `RunIntake`, `RunNotice`, `RunRequest`, `RunResult`, `RunState`, `RunStatus`, `Runs`, `ScreenDecision`, `ScreenListener`, `SecretSource`, `StatusNotice`, `UnownedStart`.
