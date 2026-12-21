import type { Help } from "../explain";
import { Tip } from "../help";

export type Tone = "good" | "busy" | "bad" | "plain";

const tones: Record<string, Tone> = {
  succeeded: "good",
  completed: "good",
  complete: "good",
  done: "good",
  approved: "good",
  approve: "good",
  answered: "good",
  delivered: "good",
  met: "good",
  judged: "good",
  running: "busy",
  active: "busy",
  waiting: "busy",
  open: "busy",
  pending: "busy",
  partial: "busy",
  revise: "busy",
  failed: "bad",
  stopped: "bad",
  escalated: "bad",
  terminated: "bad",
  rejected: "bad",
  reject: "bad",
  expired: "bad",
  firing: "bad",
  missed: "bad",
};

/** How a state or status reads at a glance: settled well, still moving, stopped badly, or neither. */
export function toneOf(value: string | null | undefined): Tone {
  return value === null || value === undefined ? "plain" : tones[value.toLowerCase()] ?? "plain";
}

/** A state, status, verdict or outcome as a coloured pill. With an explanation, the pill is the button that opens it. */
export function StatusBadge({ value, help }: { value: string; help?: Help }) {
  const classes = `badge ${toneOf(value)}`;
  if (help === undefined || help.text === "") {
    return <span className={classes}>{value}</span>;
  }
  return <Tip value help={help} className={classes}>{value}</Tip>;
}
