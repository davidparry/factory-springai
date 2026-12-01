import type { Page, Request, Route } from "@playwright/test";

export const token = "0f8e6f5e-7c1d-4c55-9d0b-3c1e9a7b2d64";

/** The schema and ui the factory sends for a review rule that offers approve, needs-info and reject. */
const schema = {
  $schema: "https://json-schema.org/draft/2020-12/schema",
  type: "object",
  properties: {
    outcome: { type: "string", title: "Decision", enum: ["approve", "needs-info", "reject"] },
    comment: { type: "string", title: "Note for the agent", maxLength: 4000 },
  },
  required: ["outcome"],
  additionalProperties: false,
  allOf: [
    {
      if: { properties: { outcome: { const: "needs-info" } }, required: ["outcome"] },
      then: { required: ["comment"], properties: { comment: { minLength: 1, pattern: "\\S" } } },
    },
  ],
};

const ui = {
  outcome: { "ui:widget": "hidden" },
  comment: { "ui:widget": "textarea", "ui:placeholder": "What the agent should change, or why" },
  "ui:submitButtonOptions": { norender: true },
};

export type Decision = { outcome: string; answer: Record<string, unknown>; decidedAt: string };

export function request(status: string, decision?: Decision) {
  return {
    id: "req-0",
    status,
    kind: "review",
    title: "Review the design.risks output",
    agent: "design.risks",
    step: "design.risks#1",
    contentHtml:
      "<p><strong>design.risks</strong> named the risks for <strong>HUM-2</strong>.</p>" +
      '<img src="/none.png" onerror="window.owned = true"><script>window.owned = true</script>',
    schema,
    ui,
    outcomes: ["approve", "needs-info", "reject"],
    openedAt: "2026-11-30T09:00:00Z",
    expiresAt: "2026-12-03T09:00:00Z",
    ...(decision === undefined ? {} : { decision }),
  };
}

export function decided(outcome: string, answer: Record<string, unknown> = {}): Decision {
  return { outcome, answer: { outcome, ...answer }, decidedAt: "2026-11-30T09:05:00Z" };
}

export function json(route: Route, status: number, body: unknown) {
  return route.fulfill({
    status,
    contentType: status >= 400 ? "application/problem+json" : "application/json",
    body: JSON.stringify(body),
  });
}

export function problem(status: number, code: string, detail: string, errors?: unknown[]) {
  return { type: "about:blank", status, detail, code, ...(errors === undefined ? {} : { errors }) };
}

/** Answers reads with whatever `current` returns, and records what the page sends. */
export async function factory(
  page: Page,
  current: () => unknown,
  answer: (route: Route, sent: Request) => Promise<void>,
) {
  const reads: Request[] = [];
  const answers: Request[] = [];
  await page.route("**/api/hitl/request", (route) => {
    reads.push(route.request());
    const view = current();
    return view === undefined
      ? json(route, 404, problem(404, "not-found", "No request opens with this link"))
      : json(route, 200, view);
  });
  await page.route("**/api/hitl/request/answer", (route) => {
    answers.push(route.request());
    return answer(route, route.request());
  });
  return { reads, answers };
}
