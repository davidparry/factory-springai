# MemoryId

Package `com.davidparry.factory.domain.memory`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/memory/MemoryId.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/memory/MemoryId.java).

## The type

Named slice of memory an agent pack may draw from or write to.

Public surface:

- `MemoryId(String value)`
- `MemoryId REQUIREMENTS = new MemoryId("requirements")`
- `MemoryId PRIOR_QA = new MemoryId("prior-qa")`
- `MemoryId DECISIONS = new MemoryId("decisions")`
- `MemoryId SURVEY = new MemoryId("survey")`: The application survey the technical design reads.
- `MemoryId TECHNICAL_DESIGN = new MemoryId("technical-design")`: The technical design narrative, so a later read can fetch it.
- `MemoryId ASKS = new MemoryId("asks")`: The asks the catalog step recorded in the spec catalogs, one line per checkout, its repository then the ask's id, so the confirmation before design finds them after a restart.
- `MemoryId SPEC_RELEASE = new MemoryId("spec-release")`: The name and version of the spec server that wrote the catalog, so the run names the code that judged it.
- `MemoryId PROJECT = new MemoryId("project")`: How each checkout builds and tests, as the spec server's `project_inspect` read it: its units, their frameworks and their gaps.
- `MemoryId TEST_RUNS = new MemoryId("test-runs")`: Each test run the factory started in a checkout: the baseline before setup, the build after it, and the run that has to be RED.
- `MemoryId APPLICATION = new MemoryId("application")`: The application locator, written once at the first start.
- `MemoryId ATTEMPTS = new MemoryId("attempts")`: One entry per attempt at a step, written by the runtime rather than by a pack.
- `MemoryId RUN_STATUS = new MemoryId("run-status")`: The run's status; the newest entry wins.
- `MemoryId GOVERNANCE = new MemoryId("governance")`: Who owns the run and its risk tier.
- `MemoryId HUMAN_REQUESTS = new MemoryId("human-requests")`: What the run asked a person, and the link each request is answered through.
- `MemoryId HUMAN_DECISIONS = new MemoryId("human-decisions")`: What a person decided on each request, written by the person's answer.
- `MemoryId OVERRIDES = new MemoryId("overrides")`: Who overruled the screen on the work, and when.
- `MemoryId CHECKPOINTS = new MemoryId("checkpoints")`: Where the run's engine stopped, so it resumes there; the newest entry wins.
- `MemoryId PASS_LEASES = new MemoryId("pass-leases")`: Which instance holds a work's turn to run a pass, and until when; the newest entry wins.
- `MemoryId PENDING_EVALUATION = new MemoryId("pending-evaluation")`: One entry per work whose run waits for answers, on the factory's own pending-evaluation work, hidden when the run moves on.
- `MemoryId SESSIONS = new MemoryId("sessions")`: One entry per requirements session, on the factory's own sessions work: the work id and the poster's client id when one is bound.
- `MemoryId SESSION_VIEW = new MemoryId("session-view")`: Each `SessionProjection` of an advisory slice, which prompts read in place of the slice's entries up to the board head it covers; the newest projection of a slice wins.
- `MemoryId MEMORY_PACKS = new MemoryId("memory-packs")`: What each agent call's memory held, written with the attempt it served rather than by a pack.
- `MemoryId MEMORY_JOBS = new MemoryId("memory-jobs")`: Memory work a run left to do when it ended, and a marker for each piece that was done.
- `MemoryId CONTEXT_LINEAGE = new MemoryId("context-lineage")`: Where each entry a memory context copied onto the board came from, written with the copies.
- `String toString()`

## Training

1. What is `MemoryId` responsible for?
2. Which methods does `MemoryId` expose?
3. What does the test `aSliceIdIsTrimmedAndNeverMissingOrBlank` cover?

### Answers

1. Named slice of memory an agent pack may draw from or write to.
2. `toString`.
3. `aSliceIdIsTrimmedAndNeverMissingOrBlank` in [factory-core/src/test/java/com/davidparry/factory/domain/memory/MemoryIdTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/memory/MemoryIdTest.java) is the first test of `MemoryId`. It exercises the behavior named by that method: a slice id is trimmed and never missing or blank.
