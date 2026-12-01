import { expect, test } from "@playwright/test";
import { decided, factory, json, request, token } from "./factory";

const built = "http://127.0.0.1:4175";

test("the built page renders, validates and sends an answer under production's content security policy", async ({
  page,
}) => {
  await page.addInitScript(() => {
    const seen: string[] = [];
    (window as { violations?: string[] }).violations = seen;
    document.addEventListener("securitypolicyviolation", (event) => seen.push(event.violatedDirective));
  });
  let view = request("open");
  const sent = await factory(
    page,
    () => view,
    (route, posted) => {
      view = request("answered", decided("needs-info", { comment: posted.postDataJSON().comment }));
      return json(route, 202, view);
    },
  );

  const document = await page.goto(`${built}/r#${token}`);
  expect(document?.headers()["content-security-policy"]).toContain("default-src 'self'");
  expect(document?.headers()["referrer-policy"]).toBe("no-referrer");

  await expect(page.getByRole("heading", { level: 1 })).toHaveText("Review the design.risks output");
  await page.getByRole("button", { name: "Needs more info" }).click();
  await expect(page.getByRole("alert")).toHaveText("Note for the agent: is needed for this decision");
  await page.getByLabel("Note for the agent").fill("Cite AC-1.");
  await page.getByRole("button", { name: "Needs more info" }).click();

  await expect(page.getByRole("heading", { name: "Decision recorded: Needs more info" })).toBeVisible();
  expect(sent.answers).toHaveLength(1);
  expect(await page.evaluate(() => (window as { violations?: string[] }).violations)).toEqual([]);
});
