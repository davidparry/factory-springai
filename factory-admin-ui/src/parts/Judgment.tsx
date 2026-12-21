import { useState } from "react";
import { deleteJson, type TurnView } from "../api";
import { agentHelp, changeHelp, fields, kindHelp, verdictHelp } from "../explain";
import { harnessPrompt } from "../harness";
import { Tip } from "../help";
import { Empty } from "../ui/States";
import { StatusBadge } from "../ui/StatusBadge";

function remoteBlocked(note: string | null): boolean {
  if (note === null) {
    return false;
  }
  const text = note.toLowerCase();
  return text.includes("no pull request can be completed on the remote")
    || text.includes("git publishing is off")
    || text.includes("github token is missing")
    || text.includes("missing configuration");
}

export function RemoteWarnings({ notes }: { notes: (string | null)[] }) {
  const seen = new Set<string>();
  for (const note of notes) {
    if (note !== null && remoteBlocked(note)) {
      seen.add(note);
    }
  }
  return (
    <>
      {[...seen].map((note) => (
        <p className="warning" key={note}>{note}<Tip help={fields.publishNote} /></p>
      ))}
    </>
  );
}

export function Publish({ item }: { item: { pullRequest: string | null; publishNote: string | null } }) {
  if (item.pullRequest) {
    return <p><a href={item.pullRequest}>Pull request</a><Tip help={fields.pullRequest} /></p>;
  }
  const note = item.publishNote ?? "No pull request.";
  return <p className={remoteBlocked(item.publishNote) ? "warning" : "muted"}>{note}<Tip help={fields.publishNote} /></p>;
}

function shown(value: string | null | undefined): string | null {
  return value === undefined || value === null || value === "" ? null : value;
}

function diffLine(line: string): string | undefined {
  if (line.startsWith("+++") || line.startsWith("---") || line.startsWith("@@")) {
    return "meta";
  }
  if (line.startsWith("+")) {
    return "add";
  }
  return line.startsWith("-") ? "del" : undefined;
}

export function LocalChange({ branch, diff }: { branch: string | null; diff: string | null }) {
  const localBranch = shown(branch);
  const localDiff = shown(diff);
  if (localBranch === null && localDiff === null) {
    return null;
  }
  return (
    <>
      {localBranch === null ? null : (
        <p><Tip value help={fields.branch}>Local branch</Tip>{" "}<code>{localBranch}</code></p>
      )}
      {localDiff === null ? null : (
        <>
          <h3>Diff<Tip help={fields.diff} /></h3>
          <pre className="code-block diff">
            {localDiff.split("\n").map((line, index) => (
              <span key={index} className={diffLine(line)}>{`${line}\n`}</span>
            ))}
          </pre>
        </>
      )}
    </>
  );
}

export type JudgmentFields = {
  agent: string;
  verdict: string;
  changeKind: string;
  suggestion: string;
  pullRequest: string | null;
  publishNote: string | null;
  branch: string | null;
  diff: string | null;
  edits: { path: string; content: string }[];
};

/** The agent a judgment names, its verdict and the kind of change it asks for. */
export function JudgmentTitle({ judgment }: { judgment: JudgmentFields }) {
  return (
    <span className="judgment-title">
      <Tip value help={agentHelp(judgment.agent)}>{judgment.agent}</Tip>
      <StatusBadge value={judgment.verdict} help={verdictHelp(judgment.verdict)} />
      <Tip value help={changeHelp(judgment.changeKind)} className="badge plain">{judgment.changeKind}</Tip>
    </span>
  );
}

export function JudgmentBlock({ passId, work, contexts, state, evidence, judgment, onDeleted }: {
  passId: string;
  work: string;
  contexts: string[];
  state: string;
  evidence: TurnView[];
  judgment: JudgmentFields;
  onDeleted: () => void;
}) {
  return (
    <div className="card judgment" id={`judgment-${judgment.agent}`}>
      <div className="card-head">
        <h2><JudgmentTitle judgment={judgment} /></h2>
      </div>
      <div className="card-body">
        <p className="suggestion">{judgment.suggestion}<Tip help={fields.suggestion} /></p>
        <Publish item={judgment} />
        <LocalChange branch={judgment.branch} diff={judgment.diff} />
        <HarnessPrompt text={harnessPrompt({
          passId,
          work,
          contexts,
          agent: judgment.agent,
          verdict: judgment.verdict,
          changeKind: judgment.changeKind,
          suggestion: judgment.suggestion,
          pullRequest: judgment.pullRequest,
          branch: judgment.branch,
          diff: judgment.diff,
          edits: judgment.edits ?? [],
          evidence,
        })} />
        {state === "OPEN" ? null : <DeleteSuggestion passId={passId} agent={judgment.agent} onDeleted={onDeleted} />}
      </div>
    </div>
  );
}

export function HarnessPrompt({ text }: { text: string }) {
  const [copied, setCopied] = useState(false);
  return (
    <section className="harness">
      <div className="harness-head">
        <h3>Harness prompt<Tip help={fields.harness} /></h3>
        <button
          type="button"
          className="button secondary"
          onClick={() => {
            const done = () => {
              setCopied(true);
              window.setTimeout(() => setCopied(false), 1500);
            };
            const fallback = () => {
              const area = document.createElement("textarea");
              area.value = text;
              document.body.appendChild(area);
              area.select();
              const ok = document.execCommand("copy");
              area.remove();
              if (ok) {
                done();
              }
            };
            const clipboard = navigator.clipboard;
            if (clipboard === undefined) {
              fallback();
              return;
            }
            clipboard.writeText(text).then(done, fallback);
          }}
        >
          {copied ? "Copied" : "Copy"}
        </button>
      </div>
      <pre className="prompt">{text}</pre>
    </section>
  );
}

export function Evidence({ turns }: { turns: TurnView[] }) {
  if (turns.length === 0) {
    return <Empty>No learning conversation is stored for this pass. The board and long-term memory are unchanged.</Empty>;
  }
  return (
    <ol className="turns">
      {turns.map((turn) => (
        <li key={turn.sequence}>
          <p className="turn-head">
            <Tip value help={fields.sequence}>{`${turn.sequence}.`}</Tip>
            <Tip value help={kindHelp(turn.kind)} className="badge plain">{turn.kind}</Tip>
            {turn.agent ? <Tip value help={agentHelp(turn.agent)}>{turn.agent}</Tip> : null}
            {turn.model ? <span className="muted"><Tip value help={fields.model}>{turn.model}</Tip></span> : null}
          </p>
          <pre className="code-block">{turn.payload}</pre>
        </li>
      ))}
    </ol>
  );
}

export function DeleteSuggestion({ passId, agent, onDeleted }: { passId: string; agent: string; onDeleted: () => void }) {
  const [error, setError] = useState("");
  return (
    <p className="danger-zone">
      <button
        type="button"
        className="delete"
        onClick={() => {
          const confirmed = window.confirm(
            "Delete this suggestion? If it is the last one on the pass, the conversation stored for learning is removed. The board and long-term memory stay.",
          );
          if (!confirmed) {
            return;
          }
          deleteJson(`/api/admin/improvements/${passId}/${encodeURIComponent(agent)}`).then(onDeleted, (reason: unknown) => {
            setError(reason instanceof Error ? reason.message : "delete failed");
          });
        }}
      >
        Delete suggestion
      </button>
      <Tip help={fields.deleteSuggestion} />
      {error === "" ? null : <span className="error">{` ${error}`}</span>}
    </p>
  );
}
