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
const dossier = "adapter/improvement/ReplayRecorder";
const meters = "observability/AppMeters";
const agent = "domain/agent/AgentId";
const screen = "adapter/screen/InputScreen";

/** Column and page labels. */
export const fields = {
  overview: {
    text: "Backends in use, how many passes sit in each state, and the app.ai and embabel meters this process is publishing.",
    chapter: admin,
  },
  runs: {
    text: "Every recorded pass, oldest first, with the work it belongs to and where it stopped.",
    chapter: admin,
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
    text: "Every series and alert Prometheus has stored. The Cloud Foundry laptop stack scrapes this factory and keeps the samples for 15 days.",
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
    text: "Meters whose names start with app.ai, the factory's own, or embabel, Embabel's for model calls, tools and agent processes, counted in this process. The Prometheus tab charts every sample the store has kept.",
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
    text: "The conversation stored for learning. It lives with this pass in the improvement store, separate from the run's blackboard and from long-term memory.",
    chapter: replay,
  },
  evidence: {
    text: "The whole conversation the improvement workflow read for this suggestion: every model turn, tool body, screen decision and pack. Deleting the last suggestion on a pass removes this conversation. The run's blackboard and long-term memory stay.",
    chapter: replay,
  },
  links: {
    text: "The ids that connect runs. The run id is the learning dossier. A work id is the run's Embabel process and its blackboard. A context id is memory that outlives the run. A proposition id is long-term memory. Each id links to every run that shares it.",
    chapter: "domain/memory/WorkId",
  },
  deleteSuggestion: {
    text: "Removes this suggestion. When it is the last suggestion on the pass, the conversation stored for learning is removed too. The run's blackboard, the context, and long-term memory stay.",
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
    text: "The tokens the run's model calls have spent, as its Embabel process counts them over every pass. The run's token budget is checked against this total.",
    chapter: "domain/run/RunState",
  },
  board: {
    text: "The objects this work's run sees on its Embabel blackboard, grouped by type and numbered in the order they were added. Embabel only adds to it; what it hides is left out.",
    chapter: "adapter/pass/EmbabelRuns",
  },
  contextMemory: {
    text: "Memory that outlives one run: an Embabel context. A run starts from the objects its first context holds and copies the answers people gave it into every context it read when it completes. The same context connects later runs.",
    chapter: "adapter/memory/FactoryContext",
  },
  longTerm: {
    text: "DICE propositions for the run's contexts. Level 0 is what completed runs learned: the answers people gave and the readiness verdicts. A higher level is DICE's abstraction of the propositions below it.",
    chapter: "adapter/longterm/LongTermLearning",
  },
  humanRequests: {
    text: "Every time a rule in an agent's pack stopped this work for a person, oldest first. The page the person sees stays on the request page; it is not shown here.",
    chapter: humanRequests,
  },
  humanRequest: {
    text: "What the person is asked: to review an agent's output, or to decide how a step that cannot go on by itself goes on.",
    chapter: humanRequest,
  },
  requestRule: {
    text: "The rule in the pack's human block that asked, and its place in the block's ask list: always, output, failed or tries.",
    chapter: "adapter/pass/HumanBlock",
  },
  requestReason: {
    text: "Why the step could not go on by itself, and how many tries in a row failed before the rule asked.",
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
    text: "The outcome the person chose and when. Their whole answer is on the run's blackboard as a HumanDecision.",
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
} satisfies Record<string, Help>;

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
  CONTEXT: { text: "Which context was included and which was cut. The omitted payloads stay on the run's blackboard.", chapter: turn },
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
  board: { text: "Each run's Embabel process, kept as snapshots so a run waiting for a person resumes after a restart.", chapter: backend },
  context: {
    text: "Embabel contexts: memory that outlives one run. A run starts from its first context and copies the answers people gave it into every context it read when it completes.",
    chapter: "adapter/memory/FactoryContext",
  },
  "long-term": {
    text: "DICE propositions kept after a run. Level 0 is what runs learned and higher levels abstract it. They survive a restart when the backend beside this name is durable.",
    chapter: "adapter/longterm/LongTermLearning",
  },
  events: { text: "Publishers of the objects a run adds to its blackboard. Empty means none are configured.", chapter: backend },
  spend: { text: "Where model spend is recorded.", chapter: backend },
  messages: { text: "The run intake queue and the status topic.", chapter: backend },
  archive: { text: "Where a finished run is archived.", chapter: backend },
  secrets: { text: "Secrets read by name, including the GitHub token when publishing is on.", chapter: backend },
  screen: { text: "The Embabel decision service that judges text sent to the factory for the input screen.", chapter: screen },
  improvement: { text: "The replay of finished passes. memory keeps it in this process; jdbc keeps it in Postgres.", chapter: backend },
};

const backendValues: Record<string, Help> = {
  memory: {
    text: "The in-process backend, used when no durable backend is configured. A restart clears this selection. jdbc, redis, mongodb, obsidian, dynamodb or cosmos keep the same part.",
    chapter: "backend/CoreModule",
  },
  "long-term:memory": {
    text: "Long-term propositions survive a restart on jdbc, redis, mongodb, obsidian, dynamodb or cosmos. This row is using the in-process backend, so only this process loses them on restart.",
    chapter: "adapter/longterm/LongTermLearning",
  },
  "board:memory": {
    text: "Run snapshots survive a restart on jdbc, redis, mongodb, dynamodb or cosmos. This row is using the in-process backend, so a restart clears them and a waiting run cannot resume.",
    chapter: "adapter/memory/InMemorySnapshots",
  },
  "context:memory": {
    text: "Contexts survive a restart on jdbc, redis, mongodb, dynamodb or cosmos. This row is using the in-process backend, so a restart clears them.",
    chapter: "adapter/memory/InMemoryContexts",
  },
  "spend:memory": {
    text: "Spend recorded in this process is cleared on restart. redis, dynamodb and firestore keep it.",
    chapter: backend,
  },
  "improvement:memory": {
    text: "The learning replay in this process is cleared on restart. jdbc keeps that replay in Postgres. Run snapshots and long-term propositions are separate stores.",
    chapter: "domain/improvement/ImprovementStore",
  },
  local: {
    text: "In this process. Messages, the archive and secrets use it when no cloud is selected, and a restart clears them.",
    chapter: backend,
  },
  phrases: { text: "The screen looks only for phrases. It does not call a model.", chapter: screen },
  jdbc: {
    text: "Postgres. Run snapshots, contexts, long-term propositions and the improvement replay survive a restart.",
    chapter: "adapter/jdbc/JdbcModule",
  },
  redis: {
    text: "Redis. Run snapshots, contexts, spend and long-term propositions survive a restart while Redis keeps its data.",
    chapter: "adapter/redis/RedisMemoryAutoConfiguration",
  },
  obsidian: {
    text: "An Obsidian vault. Long-term propositions are files in that vault and stay when the process restarts.",
    chapter: "adapter/obsidian/ObsidianMemoryAutoConfiguration",
  },
  kafka: {
    text: "Kafka for the run intake queue, the status topic, and blackboard events when events use it.",
    chapter: "adapter/kafka/KafkaMessagingAutoConfiguration",
  },
  mongodb: {
    text: "MongoDB. Run snapshots, contexts and long-term propositions survive a restart.",
    chapter: "adapter/mongodb/MongoMemoryAutoConfiguration",
  },
  dynamodb: {
    text: "DynamoDB. Run snapshots, contexts and long-term propositions survive a restart.",
    chapter: "adapter/aws/DynamoMemoryAutoConfiguration",
  },
  cosmos: {
    text: "Azure Cosmos DB. Run snapshots, contexts and long-term propositions survive a restart.",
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
  "app.ai.memory.write": "Objects added to a run's blackboard, by the step whose try added them.",
  "app.ai.memory.event": "Blackboard additions handed to a publisher, sent or failed.",
  "app.ai.step.attempt": "Attempts at a run's steps, and how each ended.",
  "app.ai.run.status": "Run status changes.",
  "app.ai.screen": "Time spent screening the run's text.",
  "app.ai.mcp.call": "MCP tool calls, by step, tool and outcome.",
  "app.ai.human.request": "Requests a pack's rules opened for a person, by step, type and rule.",
  "app.ai.human.decision": "Decisions people recorded, by type and outcome.",
  "app.ai.human.notice": "Notices with a request's link, by inbox type, outcome and error.",
  "app.ai.human.wait": "How long each request waited for its decision.",
  "embabel.llm.requests.total": "Model calls, by agent and model.",
  "embabel.llm.duration": "How long each model call took, by model and agent.",
  "embabel.llm.errors.total": "Failed model call attempts, by model and whether Embabel tried again: retry or failed.",
  "embabel.llm.tokens.total": "Tokens a run's model calls read (input) and wrote (output), counted when its process ends.",
  "embabel.llm.cost.total": "US dollars a run's model calls cost at the configured prices, counted when its process ends.",
  "embabel.tool.calls.total": "Tool calls, by tool and agent.",
  "embabel.tool.duration": "How long each tool call took, by tool and agent.",
  "embabel.tool.errors.total": "Tool calls that failed, by tool and agent.",
  "embabel.tool_loop.iterations": "Rounds of each tool loop, by agent.",
  "embabel.agent.active": "Agent processes that have not ended, waiting ones included.",
  "embabel.agent.duration": "How long each agent process lasted, waits included, by how it ended.",
  "embabel.agent.active_duration": "The time each agent process's actions ran, waits left out, by how it ended.",
  "embabel.agent.errors.total": "Agent processes that failed.",
  "embabel.agent.stuck.total": "Times an agent process got stuck with no action it could take.",
  "embabel.planning.replanning.total": "Times an agent process planned again.",
};

const agents: Record<string, Help> = {
  readiness: { text: "Reads the requirements and people's answers and decides whether the work is ready.", chapter: "agents/readiness" },
  "design.components": { text: "Designs the components for work the readiness judge has accepted.", chapter: "agents/design-components" },
  "design.risks": { text: "Names the risks in the design.", chapter: "agents/design.risks" },
  "design.task-plan": { text: "Turns the design into a task plan.", chapter: "agents/design.task-plan" },
  traceability: { text: "Checks the design against the requirements.", chapter: "agents/traceability" },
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
    ? { text: "A meter this process is publishing under app.ai or embabel.", chapter: meters }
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
