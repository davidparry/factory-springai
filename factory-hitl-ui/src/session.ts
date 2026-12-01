import type { Answer } from "./api";

const TOKEN = "factory.hitl.token";

/**
 * The token of the link that opened this tab. A link carries it in the fragment, which never reaches
 * a server; it is moved into this tab's session and out of the address bar, so a refresh still opens
 * the request and the address can be copied without it.
 */
export function takeToken(): string {
  const fragment = window.location.hash.slice(1);
  if (fragment !== "") {
    sessionStorage.setItem(TOKEN, fragment);
    window.history.replaceState(null, "", window.location.pathname + window.location.search);
    return fragment;
  }
  return sessionStorage.getItem(TOKEN) ?? "";
}

/** The request's Idempotency-Key, made once and sent with every try until an answer is recorded. */
export function idempotencyKey(request: string): string {
  const name = `factory.hitl.key.${request}`;
  const kept = localStorage.getItem(name);
  if (kept !== null) {
    return kept;
  }
  const key = crypto.randomUUID();
  localStorage.setItem(name, key);
  return key;
}

/** The answer a person was writing when the page last closed, if any. */
export function draft(request: string): Answer | undefined {
  const kept = localStorage.getItem(`factory.hitl.draft.${request}`);
  if (kept === null) {
    return undefined;
  }
  try {
    const value: unknown = JSON.parse(kept);
    return typeof value === "object" && value !== null && !Array.isArray(value) ? (value as Answer) : undefined;
  }
  catch {
    return undefined;
  }
}

export function keepDraft(request: string, answer: Answer): void {
  localStorage.setItem(`factory.hitl.draft.${request}`, JSON.stringify(answer));
}

/** Drops the draft and the key once the request has an answer. */
export function forget(request: string): void {
  localStorage.removeItem(`factory.hitl.draft.${request}`);
  localStorage.removeItem(`factory.hitl.key.${request}`);
}
