import { expect, test, type Page } from "@playwright/test";
import type { HumanRequestView, SessionView, WorkflowDeliveryFinding, WorkflowNodeState, WorkflowReviewFinding, WorkflowReviewRound } from "../src/api";
import { runPetAdoptionSmoke } from "./pet-adoption-smoke";

const work = "82c6fd03-477d-4c99-ab84-98407adbfab5";

const deliveryTitles: Record<string, string> = {
  "development.implement": "Implement change",
  "build.check": "Check build",
  "development.validate": "Validate change",
  "architecture.delivery-review": "Delivery review",
};

/** The steps of FactoryRoute.STEPS, in the order a run takes them. */
const steps = [
  "architecture.survey", "security.review", "readiness", "requirements.catalog", "design.components",
  "architecture.select", "design.risks", "design.task-plan", "traceability", "architecture.design-review",
  "design.technical", "tests.setup", "tests.scenarios", "tests.unit", "architecture.review",
  "development.implement", "build.check", "development.validate", "architecture.delivery-review",
];

/** WorkflowView.shape(): the start, the steps, the nodes a run stops on, and every route between them. */
const shape = {
  nodes: [
    { id: "start", kind: "control", title: "Start" },
    ...steps.map((id) => ({ id, kind: "step", title: deliveryTitles[id] ?? id })),
    { id: "await-answers", kind: "control", title: "Waiting for answers" },
    { id: "await-person", kind: "control", title: "Waiting for a person" },
    { id: "rounds-exhausted", kind: "control", title: "Rounds spent" },
    { id: "escalate", kind: "control", title: "Escalated" },
    { id: "complete", kind: "control", title: "Complete" },
  ],
  edges: [
    { from: "start", to: "architecture.survey", label: "requirements posted" },
    { from: "start", to: "escalate", label: "no requirements" },
    { from: "architecture.survey", to: "security.review", label: "survey recorded" },
    { from: "security.review", to: "readiness", label: "baseline accepted" },
    { from: "security.review", to: "escalate", label: "a critical finding" },
    { from: "readiness", to: "await-answers", label: "needs clarification" },
    { from: "await-answers", to: "readiness", label: "answer posted" },
    { from: "readiness", to: "rounds-exhausted", label: "rounds spent" },
    { from: "readiness", to: "escalate", label: "no verdict" },
    { from: "readiness", to: "requirements.catalog", label: "ready" },
    ...steps.slice(steps.indexOf("requirements.catalog"), steps.indexOf("architecture.review"))
      .map((step, index, chain) => ({ from: step, to: chain[index + 1] ?? "architecture.review", label: "" })),
    { from: "tests.setup", to: "security.review", label: "no unit to test" },
    { from: "security.review", to: "complete", label: "acceptance passed" },
    { from: "design.components", to: "architecture.select", label: "options proposed" },
    { from: "architecture.select", to: "design.risks", label: "option chosen" },
    { from: "architecture.select", to: "await-person", label: "a high risk tier confirms" },
    { from: "architecture.select", to: "escalate", label: "no acceptable option" },
    { from: "architecture.design-review", to: "security.review", label: "design approved" },
    { from: "security.review", to: "design.technical", label: "design checkpoint passed" },
    { from: "design.components", to: "design.task-plan", label: "later rounds" },
    { from: "architecture.design-review", to: "design.components", label: "a component finding" },
    { from: "architecture.design-review", to: "design.task-plan", label: "task findings only" },
    { from: "architecture.design-review", to: "rounds-exhausted", label: "rounds spent" },
    { from: "architecture.review", to: "tests.scenarios", label: "a scenario finding" },
    { from: "architecture.review", to: "tests.unit", label: "code findings" },
    { from: "architecture.review", to: "rounds-exhausted", label: "rounds spent" },
    { from: "architecture.review", to: "development.implement", label: "tests approved" },
    { from: "development.implement", to: "build.check", label: "" },
    { from: "build.check", to: "security.review", label: "code written" },
    { from: "build.check", to: "development.validate", label: "tests passed" },
    { from: "development.validate", to: "architecture.delivery-review", label: "" },
    { from: "architecture.delivery-review", to: "security.review", label: "delivery approved" },
    { from: "architecture.review", to: "security.review", label: "no requirement to implement" },
    { from: "architecture.review", to: "escalate", label: "failing tests not verified" },
    { from: "development.implement", to: "tests.scenarios", label: "scenario defect" },
    { from: "development.implement", to: "tests.unit", label: "unit test defect" },
    { from: "development.validate", to: "development.implement", label: "validation requests rework" },
    { from: "build.check", to: "development.implement", label: "build or tests failed" },
    { from: "architecture.delivery-review", to: "development.implement", label: "delivery review requests rework" },
    { from: "build.check", to: "escalate", label: "verification unavailable" },
    ...Object.keys(deliveryTitles).map((from) => ({
      from, to: "rounds-exhausted", label: from === "architecture.delivery-review" ? "delivery rounds spent" : "",
    })),
    ...steps.flatMap((step) => [
      {
        from: step, to: "await-person", label: step === "requirements.catalog" ? "asks a person"
          : step === "development.implement" ? "requirement needs a decision" : "",
      },
      { from: "await-person", to: step, label: step === "requirements.catalog" ? "decision or revised spec" : "" },
    ]),
    { from: "await-person", to: "escalate", label: "rejected or expired" },
  ],
};

type Attempt = {
  step: string;
  number: number;
  result: string;
  failureKind: string | null;
  reason: string | null;
  detail: string | null;
  promptTokens: number;
  completionTokens: number;
  modelCalls: number;
  repairs: number;
  costUsd: number;
  model: string | null;
  routing: string[];
};

const judged: Attempt = {
  step: "readiness#1",
  number: 1,
  result: "SUCCEEDED",
  failureKind: null,
  reason: null,
  detail: null,
  promptTokens: 1200,
  completionTokens: 240,
  modelCalls: 1,
  repairs: 0,
  costUsd: 0.004,
  model: "claude-sonnet-5-5",
  routing: ["claude-sonnet-5-5 refused the key, gpt-5.6 answered"],
};

const refused: Attempt = {
  step: "design.components#1",
  number: 2,
  result: "FAILED",
  failureKind: "semantic",
  reason: "no-components",
  detail: "the draft named nothing",
  promptTokens: 900,
  completionTokens: 0,
  modelCalls: 3,
  repairs: 1,
  costUsd: 0,
  model: null,
  routing: [],
};

/** One run's nodes: the steps behind the node it is on are done, everything after is pending. */
function nodes(active: string, state: string, made: Record<string, Attempt[]> = {},
  rounds: Record<string, WorkflowReviewRound[]> = {}): WorkflowNodeState[] {
  const reached = shape.nodes.findIndex((node) => node.id === active);
  return shape.nodes.map((node, index) => ({
    id: node.id,
    state: node.id === active ? state : index < reached && node.kind === "step" ? "done" : "pending",
    attempts: made[node.id] ?? [],
    rounds: rounds[node.id] ?? [],
  }));
}

const running = {
  work,
  clientId: "CL:Rattt",
  status: "running",
  reason: null,
  active: "design.components",
  activeState: "active",
  activeReason: "",
  startedAtMillis: 1765200000000,
  updatedAtMillis: 1765200600000,
  tokensSpent: 1440,
  stepsRun: 3,
  checkpoints: 2,
  contexts: ["ctx-pets"],
  nodes: nodes("design.components", "active", { readiness: [judged] }),
};

const held = {
  ...running,
  status: "waiting",
  reason: "awaiting-answers",
  active: "await-answers",
  activeState: "waiting",
  activeReason: "awaiting-answers",
  checkpoints: 0,
  contexts: [],
  nodes: nodes("await-answers", "waiting", { readiness: [judged] }),
};

const stopped = {
  ...running,
  status: "escalated",
  reason: "no-verdict",
  activeState: "failed",
  nodes: nodes("design.components", "failed", { readiness: [judged], "design.components": [refused] }),
};

const why = "REQ-001 was not in the catalog when this step began, which held no requirement";

const catalogRefused: Attempt = {
  step: "requirements.catalog#1",
  number: 2,
  result: "FAILED",
  failureKind: "semantic",
  reason: "schema-invalid",
  detail: why,
  promptTokens: 2100,
  completionTokens: 180,
  modelCalls: 1,
  repairs: 0,
  costUsd: 0,
  model: "qwen3:8b",
  routing: [],
};

const waitingForPerson = {
  ...running,
  status: "waiting",
  reason: "awaiting-decision",
  active: "await-person",
  activeState: "waiting",
  activeReason: "awaiting-decision",
  nodes: nodes("await-person", "waiting", { readiness: [judged], "requirements.catalog": [catalogRefused] }),
};

const duplicate: WorkflowReviewFinding = {
  target: "component",
  ref: "billing",
  requirementId: "AC-1",
  kind: "duplicates-existing",
  problem: "The ledger already bills.",
  change: "Bill on the ledger.",
};

const untied: WorkflowReviewFinding = {
  target: "task",
  ref: "t1",
  requirementId: "AC-1",
  kind: "not-tied",
  problem: "Billing is not what AC-1 asks for.",
  change: "Tie t1 to AC-1.",
};

/** The design review sent the components back once, and approved round 2, so the technical design runs. */
const redesigned = {
  ...running,
  active: "design.technical",
  stepsRun: 13,
  nodes: nodes("design.technical", "active", { readiness: [judged] }, {
    "architecture.design-review": [
      { round: 1, verdict: "revise", last: false, sentTo: "design.components", findings: [duplicate] },
      { round: 2, verdict: "approved", last: false, sentTo: "", findings: [] },
    ],
  }),
};

/** The design review still asks for changes on its last round, so the run waits for a person. */
const designAsked = {
  ...waitingForPerson,
  nodes: nodes("await-person", "waiting", { readiness: [judged] }, {
    "architecture.design-review": [
      { round: 1, verdict: "revise", last: false, sentTo: "design.task-plan", findings: [untied] },
      { round: 2, verdict: "revise", last: true, sentTo: "", findings: [untied] },
    ],
  }),
};

const deliveryFinding: WorkflowDeliveryFinding = {
  repository: "pets",
  requirementId: "REQ-004",
  path: "src/main/java/shop/Adoption.java",
  test: "AdoptionTest#recordsAcceptedAdoption",
  explanation: "Accepted adoptions must be recorded before notifying the owner.",
};

const reworkedDelivery: WorkflowReviewRound = {
  round: 2, verdict: "revise", last: false, sentTo: "development.implement", findings: [],
  deliveryFindings: [deliveryFinding],
};

/** The catalog's duplicate review, answered with a note that sent the step back. */
const reviewed = {
  id: "req-6",
  status: "answered",
  kind: "review",
  agent: "requirements.catalog",
  step: "requirements.catalog#1",
  rule: "output",
  position: 2,
  reason: "",
  tries: 0,
  title: "Review the requirements.catalog output",
  question: "<p><strong>requirements.catalog</strong> found that the request repeats or contradicts requirements already "
    + "in the spec catalog. It wrote nothing for those behaviors, and it changed none of these requirements:</p>\n"
    + "<table>\n<thead>\n<tr><th>requirement</th><th>kind</th><th>request</th><th>title</th><th>file</th></tr>\n"
    + "</thead>\n<tbody>\n<tr><td>REQ-004</td><td>DUPLICATE</td><td>Adopt Fido.</td><td>Adoption</td>"
    + "<td>requirements/pets.json</td></tr>\n</tbody>\n</table>\n"
    + "<p>Approve to keep the existing requirements as they are.</p>\n"
    + "<img src=x onerror=\"alert(1)\"><script>alert(2)</script><a href=\"javascript:alert(3)\">unsafe</a>",
  outcomes: ["approve", "needs-info", "reject"],
  inboxes: ["team"],
  openedAt: "2026-12-16T09:00:00Z",
  expiresAt: "2026-12-19T09:00:00Z",
  outcome: "needs-info",
  response: "REQ-004 belongs to another store; write the adoption as new requirements",
  decidedAt: "2026-12-16T09:05:00Z",
  deliveries: [],
};

/** The catalog's next try was refused, so the run asks how it goes on. */
const refusal = {
  ...reviewed,
  id: "req-7",
  status: "open",
  kind: "failure",
  rule: "failed",
  position: 1,
  reason: why,
  tries: 2,
  title: "Decide how requirements.catalog goes on",
  question: `<p>The catalog step stopped on <strong>${work}</strong>. Its last try failed for this reason:</p>\n`
    + `<p>${why}</p>\n<p>Choose needs-info and tell the catalog step what it got wrong; it reads your note on its next `
    + "try.</p>",
  outcomes: ["proceed", "needs-info", "reject"],
  outcome: null,
  response: null,
  decidedAt: null,
};

/** The design review's last round still asks for changes, so its pack asks a person to review it. */
const designReviewAsk = {
  ...refusal,
  id: "req-9",
  kind: "review",
  agent: "architecture.design-review",
  step: "architecture.design-review#2",
  rule: "output",
  reason: "",
  tries: 0,
  title: "Review the architecture.design-review output",
  question: "<p><strong>architecture.design-review</strong> still asks for changes on its last round.</p>",
  outcomes: ["approve", "needs-info", "reject"],
};

const summary = {
  work,
  clientId: "CL:Rattt",
  status: "running",
  reason: null,
  active: "design.components",
  activeState: "active",
  done: 1,
  steps: steps.length,
};

const judge = {
  id: "readiness",
  modelRole: "decision",
  scope: "requirements",
  systemPrompt: "You judge whether a story is ready.",
  skills: [{ id: "ambiguity-default", title: "Ambiguity default", body: "Prefer the smaller reading." }],
  tools: ["board_read"],
  reads: [{ slice: "requirements", mode: "all", priority: "required" }],
  writes: ["decisions"],
  longTermTopic: "readiness",
  memorySearch: true,
  guard: "ReadinessGuard",
  improvement: false,
  mcpTools: ["repositories_for_client"],
};

const designer = {
  id: "design.components",
  modelRole: "design",
  scope: null,
  systemPrompt: "You name the components the story needs.",
  skills: [],
  tools: [],
  reads: [{ slice: "requirements", mode: "all", priority: "required" }],
  writes: ["decisions"],
  longTermTopic: null,
  memorySearch: false,
  guard: "DesignGuard",
  improvement: false,
  mcpTools: [],
};

const triage = {
  id: "improvement.triage",
  modelRole: "decision",
  scope: "",
  systemPrompt: "You name the agent that failed.",
  skills: [],
  tools: [],
  reads: [],
  writes: [],
  longTermTopic: "",
  memorySearch: false,
  guard: null,
  improvement: true,
  mcpTools: [],
};

/** An agent the pack gives nothing: no skill, no slice, no guard, and a tool from no known server. */
const bare = { ...triage, id: "readiness", improvement: false, mcpTools: ["repositories_for_client"] };

/** A shape the page has never been built against: a long one-word title, a dead end and an orphan. */
const extended = {
  nodes: [
    ...shape.nodes,
    { id: "handover", kind: "control", title: "handovertoaperson" },
    { id: "orphan", kind: "control", title: "Orphan" },
  ],
  edges: [
    ...shape.edges,
    { from: "traceability", to: "handover", label: "handed over" },
    { from: "handover", to: "nowhere", label: "gone" },
  ],
};

const directory = {
  agents: [judge, designer, triage],
  servers: [
    { name: "factory-client-mcp", version: "0.0.20", tools: ["repositories_for_client"] },
    { name: "factory-git-mcp", version: "0.0.20", tools: ["clone_repository", "commit"] },
  ],
};

const memory = {
  tokensSpent: 1440,
  scope: { tenant: "default", factory: "factory", project: "Pets", repository: null },
  sessionGeneration: null,
  sessionContexts: ["ctx-pets"],
  board: [
    {
      sequence: 1,
      slice: "requirements",
      type: "String",
      payload: "A pet store needs a checkout.",
      producer: "requirements-fetcher",
      hidden: false,
    },
  ],
  contexts: [
    {
      id: "ctx-pets",
      entries: [{ slice: "decisions", type: "String", payload: "pets are audited", producer: "readiness", origin: null }],
    },
  ],
  longTerm: [
    {
      level: 1,
      propositions: [
        {
          id: "p9",
          context: "ctx-pets",
          subject: "checkout",
          text: "a checkout always takes a card",
          type: "fact",
          level: 1,
          authority: "agent-observation",
          status: "active",
        },
      ],
    },
  ],
};

type Answers = Record<string, unknown>;

function answers(overrides: Answers = {}): Answers {
  return {
    "/api/admin/workflows": { shape, workflows: [summary] },
    "/api/admin/workflows/agents": directory,
    [`/api/admin/workflows/${work}`]: running,
    [`/api/admin/works/${work}`]: { work, memory, runs: [] },
    [`/api/admin/works/${work}/human-requests`]: [],
    ...overrides,
  };
}

/** Answers the admin API from the suite, and records the bearer each call sent. */
async function api(page: Page, given: Answers = answers()): Promise<string[]> {
  const bearers: string[] = [];
  await page.route("**/api/**", async (route) => {
    bearers.push(route.request().headers().authorization ?? "");
    const answer = given[new URL(route.request().url()).pathname];
    await route.fulfill({
      status: answer === undefined ? 404 : 200,
      contentType: "application/json",
      body: answer === undefined ? "" : JSON.stringify(answer),
    });
  });
  return bearers;
}

async function petSmokeApi(page: Page, ending: "delivery" | "early" | "escalated" | "unsupported") {
  const clientId = "CL:smoke-client";
  const oldWork = "older-smoke";
  const requests = `/api/admin/works/${work}/human-requests`;
  const sessions = "/api/admin/sessions";
  const gates = ending === "unsupported" ? [{ ...refusal, outcomes: ["reject"] }] : [
    { ...reviewed, status: "open", outcome: null, response: null, decidedAt: null },
    refusal,
    { ...refusal, id: "req-8", agent: "development.implement", step: "development.implement#1", rule: "output",
      title: "Revise the blocked requirement", outcomes: ["needs-info", "reject"] },
    { ...refusal, id: "req-9", outcomes: ["proceed", "reject"] },
  ];
  const history: HumanRequestView[] = [];
  const posts: { path: string; body: Record<string, unknown> }[] = [];
  const interactions: SessionView["interactions"] = [];
  let clarifications = 0;
  const completed = {
    ...running, status: "completed", active: "complete", activeState: "done",
    nodes: nodes("complete", "done").map(node =>
      ending === "early" && Object.hasOwn(deliveryTitles, node.id) ? { ...node, state: "pending" } : node),
  };
  function current() {
    if (ending === "early") return completed;
    if (ending === "escalated") return stopped;
    if (ending === "delivery" && ((history.length === 0 && clarifications === 0)
      || (history.length === 1 && clarifications === 1))) return held;
    return history.length < gates.length ? waitingForPerson : completed;
  }
  function session(): SessionView {
    const { status, reason } = current();
    return { clientId, serverSessionId: work, status, reason, owner: "SmokePet", riskTier: "low", interactions };
  }

  await page.route("**/api/**", async route => {
    const request = route.request();
    const path = new URL(request.url()).pathname;
    let response: unknown;
    if (request.method() === "POST") {
      const body = request.postDataJSON();
      posts.push({ path, body });
      if (path === sessions || path === `${sessions}/${work}/interactions`) {
        const start = path === sessions;
        if (!start) clarifications++;
        interactions.push({
          sequence: interactions.length + 1, side: "posting", kind: start ? "requirements" : "answer",
          text: body.text, questions: [],
        });
        response = session();
      }
      else {
        const gate = gates[history.length];
        if (gate && path === `${requests}/${gate.id}/answer`) {
          const recorded = { ...gate, status: "answered", outcome: body.outcome,
            response: body.comment, decidedAt: "2026-12-16T09:05:00Z" };
          history.push(recorded);
          response = recorded;
        }
      }
    }
    else if (path === sessions) response = interactions.length === 0 ? [] : [session()];
    else if (path === `${sessions}/${work}`) response = [session()];
    else if (path === "/api/admin/workflows") {
      response = { shape, workflows: [{ ...summary, clientId, work: oldWork }, { ...summary, clientId }] };
    }
    else if (path === `/api/admin/workflows/${work}`) response = { ...current(), clientId };
    else if (path === requests) {
      response = current().active === "await-person" ? [...history, gates[history.length]] : history;
    }
    await route.fulfill(response === undefined ? { status: 404 } : { json: response });
  });
  return posts;
}

test("pet smoke selects its own session and answers each gate before verified delivery", async ({ page }) => {
  const posts = await petSmokeApi(page, "delivery");
  await runPetAdoptionSmoke(page, 25_000);
  const session = `/api/admin/sessions/${work}/interactions`;
  const request = (id: string) => `/api/admin/works/${work}/human-requests/${id}/answer`;
  const clarification = { text: expect.stringMatching(/petstore-factory.*Accept and record.*"Fido".*"Fido" is absent, refuse/) };
  expect(posts).toEqual([
    { path: "/api/admin/sessions", body: { clientId: "CL:smoke-client", owner: "SmokePet", text: [
      "As a customer, I want to adopt a pet that is already in the catalog, so that the store records that adoption.",
      "",
      'Given a pet named "Fido" is in the catalog, when a customer adopts "Fido", then the adoption is accepted.',
      'Given no pet named "Fido" is in the catalog, when a customer adopts "Fido", then the adoption is refused.',
    ].join("\n") } },
    { path: session, body: clarification },
    { path: request("req-6"), body: { outcome: "approve", comment: "" } },
    { path: session, body: clarification },
    { path: request("req-7"), body: { outcome: "needs-info", comment: expect.stringMatching(/catalog schema valid.*"Fido".*refuse/) } },
    { path: request("req-8"), body: { outcome: "needs-info", comment: expect.stringMatching(
      /^Given a pet named "Fido".*When.*Then.*accepted and recorded\.\nGiven no pet named "Fido".*When.*Then.*refused\.$/i,
    ) } },
    { path: request("req-9"), body: { outcome: "proceed", comment: "" } },
  ]);
  await expect(page.getByRole("region", { name: "Requests for a person" })).toContainText("answered");
});

for (const [ending, failure] of [
  ["early", "completed without a successful build.check"],
  ["escalated", "escalated · no-verdict"],
  ["unsupported", "offers no supported continuation"],
] as const) {
  test(`pet smoke fails with the selected workflow link on ${ending}`, async ({ page }) => {
    const posts = await petSmokeApi(page, ending);
    const smoke = runPetAdoptionSmoke(page, 15_000);
    await expect(smoke).rejects.toThrow(failure);
    await expect(smoke).rejects.toThrow(`/workflow/${work}:`);
    await expect(page).toHaveURL(new RegExp(`/workflow/${work}$`));
    expect(posts.map(post => post.path)).toEqual(["/api/admin/sessions"]);
  });
}

test("the workflow tab draws the graph, the agents and every connected MCP server", async ({ page }) => {
  const bearers = await api(page);

  await page.goto("/");
  await page.getByLabel("Admin token").fill("factory-token");
  await page.getByRole("link", { name: "Workflow" }).click();

  await expect(page.getByRole("heading", { name: "Workflow" })).toBeVisible();
  await expect(page.locator("svg.workflow .node")).toHaveCount(shape.nodes.length);
  await expect(page.locator("svg.workflow .node[role='button']")).toHaveCount(0);
  await expect(page.locator("svg.workflow .node.pending")).toHaveCount(shape.nodes.length);
  await expect(page.locator("svg.workflow .edge")).toHaveCount(shape.edges.length);
  await expect(page.locator("svg.workflow .edge-label")).toHaveCount(
    shape.edges.filter((edge) => edge.label !== "").length,
  );
  await expect(page.locator("svg.workflow .edge-label").filter({ hasText: "survey recorded" })).toBeVisible();
  await expect(page.locator("svg.workflow .edge-label").filter({ hasText: "needs clarification" })).toBeVisible();
  await expect(page.getByText("requirements.", { exact: true })).toBeVisible();
  await expect(page.getByRole("link", { name: work })).toBeVisible();
  await expect(page.getByRole("row", { name: /CL:Rattt/ })).toContainText(`1 of ${steps.length}`);

  await page.getByRole("link", { name: "MCP servers" }).click();
  await expect(page.getByText("factory-client-mcp")).toBeVisible();
  await expect(page.getByText("clone_repository, commit")).toBeVisible();

  await page.getByRole("link", { name: "Agents" }).click();
  await expect(page.getByRole("row", { name: /improvement\.triage/ })).toContainText("no, it judges finished passes");
  await expect(page.getByRole("row", { name: /readiness/ }).last()).toContainText("board_read, repositories_for_client");
  expect(bearers.every((bearer) => bearer === "" || bearer === "Bearer factory-token")).toBe(true);
  expect(bearers.some((bearer) => bearer === "Bearer factory-token")).toBe(true);
});

test("a session shows the node its run is on, the agent there and the memory behind it", async ({ page }) => {
  await api(page);

  await page.goto("/workflow");
  await page.getByRole("link", { name: work }).click();
  await expect(page.getByRole("heading", { name: "CL:Rattt" })).toBeVisible();
  await expect(page.getByRole("button", { name: "design.components active" })).toBeVisible();
  await expect(page.getByRole("button", { name: "readiness done" })).toBeVisible();
  await expect(page.getByRole("button", { name: "traceability pending" })).toBeVisible();
  await expect(page.locator("svg.workflow .node.on")).toHaveCount(1);
  await expect(page.locator("svg.workflow .node[aria-current='true']")).toHaveCount(1);

  const facts = page.locator("table.pairs").first();
  await expect(facts).toContainText("design.components · active");
  await expect(facts).toContainText("running");
  await expect(facts).toContainText("1440");
  await expect(facts).toContainText("2");
  await expect(facts.getByRole("link", { name: "ctx-pets" })).toBeVisible();
  await expect(facts.getByRole("link", { name: work })).toBeVisible();

  const panel = page.getByLabel("Node design.components");
  await expect(panel.getByRole("heading").first()).toContainText("design.components · active · the run is here");
  await expect(panel).toContainText("DesignGuard");
  await expect(panel).toContainText("You name the components the story needs.");
  await expect(panel).toContainText("No skill is appended to this prompt.");
  await expect(panel.getByRole("heading", { name: "MCP servers" })).toBeVisible();
  await expect(panel).toContainText("No MCP server is given to this agent.");
  await expect(panel).not.toContainText("factory-git-mcp");
  await expect(panel).toContainText("No attempt has been recorded on this node.");

  await page.getByRole("button", { name: "readiness done" }).click();
  const reading = page.getByLabel("Node readiness");
  await expect(reading.getByRole("heading").first()).not.toContainText("the run is here");
  await expect(reading).toContainText("ReadinessGuard");
  await expect(reading).toContainText("repositories_for_client (factory-client-mcp)");
  await expect(reading.getByRole("row", { name: "factory-client-mcp repositories_for_client", exact: true })).toBeVisible();
  await expect(reading).not.toContainText("clone_repository");
  await expect(reading).toContainText("requirements all/required");
  await expect(reading).toContainText("readiness, may search memory");
  await expect(reading).toContainText("Prefer the smaller reading.");
  const attempt = reading.getByRole("row", { name: /readiness#1/ });
  await expect(attempt).toContainText("readiness#1, try 1");
  await expect(attempt).toContainText("claude-sonnet-5-5");
  await expect(attempt).toContainText("$0.004");
  await expect(attempt).toContainText("1200 in, 240 out");
  await expect(attempt).toContainText("none");
  await expect(reading).toContainText("chose its model: claude-sonnet-5-5 refused the key, gpt-5.6 answered");

  await page.getByRole("link", { name: "Memory" }).click();
  await expect(page.getByRole("heading", { name: "Memory" })).toBeVisible();
  await expect(page.getByText("A pet store needs a checkout.")).toBeVisible();
  await page.getByRole("button", { name: "Context" }).click();
  await expect(page.getByText("pets are audited")).toBeVisible();
  await page.getByRole("button", { name: "Long-term" }).click();
  await expect(page.getByText("a checkout always takes a card")).toBeVisible();
  await expect(page.getByText("No passes are linked here.")).toBeVisible();
  await page.getByRole("link", { name: "Requests for a person" }).click();
  await expect(page.getByText("No rule has asked a person about this work.")).toBeVisible();
});

test("a run waiting for a person says what it waits for, and the node it waits on runs no agent", async ({ page }) => {
  await api(page, answers({ [`/api/admin/workflows/${work}`]: held }));

  await page.goto(`/workflow/${work}`);
  await expect(page.getByRole("button", { name: "await-answers waiting" })).toBeVisible();
  const facts = page.locator("table.pairs").first();
  await expect(facts).toContainText("await-answers · waiting · awaiting-answers");
  await expect(facts).toContainText("waiting · awaiting-answers");
  await expect(facts).toContainText("none");

  const panel = page.getByLabel("Node await-answers");
  await expect(panel).toContainText("No agent runs on this node; it only routes.");
  await expect(panel).toContainText("No attempt has been recorded on this node.");
});

test("a step that failed shows the failure, the tries and the calls it took", async ({ page }) => {
  await api(page, answers({ [`/api/admin/workflows/${work}`]: stopped }));

  await page.goto(`/workflow/${work}`);
  await expect(page.getByRole("button", { name: "design.components failed" })).toBeVisible();
  await expect(page.locator("table.pairs").first()).toContainText("escalated · no-verdict");

  const row = page.getByLabel("Node design.components").getByRole("row", { name: /design\.components#1/ });
  await expect(row).toContainText("design.components#1, try 2");
  await expect(row).toContainText("FAILED");
  await expect(row).toContainText("semantic: no-components");
  await expect(row).toContainText("the draft named nothing");
  await expect(row).toContainText("3, 1 repaired");
  await expect(row).toContainText("900 in, 0 out");
  await expect(row).toContainText("$0.00");
  await expect(row).toContainText("none");
  await expect(page.getByLabel("Node design.components")).not.toContainText("chose its model");
});

test("a run waiting for a person asks on the node it waits on, says why the step stopped and takes the answer", async ({ page }) => {
  const posted: unknown[] = [];
  const dialogs: string[] = [];
  page.on("dialog", (dialog) => {
    dialogs.push(dialog.message());
    void dialog.dismiss();
  });
  page.on("request", (request) => {
    if (request.method() === "POST") {
      posted.push(request.postDataJSON());
    }
  });
  await api(page, answers({
    "/api/admin/workflows": { shape, workflows: [summary] },
    [`/api/admin/workflows/${work}`]: waitingForPerson,
    [`/api/admin/works/${work}/human-requests`]: [reviewed, refusal],
    [`/api/admin/works/${work}/human-requests/req-7/answer`]: { ...refusal, status: "answered" },
  }));

  await page.goto(`/workflow/${work}`);
  await expect(page.getByRole("button", { name: "await-person waiting" })).toBeVisible();
  const panel = page.getByLabel("Node await-person");
  await expect(panel.getByRole("heading").first()).toContainText("await-person · waiting · the run is here");

  const open = panel.getByRole("article", { name: "Request req-7" });
  await expect(open.getByRole("heading").first()).toContainText("Decide how requirements.catalog goes on · open");
  await expect(open.getByRole("row", { name: /Reason/ })).toContainText(`${why}, after 2 tries`);
  const question = open.getByLabel("Question").first();
  await expect(question.getByRole("paragraph").filter({ hasText: why })).toBeVisible();
  await expect(question.locator("strong")).toHaveText(work);

  await expect(open.getByRole("heading", { name: "What requirements.catalog tried" })).toBeVisible();
  const tried = open.getByRole("row", { name: /requirements\.catalog#1, try 2/ });
  await expect(tried).toContainText("semantic: schema-invalid");
  await expect(tried).toContainText(why);

  await expect(open.getByRole("heading", { name: "Earlier answers on this step" })).toBeVisible();
  const earlier = open.getByRole("article", { name: "Request req-6" });
  const duplicate = earlier.getByLabel("Question").getByRole("row", { name: /REQ-004/ });
  await expect(duplicate).toContainText("DUPLICATE");
  await expect(duplicate).toContainText("requirements/pets.json");
  await expect(earlier.getByLabel("Response")).toContainText("REQ-004 belongs to another store");
  await expect(earlier.locator("img, script")).toHaveCount(0);
  await expect(earlier.getByRole("link", { name: "unsafe" })).toHaveCount(0);
  await expect(earlier.getByRole("button", { name: "Send answer" })).toHaveCount(0);

  await open.getByRole("radio", { name: /Needs more info/ }).check();
  await expect(open.getByText("The step reads it on its next try")).toBeVisible();
  await open.getByLabel("Note for the step").fill("The catalog holds no requirement yet; write each behavior as new");
  await open.getByRole("button", { name: "Send answer" }).click();
  await expect.poll(() => posted).toEqual([
    { outcome: "needs-info", comment: "The catalog holds no requirement yet; write each behavior as new" },
  ]);

  await page.getByRole("link", { name: "Requests for a person" }).click();
  const listed = page.getByRole("region", { name: "Requests for a person" });
  await expect(listed.getByRole("article", { name: "Request req-7" })).toContainText("Answer it on the await-person node");
  await expect(listed.getByRole("button", { name: "Send answer" })).toHaveCount(0);
  expect(dialogs).toEqual([]);
});

test("a run waiting for a person while another node is picked offers to open the request", async ({ page }) => {
  await api(page, answers({
    "/api/admin/workflows": { shape, workflows: [summary] },
    [`/api/admin/workflows/${work}`]: waitingForPerson,
    [`/api/admin/works/${work}/human-requests`]: [refusal],
  }));

  await page.goto(`/workflow/${work}`);
  await expect(page.getByRole("button", { name: "Open the request" })).toHaveCount(0);
  await page.getByRole("button", { name: "readiness done" }).click();
  await expect(page.getByLabel("Node readiness")).toBeVisible();
  await expect(page.getByRole("status")).toContainText("The run is waiting for a person.");

  await page.getByRole("button", { name: "Open the request" }).click();
  await expect(page.getByLabel("Node await-person").getByRole("article", { name: "Request req-7" })).toBeVisible();
});

test("the node a run waits on says so when no request is open", async ({ page }) => {
  await api(page, answers({
    "/api/admin/workflows": { shape, workflows: [summary] },
    [`/api/admin/workflows/${work}`]: waitingForPerson,
    [`/api/admin/works/${work}/human-requests`]: [reviewed],
  }));

  await page.goto(`/workflow/${work}`);
  await expect(page.getByLabel("Node await-person")).toContainText("No request is waiting for a person on this work.");
});

test("the design review sits between traceability and the technical design, its loops drawn as labelled arcs", async ({ page }) => {
  await api(page);

  await page.goto("/workflow");
  const graph = page.locator("svg.workflow");
  await expect(graph.locator(".node[aria-label='architecture.design-review pending']")).toBeVisible();
  const arcs = graph.locator(".edge.arc .edge-label");
  for (const label of ["no unit to test", "later rounds", "a component finding", "task findings only", "a scenario finding"]) {
    await expect(arcs.getByText(label, { exact: true }), "a route that skips a step is an arc over the row").toBeVisible();
  }
  await expect(graph.locator(".edge:not(.arc) .edge-label").filter({ hasText: "code findings" }),
    "a route back to the step next to it stays on the row").toBeVisible();

  const row = Number(await graph.locator(".node[aria-label='design.components pending'] rect").getAttribute("y"));
  const wide = Number(await arcs.filter({ hasText: "a component finding" }).getAttribute("y"));
  const narrow = Number(await arcs.filter({ hasText: "task findings only" }).getAttribute("y"));
  expect(narrow, "the arc's label is above the step row").toBeLessThan(row);
  expect(wide, "the loop to the components spans the loop to the task plan, so its label sits higher")
    .toBeLessThan(narrow - 9);
});

test("the graph draws delivery, its rework loops and its stop paths", async ({ page }) => {
  await api(page);

  await page.goto("/workflow");
  const graph = page.locator("svg.workflow");
  const edge = (from: string, to: string) => graph.locator(`.edge[data-from="${from}"][data-to="${to}"]`);
  await expect(graph.locator('[data-node="development.implement"]')).toHaveText("Implementchange");
  await expect(graph.locator('[data-node="development.validate"]')).toHaveText("Validatechange");
  await expect(graph.locator('[data-node="build.check"]')).toHaveText("Check build");
  await expect(graph.locator('[data-node="architecture.delivery-review"]')).toHaveText("Deliveryreview");
  await expect(edge("architecture.review", "development.implement")).toHaveText("tests approved");
  await expect(edge("development.implement", "build.check")).toBeVisible();
  await expect(edge("build.check", "development.validate")).toHaveText("tests passed");
  await expect(edge("development.validate", "architecture.delivery-review")).toBeVisible();
  await expect(edge("architecture.delivery-review", "security.review")).toHaveText("delivery approved");
  await expect(edge("architecture.review", "security.review")).toHaveText("no requirement to implement");
  await expect(edge("architecture.review", "escalate")).toHaveText("failing tests not verified");
  await expect(edge("development.implement", "tests.scenarios")).toHaveClass(/arc/);
  await expect(edge("development.implement", "tests.unit")).toHaveText("unit test defect");
  await expect(edge("development.implement", "await-person")).toHaveText("requirement needs a decision");
  await expect(edge("await-person", "requirements.catalog")).toHaveText("decision or revised spec");
  await expect(edge("development.validate", "development.implement")).toHaveText("validation requests rework");
  await expect(edge("build.check", "development.implement")).toHaveText("build or tests failed");
  await expect(edge("architecture.delivery-review", "development.implement")).toHaveClass(/arc/);
  await expect(edge("build.check", "escalate")).toHaveText("verification unavailable");
  await expect(edge("architecture.delivery-review", "rounds-exhausted")).toHaveText("delivery rounds spent");
});

test("a delivery review shows sparse rounds and cites the actual change and test", async ({ page }) => {
  await api(page, answers({
    [`/api/admin/workflows/${work}`]: {
      ...running,
      active: "architecture.delivery-review",
      nodes: nodes("architecture.delivery-review", "active", {}, {
        "development.validate": [{ ...reworkedDelivery, round: 1 }],
        "architecture.delivery-review": [reworkedDelivery, {
          ...reworkedDelivery, round: 3, last: true, sentTo: "",
        }],
      }),
    },
  }));

  await page.goto(`/workflow/${work}`);
  const rounds = page.getByLabel("Node architecture.delivery-review").getByRole("region", { name: "Review rounds" });
  await expect(rounds.getByRole("paragraph")).toHaveText([
    "Round 2 · revise · sent back to development.implement",
    "Round 3 · revise · delivery rounds spent",
  ]);
  const findings = rounds.getByRole("table", { name: "Round 2 findings" });
  await expect(findings.getByRole("columnheader")).toHaveText(["Repository", "Requirement", "Changed path", "Test", "Explanation"]);
  await expect(findings.getByRole("cell")).toHaveText(Object.values(deliveryFinding));

  await page.getByRole("button", { name: "development.validate done" }).click();
  const validation = page.getByLabel("Node development.validate").getByRole("region", { name: "Review rounds" });
  await expect(validation.getByRole("paragraph")).toHaveText("Round 1 · revise · sent back to development.implement");

  await page.getByRole("button", { name: "build.check done" }).click();
  await expect(page.getByLabel("Node build.check")).toContainText(
    "Runs the affected builds and confirms that the previously failing tests now run and pass.",
  );
  await expect(page.getByLabel("Node build.check")).toContainText("No model runs on this step.");
});

test("a completed historical run stays complete with the delivery steps not reached", async ({ page }) => {
  await api(page, answers({
    [`/api/admin/workflows/${work}`]: {
      ...running,
      status: "completed",
      active: "complete",
      activeState: "done",
      nodes: nodes("complete", "done").map((node) => Object.hasOwn(deliveryTitles, node.id) ? { ...node, state: "pending" } : node),
    },
  }));

  await page.goto(`/workflow/${work}`);
  await expect(page.getByRole("button", { name: "complete done" })).toHaveAttribute("aria-current", "true");
  for (const step of Object.keys(deliveryTitles)) {
    await expect(page.getByRole("button", { name: `${step} pending` })).toBeVisible();
  }
});

test("a design review that sent the components back shows what each round found and where it sent the run", async ({ page }) => {
  await api(page, answers({ [`/api/admin/workflows/${work}`]: redesigned }));

  await page.goto(`/workflow/${work}`);
  await page.getByRole("button", { name: "architecture.design-review done" }).click();
  const rounds = page.getByLabel("Node architecture.design-review").getByRole("region", { name: "Review rounds" });
  await expect(rounds.getByRole("heading", { name: "Review rounds" })).toBeVisible();
  await expect(rounds.getByRole("paragraph")).toHaveText([
    "Round 1 · revise · sent back to design.components",
    "Round 2 · approved",
  ]);
  const finding = rounds.getByRole("table", { name: "Round 1 findings" }).getByRole("row", { name: /billing/ });
  await expect(finding).toContainText("component");
  await expect(finding).toContainText("AC-1");
  await expect(finding).toContainText("duplicates-existing");
  await expect(finding).toContainText("The ledger already bills.");
  await expect(finding).toContainText("Bill on the ledger.");
  await expect(rounds.getByRole("table", { name: "Round 2 findings" }), "an approval found nothing").toHaveCount(0);

  await page.getByRole("button", { name: "design.components done" }).click();
  await expect(page.getByLabel("Node design.components").getByRole("region", { name: "Review rounds" }),
    "a step that is not a review has no rounds").toHaveCount(0);
});

test("a last design round that still asks for changes shows every round to the person deciding it", async ({ page }) => {
  await api(page, answers({
    [`/api/admin/workflows/${work}`]: designAsked,
    [`/api/admin/works/${work}/human-requests`]: [designReviewAsk],
  }));

  await page.goto(`/workflow/${work}`);
  const open = page.getByLabel("Node await-person").getByRole("article", { name: "Request req-9" });
  await expect(open.getByRole("heading", { name: "What architecture.design-review tried" })).toBeVisible();
  const rounds = open.getByRole("region", { name: "Review rounds" });
  await expect(rounds.getByRole("heading", { name: "Review rounds" })).toBeVisible();
  await expect(rounds.getByRole("paragraph")).toHaveText([
    "Round 1 · revise · sent back to design.task-plan",
    "Round 2 · revise · asked a person",
  ]);
  await expect(rounds.getByRole("table", { name: "Round 2 findings" }).getByRole("row", { name: /not-tied/ }))
    .toContainText("Tie t1 to AC-1.");
});

test("a node is picked with the keyboard as well as the pointer", async ({ page }) => {
  await api(page);

  await page.goto(`/workflow/${work}`);
  await page.getByRole("button", { name: "readiness done" }).press("Enter");
  await expect(page.getByLabel("Node readiness")).toBeVisible();

  await page.getByRole("button", { name: "complete pending" }).press(" ");
  await expect(page.getByLabel("Node complete")).toContainText("No agent runs on this node; it only routes.");

  await page.getByRole("button", { name: "escalate pending" }).press("Tab");
  await expect(page.getByLabel("Node complete")).toBeVisible();
});

test("the page follows a run that moves on, without being reloaded", async ({ page }) => {
  const opened = Date.now();
  await page.route("**/api/**", async (route) => {
    const path = new URL(route.request().url()).pathname;
    const given = answers({
      [`/api/admin/workflows/${work}`]: Date.now() - opened < 1500
        ? running
        : { ...running, active: "traceability", nodes: nodes("traceability", "active", { readiness: [judged] }) },
    });
    const answer = given[path];
    await route.fulfill({
      status: answer === undefined ? 404 : 200,
      contentType: "application/json",
      body: answer === undefined ? "" : JSON.stringify(answer),
    });
  });

  await page.goto(`/workflow/${work}`);
  await expect(page.getByRole("button", { name: "design.components active" })).toBeVisible();
  await expect(page.getByRole("button", { name: "traceability active" })).toBeVisible({ timeout: 10000 });
});

test("an empty factory lists no session and names no MCP server", async ({ page }) => {
  await api(page, answers({
    "/api/admin/workflows": { shape, workflows: [] },
    "/api/admin/workflows/agents": { agents: [bare], servers: [] },
  }));

  await page.goto("/workflow");
  await expect(page.getByText("No requirement has been posted yet.")).toBeVisible();
  await page.goto("/mcp-servers");
  await expect(page.getByText("This process is connected to no MCP server.")).toBeVisible();
  await page.goto("/agents");
  await expect(page.getByRole("row", { name: /readiness/ }).last()).toContainText("none");
});

test("an agent with nothing attached, and a tool no connected server offers", async ({ page }) => {
  await api(page, answers({
    "/api/admin/workflows/agents": { agents: [bare], servers: [] },
    [`/api/admin/workflows/${work}`]: { ...running, active: "readiness", clientId: null, status: null },
  }));

  await page.goto(`/workflow/${work}`);
  await expect(page.getByRole("heading", { name: work })).toBeVisible();
  await expect(page.locator("table.pairs").first()).toContainText("running");
  const panel = page.getByLabel("Node readiness");
  await expect(panel).toContainText("none, the output is taken as it comes");
  await expect(panel).toContainText("repositories_for_client (unknown server)");
  await expect(panel.getByRole("heading", { name: "MCP servers" })).toBeVisible();
  await expect(panel.getByRole("row", { name: /^unknown server/ })).toContainText("repositories_for_client");
  await expect(panel).toContainText("nothing");
  await expect(panel).toContainText("no topic");
});

test("the list draws a shape it has not seen before", async ({ page }) => {
  await api(page, answers({ "/api/admin/workflows": { shape: extended, workflows: [summary] } }));

  await page.goto("/workflow");
  await expect(page.locator("svg.workflow .node")).toHaveCount(extended.nodes.length);
  await expect(page.locator("svg.workflow .edge"), "a route to a node the shape does not draw is left out")
    .toHaveCount(extended.edges.length - 1);
  await expect(page.getByText("handovertoaperson")).toBeVisible();
});

test("a node the run says nothing about is drawn as pending", async ({ page }) => {
  await api(page, answers({ "/api/admin/workflows": { shape: extended, workflows: [summary] } }));

  await page.goto(`/workflow/${work}`);
  await expect(page.getByRole("button", { name: "handover pending" })).toBeVisible();
  await expect(page.getByRole("button", { name: "orphan pending" })).toBeVisible();
});

test("the list says so when the server refuses the workflows", async ({ page }) => {
  await api(page, {});

  await page.goto("/workflow");
  await expect(page.locator(".error").first()).toContainText("404");
});

test("the list says so when the server refuses the agents", async ({ page }) => {
  await api(page, answers({ "/api/admin/workflows/agents": undefined }));

  await page.goto("/workflow");
  await expect(page.getByRole("heading", { name: "Workflow" })).toBeVisible();
  await page.goto("/agents");
  await expect(page.locator(".error")).toContainText("404");
});

test("a node says so when the server refuses the agent behind it", async ({ page }) => {
  await api(page, answers({ "/api/admin/workflows/agents": undefined }));

  await page.goto(`/workflow/${work}`);
  await expect(page.getByLabel("Node design.components")).toContainText("404");
});

test("the page says so when the server refuses the memory", async ({ page }) => {
  await api(page, answers({ [`/api/admin/works/${work}`]: undefined }));

  await page.goto(`/workflow/${work}`);
  await expect(page.getByRole("button", { name: "design.components active" })).toBeVisible();
  await page.getByRole("link", { name: "Memory" }).click();
  await expect(page.locator(".error")).toContainText("404");
});

test("the page says so when the server does not know the workflow", async ({ page }) => {
  await api(page);

  await page.goto("/workflow/REQ-nothing");
  await expect(page.locator(".error")).toContainText("404");
});

test("a failed poll keeps the last sessions and does not start a second request while one is in flight", async ({ page }) => {
  let polls = 0;
  let inFlight = 0;
  let peak = 0;
  let hold = false;
  let release: () => void = () => undefined;
  const held = new Promise<void>((resolve) => {
    release = resolve;
  });
  await page.route("**/api/**", async (route) => {
    const path = new URL(route.request().url()).pathname;
    if (path !== "/api/admin/workflows") {
      const answer = answers()[path];
      await route.fulfill({
        status: answer === undefined ? 404 : 200,
        contentType: "application/json",
        body: answer === undefined ? "" : JSON.stringify(answer),
      });
      return;
    }
    polls += 1;
    inFlight += 1;
    peak = Math.max(peak, inFlight);
    if (!hold) {
      inFlight -= 1;
      await route.fulfill({
        status: 200,
        contentType: "application/json",
        body: JSON.stringify({ shape, workflows: [summary] }),
      });
      return;
    }
    await held;
    inFlight -= 1;
    await route.fulfill({ status: 500, contentType: "application/json", body: "" });
  });

  await page.goto("/workflow");
  await expect(page.getByRole("link", { name: work })).toBeVisible();
  const before = polls;
  hold = true;
  peak = inFlight;
  await expect.poll(() => polls).toBeGreaterThan(before);
  await new Promise((resolve) => setTimeout(resolve, 3500));
  expect(inFlight).toBe(1);
  expect(peak).toBe(1);
  release();
  await expect(page.locator(".error")).toBeVisible();
  await expect(page.getByRole("link", { name: work })).toBeVisible();
  expect(peak).toBe(1);
});
