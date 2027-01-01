import { expect, test } from "@playwright/test";
import { runPetAdoptionSmoke } from "./pet-adoption-smoke";

/**
 * The local live project uses the real Factory, models, and pet-store checkout. All submissions
 * go through the GUI. CI runs the mocked browser suite instead.
 */
const smokeTimeout = 30 * 60_000;

test("the local pet adoption workflow completes through the admin GUI", async ({ page, request }) => {
  test.skip(process.env.FACTORY_LIVE !== "1", "ops/local/live-ui.sh opts in to the live Factory");
  test.setTimeout(smokeTimeout + 60_000);
  const health = await request.get("http://127.0.0.1:8080/actuator/health/readiness");
  expect(health.ok(), "the local Factory is not ready on port 8080").toBe(true);

  await page.addInitScript(token => {
    if (token !== "") {
      sessionStorage.setItem("factory.admin.token", token);
    }
  }, process.env.FACTORY_ADMIN_TOKEN ?? "");
  await runPetAdoptionSmoke(page, smokeTimeout);
});
