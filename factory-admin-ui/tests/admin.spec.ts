import { expect, test, type Page, type Request } from "@playwright/test";

const pass = "6260055b-ebb7-44b5-9501-a97ae063aae9";
const remoteNote = "No pull request can be completed on the remote because git publishing is off.";

const memory = {
  tokensSpent: 40,
  scope: { tenant: "default", factory: "factory", project: "Billing", repository: "https://github.com/acme/billing" },
  sessionGeneration: 2,
  sessionContexts: ["ctx-billing"],
  board: [
    {
      sequence: 1,
      slice: "readiness",
      type: "note",
      payload: "acceptance criterion AC-1",
      producer: "readiness",
      hidden: false,
    },
    {
      sequence: 2,
      slice: "readiness",
      type: "note",
      payload: "internal scratch",
      producer: "readiness",
      hidden: true,
    },
  ],
  contexts: [
    {
      id: "ctx-billing",
      entries: [
        { slice: "readiness", type: "note", payload: "retain invoices", producer: "readiness", origin: "REQ-0#4" },
      ],
    },
  ],
  longTerm: [
    {
      level: 1,
      propositions: [
        {
          id: "p1",
          context: "ctx-billing",
          subject: "retention",
          text: "retain for 90 days",
          type: "fact",
          level: 1,
          authority: "human-answer",
          status: "active",
        },
      ],
    },
  ],
};

const run = {
  id: pass,
  work: "billing",
  status: "FAILED",
  state: "STOPPED",
  opened: "2026-11-29T20:51:31Z",
  metrics: "status: failed",
  memory,
};

const judgment = {
  agent: "design.components",
  verdict: "missed",
  changeKind: "pack",
  suggestion: "Name only real component ids.",
  pullRequest: null,
  publishNote: remoteNote,
  branch: "improve/billing/design-components",
  diff: "--- a/agents/design-components/system.md\n+++ b/agents/design-components/system.md\n+only real ids",
  edits: [{ path: "agents/design-components/system.md", content: "only real ids" }],
};

const evidence = [
  {
    sequence: 1,
    kind: "PROMPT",
    agent: "design.components",
    attempt: 1,
    parentAgent: null,
    model: "claude",
    payload: "the requirements",
  },
];

type Body = { status: number; json?: unknown };

/** Answers the admin API from the suite, and records the bearer each call sent. */
async function api(page: Page, routes: (path: string, method: string, request: Request) => Body) {
  const bearers: string[] = [];
  await page.route("**/api/**", async (route) => {
    const request = route.request();
    bearers.push(request.headers().authorization ?? "");
    const url = new URL(request.url());
    const result = routes(url.pathname + url.search, request.method(), request);
    await route.fulfill({
      status: result.status,
      contentType: "application/json",
      body: result.json === undefined ? "" : JSON.stringify(result.json),
    });
  });
  return bearers;
}

test.beforeEach(async ({ context }) => {
  await context.grantPermissions(["clipboard-read", "clipboard-write"]);
});

test("a refused token is shown and a saved token is sent", async ({ page }) => {
  let authorized = false;
  const bearers = await api(page, (path) => {
    if (!authorized) {
      return { status: 401 };
    }
    if (path === "/api/admin/overview") {
      return {
        status: 200,
        json: { backends: { board: "memory" }, runsByState: { STOPPED: 1 }, meters: ["app.ai.run"] },
      };
    }
    if (path === "/api/admin/runs") {
      return { status: 200, json: [] };
    }
    return { status: 404 };
  });
  await page.goto("/");
  await expect(page.getByText("401 Unauthorized")).toBeVisible();
  authorized = true;
  await page.getByLabel("Admin token").fill("factory-token");
  await expect(page.getByRole("heading", { name: "Overview" })).toBeVisible();
  await expect(page.getByText("STOPPED", { exact: true })).toBeVisible();
  await expect(page.locator("table.pairs")).toContainText("memory");
  await expect(page.locator(".meters")).toContainText("app.ai.run");
  expect(bearers.some((value) => value === "Bearer factory-token")).toBe(true);
});

test("runs, a stopped pass, and its local improvement are on the page", async ({ page }) => {
  await api(page, (path, method) => {
    if (path === "/api/admin/runs" && method === "GET") {
      return { status: 200, json: [run] };
    }
    if (path === `/api/admin/runs/${pass}`) {
      return { status: 200, json: { run, turns: evidence, judgments: [judgment] } };
    }
    if (path === "/api/admin/works/billing") {
      return { status: 200, json: { work: "billing", memory, runs: [run] } };
    }
    if (path === "/api/admin/works/billing/human-requests") {
      return { status: 200, json: [] };
    }
    if (path === "/api/admin/contexts/ctx-billing") {
      return {
        status: 200,
        json: {
          id: "ctx-billing",
          version: "c0ffee",
          entries: memory.contexts[0].entries,
          longTerm: memory.longTerm,
          runs: [run],
        },
      };
    }
    return { status: 404 };
  });

  await page.goto("/runs");
  await expect(page.getByRole("heading", { name: "Runs" })).toBeVisible();
  await page.getByRole("link", { name: `Run ${pass}` }).first().click();
  await expect(page.getByRole("heading", { name: `Run ${pass}` })).toBeVisible();
  await expect(page.getByText("FAILED · STOPPED")).toBeVisible();
  await expect(page.locator(".warning").filter({ hasText: remoteNote }).first()).toBeVisible();
  await page.getByRole("link", { name: "Judgments" }).click();
  await expect(page.getByText("Local branch improve/billing/design-components", { exact: true })).toBeVisible();
  await expect(page.locator("code", { hasText: "improve/billing/design-components" })).toBeVisible();
  await expect(page.getByRole("heading", { name: "Diff" })).toBeVisible();
  await expect(page.getByText("only real ids").first()).toBeVisible();
  await page.getByRole("link", { name: "Memory" }).click();
  await expect(page.locator("pre.hidden")).toContainText("internal scratch");

  await page.getByRole("link", { name: "Work billing" }).first().click();
  await expect(page.getByRole("heading", { name: "billing" })).toBeVisible();
  await page.getByRole("button", { name: "Long-term" }).click();
  await expect(page.getByText("retain for 90 days")).toBeVisible();
  await page.getByRole("button", { name: "Context" }).click();
  await expect(page.getByRole("link", { name: "ctx-billing" }).first()).toBeVisible();
  await expect(page.getByText("Scope: default / factory / Billing / https://github.com/acme/billing")).toBeVisible();
  await expect(page.getByText("Session generation: 2")).toBeVisible();
  await expect(page.locator("pre", { hasText: "retain invoices" })).toContainText("readiness · from REQ-0#4");
  await page.goto("/contexts/ctx-billing");
  await expect(page.getByRole("heading", { name: "ctx-billing" })).toBeVisible();
  await expect(page.getByText("Version: c0ffee")).toBeVisible();
  await expect(page.locator("#pp1")).toContainText("retention · fact · human-answer · active");
  await expect(page.locator("#pp1")).toContainText("retain for 90 days");
});

test("improvements warn when the remote cannot take a pull request and a suggestion can be deleted", async ({ page }) => {
  let suggestions = [
    {
      passId: pass,
      work: "billing",
      state: "STOPPED",
      contexts: ["ctx-billing"],
      ...judgment,
      evidence,
    },
  ];
  await api(page, (path, method) => {
    if (path === "/api/admin/improvements" && method === "GET") {
      return { status: 200, json: suggestions };
    }
    if (path === `/api/admin/improvements/${pass}/design.components` && method === "DELETE") {
      suggestions = [];
      return { status: 204 };
    }
    return { status: 404 };
  });

  await page.goto("/improvements");
  await expect(page.getByRole("heading", { name: "Improvements" })).toBeVisible();
  await expect(page.locator(".warning").filter({ hasText: remoteNote }).first()).toBeVisible();
  await page.getByRole("link", { name: "design.components" }).click();
  await expect(page.getByText("Harness prompt")).toBeVisible();
  await page.getByRole("button", { name: "Copy" }).click();
  await expect(page.getByRole("button", { name: "Copied" })).toBeVisible();
  const copied = await page.evaluate(() => navigator.clipboard.readText());
  expect(copied).toContain("design.components");
  expect(copied).toContain("improve/billing/design-components");

  page.once("dialog", (dialog) => dialog.accept());
  await page.getByRole("button", { name: "Delete suggestion" }).click();
  await expect(page.getByText("No suggestions stored.")).toBeVisible();
});

test("events open the run they name", async ({ page }) => {
  await api(page, (path) => {
    if (path === "/api/admin/events") {
      return {
        status: 200,
        json: [{ passId: pass, work: "billing", sequence: 3, detail: "run stopped" }],
      };
    }
    if (path === "/api/admin/runs") {
      return { status: 200, json: [run] };
    }
    if (path === `/api/admin/runs/${pass}`) {
      return { status: 200, json: { run, turns: [], judgments: [] } };
    }
    return { status: 404 };
  });
  await page.goto("/events");
  await expect(page.getByText("run stopped")).toBeVisible();
  await page.getByRole("link", { name: pass }).click();
  await expect(page.getByText("No suggestions on this pass.")).toBeVisible();
});

test("prometheus filters metrics and a missing store is called out", async ({ page }) => {
  const series = [
    {
      name: "factory_runs",
      labels: { status: "failed" },
      points: [
        { time: 1, value: 1 },
        { time: 2, value: 2 },
      ],
    },
    {
      name: "jvm_memory_used",
      labels: {},
      points: [{ time: 1, value: 0.004 }],
    },
  ];
  await api(page, (path) => {
    if (path.startsWith("/api/admin/prometheus")) {
      return {
        status: 200,
        json: {
          available: path.includes("window=1h"),
          message: path.includes("window=1h") ? "" : "Prometheus is not configured.",
          window: path.includes("window=1h") ? "1h" : "15m",
          alerts: path.includes("window=1h")
            ? []
            : [{ name: "FactoryDown", state: "firing", severity: "page", summary: "the app is down", activeAt: "t", value: "1", labels: {} }],
          series,
        },
      };
    }
    return { status: 404 };
  });
  await page.goto("/prometheus");
  await expect(page.getByText("Prometheus is not configured.")).toBeVisible();
  await expect(page.getByText("FactoryDown")).toBeVisible();
  await expect(page.getByRole("img", { name: "factory_runs" })).toBeVisible();
  await page.getByLabel("Filter metrics").fill("factory");
  await expect(page.getByRole("img", { name: "jvm_memory_used" })).toHaveCount(0);
  await page.getByRole("button", { name: "1h" }).click();
  await expect(page.getByRole("button", { name: "1h" })).toHaveAttribute("aria-pressed", "true");
  await expect(page.getByText("No alerts are firing or pending.")).toBeVisible();
});

test("prometheus separates runtime, threads, and service metrics without losing series", async ({ page }) => {
  const jvmNames = ["jvm_memory_used_bytes", "jvm_gc_pause_seconds_sum", "application_ready_time_seconds", "application_started_time_seconds"];
  const groups = [
    { id: "factory", label: "Factory", names: ["app_ai_verdict_total", "factory_runs_total", "spring_ai_chat_client_seconds_count", "gen_ai_client_token_usage_total"] },
    { id: "process", label: "Process", names: ["process_uptime_seconds", "system_cpu_usage", "disk_free_bytes"] },
    { id: "threads", label: "Threads", names: ["jvm_threads_live_threads", "executor_pool_size_threads", "executor_queued_tasks", "tomcat_threads_current_threads"] },
    { id: "jvm", label: "JVM", names: jvmNames },
    { id: "http", label: "HTTP", names: ["http_server_requests_seconds_count", "tomcat_sessions_active_current_sessions", "okhttp_requests_seconds_count"] },
    { id: "data", label: "Data & Messaging", names: ["hikaricp_connections_active", "jdbc_connections_idle", "kafka_consumer_records_consumed_total", "spring_kafka_template_seconds_count", "lettuce_seconds_count"] },
    { id: "logging", label: "Logging", names: ["logback_events_total"] },
    { id: "prometheus", label: "Prometheus", names: ["prometheus_tsdb_head_series", "go_goroutines", "promhttp_metric_handler_requests_total", "net_conntrack_dialer_conn_closed_total", "scrape_duration_seconds", "up", "ALERTS", "ALERTS_FOR_STATE"] },
    { id: "other", label: "Other", names: ["custom_unclassified_total", "spring_custom_total", "upstream_custom_total"] },
  ];
  const names = groups.flatMap(({ names }) => names);
  const points = [{ time: 1, value: 1 }];
  const series = [
    ...names.map((name) => ({ name, labels: {}, points })),
    { name: "jvm_memory_used_bytes", labels: { area: "heap" }, points },
  ];
  await api(page, (path) => path.startsWith("/api/admin/prometheus")
    ? { status: 200, json: { available: true, message: "", window: "15m", alerts: [], series } }
    : { status: 404 });

  await page.goto("/prometheus?group=jvm");
  const nav = page.getByRole("navigation", { name: "Metric groups" });
  const charts = page.locator(".metric h3");
  await expect(nav.getByRole("link", { name: "JVM 4", exact: true })).toHaveAttribute("aria-current", "page");
  await expect(charts).toHaveText(jvmNames);
  await expect(page.getByText("area=heap 1", { exact: true })).toBeVisible();

  const all = nav.getByRole("link", { name: `All ${names.length}`, exact: true });
  await all.click();
  await expect(charts).toHaveText(names);
  for (const { id, label, names: expected } of groups) {
    const tab = nav.getByRole("link", { name: `${label} ${expected.length}`, exact: true });
    await tab.click();
    await expect(page).toHaveURL(new RegExp(`/prometheus\\?group=${id}$`));
    await expect(charts).toHaveText(expected);
  }

  await nav.getByRole("link", { name: "Threads 4", exact: true }).click();
  await page.getByRole("searchbox", { name: "Filter metrics" }).fill("executor_");
  await expect(nav.getByRole("link", { name: "Threads 2", exact: true })).toHaveAttribute("aria-current", "page");
  await expect(nav.getByRole("link", { name: "All 2", exact: true })).toBeVisible();
  await expect(charts).toHaveText(["executor_pool_size_threads", "executor_queued_tasks"]);
});

test("a chapter opens from the book and a missing one is an error", async ({ page }) => {
  await page.goto("/chapters/admin/AdminController");
  await expect(page.getByRole("heading", { name: "AdminController" })).toBeVisible();
  await expect(page.getByText("The admin API for the factory").first()).toBeVisible();
  await page.goto("/chapters/missing/no-such-chapter");
  await expect(page.locator(".error")).toContainText("404");
});

test("an empty factory tells you there is nothing stored yet", async ({ page }) => {
  const emptyMemory = {
    tokensSpent: null,
    scope: { tenant: "default", factory: "factory", project: "Application", repository: null },
    sessionGeneration: null,
    sessionContexts: [],
    board: [],
    contexts: [],
    longTerm: [],
  };
  await api(page, (path) => {
    if (path === "/api/admin/overview") {
      return { status: 200, json: { backends: { board: "" }, runsByState: {}, meters: [] } };
    }
    if (path === "/api/admin/runs") {
      return { status: 200, json: [] };
    }
    if (path === "/api/admin/improvements") {
      return { status: 200, json: [] };
    }
    if (path === "/api/admin/events") {
      return { status: 200, json: [] };
    }
    if (path === "/api/admin/works/solo") {
      return { status: 200, json: { work: "solo", memory: emptyMemory, runs: [] } };
    }
    if (path === "/api/admin/works/solo/human-requests") {
      return { status: 200, json: [] };
    }
    return { status: 404 };
  });
  await page.goto("/");
  await expect(page.getByText("none")).toBeVisible();
  await expect(page.getByText("No ids connect these runs yet.")).toBeVisible();
  await page.goto("/improvements");
  await expect(page.getByText("No suggestions stored.")).toBeVisible();
  await page.goto("/works/solo");
  await expect(page.getByText("No passes are linked here.")).toBeVisible();
  await expect(page.getByText("No board entries.")).toBeVisible();
  await expect(page.getByText("none yet")).toBeVisible();
  await expect(page.getByText("Scope: default / factory / Application", { exact: true })).toBeVisible();
  await expect(page.getByText("Session generation: no projection yet")).toBeVisible();
  await page.getByRole("link", { name: "Requests for a person" }).click();
  await expect(page.getByText("No rule has asked a person about this work.")).toBeVisible();
});

test("the work page lists its requests for a person and makes a new link for an open one", async ({ page }) => {
  const opened = {
    id: "req-1",
    status: "open",
    kind: "failure",
    agent: "design.components",
    step: "design.components#1",
    rule: "tries",
    position: 1,
    reason: "schema-invalid",
    tries: 3,
    title: "Decide how design.components goes on",
    question: "<p>The application could not be read.</p><p>Name a local directory or a public https URL and choose needs-info.</p>",
    outcomes: ["proceed", "needs-info", "reject"],
    inboxes: ["team"],
    openedAt: "2026-11-30T09:00:00Z",
    expiresAt: "2026-12-03T09:00:00Z",
    outcome: null,
    decidedAt: null,
    deliveries: [
      { inbox: "team", type: "slack", event: "opened", outcome: "failed", attempts: 3, error: "http-429", at: "2026-11-30T09:01:00Z" },
    ],
  };
  const answered = {
    ...opened,
    id: "req-0",
    status: "answered",
    kind: "review",
    agent: "design.risks",
    step: "design.risks#1",
    rule: "always",
    reason: "",
    tries: 0,
    title: "Review the design.risks output",
    outcomes: ["approve", "needs-info", "reject"],
    outcome: "approve",
    response: "Keep the risks as written.",
    decidedAt: "2026-11-30T08:30:00Z",
    deliveries: [],
  };
  const link = "http://localhost:5174/r#9f1c2a6e-8a4b-4c57-9d2e-3b6f0d1e7a42";
  const posted: string[] = [];
  await api(page, (path, method, request) => {
    if (path === "/api/admin/works/billing") {
      return { status: 200, json: { work: "billing", memory, runs: [run] } };
    }
    if (path === "/api/admin/works/billing/human-requests" && method === "GET") {
      return { status: 200, json: [answered, opened] };
    }
    if (path === "/api/admin/works/billing/human-requests/req-1/link" && method === "POST") {
      posted.push(request.headers().authorization ?? "");
      return { status: 200, json: { id: "req-1", status: "open", link } };
    }
    if (path === "/api/admin/works/billing/human-requests/req-1/answer" && method === "POST") {
      const answer = request.postDataJSON() as { outcome: string; comment: string };
      return {
        status: 202,
        json: { ...opened, status: "answered", outcome: answer.outcome, response: answer.comment, decidedAt: "2026-11-30T09:10:00Z" },
      };
    }
    return { status: 404 };
  });
  page.on("dialog", (dialog) => dialog.accept());

  await page.goto("/works/billing");
  await page.getByLabel("Admin token").fill("factory-token");
  await page.getByRole("link", { name: "Requests for a person" }).click();
  await expect(page.getByRole("heading", { name: "Requests for a person" })).toBeVisible();
  const open = page.getByRole("article", { name: "Request req-1" });
  await expect(open.getByRole("heading")).toContainText("Decide how design.components goes on · open");
  await expect(open.getByLabel("Question")).toContainText("Name a local directory or a public https URL");
  await open.getByRole("radio", { name: /Needs more info/ }).check();
  await open.getByLabel("Note for the step").fill("https://github.com/acme/ledger");
  await open.getByRole("button", { name: "Send answer" }).click();
  await expect(open).toContainText("tries, ask[1]");
  await expect(open).toContainText("schema-invalid, after 3 tries");
  await expect(open).toContainText("proceed, needs-info, reject");
  await expect(open.getByRole("row", { name: /team \(slack\)/ })).toContainText("http-429");
  const done = page.getByRole("article", { name: "Request req-0" });
  await expect(done).toContainText("approve at 2026-11-30T08:30:00Z");
  await expect(done.getByLabel("Response")).toContainText("Keep the risks as written.");
  await expect(done).toContainText("No notice has been recorded yet for team.");
  await expect(done.getByRole("button", { name: "New link" })).toHaveCount(0);

  await open.getByRole("button", { name: "New link" }).click();
  await expect(open.getByLabel("New link")).toHaveValue(link);
  expect(posted).toEqual(["Bearer factory-token"]);
});

test("the client opens a session by either id and posts the next message", async ({ page }) => {
  let interactions = [
    { sequence: 1, side: "posting", kind: "requirements", text: "Charge the card.", questions: [] },
    { sequence: 2, side: "agent", kind: "verdict", text: "NEEDS_CLARIFICATION\nunclear", questions: ["currency"] },
  ];
  const session = () => ({
    clientId: "web-1",
    serverSessionId: "REQ-1",
    status: interactions.length > 2 ? "completed" : "waiting",
    reason: interactions.length > 2 ? null : "awaiting-answers",
    owner: "Ada Lovelace",
    riskTier: "low",
    interactions,
  });
  await api(page, (path, method) => {
    if (path === "/api/admin/sessions" && method === "GET") {
      return {
        status: 200,
        json: [{ clientId: "web-1", serverSessionId: "REQ-1", status: "waiting", reason: "awaiting-answers" }],
      };
    }
    if ((path === "/api/admin/sessions/REQ-1" || path === "/api/admin/sessions/web-1") && method === "GET") {
      return { status: 200, json: [session()] };
    }
    if ((path === "/api/admin/sessions/REQ-1/interactions" || path === "/api/admin/sessions/web-1/interactions") && method === "POST") {
      interactions = [
        ...interactions,
        { sequence: 3, side: "posting", kind: "answer", text: "EUR is required.", questions: [] },
      ];
      return { status: 200, json: session() };
    }
    return { status: 404 };
  });

  await page.goto("/client");
  await expect(page.getByRole("heading", { name: "Requirements" })).toBeVisible();
  await page.getByRole("button", { name: /REQ-1/ }).click();
  await expect(page.getByText("Charge the card.")).toBeVisible();
  await expect(page.getByText("currency")).toBeVisible();
  await page.getByLabel("Client or server session id").fill("web-1");
  await page.getByRole("button", { name: "Open" }).click();
  await expect(page.getByText("unclear")).toBeVisible();
  const box = page.getByLabel("New interaction");
  const send = page.getByRole("button", { name: "Send" });
  await expect(send).toBeDisabled();
  await box.fill("EUR is required.");
  await expect(send).toBeEnabled();
  await send.click();
  await expect(page.getByText("EUR is required.")).toBeVisible();
  await expect(box).toHaveValue("");
  await expect(send).toBeDisabled();
});

test("Send stays disabled until the answer comes back, then the box is cleared", async ({ page }) => {
  let posts = 0;
  let release: () => void = () => {};
  const held = new Promise<void>((resolve) => {
    release = resolve;
  });
  let interactions = [
    { sequence: 1, side: "posting", kind: "requirements", text: "Charge the card.", questions: [] },
    { sequence: 2, side: "agent", kind: "verdict", text: "NEEDS_CLARIFICATION\nunclear", questions: ["currency"] },
  ];
  const session = () => ({
    clientId: "web-1",
    serverSessionId: "REQ-1",
    status: "waiting",
    reason: "awaiting-answers",
    owner: "Ada Lovelace",
    riskTier: "low",
    interactions,
  });
  await page.route("**/api/**", async (route) => {
    const request = route.request();
    const path = new URL(request.url()).pathname;
    const method = request.method();
    if (path === "/api/admin/sessions" && method === "GET") {
      await route.fulfill({
        status: 200,
        contentType: "application/json",
        body: JSON.stringify([{ clientId: "web-1", serverSessionId: "REQ-1", status: "waiting", reason: "awaiting-answers" }]),
      });
      return;
    }
    if (path === "/api/admin/sessions/REQ-1" && method === "GET") {
      await route.fulfill({ status: 200, contentType: "application/json", body: JSON.stringify([session()]) });
      return;
    }
    if (path === "/api/admin/sessions/REQ-1/interactions" && method === "POST") {
      posts += 1;
      await held;
      interactions = [
        ...interactions,
        { sequence: 3, side: "posting", kind: "answer", text: "EUR is required.", questions: [] },
      ];
      await route.fulfill({ status: 200, contentType: "application/json", body: JSON.stringify(session()) });
      return;
    }
    await route.fulfill({ status: 404, body: "" });
  });

  await page.goto("/client");
  await page.getByRole("button", { name: /REQ-1/ }).click();
  const box = page.getByLabel("New interaction");
  const send = page.getByRole("button", { name: "Send" });
  await box.fill("EUR is required.");
  await send.click();
  await expect(send).toBeDisabled();
  await expect(box).toBeDisabled();
  await expect(box).toHaveValue("EUR is required.");
  await expect.poll(() => posts).toBe(1);
  release();
  await expect(box).toHaveValue("");
  await expect(box).toBeEnabled();
  await expect(page.locator(".bubble.posting", { hasText: "EUR is required." })).toBeVisible();
});

test("the client submits a requirement from the client id, the owner and the requirement", async ({ page }) => {
  let posted: { clientId?: string; text?: string; owner?: string } | null = null;
  const session = {
    clientId: "web-2",
    serverSessionId: "REQ-2",
    status: "waiting",
    reason: "awaiting-answers",
    owner: "Ada Lovelace",
    riskTier: "low",
    interactions: [
      { sequence: 1, side: "posting", kind: "requirements", text: "Keep invoices for 90 days.", questions: [] },
      { sequence: 2, side: "agent", kind: "verdict", text: "NEEDS_CLARIFICATION\nwhich currency", questions: ["currency"] },
    ],
  };
  await api(page, (path, method, request) => {
    if (path === "/api/admin/sessions" && method === "GET") {
      return {
        status: 200,
        json: posted === null ? [] : [{ clientId: "web-2", serverSessionId: "REQ-2", status: "waiting", reason: "awaiting-answers" }],
      };
    }
    if (path === "/api/admin/sessions" && method === "POST") {
      posted = request.postDataJSON();
      return { status: 200, json: session };
    }
    if (path === "/api/admin/sessions/REQ-2" && method === "GET") {
      return { status: 200, json: [session] };
    }
    return { status: 404 };
  });

  await page.goto("/client");
  await expect(page.getByText("No conversations yet.")).toBeVisible();
  await page.getByLabel("Client id").fill("web-2");
  await page.getByLabel("Owner").fill("Ada Lovelace");
  await page.getByLabel("Requirements").fill("Keep invoices for 90 days.");
  await page.getByRole("button", { name: "Submit requirement" }).click();
  await expect(page.getByText("Keep invoices for 90 days.")).toBeVisible();
  await expect(page.getByText("which currency")).toBeVisible();
  await expect(page.getByRole("button", { name: /REQ-2/ })).toHaveAttribute("aria-current", "true");
  await expect(page.getByLabel("Client id")).toHaveValue("");
  await expect(page.getByLabel("Owner")).toHaveValue("");
  await expect(page.getByLabel("Requirements")).toHaveValue("");
  expect(posted).toEqual({ clientId: "web-2", text: "Keep invoices for 90 days.", owner: "Ada Lovelace" });
});

test("the submit button stays disabled until the session comes back", async ({ page }) => {
  let posts = 0;
  let release: () => void = () => {};
  const held = new Promise<void>((resolve) => {
    release = resolve;
  });
  const session = {
    clientId: "web-3",
    serverSessionId: "REQ-3",
    status: "running",
    reason: null,
    owner: "Ada Lovelace",
    riskTier: "low",
    interactions: [
      { sequence: 1, side: "posting", kind: "requirements", text: "Name the currency.", questions: [] },
    ],
  };
  await page.route("**/api/**", async (route) => {
    const request = route.request();
    const path = new URL(request.url()).pathname;
    const method = request.method();
    if (path === "/api/admin/sessions" && method === "POST") {
      posts += 1;
      await held;
      await route.fulfill({ status: 200, contentType: "application/json", body: JSON.stringify(session) });
      return;
    }
    if (path === "/api/admin/sessions" && method === "GET") {
      await route.fulfill({
        status: 200,
        contentType: "application/json",
        body: JSON.stringify(posts === 0 ? [] : [{ clientId: "web-3", serverSessionId: "REQ-3", status: "running", reason: null }]),
      });
      return;
    }
    if (path === "/api/admin/sessions/REQ-3" && method === "GET") {
      await route.fulfill({ status: 200, contentType: "application/json", body: JSON.stringify([session]) });
      return;
    }
    await route.fulfill({ status: 404, body: "" });
  });

  await page.goto("/client");
  await page.getByLabel("Client id").fill("web-3");
  await page.getByLabel("Owner").fill("Ada Lovelace");
  await page.getByLabel("Requirements").fill("Name the currency.");
  const button = page.getByRole("button", { name: "Submit requirement" });
  await button.click();
  await expect(button).toBeDisabled();
  await expect.poll(() => posts).toBe(1);
  release();
  await expect(button).toBeEnabled();
  await expect(page.getByRole("button", { name: /REQ-3/ })).toHaveAttribute("aria-current", "true");
  await expect(page.getByText("Name the currency.")).toBeVisible();
  await expect(page.getByLabel("Requirements")).toHaveValue("");
});

test("a reused client id returns every matching conversation and one opens by its server session id", async ({ page }) => {
  const session = (serverSessionId: string, text: string) => ({
    clientId: "web-1",
    serverSessionId,
    status: "waiting",
    reason: "awaiting-answers",
    owner: "Ada Lovelace",
    riskTier: "low",
    interactions: [
      { sequence: 1, side: "posting", kind: "requirements", text, questions: [] },
    ],
  });
  await api(page, (path, method) => {
    if (path === "/api/admin/sessions" && method === "GET") {
      return {
        status: 200,
        json: [
          { clientId: "web-1", serverSessionId: "REQ-1", status: "waiting", reason: "awaiting-answers" },
          { clientId: "web-1", serverSessionId: "REQ-2", status: "waiting", reason: "awaiting-answers" },
        ],
      };
    }
    if (path === "/api/admin/sessions/web-1" && method === "GET") {
      return { status: 200, json: [session("REQ-1", "Charge the card."), session("REQ-2", "Keep the ledger.")] };
    }
    if (path === "/api/admin/sessions/REQ-2" && method === "GET") {
      return { status: 200, json: [session("REQ-2", "Keep the ledger.")] };
    }
    return { status: 404 };
  });

  await page.goto("/client");
  await expect(page.getByText("A client id needs to be unique, or every matching conversation is returned.")).toBeVisible();
  await page.getByLabel("Client or server session id").fill("web-1");
  await page.getByRole("button", { name: "Open" }).click();
  const matches = page.getByRole("region", { name: "Matching conversations" });
  await expect(matches).toContainText("This client id matches more than one conversation. The server session id is unique.");
  await matches.getByRole("button", { name: /REQ-2/ }).click();
  await expect(page.getByText("Keep the ledger.")).toBeVisible();
  await expect(page.locator(".conversation h2")).toHaveText("REQ-2");
});
