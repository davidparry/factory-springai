import { expect, test, type Page } from "@playwright/test";

const work = "82c6fd03-477d-4c99-ab84-98407adbfab5";

const shape = {
  nodes: [
    { id: "start", kind: "control", title: "Start" },
    { id: "architecture.survey", kind: "step", title: "architecture.survey" },
    { id: "readiness", kind: "step", title: "readiness" },
    { id: "requirements.catalog", kind: "step", title: "requirements.catalog" },
    { id: "design.components", kind: "step", title: "design.components" },
    { id: "design.risks", kind: "step", title: "design.risks" },
    { id: "design.task-plan", kind: "step", title: "design.task-plan" },
    { id: "traceability", kind: "step", title: "traceability" },
    { id: "await-answers", kind: "control", title: "Waiting for answers" },
    { id: "rounds-exhausted", kind: "control", title: "Rounds spent" },
    { id: "escalate", kind: "control", title: "Escalated" },
    { id: "complete", kind: "control", title: "Complete" },
  ],
  edges: [
    { from: "start", to: "architecture.survey", label: "requirements posted" },
    { from: "start", to: "escalate", label: "no requirements" },
    { from: "architecture.survey", to: "readiness", label: "survey recorded" },
    { from: "readiness", to: "await-answers", label: "needs clarification" },
    { from: "await-answers", to: "readiness", label: "answer posted" },
    { from: "readiness", to: "rounds-exhausted", label: "rounds spent" },
    { from: "readiness", to: "escalate", label: "no verdict" },
    { from: "readiness", to: "requirements.catalog", label: "ready" },
    { from: "requirements.catalog", to: "design.components", label: "" },
    { from: "design.components", to: "design.risks", label: "" },
    { from: "design.risks", to: "design.task-plan", label: "" },
    { from: "design.task-plan", to: "traceability", label: "" },
    { from: "traceability", to: "complete", label: "" },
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
function nodes(active: string, state: string, made: Record<string, Attempt[]> = {}): unknown[] {
  const reached = shape.nodes.findIndex((node) => node.id === active);
  return shape.nodes.map((node, index) => ({
    id: node.id,
    state: node.id === active ? state : index < reached && node.kind === "step" ? "done" : "pending",
    attempts: made[node.id] ?? [],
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

const summary = {
  work,
  clientId: "CL:Rattt",
  status: "running",
  reason: null,
  active: "design.components",
  activeState: "active",
  done: 1,
  steps: 6,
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
  mcpTools: ["repositories_for_client", "run_command"],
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
  mcpTools: ["run_command"],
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
    { name: "factory-cli", version: "", tools: ["run_command"] },
  ],
};

const memory = {
  tokensSpent: 1440,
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
      entries: [{ slice: "decisions", type: "String", payload: "pets are audited", producer: "readiness" }],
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

  await expect(page.getByText("factory-client-mcp")).toBeVisible();
  await expect(page.getByText("clone_repository, commit")).toBeVisible();
  await expect(page.getByRole("row", { name: /improvement\.triage/ })).toContainText("no, it judges finished passes");
  await expect(page.getByRole("row", { name: "factory-cli run_command", exact: true })).toBeVisible();
  await expect(page.getByRole("row", { name: /readiness/ }).last()).toContainText("board_read, repositories_for_client, run_command");
  await expect(page.getByRole("link", { name: work })).toBeVisible();
  await expect(page.getByRole("row", { name: /CL:Rattt/ })).toContainText("1 of 6");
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
  await expect(panel.getByRole("row", { name: "factory-cli run_command", exact: true })).toBeVisible();
  await expect(panel).not.toContainText("factory-git-mcp");
  await expect(panel).toContainText("No attempt has been recorded on this node.");

  await page.getByRole("button", { name: "readiness done" }).click();
  const reading = page.getByLabel("Node readiness");
  await expect(reading.getByRole("heading").first()).not.toContainText("the run is here");
  await expect(reading).toContainText("ReadinessGuard");
  await expect(reading).toContainText("repositories_for_client (factory-client-mcp)");
  await expect(reading.getByRole("row", { name: "factory-client-mcp repositories_for_client", exact: true })).toBeVisible();
  await expect(reading.getByRole("row", { name: "factory-cli run_command", exact: true })).toBeVisible();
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

  await expect(page.getByRole("heading", { name: "Memory" })).toBeVisible();
  await expect(page.getByText("A pet store needs a checkout.")).toBeVisible();
  await expect(page.getByText("pets are audited")).toBeVisible();
  await expect(page.getByText("a checkout always takes a card")).toBeVisible();
  await expect(page.getByText("No rule has asked a person about this work.")).toBeVisible();
  await expect(page.getByText("No passes are linked here.")).toBeVisible();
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
  await expect(row).toContainText("3, 1 repaired");
  await expect(row).toContainText("900 in, 0 out");
  await expect(row).toContainText("$0.00");
  await expect(row).toContainText("none");
  await expect(page.getByLabel("Node design.components")).not.toContainText("chose its model");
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
  await expect(page.getByText("This process is connected to no MCP server.")).toBeVisible();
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
  await expect(page.locator(".error")).toContainText("404");
});

test("the page says so when the server does not know the workflow", async ({ page }) => {
  await api(page);

  await page.goto("/workflow/REQ-nothing");
  await expect(page.locator(".error")).toContainText("404");
});
