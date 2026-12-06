import { expect, test, type Page } from "@playwright/test";

/**
 * Local only. CI does not set FACTORY_LIVE, so this file is not part of that job.
 *
 * The admin UI on 5173 talks to the factory on 8080, which asks the live judge. The opening
 * requirements leave the retention period unnamed. Each round reads the qualifying questions
 * on the thread and types an answer. The run passes when a later round accepts them, after at
 * least one round of questions.
 *
 * ops/local/live-ui.sh runs this before a commit and before a push to trunk.
 */
const live = process.env.FACTORY_LIVE === "1";

const requirements = [
  "REQ-2: Remove old customer documents",
  "",
  "Customer documents must be kept for the retention period and then removed.",
  "",
  "Acceptance criteria",
  "AC-1: Documents older than the retention period are removed.",
].join("\n");

test.describe("the admin client qualifies requirements with the live judge", () => {
  test.skip(!live, "ops/local/live-ui.sh sets FACTORY_LIVE=1; CI does not");

  test("the judge asks, the UI answers, and a later round accepts the requirements", async ({ page, request }) => {
    test.setTimeout(480_000);
    const health = await request.get("http://127.0.0.1:8080/actuator/health");
    expect(health.ok(), "the factory is not listening on 8080").toBe(true);

    const clientId = `web-qualify-${Date.now()}`;
    const adminToken = process.env.FACTORY_ADMIN_TOKEN ?? "";
    await page.addInitScript(token => {
      if (token !== "") {
        sessionStorage.setItem("factory.admin.token", token);
      }
    }, adminToken);
    await page.goto("/client");
    await page.getByLabel("Client id").fill(clientId);
    await page.getByLabel("Owner").fill("Ada Lovelace");
    await page.getByLabel("Requirements").fill(requirements);
    await page.getByRole("button", { name: "Submit requirement" }).click();
    await posted(page, "Remove old customer documents");

    const sent: string[] = [];
    let asked = 0;
    let accepted = false;
    for (let round = 0; round < 4; round++) {
      await expect(page.locator(".bubble.agent")).toHaveCount(round + 1, { timeout: 180_000 });
      const verdict = await page.locator(".bubble.agent").last().locator("p").nth(1).innerText();
      const questions = (await page.locator(".bubble.agent").last().locator("li").allTextContents())
        .map((question) => question.trim())
        .filter((question) => question !== "");
      const status = await page.locator(".conversation > p").first().innerText();
      const ready = verdict.includes("READY") || /\bcompleted\b/.test(status);
      if (ready && questions.length === 0) {
        expect(asked, `the judge accepted the requirements without a qualifying question:\n${verdict}`).toBeGreaterThan(0);
        accepted = true;
        break;
      }
      expect(
        questions.length > 0 || verdict.includes("NEEDS_CLARIFICATION") || /\bwaiting\b/.test(status),
        `the judge neither asked nor accepted:\n${verdict}\n${status}`,
      ).toBe(true);
      if (asked === 0) {
        await page.getByLabel("Client or server session id").fill(clientId);
        await page.getByRole("button", { name: "Open" }).click();
        await expect(page.locator(".bubble.agent").last().locator("li").first()).toBeVisible();
      }
      const reply = (questions.length > 0 ? questions : ["What is the retention period?"]).map(answerFor).join("\n");
      asked += 1;
      sent.push(reply);
      await page.getByLabel("New interaction").fill(reply);
      await page.getByRole("button", { name: "Send" }).click();
      await posted(page, reply.split("\n")[0]);
    }

    expect(accepted, "the judge was still asking after four rounds").toBe(true);
    expect(sent.length).toBeGreaterThan(0);
    for (const reply of sent) {
      await expect(page.locator(".bubble.posting", { hasText: reply.split("\n")[0] })).toBeVisible();
    }
    await expect(page.locator(".bubble.agent").last()).toContainText("READY");

    const serverSessionId = (await page.locator(".conversation h2").innerText()).trim();
    await page.getByRole("link", { name: "Runs" }).click();
    await expect(page.getByRole("heading", { name: "Runs" })).toBeVisible();
    await page.getByRole("link", { name: serverSessionId }).first().click();
    await expect(page.getByRole("heading", { name: serverSessionId })).toBeVisible();
    await expect(page.getByText("Remove old customer documents")).toBeVisible();
  });
});

/** A concrete answer for one qualifying question, so the next round can accept the story. */
function answerFor(question: string): string {
  const q = question.toLowerCase();
  if (q.includes("retention") || q.includes("how long") || q.includes("period") || q.includes("days")) {
    return "The retention period is 90 days.";
  }
  if (q.includes("who") || q.includes("actor") || q.includes("user") || q.includes("role")) {
    return "A support agent removes the documents.";
  }
  if (q.includes("where") || q.includes("region") || q.includes("stored")) {
    return "The documents are stored in the EU region.";
  }
  if (q.includes("currency")) {
    return "The currency is EUR.";
  }
  if (q.includes("document") || q.includes("what")) {
    return "Customer documents older than 90 days are removed.";
  }
  return "The retention period is 90 days. A support agent removes customer documents in the EU region once they are older than that.";
}

/** The posting is in the thread, not still sitting in the box, and the call did not fail. */
async function posted(page: Page, text: string) {
  const bubble = page.locator(".bubble.posting", { hasText: text });
  const error = page.locator("main .error");
  await expect(bubble.or(error)).toBeVisible({ timeout: 180_000 });
  await expect(error).toHaveCount(0);
}
