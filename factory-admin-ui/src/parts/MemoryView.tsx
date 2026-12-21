import { useState } from "react";
import { Link } from "react-router-dom";
import type { ContextEntry, MemoryAreas, MemoryScope, PropositionItem } from "../api";
import { fields } from "../explain";
import { Tip } from "../help";
import { Empty } from "../ui/States";

export function contextLine(entry: ContextEntry) {
  return `${entry.slice} · ${entry.producer}${entry.origin === null ? "" : ` · from ${entry.origin}`}\n${entry.payload}`;
}

export function propositionLine(item: PropositionItem) {
  return `${item.subject} · ${item.type} · ${item.authority} · ${item.status}\n${item.text}`;
}

function scopeLine(scope: MemoryScope) {
  return [scope.tenant, scope.factory, scope.project, scope.repository].filter((part) => part !== null).join(" / ");
}

type Area = "board" | "context" | "long-term";

const areaHelp = { board: fields.board, context: fields.contextMemory, "long-term": fields.longTerm };

/** The facts of a session's memory, then one area of it at a time: the board, the contexts, or the long-term propositions. */
export function MemoryView({ memory }: { memory: MemoryAreas }) {
  const [area, setArea] = useState<Area>("board");
  const propositions = memory.longTerm.reduce((sum, level) => sum + level.propositions.length, 0);
  const areas: { id: Area; label: string; count: number }[] = [
    { id: "board", label: "Board", count: memory.board.length },
    { id: "context", label: "Context", count: memory.contexts.length },
    { id: "long-term", label: "Long-term", count: propositions },
  ];
  return (
    <div className="memory">
      <div className="facts">
        <p><Tip value help={fields.sessionTokens}>Session tokens</Tip>{`: ${memory.tokensSpent ?? "none yet"}`}</p>
        <p><Tip value help={fields.memoryScope}>Scope</Tip>{`: ${scopeLine(memory.scope)}`}</p>
        <p>
          <Tip value help={fields.sessionGeneration}>Session generation</Tip>
          {`: ${memory.sessionGeneration ?? "no projection yet"}`}
        </p>
      </div>
      <div className="memory-switch">
        <div className="segmented" role="group" aria-label="Memory area">
          {areas.map((each) => (
            <button key={each.id} type="button" aria-pressed={area === each.id} onClick={() => setArea(each.id)}>
              {each.label} <span className="count">{each.count}</span>
            </button>
          ))}
        </div>
        <Tip help={areaHelp[area]} />
      </div>
      {area === "board" ? <Board memory={memory} /> : area === "context" ? <Contexts memory={memory} /> : <LongTerm memory={memory} />}
    </div>
  );
}

function Board({ memory }: { memory: MemoryAreas }) {
  if (memory.board.length === 0) {
    return <Empty>No board entries.</Empty>;
  }
  const slices = new Map<string, MemoryAreas["board"]>();
  for (const entry of memory.board) {
    const list = slices.get(entry.slice) ?? [];
    list.push(entry);
    slices.set(entry.slice, list);
  }
  return (
    <>
      {[...slices].map(([slice, entries]) => (
        <section className="slice" key={slice}>
          <h3>{slice}</h3>
          {entries.map((entry) => (
            <pre key={entry.sequence} className={entry.hidden ? "hidden" : undefined}>
              {`${entry.sequence}. ${entry.producer}${entry.hidden ? " hidden" : ""}\n${entry.payload}`}
            </pre>
          ))}
        </section>
      ))}
    </>
  );
}

function Contexts({ memory }: { memory: MemoryAreas }) {
  if (memory.contexts.length === 0) {
    return <Empty>No memory context on this session.</Empty>;
  }
  return (
    <>
      {memory.contexts.map((context) => (
        <section className="slice" key={context.id}>
          <h3><Link to={`/contexts/${encodeURIComponent(context.id)}`}>{context.id}</Link></h3>
          {context.entries.length === 0 ? <Empty>Empty.</Empty> : context.entries.map((entry, index) => (
            <pre key={`${context.id}-${index}`}>{contextLine(entry)}</pre>
          ))}
        </section>
      ))}
    </>
  );
}

function LongTerm({ memory }: { memory: MemoryAreas }) {
  if (memory.longTerm.length === 0) {
    return <Empty>No long-term propositions.</Empty>;
  }
  return (
    <>
      {memory.longTerm.map((level) => (
        <section className="slice" key={level.level}>
          <h3>Level {level.level}</h3>
          {level.propositions.map((item) => (
            <pre key={item.id} id={`p${item.id}`}>
              <Link to={`/contexts/${encodeURIComponent(item.context)}#p${item.id}`}>{`#${item.id}`}</Link>
              {` ${propositionLine(item)}`}
            </pre>
          ))}
        </section>
      ))}
    </>
  );
}
