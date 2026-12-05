import { expect, test, type Page } from "@playwright/test";

/**
 * The admin UI against a factory that is already listening on 8080, with the judge on Ollama.
 * Vite on 5173 proxies /api there. That is the origin the factory allows. The person types the
 * client id, the owner, the requirements and the next posting; nothing here is filled in by a double.
 *
 * Set FACTORY_LIVE=1. Without it the test is skipped, so the mocked suite stays the one CI runs.
 * Start the factory first, for example:
 *
 * java -jar factory-app/target/factory-app-*.jar --spring.profiles.active=local,ollama-judge
 */
const live = process.env.FACTORY_LIVE === "1";

test.describe("the admin client on a running factory", () => {
  test.skip(!live, "set FACTORY_LIVE=1 with the factory on 8080 and the Ollama judge");

  test("a person types a session and the judge answers it", async ({ page, request }) => {
    test.setTimeout(360_000);
    const health = await request.get("http://127.0.0.1:8080/actuator/health");
    expect(health.ok(), "the factory is not listening on 8080").toBe(true);

    const clientId = `web-live-${Date.now()}`;
    const requirements = "Charge the card.";
    const answer = "The currency is EUR.";

    await page.goto("/");
    await expect(page.getByRole("heading", { name: "Overview" })).toBeVisible();
    await expect(page.locator("table.pairs")).toBeVisible();

    await page.getByRole("link", { name: "Client" }).click();
    await page.getByLabel("Client id").fill(clientId);
    await page.getByLabel("Owner").fill("Ada Lovelace");
    await page.getByLabel("Requirements").fill(requirements);
    await page.getByRole("button", { name: "Start" }).click();

    await posted(page, requirements);
    const agent = page.locator(".bubble.agent");
    await expect(agent).toBeVisible({ timeout: 180_000 });
    await expect(agent.locator("p").nth(1)).not.toHaveText("");
    const serverSessionId = (await page.locator(".conversation h2").innerText()).trim();
    expect(serverSessionId).not.toBe("");
    await expect(page.getByRole("button", { name: new RegExp(serverSessionId) })).toBeVisible();

    await page.getByLabel("Client or server session id").fill(clientId);
    await page.getByRole("button", { name: "Open" }).click();
    await posted(page, requirements);
    await expect(page.locator(".conversation h2")).toHaveText(serverSessionId);

    await page.getByLabel("New interaction").fill(answer);
    await page.getByRole("button", { name: "Send" }).click();
    await posted(page, answer);
    await expect(page.locator(".bubble.agent")).toHaveCount(2, { timeout: 180_000 });

    await page.getByRole("link", { name: "Runs" }).click();
    await expect(page.getByRole("heading", { name: "Runs" })).toBeVisible();
    await page.getByRole("link", { name: serverSessionId }).first().click();
    await expect(page.getByRole("heading", { name: serverSessionId })).toBeVisible();
    await expect(page.getByText(requirements)).toBeVisible();

    await page.getByRole("link", { name: "Improvements" }).click();
    await expect(page.getByRole("heading", { name: "Improvements" })).toBeVisible();
    await page.getByRole("link", { name: "Events" }).click();
    await expect(page.getByRole("heading", { name: "Events" })).toBeVisible();
  });
});

/** The posting is in the thread, not still sitting in the box, and the call did not fail. */
async function posted(page: Page, text: string) {
  const bubble = page.locator(".bubble.posting", { hasText: text });
  const error = page.locator("main .error");
  await expect(bubble.or(error)).toBeVisible({ timeout: 180_000 });
  await expect(error).toHaveCount(0);
}
