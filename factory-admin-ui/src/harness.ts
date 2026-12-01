import type { FileEdit, TurnView } from "./api";

/** What one improvement knows, enough to write a prompt for a coding harness. */
export type HarnessSource = {
  passId: string;
  work: string;
  contexts: string[];
  agent: string;
  verdict: string;
  changeKind: string;
  suggestion: string;
  pullRequest: string | null;
  branch: string | null;
  diff: string | null;
  edits: FileEdit[];
  evidence: TurnView[];
};

/**
 * One prompt a person can paste into a coding harness. It carries the pack that was in force, the
 * suggestion, and the conversation the judge read. A pull request is named when one exists and is
 * not treated as the finished change.
 */
export function harnessPrompt(source: HarnessSource): string {
  const pack = exactPrompt(source.agent, source.evidence);
  const contexts = source.contexts.length === 0 ? "none" : source.contexts.join(", ");
  const pull = source.pullRequest
    ? `${source.pullRequest}\nA pull request may already contain part of this change. It is not the finished improvement. Steer until the suggestion is met.`
    : "None. There is no pull request. This prompt is the steering.";
  return [
    "You are a coding harness working in the factory-springai repository.",
    "The factory runs named agents. Each agent is given a pack, and that pack is the exact prompt for the call.",
    "An improvement judge reviewed one stopped pass. Make the change the suggestion describes.",
    "",
    "Known factory",
    `- Agent: ${source.agent}`,
    `- Verdict: ${source.verdict}`,
    `- Change: ${source.changeKind}`,
    `- Pass: ${source.passId}`,
    `- Work: ${source.work}`,
    `- Session contexts: ${contexts}`,
    "- A code change belongs under factory-core/src/main/java/ and ends in .java, or under agents/ and ends in .md.",
    "- A configuration change is an application yml file under factory-app/src/main/resources/.",
    "- Do not edit a workflow, a secret, the board, a memory context, or long-term propositions.",
    "",
    "Suggestion",
    source.suggestion,
    "",
    "Exact prompt that was in force",
    pack,
    "",
    "Evidence the judge read",
    evidence(source.evidence),
    "",
    "Proposed files",
    files(source.edits),
    "",
    "Pull request",
    pull,
    "",
    "Local branch",
    source.branch ?? "None. No local branch was created.",
    "",
    "Diff",
    source.diff ?? "None.",
    "",
    "Apply the suggestion in this repository. When a local branch is named, it already holds the change and is not checked out. When a diff is listed, that diff is the change even if no pull request was opened. When proposed files are listed, start from those contents and correct them until the suggestion is met.",
  ].join("\n");
}

function exactPrompt(agent: string, turns: TurnView[]): string {
  const packs = turns.filter((turn) => turn.kind === "PACK" && turn.agent === agent);
  const pack = packs.length === 0 ? undefined : packs[packs.length - 1];
  if (pack === undefined || pack.payload.trim() === "") {
    return "No pack prompt was stored for this agent. Use the evidence below as what the agent was given.";
  }
  return pack.payload;
}

function evidence(turns: TurnView[]): string {
  if (turns.length === 0) {
    return "No conversation was stored.";
  }
  return turns.map((turn) => {
    const who = [turn.kind, turn.agent, turn.model].filter((part) => part !== null && part !== "").join(" ");
    return `${turn.sequence}. ${who}\n${turn.payload}`;
  }).join("\n\n");
}

function files(edits: FileEdit[]): string {
  if (edits === undefined || edits.length === 0) {
    return "None. The suggestion is the change. There is no proposed file to copy.";
  }
  return edits.map((edit) => `${edit.path}\n${edit.content}`).join("\n\n");
}
