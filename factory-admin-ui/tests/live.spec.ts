import { expect, test, type Locator, type Page } from "@playwright/test";
import type { SessionView } from "../src/api";

/**
 * The local live project uses the real Factory, models, and pet-store checkout. All submissions
 * go through the GUI. CI runs the mocked browser suite instead.
 */
const clientId = "CL:pet";
const smokeTimeout = 30 * 60_000;
const terminal = ["completed", "failed", "escalated", "terminated"];
const requirements = [
  "As a customer, I want to adopt a pet that is already in the catalog, so that the store records that adoption.",
  "",
  'Given a pet named "Fido" is in the catalog, when a customer adopts "Fido", then the adoption is accepted.',
  'Given no pet named "Fido" is in the catalog, when a customer adopts "Fido", then the adoption is refused.',
].join("\n");

const clarification = [
  "Yes, accept this requirement as written for the pet store at https://github.com/davidparry/petstore-factory.",
  "The customer adopts an existing catalog pet by name and the store records the adoption.",
  'Accept the adoption of "Fido" if "Fido" is in the catalog; refuse it if no pet named "Fido" is in the catalog.',
].join(" ");

test("the local pet adoption workflow completes through the admin GUI", async ({ page, request }) => {
  test.skip(process.env.FACTORY_LIVE !== "1", "ops/local/live-ui.sh opts in to the live Factory");
  test.setTimeout(smokeTimeout + 60_000);
  const deadline = Date.now() + smokeTimeout;
  const health = await request.get("http://127.0.0.1:8080/actuator/health/readiness");
  expect(health.ok(), "the local Factory is not ready on port 8080").toBe(true);

  await page.addInitScript(token => {
    if (token !== "") {
      sessionStorage.setItem("factory.admin.token", token);
    }
  }, process.env.FACTORY_ADMIN_TOKEN ?? "");
  await page.goto("/client");
  await expect(page.getByRole("heading", { name: "Requirements" })).toBeVisible();
  await page.getByLabel("Client id").fill(clientId);
  await page.getByLabel("Owner").fill("local");
  await page.getByLabel("Requirements", { exact: true }).fill(requirements);

  const sessions = "/api/admin/sessions";
  const start = await submit(page, page.getByRole("button", { name: "Submit requirement" }), sessions, deadline);
  let session: SessionView = await start.json();
  const work = session.serverSessionId;
  console.log(`${clientId}: ${work}`);
  const conversation = page.getByRole("region", { name: "Conversation", exact: true });
  await expect(conversation.getByRole("heading", { name: work })).toBeVisible();
  await expect(conversation.locator(".bubble.posting").first()).toContainText(requirements);

  // Intake uses a text-only composer. Workflow gates below use a separate decision form.
  for (let round = 1; session.reason === "awaiting-answers"; round++) {
    expect(round, `${work} is still asking for intake clarification`).toBeLessThanOrEqual(3);
    await conversation.getByLabel("New interaction").fill(clarification);
    const answer = await submit(page, conversation.getByRole("button", { name: "Send", exact: true }),
      `${sessions}/${encodeURIComponent(work)}/interactions`, deadline);
    session = await answer.json();
  }

  await page.getByRole("link", { name: "Workflow", exact: true }).click();
  const row = page.getByRole("row").filter({ has: page.getByRole("link", { name: work, exact: true }) });
  await expect(row.getByRole("cell", { name: clientId, exact: true })).toBeVisible();
  await row.getByRole("link", { name: work, exact: true }).click();
  await expect(page.getByRole("heading", { name: clientId })).toBeVisible();
  await finishWorkflow(page, work, deadline);
});

/** Observe the response to the browser's own submission; no API writes from the test. */
async function submit(page: Page, button: Locator, path: string, deadline: number) {
  const [response] = await Promise.all([
    page.waitForResponse(
      reply => reply.request().method() === "POST" && new URL(reply.url()).pathname === path,
      { timeout: remaining(deadline) },
    ),
    button.click(),
  ]);
  expect(response.ok(), `GUI submission to ${path} returned HTTP ${response.status()}`).toBe(true);
  return response;
}

async function finishWorkflow(page: Page, work: string, deadline: number) {
  const status = page.locator(".page-meta .badge");
  const facts = page.locator(".session-grid .card").first();
  const person = page.getByRole("region", { name: "Node await-person" });
  const top = person.getByRole("article", { name: /^Request / })
    .filter({ has: page.getByRole("form", { name: "Your answer" }) }).first();

  for (;;) {
    let current = "";
    try {
      await expect.poll(async () => {
        current = (await status.allTextContents())[0]?.trim() ?? "";
        return terminal.includes(current) || await top.isVisible();
      }, { timeout: remaining(deadline), intervals: [3_000] }).toBe(true);
    }
    catch (error) {
      const state = (await facts.allTextContents()).join(" ").trim();
      throw new Error(`${work} did not reach a decision or terminal state: ${state || current}`, { cause: error });
    }

    if (terminal.includes(current)) {
      expect(current, `${work}: ${await facts.innerText()}`).toBe("completed");
      break;
    }

    const name = await top.getAttribute("aria-label");
    if (name === null || name === "Request ") {
      throw new Error(`${work}: the top request has no id`);
    }
    const id = name.slice("Request ".length);
    const request = person.getByRole("article", { name, exact: true });
    const form = request.getByRole("form", { name: "Your answer" });
    const approve = form.getByRole("radio", { name: /^Approve\b/ });
    const accept = await approve.count() > 0 ? approve : form.getByRole("radio", { name: /^Proceed\b/ });
    await accept.check({ timeout: 5_000 });
    await expect(form.getByLabel("Note for the step")).toHaveValue("");
    await submit(page, form.getByRole("button", { name: "Send answer" }),
      `/api/admin/works/${encodeURIComponent(work)}/human-requests/${encodeURIComponent(id)}/answer`, deadline);
    await expect(form).toHaveCount(0, { timeout: 15_000 });
    console.log(`${work}: accepted ${name} without a note`);
  }

  await page.getByRole("link", { name: "Requests for a person", exact: true }).click();
  const history = page.getByRole("region", { name: "Requests for a person" });
  await expect(history).toBeVisible();
  await expect(history.getByText("open", { exact: true })).toHaveCount(0);
  console.log(`${work}: completed with no open requests`);
}

function remaining(deadline: number) {
  return Math.max(1, deadline - Date.now());
}
