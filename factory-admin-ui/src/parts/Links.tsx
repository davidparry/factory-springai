import { Link } from "react-router-dom";
import type { RunLink, RunSummary } from "../api";
import { stateHelp, statusHelp } from "../explain";
import { useLoad } from "../load";
import { TableWrap } from "../ui/Card";
import { Empty, ErrorState, Loading } from "../ui/States";
import { StatusBadge } from "../ui/StatusBadge";

export function RunConnections() {
  const { data, error } = useLoad<RunSummary[]>("/api/admin/runs");
  if (data === null && error !== "") {
    return <ErrorState error={error} />;
  }
  if (data === null) {
    return <Loading>Loading runs.</Loading>;
  }
  return (
    <>
      {error !== "" ? <ErrorState error={error} /> : null}
      <Connections runs={data} />
    </>
  );
}

type Connection = {
  kind: string;
  label: string;
  href: string;
  runs: string[];
};

function connections(runs: RunSummary[]): Connection[] {
  const works = new Map<string, string[]>();
  const contexts = new Map<string, string[]>();
  const propositions = new Map<string, Connection>();
  for (const run of runs) {
    const workRuns = works.get(run.work) ?? [];
    if (!workRuns.includes(run.id)) {
      workRuns.push(run.id);
    }
    works.set(run.work, workRuns);
    for (const id of run.memory.sessionContexts) {
      const contextRuns = contexts.get(id) ?? [];
      if (!contextRuns.includes(run.id)) {
        contextRuns.push(run.id);
      }
      contexts.set(id, contextRuns);
    }
    for (const level of run.memory.longTerm) {
      for (const item of level.propositions) {
        const key = `${item.context}#${item.id}`;
        const found = propositions.get(key);
        if (found) {
          if (!found.runs.includes(run.id)) {
            found.runs.push(run.id);
          }
        } else {
          propositions.set(key, {
            kind: "Proposition",
            label: `${item.id} ${item.context}`,
            href: `/contexts/${encodeURIComponent(item.context)}#p${item.id}`,
            runs: [run.id],
          });
        }
      }
    }
  }
  const rows: Connection[] = [];
  for (const [id, ids] of works) {
    rows.push({ kind: "Work", label: id, href: `/works/${encodeURIComponent(id)}`, runs: ids });
  }
  for (const [id, ids] of contexts) {
    rows.push({ kind: "Context", label: id, href: `/contexts/${encodeURIComponent(id)}`, runs: ids });
  }
  rows.push(...propositions.values());
  return rows;
}

/** Each work, context and proposition id, and the passes that share it. */
export function Connections({ runs, only }: { runs: RunSummary[]; only?: string }) {
  const rows = connections(runs).filter((row) => only === undefined || row.runs.includes(only));
  if (rows.length === 0) {
    return <Empty>No ids connect these runs yet.</Empty>;
  }
  return (
    <TableWrap>
      <table className="connections stack">
        <thead>
          <tr>
            <th>Kind</th>
            <th>Id</th>
            <th>Runs</th>
          </tr>
        </thead>
        <tbody>
          {rows.map((row) => (
            <tr key={`${row.kind}-${row.label}`}>
              <td className="muted nowrap">{row.kind}</td>
              <td className="mono" data-label="Id"><Link to={row.href}>{row.label}</Link></td>
              <td data-label="Runs">
                <span className="links">
                  {row.runs.map((id) => (
                    <Link key={id} to={`/runs/${id}`} title={id}>{`Run ${id}`}</Link>
                  ))}
                </span>
              </td>
            </tr>
          ))}
        </tbody>
      </table>
    </TableWrap>
  );
}

/** The work and the contexts one pass belongs to, as links to their screens. */
export function Links({ passId, work, contexts }: { passId?: string; work: string; contexts: string[] }) {
  return (
    <p className="links">
      {passId === undefined ? null : <Link to={`/runs/${passId}`}>{`Run ${passId}`}</Link>}
      <Link to={`/works/${encodeURIComponent(work)}`}>{`Work ${work}`}</Link>
      {contexts.map((id) => (
        <Link key={id} to={`/contexts/${encodeURIComponent(id)}`}>{`Context ${id}`}</Link>
      ))}
    </p>
  );
}

/** The passes linked to a work or a context, with where each one stands. */
export function RunLinks({ runs }: { runs: RunLink[] }) {
  if (runs.length === 0) {
    return <Empty>No passes are linked here.</Empty>;
  }
  return (
    <ul className="passes">
      {runs.map((run) => (
        <li key={run.id}>
          <Link className="mono" to={`/runs/${run.id}`}>{`Run ${run.id}`}</Link>
          <span className="muted">{run.work}</span>
          <StatusBadge value={run.status ?? "open"} help={statusHelp(run.status)} />
          <StatusBadge value={run.state} help={stateHelp(run.state)} />
        </li>
      ))}
    </ul>
  );
}
