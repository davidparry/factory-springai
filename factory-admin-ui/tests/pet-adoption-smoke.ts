import { expect, type Locator, type Page } from "@playwright/test";
import type { HumanRequestView, SessionView } from "../src/api";

const clientId = "CL:smoke-client";
const owner = "SmokePet";
const sessions = "/api/admin/sessions";
const terminal = ["completed", "failed", "escalated", "terminated"];
const acceptance = 'Given a pet named "Fido" is in the catalog, when a customer adopts "Fido", then the adoption is accepted.';
const refusal = 'Given no pet named "Fido" is in the catalog, when a customer adopts "Fido", then the adoption is refused.';
const requirements = [
  "As a customer, I want to adopt a pet that is already in the catalog, so that the store records that adoption.",
  "",
  acceptance,
  refusal,
].join("\n");
const adoptionRule = 'Accept and record the adoption when "Fido" already exists in the catalog. '
  + 'If "Fido" is absent, refuse the adoption without creating a pet or recording an adoption.';
const clarification = "This requirement is for the pet store at https://github.com/davidparry/petstore-factory. "
  + `The customer identifies the pet by name. ${adoptionRule}`;

/** Drive the smoke through browser controls; network observations never submit work or decisions. */
export async function runPetAdoptionSmoke(page: Page, timeoutMs: number) {
  const deadline = Date.now() + timeoutMs;
  await page.goto("/client");
  await expect(page.getByRole("heading", { name: "Requirements", level: 1 })).toBeVisible();
  await page.getByLabel("Client id").fill(clientId);
  await page.getByLabel("Owner").fill(owner);
  await page.getByLabel("Requirements", { exact: true }).fill(requirements);

  const started = await submit(page, page.getByRole("button", { name: "Submit requirement" }), sessions, deadline);
  const session: SessionView = await started.json();
  expect(session.serverSessionId, "the submitted requirement has no server session ID").toBeTruthy();
  const work = session.serverSessionId;
  const sessionPath = `${sessions}/${encodeURIComponent(work)}`;
  const workflowUrl = new URL(`/workflow/${encodeURIComponent(work)}`, page.url()).href;
  console.log(`${clientId} · ${owner}: ${workflowUrl}`);

  const conversation = page.getByRole("region", { name: "Conversation", exact: true });
  let rounds = 0;
  async function clarify(reason: string | null) {
    while (reason === "awaiting-answers") {
      expect(++rounds, "the session is still asking for intake clarification").toBeLessThanOrEqual(3);
      await conversation.getByLabel("New interaction").fill(clarification);
      const answer = await submit(page, conversation.getByRole("button", { name: "Send", exact: true }),
        `${sessionPath}/interactions`, deadline);
      const current: SessionView = await answer.json();
      expect(current.serverSessionId).toBe(work);
      reason = current.reason;
    }
  }

  async function openWorkflow() {
    await page.getByRole("link", { name: "Workflow", exact: true }).click();
    const workLink = page.getByRole("link", { name: work, exact: true });
    const row = page.getByRole("row")
      .filter({ has: workLink })
      .filter({ has: page.getByRole("cell", { name: clientId, exact: true }) });
    await row.getByRole("link", { name: work, exact: true }).click({ timeout: Math.min(remaining(deadline), 30_000) });
    await expect(page.getByRole("heading", { name: clientId, level: 1 })).toBeVisible();
  }

  try {
    await expect(conversation.getByRole("heading", { name: work })).toBeVisible();
    await expect(conversation.locator(".session-meta")).toContainText(owner);
    await expect(conversation.locator(".bubble.posting").first()).toContainText(requirements);
    await clarify(session.reason);
    await openWorkflow();

    const status = page.locator(".page-meta .badge");
    const person = page.getByRole("region", { name: "Node await-person" });
    const firstRequest = person.getByRole("article", { name: /^Request / })
      .filter({ has: page.getByRole("form", { name: "Your answer" }) }).first();
    const intakeWait = page.getByRole("button", { name: "await-answers waiting", exact: true });
    const answered = new Set<string>();

    for (;;) {
      let next = "";
      await expect.poll(async () => {
        const current = (await status.allTextContents())[0]?.trim() ?? "";
        next = terminal.includes(current) ? current
          : current !== "waiting" ? ""
          : await intakeWait.isVisible() ? "clarify"
          : await firstRequest.isVisible() ? "answer" : "";
        return next !== "";
      }, { timeout: remaining(deadline), intervals: [1_000] }).toBe(true);

      if (terminal.includes(next)) {
        expect(next, "the workflow did not complete successfully").toBe("completed");
        break;
      }
      if (next === "clarify") {
        await page.goto("/client");
        await page.getByLabel("Client or server session id").fill(work);
        await page.getByRole("button", { name: "Open", exact: true }).click();
        await expect(conversation.getByRole("heading", { name: work })).toBeVisible();
        await clarify("awaiting-answers");
        await openWorkflow();
        continue;
      }

      const name = await firstRequest.getAttribute("aria-label", { timeout: Math.min(remaining(deadline), 5_000) });
      const id = name?.slice("Request ".length);
      if (!id || answered.has(id)) {
        throw new Error(`Missing or already answered request: ${name}`);
      }
      const request = person.getByRole("article", { name: `Request ${id}`, exact: true });
      const { outcome, note } = await answerRequest(page, request, work, id, deadline);
      answered.add(id);
      console.log(`${work}: ${outcome} on request ${id}${note ? " with a step note" : ""}`);
    }

    for (const step of ["build.check", "architecture.delivery-review"]) {
      await expect(page.getByRole("button", { name: `${step} done`, exact: true }),
        `the workflow completed without a successful ${step} step`).toBeVisible({ timeout: Math.min(remaining(deadline), 5_000) });
    }
    await page.getByRole("link", { name: "Requests for a person", exact: true }).click();
    const history = page.getByRole("region", { name: "Requests for a person" });
    await expect(history).toBeVisible();
    await expect(history.getByText("open", { exact: true })).toHaveCount(0);
    console.log(`${workflowUrl}: completed delivery with no open requests`);
  }
  catch (error) {
    const facts = (await page.locator(".session-grid .card").first().allTextContents()).join(" ").trim();
    const message = error instanceof Error ? error.message : String(error);
    throw new Error(`${workflowUrl}: ${message}${facts ? `\nLast workflow facts: ${facts}` : ""}`, { cause: error });
  }
}

async function answerRequest(page: Page, request: Locator, work: string, id: string, deadline: number) {
  const form = request.getByRole("form", { name: "Your answer" });
  const fact = (name: RegExp) => request.getByRole("row", { name }).first().getByRole("cell")
    .innerText({ timeout: Math.min(remaining(deadline), 5_000) });
  const step = (await fact(/^Step\b/)).trim();
  const choices = [
    { label: /^Approve\b/, outcome: "approve" },
    { label: /^Needs more info\b/, outcome: "needs-info" },
    { label: /^Proceed\b/, outcome: "proceed" },
  ];
  for (const { label, outcome } of choices) {
    const radio = form.getByRole("radio", { name: label });
    if (await radio.count() === 0) {
      continue;
    }
    const note = outcome === "needs-info" ? noteFor(step, (await fact(/^Rule\b/)).split(",", 1)[0].trim()) : "";
    await radio.check({ timeout: Math.min(remaining(deadline), 5_000) });
    const field = form.getByLabel("Note for the step");
    if (note !== "") {
      await field.fill(note);
    }
    else {
      await expect(field).toHaveValue("");
    }
    const response = await submit(page, form.getByRole("button", { name: "Send answer" }),
      `/api/admin/works/${encodeURIComponent(work)}/human-requests/${encodeURIComponent(id)}/answer`, deadline);
    const recorded: HumanRequestView = await response.json();
    expect(recorded).toMatchObject({ id, status: "answered", outcome, response: note });
    await expect(form).toHaveCount(0, { timeout: Math.min(remaining(deadline), 15_000) });
    return { outcome, note };
  }
  throw new Error(`Request ${id} on ${step} offers no supported continuation`);
}

/** The retry receives scenario guidance, not untrusted prose copied from the question. */
function noteFor(step: string, rule: string) {
  const agent = step.split("#", 1)[0];
  if (agent === "development.implement" && rule === "output") {
    // This gate validates every nonblank note line as complete replacement criteria.
    return [acceptance.replace("is accepted.", "is accepted and recorded."), refusal].join("\n");
  }
  const guidance = agent === "requirements.catalog"
    ? "Record both acceptance criteria for this pet-store requirement and keep the catalog schema valid."
    : agent.startsWith("tests.") || agent === "architecture.review" || agent === "build.check"
      ? "Cover both cases with separate tests. Verify the store records the accepted adoption and leaves it unchanged on refusal."
      : agent.startsWith("development.") || agent === "architecture.delivery-review"
        ? "Use the existing catalog lookup and adoption-recording path. Check the actual change against both cases."
        : "Keep the design tied to the existing pet catalog and the two adoption outcomes; do not introduce a new catalog.";
  return `${guidance} ${adoptionRule}`;
}

async function submit(page: Page, button: Locator, path: string, deadline: number) {
  const timeout = remaining(deadline);
  const [response] = await Promise.all([
    page.waitForResponse(
      reply => reply.request().method() === "POST" && new URL(reply.url()).pathname === path,
      { timeout },
    ),
    button.click({ timeout: Math.min(timeout, 5_000) }),
  ]);
  expect(response.ok(), `GUI submission to ${path} returned HTTP ${response.status()}`).toBe(true);
  return response;
}

function remaining(deadline: number) {
  return Math.max(1, deadline - Date.now());
}
