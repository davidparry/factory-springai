import { expect, test, type Page } from "@playwright/test";

const pass = "6260055b-ebb7-44b5-9501-a97ae063aae9";

const memory = {
  tokensSpent: 40,
  scope: { tenant: "default", factory: "factory", project: "Billing", repository: null },
  sessionGeneration: 2,
  sessionContexts: ["ctx-billing"],
  board: [
    { sequence: 1, slice: "readiness", type: "note", payload: "acceptance criterion AC-1", producer: "readiness", hidden: false },
  ],
  contexts: [],
  longTerm: [],
};

const run = {
  id: pass,
  work: "billing",
  status: "FAILED",
  state: "STOPPED",
  opened: "2026-11-29T20:51:31Z",
  metrics: null,
  memory,
};

const shape = {
  nodes: [
    { id: "start", kind: "control", title: "Start" },
    { id: "readiness", kind: "step", title: "readiness" },
    { id: "complete", kind: "control", title: "Complete" },
  ],
  edges: [
    { from: "start", to: "readiness", label: "" },
    { from: "readiness", to: "complete", label: "ready" },
  ],
};

const session = {
  work: "billing",
  clientId: null,
  status: "running",
  reason: null,
  active: "readiness",
  activeState: "active",
  activeReason: "",
  startedAtMillis: 0,
  updatedAtMillis: 0,
  tokensSpent: 40,
  stepsRun: 1,
  checkpoints: 1,
  contexts: [],
  nodes: [
    { id: "start", state: "done", attempts: [], rounds: [] },
    { id: "readiness", state: "active", attempts: [], rounds: [] },
  ],
};

const answers: Record<string, unknown> = {
  "/api/admin/overview": { backends: { board: "memory" }, runsByState: { STOPPED: 1 }, meters: [] },
  "/api/admin/runs": [run],
  [`/api/admin/runs/${pass}`]: { run, turns: [], judgments: [] },
  "/api/admin/events": [{ passId: pass, work: "billing", sequence: 3, detail: "run stopped" }],
  "/api/admin/prometheus": { available: true, message: "", window: "15m", alerts: [], series: [] },
  "/api/admin/sessions": [],
  "/api/admin/workflows": { shape, workflows: [] },
  "/api/admin/workflows/billing": session,
  "/api/admin/workflows/agents": { agents: [], servers: [] },
  "/api/admin/works/billing": { work: "billing", memory, runs: [run] },
  "/api/admin/works/billing/human-requests": [],
  "/api/admin/contexts/ctx-billing": { id: "ctx-billing", version: "c0ffee", entries: [], longTerm: [], runs: [run] },
  "/api/admin/improvements": [],
};

async function api(page: Page) {
  await page.route("**/api/**", async (route) => {
    const answer = answers[new URL(route.request().url()).pathname];
    await route.fulfill({
      status: answer === undefined ? 404 : 200,
      contentType: "application/json",
      body: answer === undefined ? "" : JSON.stringify(answer),
    });
  });
}

test("the sidebar groups the screens, marks the one you are on, and the breadcrumb and title follow", async ({ page }) => {
  await api(page);

  await page.goto("/");
  const nav = page.getByRole("navigation", { name: "Main" });
  for (const group of ["Monitor", "Pipeline", "Agents and tools", "Learning"]) {
    await expect(nav.getByText(group, { exact: true })).toBeVisible();
  }
  await expect(nav.getByRole("link", { name: "Overview" })).toHaveAttribute("aria-current", "page");
  await expect(page).toHaveTitle("Overview · Factory");

  const runs = nav.getByRole("link", { name: "Runs", exact: true });
  await runs.click();
  await expect(page).toHaveURL(/\/runs$/);
  await expect(runs).toHaveAttribute("aria-current", "page");
  await expect(nav.getByRole("link", { name: "Overview" })).not.toHaveAttribute("aria-current");
  const crumbs = page.getByRole("navigation", { name: "Breadcrumb" }).getByRole("listitem");
  await expect(crumbs).toHaveText(["Pipeline", "Runs"]);
  await expect(page).toHaveTitle("Runs · Factory");

  await page.getByRole("link", { name: `Run ${pass}` }).click();
  await expect(crumbs).toHaveText(["Pipeline", "Runs", `Run ${pass}`]);
  await expect(runs, "a detail screen keeps its list marked").toHaveAttribute("aria-current", "page");
  await expect(page).toHaveTitle(`Run ${pass} · Factory`);
  await page.getByRole("navigation", { name: "Breadcrumb" }).getByRole("link", { name: "Runs" }).click();
  await expect(page).toHaveURL(/\/runs$/);
});

test("every address the console had still opens its screen, and the new ones open theirs", async ({ page }) => {
  await api(page);
  const screens: [string, string][] = [
    ["/", "Overview"],
    ["/runs", "Runs"],
    [`/runs/${pass}`, `Run ${pass}`],
    ["/events", "Events"],
    ["/prometheus", "Prometheus"],
    ["/client", "Requirements"],
    ["/workflow", "Workflow"],
    ["/workflow/billing", "billing"],
    ["/works/billing", "billing"],
    ["/contexts/ctx-billing", "ctx-billing"],
    ["/improvements", "Improvements"],
    ["/chapters/admin/AdminController", "AdminController"],
    ["/run-ids", "Run ids"],
    ["/agents", "Agents"],
    ["/mcp-servers", "MCP servers"],
  ];
  for (const [path, heading] of screens) {
    await page.goto(path);
    await expect(page.getByRole("heading", { name: heading }).first(), path).toBeVisible();
  }

  await page.goto("/no-such-screen");
  await expect(page.getByRole("heading", { name: "No screen here" })).toBeVisible();
  await page.getByRole("link", { name: "Go to the overview." }).click();
  await expect(page.getByRole("heading", { name: "Overview" })).toBeVisible();
});

test("a section of a screen is an address, and Back returns to the section before", async ({ page }) => {
  await api(page);

  await page.goto(`/runs/${pass}?tab=memory`);
  const sections = page.getByRole("navigation", { name: "Sections of this run" });
  await expect(sections.getByRole("link", { name: "Memory" })).toHaveAttribute("aria-current", "page");
  await expect(page.getByText("acceptance criterion AC-1")).toBeVisible();

  await sections.getByRole("link", { name: "Judgments" }).click();
  await expect(page).toHaveURL(new RegExp(`/runs/${pass}\\?tab=judgments$`));
  await expect(page.getByText("No suggestions on this pass.")).toBeVisible();

  await page.goBack();
  await expect(page).toHaveURL(new RegExp(`/runs/${pass}\\?tab=memory$`));
  await expect(sections.getByRole("link", { name: "Memory" })).toHaveAttribute("aria-current", "page");
  await expect(page.getByText("acceptance criterion AC-1")).toBeVisible();

  await sections.getByRole("link", { name: "Summary" }).click();
  await expect(page).toHaveURL(new RegExp(`/runs/${pass}$`));

  await page.goto(`/runs/${pass}?tab=nothing`);
  await expect(sections.getByRole("link", { name: "Summary" }), "a section it does not have opens the first")
    .toHaveAttribute("aria-current", "page");
});

test("an explanation opens from the keyboard, its chapter link is the next stop, and Escape closes it", async ({ page }) => {
  await api(page);

  await page.goto("/");
  const explain = page.getByRole("heading", { name: "Overview" }).getByRole("button", { name: "Explain" });
  await explain.focus();
  await page.keyboard.press("Shift+Tab");
  await page.keyboard.press("Tab");
  await expect(explain).toBeFocused();
  const tip = page.getByRole("tooltip");
  await expect(tip).toContainText("Backends in use");
  await expect(explain).toHaveAttribute("aria-expanded", "true");

  await page.keyboard.press("Tab");
  const chapter = tip.getByRole("link", { name: "AdminController" });
  await expect(chapter).toBeFocused();
  await page.keyboard.press("Escape");
  await expect(tip).toHaveCount(0);
  await expect(explain).toBeFocused();

  await page.keyboard.press("Enter");
  await expect(tip).toBeVisible();
  await page.keyboard.press("Tab");
  await page.keyboard.press("Enter");
  await expect(page).toHaveURL(/\/chapters\/admin\/AdminController$/);
  await expect(page.getByRole("heading", { name: "AdminController" }).first()).toBeVisible();
});

test("the skip link moves the keyboard past the sidebar to the screen", async ({ page }) => {
  await api(page);

  await page.goto("/");
  await page.keyboard.press("Tab");
  const skip = page.getByRole("link", { name: "Skip to content" });
  await expect(skip).toBeFocused();
  await page.keyboard.press("Enter");
  await expect(page.locator("main")).toBeFocused();
});

test.describe("on a phone", () => {
  test.use({ viewport: { width: 390, height: 844 } });

  test("the screens open from a drawer and the admin token stays at hand", async ({ page }) => {
    await api(page);

    await page.goto("/runs");
    const menu = page.getByRole("button", { name: "Menu" });
    const nav = page.getByRole("navigation", { name: "Main" });
    await expect(menu).toHaveAttribute("aria-expanded", "false");
    await expect(nav).toBeHidden();

    await menu.click();
    await expect(menu).toHaveAttribute("aria-expanded", "true");
    await expect(nav).toBeVisible();
    await expect(nav.getByRole("link", { name: "Runs", exact: true }), "the drawer opens on the screen you are on").toBeFocused();
    await page.keyboard.press("Escape");
    await expect(menu).toHaveAttribute("aria-expanded", "false");
    await expect(menu).toBeFocused();
    await expect(nav).toBeHidden();

    await menu.click();
    await page.mouse.click(370, 600);
    await expect(nav, "a press beside the drawer closes it").toBeHidden();
    await expect(menu).toBeFocused();

    await menu.click();
    await nav.getByRole("link", { name: "Events" }).click();
    await expect(page).toHaveURL(/\/events$/);
    await expect(nav).toBeHidden();
    await expect(page.getByRole("heading", { name: "Events" })).toBeVisible();

    const field = page.getByLabel("Admin token");
    await expect(field).toBeInViewport();
    await expect(field).toHaveAttribute("type", "password");
    await field.fill("factory-token");
    await expect(page.getByText("Token set")).toBeVisible();
    await page.getByRole("button", { name: "Show token" }).click();
    await expect(field).toHaveAttribute("type", "text");
    await expect(field).toHaveValue("factory-token");
  });
});
