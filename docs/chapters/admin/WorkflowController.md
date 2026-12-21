# WorkflowController

Package `com.davidparry.factory.admin`. Source: [factory-app/src/main/java/com/davidparry/factory/admin/WorkflowController.java](../../../factory-app/src/main/java/com/davidparry/factory/admin/WorkflowController.java).

## The type

The workflow a run walks: the graph itself, where each run is on it, and what every agent on it is made of. Everything here reads; nothing drives a run.

Annotations: `@RestController`, `@RequestMapping("/api/admin/workflows")`, `@CrossOrigin(origins = { "http://localhost:5173", "http://127.0.0.1:5173" })`.

Public surface:

- `WorkflowController(WorkflowView workflows, AgentDirectory agents)`
- `Listing list()`: Every requirements session and the node it is on, with the graph they all walk.
- `AgentDirectory.Directory agents()`: Every agent this factory knows and every MCP server it is connected to.
- `WorkflowView.Workflow workflow(String work)`: One run's workflow: where it is, what it spent, and the state of every node.

Nested record `WorkflowController.Listing`: The graph every run walks, and the runs walking it.

- `Listing(WorkflowView.Shape shape, List<WorkflowView.Summary> workflows)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring Framework.** Beans and their wiring, lifecycle callbacks such as SmartLifecycle, the environment, resources, conversion, transactions, and the RestClient that Spring AI's Ollama client sends its calls through. The factory uses these to wire adapters and to read HTTP failures. The domain does not import them. WorkflowController uses `CrossOrigin` in this file.

## Training

1. What is `WorkflowController` responsible for?
2. Which methods does `WorkflowController` expose?
3. What does the test `theListingCarriesTheGraphAndEverySessionOnIt` cover?

### Answers

1. The workflow a run walks: the graph itself, where each run is on it, and what every agent on it is made of.
2. `list`, `agents`, `workflow`.
3. `theListingCarriesTheGraphAndEverySessionOnIt` in [factory-app/src/test/java/com/davidparry/factory/admin/WorkflowControllerTest.java](../../../factory-app/src/test/java/com/davidparry/factory/admin/WorkflowControllerTest.java) is the first test of `WorkflowController`. It exercises the behavior named by that method: the listing carries the graph and every session on it. Other tests in that file: `oneWorkflowNamesTheNodeTheRunIsOnAndTheAttemptsBehindIt`, `aReviewNodeCarriesItsRoundsAndEveryOtherNodeNone`, `aWorkNobodyHasWrittenToIsNotFound`, `theAgentsRouteCarriesEveryPackAndTheServersThisProcessIsConnectedTo`, `theRoutesAreBehindTheAdminToken`.
