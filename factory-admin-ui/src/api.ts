export type Overview = {
  backends: Record<string, string>;
  runsByState: Record<string, number>;
  meters: string[];
};

export type RunSummary = {
  id: string;
  work: string;
  status: string | null;
  state: string;
  opened: string;
  metrics: string | null;
  memory: MemoryAreas;
};

export type BoardEntry = {
  sequence: number;
  slice: string;
  type: string;
  payload: string;
  producer: string;
  hidden: boolean;
};

export type ContextEntry = {
  slice: string;
  type: string;
  payload: string;
  producer: string;
};

export type ContextArea = {
  id: string;
  entries: ContextEntry[];
};

export type PropositionItem = {
  id: string;
  context: string;
  subject: string;
  text: string;
  type: string;
  level: number;
  status: string;
};

export type MemoryLevel = {
  level: number;
  propositions: PropositionItem[];
};

export type MemoryAreas = {
  tokensSpent: number | null;
  sessionContexts: string[];
  board: BoardEntry[];
  contexts: ContextArea[];
  longTerm: MemoryLevel[];
};

export type TurnView = {
  sequence: number;
  kind: string;
  agent: string | null;
  attempt: number | null;
  parentAgent: string | null;
  model: string | null;
  payload: string;
};

export type JudgmentView = {
  agent: string;
  verdict: string;
  changeKind: string;
  suggestion: string;
  pullRequest: string | null;
  publishNote: string | null;
  branch: string | null;
  diff: string | null;
  edits: FileEdit[];
};

export type RunDetail = {
  run: RunSummary;
  turns: TurnView[];
  judgments: JudgmentView[];
};

export type FactoryEvent = {
  passId: string;
  work: string;
  sequence: number;
  detail: string;
};

export type PrometheusPoint = {
  time: number;
  value: number;
};

export type PrometheusSeries = {
  name: string;
  labels: Record<string, string>;
  points: PrometheusPoint[];
};

export type PrometheusAlert = {
  name: string;
  state: string;
  severity: string;
  summary: string;
  activeAt: string;
  value: string;
  labels: Record<string, string>;
};

export type PrometheusView = {
  available: boolean;
  message: string;
  window: string;
  alerts: PrometheusAlert[];
  series: PrometheusSeries[];
};

export type FileEdit = {
  path: string;
  content: string;
};

export type Improvement = {
  passId: string;
  work: string;
  state: string;
  contexts: string[];
  agent: string;
  verdict: string;
  changeKind: string;
  suggestion: string;
  pullRequest: string | null;
  publishNote: string | null;
  branch: string | null;
  diff: string | null;
  edits: FileEdit[];
  evidence: TurnView[];
};

export type RunLink = {
  id: string;
  work: string;
  status: string | null;
  state: string;
};

export type WorkView = {
  work: string;
  memory: MemoryAreas;
  runs: RunLink[];
};

export type ContextView = {
  id: string;
  entries: ContextEntry[];
  longTerm: MemoryLevel[];
  runs: RunLink[];
};

export type HumanDelivery = {
  inbox: string;
  type: string;
  event: string;
  outcome: string;
  attempts: number;
  error: string;
  at: string;
};

export type HumanRequestView = {
  id: string;
  status: string;
  kind: string;
  agent: string;
  step: string;
  rule: string;
  position: number;
  reason: string;
  tries: number;
  title: string;
  outcomes: string[];
  inboxes: string[];
  openedAt: string;
  expiresAt: string;
  outcome: string | null;
  decidedAt: string | null;
  deliveries: HumanDelivery[];
};

export type SessionSummary = {
  clientId: string | null;
  serverSessionId: string;
  status: string | null;
  reason: string | null;
};

export type SessionInteraction = {
  sequence: number;
  side: string;
  kind: string;
  text: string;
  questions: string[];
};

export type SessionView = {
  clientId: string | null;
  serverSessionId: string;
  status: string | null;
  reason: string | null;
  owner: string | null;
  riskTier: string | null;
  interactions: SessionInteraction[];
};

export type NewLink = {
  id: string;
  status: string;
  link: string | null;
};

const tokenKey = "factory.admin.token";

export function token(): string {
  return sessionStorage.getItem(tokenKey) ?? "";
}

export function saveToken(value: string): void {
  sessionStorage.setItem(tokenKey, value);
}

function headers(): Record<string, string> {
  const bearer = token();
  return bearer === "" ? {} : { Authorization: `Bearer ${bearer}` };
}

export async function getJson<T>(path: string): Promise<T> {
  const response = await fetch(path, { headers: headers() });
  if (!response.ok) {
    throw new Error(`${response.status} ${response.statusText}`);
  }
  return (await response.json()) as T;
}

export async function postJson<T>(path: string): Promise<T> {
  const response = await fetch(path, { method: "POST", headers: headers() });
  if (!response.ok) {
    throw new Error(`${response.status} ${response.statusText}`);
  }
  return (await response.json()) as T;
}

export async function postJsonBody<T>(path: string, body: unknown): Promise<T> {
  const response = await fetch(path, {
    method: "POST",
    headers: { ...headers(), "Content-Type": "application/json" },
    body: JSON.stringify(body),
  });
  if (!response.ok) {
    throw new Error(`${response.status} ${response.statusText}`);
  }
  return (await response.json()) as T;
}

export async function deleteJson(path: string): Promise<void> {
  const response = await fetch(path, { method: "DELETE", headers: headers() });
  if (!response.ok) {
    throw new Error(`${response.status} ${response.statusText}`);
  }
}
