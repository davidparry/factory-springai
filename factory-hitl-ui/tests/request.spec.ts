import { expect, test } from "@playwright/test";
import { decided, factory, json, problem, request, token } from "./factory";

test("a link opens its request without keeping the token in the address, and records the chosen outcome", async ({
  page,
}) => {
  let view = request("open");
  const sent = await factory(
    page,
    () => view,
    (route) => {
      view = request("answered", decided("approve"));
      return json(route, 202, view);
    },
  );

  await page.goto(`/r#${token}`);

  await expect(page.getByRole("heading", { level: 1 })).toHaveText("Review the design.risks output");
  await expect(page).toHaveURL("http://127.0.0.1:4174/r");
  await expect(page.getByLabel("Request")).toContainText("named the risks for HUM-2");
  await expect(page.locator(".content script")).toHaveCount(0);
  await expect(page.locator(".content img")).not.toHaveAttribute("onerror", /.*/);
  expect(await page.evaluate(() => (window as { owned?: boolean }).owned)).toBeUndefined();
  await expect(page.getByText("open until")).toBeVisible();
  await expect(page.locator("time")).toHaveAttribute("datetime", "2026-12-03T09:00:00Z");
  expect(sent.reads[0].headers()["authorization"]).toBe(`Bearer ${token}`);

  await page.getByRole("button", { name: "Approve" }).click();

  await expect(page.getByRole("heading", { name: "Decision recorded: Approve" })).toBeVisible();
  await expect(page.getByRole("button", { name: "Approve" })).toHaveCount(0);
  expect(sent.answers).toHaveLength(1);
  const posted = sent.answers[0];
  expect(posted.headers()["authorization"]).toBe(`Bearer ${token}`);
  expect(posted.headers()["idempotency-key"]).toMatch(/^[0-9a-f-]{36}$/);
  expect(posted.headers()["content-type"]).toBe("application/json");
  expect(posted.postDataJSON()).toEqual({ outcome: "approve" });
  expect(posted.url()).not.toContain(token);
});

test("a refresh after answering shows the recorded decision rather than the form", async ({ page }) => {
  let view = request("open");
  await factory(
    page,
    () => view,
    (route, sent) => {
      view = request("answered", decided("needs-info", { comment: sent.postDataJSON().comment }));
      return json(route, 202, view);
    },
  );

  await page.goto(`/r#${token}`);
  await page.getByLabel("Note for the agent").fill("Cite AC-1, the only requirement.");
  await page.getByRole("button", { name: "Needs more info" }).click();
  await expect(page.getByRole("heading", { name: "Decision recorded: Needs more info" })).toBeVisible();

  await page.reload();

  await expect(page.getByRole("heading", { name: "Decision recorded: Needs more info" })).toBeVisible();
  await expect(page.getByLabel("Decision")).toContainText("Note for the agent");
  await expect(page.getByLabel("Decision")).toContainText("Cite AC-1, the only requirement.");
  await expect(page.getByLabel("Note for the agent")).toHaveCount(0);
  await expect(page.getByRole("button", { name: "Reject" })).toHaveCount(0);
});

test("an unsent answer survives a refresh, and a retry after a lost reply sends the same key and body", async ({
  page,
}) => {
  let view = request("open");
  let tries = 0;
  const sent = await factory(
    page,
    () => view,
    (route, posted) => {
      tries += 1;
      if (tries === 1) {
        return route.abort("failed");
      }
      view = request("answered", decided("needs-info", { comment: posted.postDataJSON().comment }));
      return json(route, 200, view);
    },
  );

  await page.goto(`/r#${token}`);
  await page.getByLabel("Note for the agent").fill("Half written: the ledger");
  await page.reload();

  await expect(page.getByText("Your unsent answer was restored.")).toBeVisible();
  await expect(page.getByLabel("Note for the agent")).toHaveValue("Half written: the ledger");

  await page.getByRole("button", { name: "Needs more info" }).click();
  await expect(page.getByText("The factory could not be reached. Your answer is kept here; send it again.")).toBeVisible();
  await expect(page.getByLabel("Note for the agent")).toHaveValue("Half written: the ledger");

  await page.getByRole("button", { name: "Needs more info" }).click();

  await expect(page.getByRole("heading", { name: "Decision recorded: Needs more info" })).toBeVisible();
  expect(sent.answers).toHaveLength(2);
  const [first, second] = sent.answers;
  expect(second.headers()["idempotency-key"]).toBe(first.headers()["idempotency-key"]);
  expect(second.postDataJSON()).toEqual(first.postDataJSON());
  expect(second.postDataJSON()).toEqual({ comment: "Half written: the ledger", outcome: "needs-info" });
  expect(await page.evaluate(() => Object.keys(localStorage).filter((name) => name.startsWith("factory.hitl.")))).toEqual(
    [],
  );
});

test("the form's own rule and the factory's refusal both show at the field", async ({ page }) => {
  const sent = await factory(
    page,
    () => request("open"),
    (route) =>
      json(
        route,
        422,
        problem(422, "invalid", "The answer does not match the request's form", [
          { pointer: "/comment", keyword: "pattern", message: "must name a requirement" },
        ]),
      ),
  );

  await page.goto(`/r#${token}`);
  await page.getByRole("button", { name: "Needs more info" }).click();

  await expect(page.getByRole("alert")).toHaveText("Note for the agent: is needed for this decision");
  await expect(page.locator(".error-detail")).toContainText("is needed for this decision");
  expect(sent.answers).toHaveLength(0);

  await page.getByLabel("Note for the agent").fill("Change the ledger.");
  await page.getByRole("button", { name: "Needs more info" }).click();

  await expect(page.getByRole("alert")).toHaveText("Note for the agent: must name a requirement");
  await expect(page.locator(".error-detail")).toContainText("must name a requirement");
  await expect(page.getByRole("button", { name: "Needs more info" })).toBeEnabled();
  expect(sent.answers).toHaveLength(1);
});

test("an unknown link and a link with no token read the same, and never send an answer", async ({ page }) => {
  const sent = await factory(
    page,
    () => undefined,
    (route) => json(route, 500, {}),
  );

  await page.goto("/r#not-a-request");
  await expect(page.getByRole("heading", { name: "This link does not open a request" })).toBeVisible();
  await expect(page).toHaveURL("http://127.0.0.1:4174/r");
  expect(sent.reads.length).toBeGreaterThan(0);

  await page.evaluate(() => sessionStorage.clear());
  const reads = sent.reads.length;
  await page.goto("/r");

  await expect(page.getByRole("heading", { name: "This link does not open a request" })).toBeVisible();
  expect(sent.reads).toHaveLength(reads);
  expect(sent.answers).toHaveLength(0);
});

test("a page that lists the requirements already in the catalog shows them as a ruled table", async ({ page }) => {
  const view = {
    ...request("open"),
    contentHtml: "<p>It changed none of these requirements:</p>\n<table>\n<thead>\n<tr><th>requirement</th>"
      + "<th>kind</th><th>file</th></tr>\n</thead>\n<tbody>\n<tr><td>REQ-004</td><td>DUPLICATE</td>"
      + "<td>requirements/pets.json</td></tr>\n</tbody>\n</table>",
  };
  await factory(
    page,
    () => view,
    (route) => json(route, 500, {}),
  );

  await page.goto(`/r#${token}`);
  const content = page.getByLabel("Request");
  await expect(content.getByRole("columnheader", { name: "requirement" })).toBeVisible();
  await expect(content.getByRole("row", { name: /REQ-004/ })).toContainText("DUPLICATE");
  await expect(content.locator("table")).toHaveCSS("border-collapse", "collapse");
  await expect(content.getByRole("cell", { name: "REQ-004" })).toHaveCSS("border-bottom-style", "solid");
});

test("an expired or closed request says so and offers no outcome", async ({ page }) => {
  let view = request("expired");
  await factory(
    page,
    () => view,
    (route) => json(route, 500, {}),
  );

  await page.goto(`/r#${token}`);
  await expect(page.getByText("This request expired at")).toBeVisible();
  await expect(page.getByRole("button", { name: "Approve" })).toHaveCount(0);

  view = request("closed");
  await page.reload();
  await expect(page.getByText("The run has moved on from this request, so it no longer takes an answer.")).toBeVisible();
  await expect(page.getByRole("button", { name: "Approve" })).toHaveCount(0);
});

test("an answer that arrives after someone else's, or after the request expired, shows what the factory has", async ({
  page,
}) => {
  let view = request("open");
  let replies = [
    () => {
      view = request("answered", decided("reject"));
      return problem(409, "answered", "This request has been answered");
    },
  ];
  await factory(
    page,
    () => view,
    (route) => {
      const next = replies.shift();
      const body = next === undefined ? problem(500, "unknown", "") : next();
      return json(route, body.status, body);
    },
  );

  await page.goto(`/r#${token}`);
  await page.getByRole("button", { name: "Approve" }).click();

  await expect(page.getByRole("heading", { name: "Decision recorded: Reject" })).toBeVisible();

  view = request("open", undefined);
  replies = [
    () => {
      view = request("expired");
      return problem(410, "expired", "This request has expired");
    },
  ];
  await page.reload();
  await page.getByRole("button", { name: "Approve" }).click();

  await expect(page.getByText("This request expired at")).toBeVisible();
  await expect(page.getByRole("button", { name: "Approve" })).toHaveCount(0);
});
