# CODEOWNERS

GitHub code owners file in `.github`. Source: [.github/CODEOWNERS](../../../../.github/CODEOWNERS).

## The file

Who reviews a change to the code and data that check the factory's work. A pull request that touches one of these paths waits for a code owner only when branch protection on trunk requires a review from code owners; without that rule this file only asks for a review.

The improvement loop's allowlist refuses the same code (GitHubChangePublisher.VERIFIERS), so a change the factory proposes never reaches it. This file covers a change a person makes.

Paths and their owners:

- Every guard: the output checks, the cost guard and the metric tag guard. `/factory-core/src/main/java/**/*Guard.java`, owned by @davidparry.
- How criteria are read, numbered and found to conflict, and which guard each agent is given. `/factory-core/src/main/java/com/davidparry/factory/domain/memory/RequirementIds.java`, `/factory-core/src/main/java/com/davidparry/factory/domain/readiness/CriteriaConflicts.java`, `/factory-core/src/main/java/com/davidparry/factory/domain/readiness/SpecDocument.java` and `/factory-core/src/main/java/com/davidparry/factory/config/AgentConfig.java`, owned by @davidparry.
- The golden cases, the canary that replays them, and the agent bench. `/factory-core/src/main/java/com/davidparry/factory/domain/readiness/GoldenCase.java`, `/factory-core/src/main/java/com/davidparry/factory/adapter/agent/ReadinessCanary.java`, `/factory-core/src/main/resources/golden/` and `/factory-app/src/test/resources/agent-bench/`, owned by @davidparry.
- The human gate, and who may decide through it. `/factory-core/src/main/java/com/davidparry/factory/domain/run/HumanGate.java`, `/factory-core/src/main/java/com/davidparry/factory/domain/run/HumanDesk.java` and `/factory-app/src/main/java/com/davidparry/factory/admin/AdminTokenFilter.java`, owned by @davidparry.
- The spec tools an agent is given, the sessions that start a spec server per checkout, and the spec server itself, the only writer of a catalog and the only check of whether it is valid. `/factory-core/src/main/java/com/davidparry/factory/adapter/agent/SpecMcpTools.java`, `/factory-core/src/main/java/com/davidparry/factory/adapter/agent/AutomaticToolCallback.java`, `/factory-core/src/main/java/com/davidparry/factory/adapter/agent/SpecSessions.java` and `/factory-spec-mcp/`, owned by @davidparry.
- The improvement loop, its allowlist included. `/factory-core/src/main/java/com/davidparry/factory/adapter/improvement/`, owned by @davidparry.
- The configuration files. The improvement loop may propose a change only when the protected keys, including the canary, the screen, governance and the model budgets, stay as they are. `/factory-app/src/main/resources/application*.yml`, owned by @davidparry.
- The workflows that build, check and deploy the factory, and this file. `/.github/`, owned by @davidparry.

## Training

1. What is `CODEOWNERS` for?
2. Who owns the paths `CODEOWNERS` names?
3. Which files name `CODEOWNERS`?

### Answers

1. Who reviews a change to the code and data that check the factory's work.
2. `@davidparry`.
3. [ci.yml](ci-yml.md).
