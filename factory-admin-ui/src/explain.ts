/** A hover explanation, and the chapter that documents it when one exists. */
export type Help = {
  text: string;
  chapter?: string;
};

const pass = "domain/improvement/PassView";
const status = "domain/run/RunStatus";
const work = "domain/memory/WorkId";
const judgment = "domain/improvement/Judgment";
const verdict = "domain/improvement/Verdict";
const change = "domain/improvement/ChangeKind";
const turn = "domain/improvement/TurnKind";
const replay = "domain/improvement/ReplayTurn";
const admin = "admin/AdminController";
const token = "admin/AdminTokenFilter";
const backend = "backend/BackendComponent";
const publisher = "adapter/improvement/GitHubChangePublisher";
const worker = "adapter/improvement/ImprovementWorker";
const humanRequests = "admin/HumanRequestController";
const humanRequest = "domain/run/HumanRequest";
const notifier = "adapter/human/InboxNotifier";
const dossier = "adapter/improvement/ImprovementRunObserver";
const meters = "observability/AppMeters";
const agent = "domain/agent/AgentId";
const screen = "domain/run/PromptScreen";
const route = "adapter/graph/FactoryRoute";

/** Column and page labels. */
export const fields = {
  overview: {
    text: "Backends in use, how many passes sit in each state, and the app.ai meters this process is publishing.",
    chapter: admin,
  },
  runs: {
    text: "Every recorded pass, oldest first, with the work it belongs to and where it stopped.",
    chapter: admin,
  },
  client: {
    text: "A requirement chat. Submit a requirement and the agent asks what is still open. A client id needs to be unique. When the same client id is on more than one conversation, opening it returns every match. The server session id is unique and opens one of them.",
    chapter: "admin/SessionController",
  },
  sessions: {
    text: "Every requirement conversation on this server, oldest first. Several can share a client id. Each one has its own server session id, and that id opens just that conversation.",
    chapter: "admin/SessionController",
  },
  sessionId: {
    text: "The server session id is unique to this conversation. A client id is a name you choose and needs to be unique too. The same client id on more than one conversation returns every match, and this server session id is what opens one of them.",
    chapter: "domain/run/SessionIndex",
  },
  interaction: {
    text: "A posting is the requirement or an answer in the chat. An agent turn is the readiness call, why it was made, and the questions still open.",
    chapter: "admin/SessionController",
  },
  improvements: {
    text: "Every judgment, with the pull request when one was opened and the suggestion otherwise.",
    chapter: admin,
  },
  events: {
    text: "The lifecycle of every finished pass: the dossier was stored, judgment started and was written, and either a pull request was opened or the instructions were stored.",
    chapter: admin,
  },
  prometheus: {
    text: "All shows every stored metric. Process covers CPU, uptime, system, and disk; JVM covers memory, GC, startup, and readiness; Threads covers JVM and Tomcat threads and executor pools. Factory, HTTP, Data & Messaging, Logging, and Prometheus have their own tabs. Other contains unrecognized metrics. The Cloud Foundry laptop stack keeps samples for 15 days.",
    chapter: "admin/PrometheusController",
  },
  alerts: {
    text: "Alerts the Prometheus rules are firing or holding pending, including the factory guardrails.",
    chapter: "admin/PrometheusClient",
  },
  samples: {
    text: "One chart for each stored metric. Every series of that metric is a line, and the legend is its latest sample.",
    chapter: "admin/PrometheusClient",
  },
  token: {
    text: "The bearer token factory.admin.token requires on /api/admin. An empty token, which the local profile ships, leaves the API open.",
    chapter: token,
  },
  passes: {
    text: "How many recorded passes are in each state. OPEN is still being written, PENDING has stopped and is waiting to be judged, and JUDGED has its judgments stored.",
    chapter: pass,
  },
  backends: {
    text: "The backend selected for each part of the factory. With nothing set, memory parts stay in this process, messages stay local, and the screen looks only for phrases.",
    chapter: backend,
  },
  metersHeading: {
    text: "Meters whose names start with app.ai, counted in this process. The Prometheus tab charts every sample the store has kept.",
    chapter: meters,
  },
  work: {
    text: "The piece of work this pass belongs to. Its memories are what the agents were allowed to read and write.",
    chapter: work,
  },
  status: {
    text: "The factory status the pass stopped in. It is empty while the pass is still open.",
    chapter: status,
  },
  state: {
    text: "Where the improvement record is. OPEN while the pass is being written, PENDING once it has stopped and is waiting to be judged, JUDGED after its judgments are stored.",
    chapter: pass,
  },
  opened: {
    text: "When this pass was opened, before its replay was written.",
    chapter: pass,
  },
  metrics: {
    text: "The metric snapshot taken when the pass stopped, kept with the replay so a judgment can see what the run spent.",
    chapter: pass,
  },
  agent: {
    text: "The agent the improvement workflow named for this pass.",
    chapter: agent,
  },
  verdict: {
    text: "How the agent did against the pack that was in force: met, partial, or missed.",
    chapter: verdict,
  },
  change: {
    text: "What the judgment asks for next: a pack change, a code change, a configuration change, instructions a person follows, or no change.",
    chapter: change,
  },
  harness: {
    text: "A prompt to paste into a coding harness. It contains the pack that was in force, the suggestion, the conversation the judge read, and any proposed files. A pull request is named when one exists. When none exists, the prompt is the steering.",
    chapter: "domain/improvement/Judgment",
  },
  suggestion: {
    text: "The concrete change the improvement workflow asked for. It is stored either way. A pull request is opened only for an allowlisted pack, code, or configuration edit after review accepts it and publishing is on.",
    chapter: judgment,
  },
  sequence: {
    text: "The order of this event within the pass. Sequence starts at 1.",
    chapter: replay,
  },
  detail: {
    text: "What happened at this point in the pass: the dossier was stored, judgment started or was written, a pull request was opened, or the instructions were stored.",
    chapter: admin,
  },
  judgments: {
    text: "The judgment the improvement workflow stored for the agent it named.",
    chapter: judgment,
  },
  replayHeading: {
    text: "The conversation stored for learning. It lives with this pass in the improvement store, separate from the board and from long-term memory.",
    chapter: replay,
  },
  evidence: {
    text: "The whole conversation the improvement workflow read for this suggestion: every model turn, tool body, screen decision and pack. Deleting the last suggestion on a pass removes this conversation. The board and long-term memory stay.",
    chapter: replay,
  },
  links: {
    text: "The ids that connect runs. The run id is the learning dossier. A work id is the board. A context id is memory that outlives the board. A proposition id is long-term memory. Each id links to every run that shares it.",
    chapter: "domain/memory/WorkId",
  },
  deleteSuggestion: {
    text: "Removes this suggestion. When it is the last suggestion on the pass, the conversation stored for learning is removed too. The board, the context, and long-term memory stay.",
    chapter: "domain/improvement/ImprovementStore",
  },
  model: {
    text: "The model that produced this turn. Each candidate in a failover is recorded under its own model.",
    chapter: replay,
  },
  payload: {
    text: "The text stored for this turn. It is the replay the improvement workflow reads, and it is not written to the log.",
    chapter: replay,
  },
  pullRequest: {
    text: "A pull request opened for an allowlisted edit. Nothing is merged.",
    chapter: publisher,
  },
  publishNote: {
    text: "Why a remote pull request was not opened. A missing git setting or GitHub token is called out on the run. The local branch and the diff are still kept.",
    chapter: publisher,
  },
  branch: {
    text: "The local git branch that holds an accepted file change. It is created in this repository and is not checked out. A remote pull request is separate.",
    chapter: "adapter/improvement/LocalChangeBranch",
  },
  diff: {
    text: "The file change, shown whether or not a remote pull request could be opened.",
    chapter: "adapter/improvement/LocalChangeBranch",
  },
  sessionTokens: {
    text: "The tokens every call in this session has spent. The next call's budget starts from this total, so the calls of one session stay inside one limit.",
    chapter: "domain/run/RunState",
  },
  board: {
    text: "The board this work's agents share: an append-only log of entries in named slices. A hidden entry stays here and drops out of what an agent reads.",
    chapter: "domain/memory/MemoryStore",
  },
  contextMemory: {
    text: "Memory that outlives one work's board. A run copies a context onto the board when it starts and adds what it learned when it completes. The same context connects later sessions.",
    chapter: "domain/memory/MemoryContext",
  },
  longTerm: {
    text: "Long-term propositions for the session's contexts. Level 0 is drawn straight from the board. A higher level is an abstraction of the statements below it. Each shows its type, the authority it counts with against a statement that disagrees, and its status.",
    chapter: "domain/longterm/Proposition",
  },
  memoryScope: {
    text: "Whose memory this run's episodes are: the tenant and factory this instance is set up for, the requirements' project, and the repository the run read when its start named one it may read.",
    chapter: "domain/memory/MemoryScope",
  },
  sessionGeneration: {
    text: "The board sequence of the newest session projection, which is what each agent reads of the advisory slices. There is none until a projection is written.",
    chapter: "domain/memory/SessionView",
  },
  contextVersion: {
    text: "A digest of what the context holds. A typed edit names the version it was made against and is refused once another write has changed the context.",
    chapter: "domain/memory/MemoryContext",
  },
  humanRequests: {
    text: "Every time a rule in an agent's pack stopped this work for a person, oldest first. The question is shown here, and the answer is recorded on the same decision the request page writes.",
    chapter: humanRequests,
  },
  humanRequest: {
    text: "What the person is asked: to review an agent's output, or to decide how a step that cannot go on by itself goes on.",
    chapter: humanRequest,
  },
  requestRule: {
    text: "The rule in the pack's human block that asked, and its place in the block's ask list: always, output, failed or tries.",
    chapter: "adapter/agent/HumanBlock",
  },
  requestReason: {
    text: "Why the step could not go on by itself: what its last failure said, such as its guard's refusal, and how many tries in a row failed before the rule asked.",
    chapter: humanRequest,
  },
  earlierAnswers: {
    text: "The requests this step opened before, oldest first, with the answer sent back to each. A needs-info note is what the step read on its next try.",
    chapter: humanRequest,
  },
  requestOutcomes: {
    text: "What the person may decide. approve lets the output stand, proceed and needs-info run the step again, and reject fails the run.",
    chapter: "domain/agent/HumanOutcome",
  },
  requestExpires: {
    text: "When the request opened, and when its link stops working. The next pass after that escalates the run with decision-expired.",
    chapter: humanRequest,
  },
  requestDecision: {
    text: "The outcome the person chose and when. Their whole answer is on the board in the human-decisions slice.",
    chapter: "domain/run/HumanDecision",
  },
  deliveries: {
    text: "How each notice with the link went for each inbox the rule names: delivered, or failed after its retries.",
    chapter: "domain/run/HumanDelivery",
  },
  newLink: {
    text: "Makes a new link for an open request and sends it to the request's inboxes. The old link stops working. Copy the new one to the person if no inbox reaches them.",
    chapter: humanRequests,
  },
  workflow: {
    text: "The factory checks readiness, confirms requirements, reviews the design, and reviews the scenarios and failing tests. When there is work to implement, it then proposes and validates the change, runs the affected builds and tests, and reviews delivery. A rejected change returns for rework; unavailable verification cannot complete delivery.",
    chapter: route,
  },
  reviewRounds: {
    text: "Each recorded review round, oldest first: its verdict, where it sent the work, and what it found. A last design or test review can ask a person. If delivery still needs changes when its rounds run out, the run stops without verified delivery.",
    chapter: route,
  },
  workflowGraph: {
    text: "Where this run is. The node it is on is read from its board, so the graph says the same thing after a restart. Pick a node to see its agent and every attempt it made.",
    chapter: "adapter/graph/WorkflowView",
  },
  workflowProgress: {
    text: "How many of the workflow's steps have succeeded on this run. A clarification round runs readiness again and does not add a step.",
    chapter: route,
  },
  workflowCheckpoints: {
    text: "Resume points the run engine kept on the board. They are deleted when the run reaches a final status, and the board slice is left out of the memory below.",
    chapter: "adapter/graph/BoardCheckpointStore",
  },
  agentPack: {
    text: "What the agent is made of: the model role it asks for, the prompt and skills it is sent, the tools it may call, and the board slices it reads and writes.",
    chapter: "domain/agent/AgentPack",
  },
  agentGuard: {
    text: "Code that checks the agent's output after the model returns it. The prompt cannot talk it out of its rules; it corrects the output or fails the step.",
    chapter: "domain/agent/OutputGuard",
  },
  agentSkills: {
    text: "Blocks of instructions from the pack's skills folder, appended to the system prompt under their own heading.",
    chapter: "domain/agent/Skill",
  },
  mcpServers: {
    text: "The MCP servers this process is connected to and the tools each one offers. On an agent, the list is the servers and tools that agent is given. SpecMcpTools decides the factory's own tools; a pack may list an unknown tool under mcp-tools.",
    chapter: "adapter/agent/SpecMcpTools",
  },
  attempts: {
    text: "Every attempt at this step, oldest first, with the model that answered, what the call cost, and the failure when one was recorded.",
    chapter: "domain/agent/StepAttempt",
  },
} satisfies Record<string, Help>;

const nodeStates: Record<string, Help> = {
  active: { text: "The run is on this node now and a pass is driving it.", chapter: status },
  waiting: { text: "The run is on this node and cannot go on until answers or a person's decision arrive.", chapter: status },
  done: { text: "This step succeeded, or the run completed here.", chapter: route },
  failed: { text: "Every attempt at this step failed, or the run stopped on this node.", chapter: status },
  pending: { text: "The run has not reached this node.", chapter: route },
};

/** What a node of the workflow graph is doing. */
export function nodeStateHelp(state: string): Help {
  return nodeStates[state] ?? { text: `State ${state}.`, chapter: route };
}

const requestStatuses: Record<string, Help> = {
  open: { text: "Waiting for the person. The run stays waiting until they answer or the link expires.", chapter: humanRequest },
  answered: { text: "The person answered, and the run went on from their decision.", chapter: humanRequest },
  expired: { text: "Nobody answered before the link expired, so the run escalates on its next pass.", chapter: humanRequest },
  closed: { text: "The run ended or moved on to a newer request, so this one can no longer be answered.", chapter: humanRequest },
};

const deliveryOutcomes: Record<string, Help> = {
  delivered: { text: "The inbox took the notice.", chapter: notifier },
  failed: { text: "The inbox refused the notice or could not be reached, after every retry.", chapter: notifier },
};

const states: Record<string, Help> = {
  OPEN: {
    text: "The pass is still being written. A running pass is not judged.",
    chapter: pass,
  },
  PENDING: {
    text: "The pass has stopped and is waiting to be judged. The row stays pending even if the wake-up was lost.",
    chapter: pass,
  },
  JUDGED: {
    text: "The judgments for this pass are stored. Nothing has been merged or applied to the running process.",
    chapter: pass,
  },
};

const statuses: Record<string, Help> = {
  running: {
    text: "A pass is driving the run, or the last pass ended before recording where it stopped. A running pass is not judged.",
    chapter: status,
  },
  waiting: {
    text: "Paused until answers to its questions arrive, or until a person decides on a request a pack's rule opened. The agents already worked, so this pass is still judged.",
    chapter: status,
  },
  completed: {
    text: "The policy has nothing left to run.",
    chapter: status,
  },
  failed: {
    text: "A step hit a failure retrying cannot fix, or ran out of retries for one kind of failure.",
    chapter: status,
  },
  escalated: {
    text: "The run cannot get further alone: no requirements, a refused text, a verdict without a status, no next step, or too many clarification rounds or failures in a row.",
    chapter: status,
  },
  terminated: {
    text: "A budget or deadline stopped the run.",
    chapter: status,
  },
};

const verdicts: Record<string, Help> = {
  met: { text: "The agent did what its pack required.", chapter: verdict },
  partial: { text: "The agent did part of what its pack required.", chapter: verdict },
  missed: { text: "The agent missed what its pack required.", chapter: verdict },
};

const changes: Record<string, Help> = {
  code: {
    text: "A code change. It is opened as a pull request only after review accepts it, publishing is on, and every path is allowed.",
    chapter: change,
  },
  configuration: {
    text: "A configuration change. It is opened as a pull request only after review accepts it, publishing is on, and every path is allowed.",
    chapter: change,
  },
  pack: {
    text: "A change to the named agent's prompt pack. It is opened as a pull request only after review accepts it and publishing is on.",
    chapter: change,
  },
  instruction: {
    text: "Instructions a person follows. No pull request is opened.",
    chapter: change,
  },
  none: {
    text: "No file should change. No pull request is opened.",
    chapter: change,
  },
};

const kinds: Record<string, Help> = {
  MODEL: { text: "One model turn: the prompt and the reply, including a call that was refused or that threw.", chapter: turn },
  TOOL: { text: "A tool call: the arguments, the raw result, and the capped text the model actually received.", chapter: turn },
  SCREEN: { text: "The input screen's decision for this pass, including a verdict reused from the cache.", chapter: turn },
  CONTEXT: { text: "Which context was included and which was cut. The omitted payloads stay on the board.", chapter: turn },
  PACK: { text: "The pack that was in force, copied onto the pass so a later judgment does not read the live classpath.", chapter: turn },
  METRICS: { text: "The metric snapshot of the pass.", chapter: turn },
  JUDGMENT: { text: "The judgment, stored in order after the turns it judged.", chapter: turn },
};

const events: Record<string, Help> = {
  "dossier stored": {
    text: "The pass stopped and its replay was stored as pending. The improvement workflow has not run yet.",
    chapter: dossier,
  },
  "judgment started": {
    text: "The worker leased this pass and ran the improvement workflow, off the factory run.",
    chapter: worker,
  },
  "judgment written": {
    text: "A judgment was stored: the verdict, what should change, and the suggestion.",
    chapter: judgment,
  },
  "pull request opened": {
    text: "An allowlisted code or configuration edit was opened as a pull request. It is not merged.",
    chapter: publisher,
  },
  "instruction stored": {
    text: "The suggestion was stored as instructions. No pull request was opened.",
    chapter: judgment,
  },
};

const components: Record<string, Help> = {
  board: { text: "The run board, where memories of a piece of work are written.", chapter: backend },
  context: {
    text: "Memory that outlives one work's board. A run copies a context onto the board when it starts and writes what it learned back when it finishes.",
    chapter: "domain/memory/MemoryContext",
  },
  "long-term": {
    text: "Propositions kept after a run. Level 0 comes from the board and higher levels abstract it. They survive a restart when the backend beside this name is durable.",
    chapter: "domain/longterm/Proposition",
  },
  locks: { text: "Per-context locks, so two writers do not update one context at once.", chapter: backend },
  events: { text: "Publishers of board changes. Empty means none are configured.", chapter: backend },
  spend: { text: "Where model spend is recorded.", chapter: backend },
  messages: { text: "The run intake queue and the status topic.", chapter: backend },
  archive: { text: "Where a finished run is archived.", chapter: backend },
  secrets: { text: "Secrets read by name, including the GitHub token when publishing is on.", chapter: backend },
  screen: { text: "The model that judges text sent to the factory for the prompt screen.", chapter: screen },
  improvement: { text: "The replay of finished passes. memory keeps it in this process; jdbc keeps it in Postgres.", chapter: backend },
};

const backendValues: Record<string, Help> = {
  memory: {
    text: "The in-process backend, used when no durable backend is configured. A restart clears this selection. jdbc, redis, mongodb, obsidian, dynamodb or cosmos keep the same part.",
    chapter: "backend/CoreModule",
  },
  "long-term:memory": {
    text: "Long-term propositions survive a restart on jdbc, redis, mongodb, obsidian, dynamodb or cosmos. This row is using the in-process backend, so only this process loses them on restart.",
    chapter: "domain/longterm/Proposition",
  },
  "board:memory": {
    text: "The board survives a restart on jdbc, redis, mongodb, dynamodb or cosmos. This row is using the in-process backend, so a restart clears it.",
    chapter: "domain/memory/MemoryStore",
  },
  "context:memory": {
    text: "Contexts survive a restart on jdbc, redis, mongodb, dynamodb or cosmos. This row is using the in-process backend, so a restart clears them.",
    chapter: "domain/memory/MemoryContext",
  },
  "locks:memory": {
    text: "These locks live in this process and end when it stops. jdbc and redis can hold a lock for more than one instance.",
    chapter: backend,
  },
  "spend:memory": {
    text: "Spend recorded in this process is cleared on restart. redis, dynamodb and firestore keep it.",
    chapter: backend,
  },
  "improvement:memory": {
    text: "The learning replay in this process is cleared on restart. jdbc keeps that replay in Postgres. The board and long-term propositions are separate stores.",
    chapter: "domain/improvement/ImprovementStore",
  },
  local: {
    text: "In this process. Messages, the archive and secrets use it when no cloud is selected, and a restart clears them.",
    chapter: backend,
  },
  phrases: { text: "The screen looks only for phrases. It does not call a model.", chapter: screen },
  jdbc: {
    text: "Postgres. The board, contexts, long-term propositions, locks and the improvement replay survive a restart.",
    chapter: "adapter/jdbc/JdbcModule",
  },
  redis: {
    text: "Redis. The board, contexts, locks, spend and long-term propositions survive a restart while Redis keeps its data.",
    chapter: "adapter/redis/RedisMemoryAutoConfiguration",
  },
  obsidian: {
    text: "An Obsidian vault. Long-term propositions are files in that vault and stay when the process restarts.",
    chapter: "adapter/obsidian/ObsidianMemoryAutoConfiguration",
  },
  kafka: {
    text: "Kafka for the run intake queue, the status topic, and board events when events use it.",
    chapter: "adapter/kafka/KafkaMessagingAutoConfiguration",
  },
  mongodb: {
    text: "MongoDB. The board, contexts and long-term propositions survive a restart.",
    chapter: "adapter/mongodb/MongoMemoryAutoConfiguration",
  },
  dynamodb: {
    text: "DynamoDB. The board, contexts, long-term propositions and locks survive a restart.",
    chapter: "adapter/aws/DynamoMemoryAutoConfiguration",
  },
  cosmos: {
    text: "Azure Cosmos DB. The board, contexts, long-term propositions and locks survive a restart.",
    chapter: "adapter/azure/CosmosMemoryAutoConfiguration",
  },
  firestore: {
    text: "Firestore. Spend recorded there survives a restart.",
    chapter: "adapter/gcp/GcpAutoConfiguration",
  },
  aws: {
    text: "AWS for messages, the archive or secrets, whichever part this row is.",
    chapter: "adapter/aws/AwsAutoConfiguration",
  },
  gcp: {
    text: "Google Cloud for messages, the archive or secrets, whichever part this row is.",
    chapter: "adapter/gcp/GcpAutoConfiguration",
  },
  azure: {
    text: "Azure for messages, the archive or secrets, whichever part this row is. Long-term propositions use cosmos.",
    chapter: "adapter/azure/CosmosMemoryAutoConfiguration",
  },
};

const meterNames: Record<string, string> = {
  "app.ai.guardrail.violation": "A rule enforced in code fired: it stopped a call, rejected a reply, or stopped a run.",
  "app.ai.schema.retry": "Repair rounds of replies that failed their schema.",
  "app.ai.memory.write": "Board writes, by step and outcome: appended, hidden, or conflict.",
  "app.ai.memory.event": "Board changes handed to a publisher, sent or failed.",
  "app.ai.context.tokens": "Estimated prompt tokens per call.",
  "app.ai.step.attempt": "Attempts at a run's steps, and how each ended.",
  "app.ai.run.status": "Run status changes.",
  "app.ai.screen": "Time spent screening the run's text.",
  "app.ai.model.route": "What each of an agent's models did with a call: served, skipped, or failed.",
  "app.ai.model.cost": "US dollars spent on calls, at the list prices in each model's profile.",
  "app.ai.model.tokens": "Tokens calls read and wrote, including cache reads and writes.",
  "app.ai.run": "One pass of a run, timed by the status it left the run in.",
  "app.ai.step": "One step, all its attempts included.",
  "app.ai.model.call": "One call on a model, repairs and tool rounds included.",
  "app.ai.mcp.call": "MCP tool calls, by step, tool and outcome.",
  "app.ai.human.request": "Requests a pack's rules opened for a person, by step, type and rule.",
  "app.ai.human.decision": "Decisions people recorded, by type and outcome.",
  "app.ai.human.notice": "Notices with a request's link, by inbox type, outcome and error.",
  "app.ai.human.wait": "How long each request waited for its decision.",
};

const agents: Record<string, Help> = {
  "architecture.survey": { text: "Reads the repository and records a hashed picture of its architecture before the requirements are refined. A later run for the same repository reuses what has not changed.", chapter: "agents/architecture.survey" },
  readiness: { text: "Reads the requirements and people's answers and decides whether the work is ready.", chapter: "agents/readiness" },
  "requirements.catalog": { text: "Writes the spec catalog into the checked-out project once the story is ready. Design runs only after it succeeds.", chapter: "agents/requirements.catalog" },
  "design.components": { text: "Designs the components for work the readiness judge has accepted. When the design review sends them back, it revises its earlier draft as the findings say.", chapter: "agents/design-components" },
  "design.risks": { text: "Names the risks in the design.", chapter: "agents/design.risks" },
  "design.task-plan": { text: "Turns the design into a task plan. When the design review sends the components or the tasks back, it revises its earlier plan to fit.", chapter: "agents/design.task-plan" },
  traceability: { text: "Checks the design against the requirements.", chapter: "agents/traceability" },
  "architecture.design-review": { text: "Reviews the component draft and the task plan against the code the run's checkout already has, before the technical design is written. It sends the components or the tasks back for a bounded number of rounds, and a last round that still asks for changes goes to a person.", chapter: "agents/architecture.design-review" },
  "design.technical": { text: "Writes the technical design from the components as the design review left them, keeping every change its findings made.", chapter: "agents/design.technical" },
  "tests.setup": { text: "Finds each checked-out unit's test build and baseline, and adds what the tests need. With no unit to test, the run completes here.", chapter: "agents/tests.setup" },
  "tests.scenarios": { text: "Writes the Gherkin scenarios for the requirements this run wrote. Test review or development can send a defective scenario back here.", chapter: "agents/tests.scenarios" },
  "tests.unit": { text: "Writes the failing unit tests and the stubs they need, so every test is red for the right reason. Test review or development can send a defective test back here.", chapter: "agents/tests.unit" },
  "architecture.review": { text: "Reviews the scenarios, stubs and failing tests against the existing code and the design review. Accepted tests are the baseline for implementation. A final request for test changes can go to a person.", chapter: "agents/architecture.review" },
  "development.implement": { text: "Proposes production changes for the confirmed requirements and reviewed failing tests. A defective scenario or unit test goes back for correction. A blocked requirement needs a person's decision, and revised wording returns to catalog confirmation.", chapter: route },
  "development.validate": { text: "Independently checks the applied change against the requirements and reviewed tests. It can send the code back for rework; it cannot attest that a build or test ran.", chapter: route },
  "build.check": { text: "Runs the affected builds and confirms that the previously failing tests now run and pass. A failed build can send the code back; unavailable verification stops delivery.", chapter: route },
  "architecture.delivery-review": { text: "Reviews the verified change against the accepted design, with findings tied to the repository, requirement, changed path and test. It can send the code back for rework; approval is needed to finish delivery.", chapter: route },
  "memory-selector": { text: "Chooses which board slices go into an agent's context. Its turns nest under the agent that asked.", chapter: "agents/memory-selector" },
  "improvement.triage": { text: "Names the agent that failed and whether the fix is a pack, code, configuration, or nothing. It is not a factory workflow step.", chapter: "agents/improvement.triage" },
  "improvement.draft": { text: "Writes the allowlisted file for the agent triage named. It is not a factory workflow step.", chapter: "agents/improvement.draft" },
  "improvement.review": { text: "Accepts or rejects the draft. A rejection is sent back for one redraft. It is not a factory workflow step.", chapter: "agents/improvement.review" },
  screen: { text: "The input screen, judged when a pass stopped before any workflow agent ran.", chapter: screen },
};

export function stateHelp(value: string): Help {
  return states[value] ?? { text: `Recorded state ${value}.`, chapter: pass };
}

export function statusHelp(value: string | null): Help {
  if (value === null || value === "") {
    return { text: "The pass has not stopped, so it has no factory status yet.", chapter: status };
  }
  return statuses[value] ?? { text: `The pass stopped as ${value}.`, chapter: status };
}

export function verdictHelp(value: string): Help {
  return verdicts[value] ?? { text: `Verdict ${value}, judged against the pack that was in force.`, chapter: verdict };
}

export function changeHelp(value: string): Help {
  return changes[value] ?? { text: `The judgment asks for a ${value} change.`, chapter: change };
}

export function kindHelp(value: string): Help {
  return kinds[value] ?? { text: `A replay row of kind ${value}.`, chapter: turn };
}

export function eventHelp(value: string): Help {
  return events[value] ?? fields.detail;
}

export function componentHelp(value: string): Help {
  return components[value] ?? { text: `The ${value} part of the factory and the backend selected for it.`, chapter: backend };
}

export function backendHelp(component: string, value: string): Help {
  if (value === "") {
    return { text: "Nothing is selected. Events publish nothing until a publisher is configured.", chapter: backend };
  }
  return backendValues[`${component}:${value}`] ?? backendValues[value]
    ?? { text: `This part is served by ${value}.`, chapter: backend };
}

export function meterHelp(value: string): Help {
  const text = meterNames[value];
  return text === undefined
    ? { text: "A meter this process is publishing under app.ai.", chapter: meters }
    : { text, chapter: meters };
}

export function requestStatusHelp(value: string): Help {
  return requestStatuses[value] ?? { text: `The request is ${value}.`, chapter: humanRequest };
}

export function deliveryHelp(value: string): Help {
  return deliveryOutcomes[value] ?? { text: `The notice was ${value}.`, chapter: notifier };
}

export function agentHelp(value: string): Help {
  return agents[value] ?? { text: `Agent ${value}. Its pack snapshot is what the judgment measures it against.`, chapter: agent };
}

const controls: Record<string, Help> = {
  start: { text: "Where a run picks up. The requirements already on the board decide whether readiness runs or the run escalates.", chapter: route },
  "await-answers": { text: "The readiness judge asked the client something. The run waits here until an answer is posted, then readiness runs again.", chapter: route },
  "await-person": { text: "The run needs a person to review an output, decide how a step should proceed, or confirm requirements. If a blocked requirement changes, the revised wording needs catalog confirmation.", chapter: humanRequest },
  "rounds-exhausted": { text: "The run has no rounds left to clarify the requirements, finish a design or test review, or rework delivery. Delivery does not complete when its rounds run out.", chapter: "domain/run/RunLimits" },
  escalate: { text: "The run cannot go on alone. For example, requirements or a readiness verdict may be missing, a person's request may be rejected or expired, or the affected builds cannot be verified.", chapter: status },
  complete: { text: "Delivery finished after the build and final review passed, or the run ended without delivery because there was no requirement to implement or no testable unit. Earlier runs may also have ended at test review.", chapter: status },
};

/** A node of the workflow graph, whether it runs an agent or only routes. */
export function nodeHelp(value: string): Help {
  return controls[value] ?? agentHelp(value);
}
