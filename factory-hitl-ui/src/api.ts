import type { RJSFSchema, UiSchema } from "@rjsf/utils";

export type Answer = Record<string, unknown>;

export type Decision = {
  outcome: string;
  answer: Answer;
  decidedAt: string;
};

export type RequestStatus = "open" | "answered" | "expired" | "closed";

/** A request as the factory's board has it when the page reads it. */
export type RequestView = {
  id: string;
  status: RequestStatus;
  kind: string;
  title: string;
  agent: string;
  step: string;
  contentHtml: string;
  schema: RJSFSchema;
  ui: UiSchema;
  outcomes: string[];
  openedAt: string;
  expiresAt: string;
  decision?: Decision;
};

export type FieldError = {
  pointer: string;
  keyword: string;
  message: string;
};

/** An RFC 9457 problem, named by its {@code code}. */
export type Problem = {
  status: number;
  code: string;
  detail: string;
  errors: FieldError[];
};

export type Reply = { view: RequestView; status: number } | { problem: Problem };

const REQUEST = "/api/hitl/request";

/** Reads the request the token opens. Reading never changes it. */
export async function read(token: string): Promise<Reply> {
  return reply(
    await fetch(REQUEST, {
      headers: { Authorization: `Bearer ${token}`, Accept: "application/json" },
      cache: "no-store",
    }),
  );
}

/** Sends an answer. Any retry of it carries the same key, so the factory records it once. */
export async function send(token: string, key: string, answer: Answer): Promise<Reply> {
  return reply(
    await fetch(`${REQUEST}/answer`, {
      method: "POST",
      headers: {
        Authorization: `Bearer ${token}`,
        "Idempotency-Key": key,
        "Content-Type": "application/json",
        Accept: "application/json",
      },
      body: JSON.stringify(answer),
      cache: "no-store",
    }),
  );
}

async function reply(response: Response): Promise<Reply> {
  const body: unknown = await response.json().catch(() => null);
  if (response.ok && typeof body === "object" && body !== null && "status" in body) {
    return { view: body as RequestView, status: response.status };
  }
  const problem = (typeof body === "object" && body !== null ? body : {}) as Partial<Problem>;
  return {
    problem: {
      status: response.status,
      code: problem.code ?? "unknown",
      detail: problem.detail ?? response.statusText,
      errors: problem.errors ?? [],
    },
  };
}
