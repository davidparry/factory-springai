import { useState } from "react";
import { Link } from "react-router-dom";
import type { RunSummary } from "../api";
import { fields, stateHelp, statusHelp } from "../explain";
import { Tip } from "../help";
import { useLoad } from "../load";
import { Card, TableWrap } from "../ui/Card";
import { PageHeader } from "../ui/PageHeader";
import { Empty, ErrorState, Loading } from "../ui/States";
import { StatusBadge } from "../ui/StatusBadge";

/** A pass that has not stopped has no status yet, which reads as a dash. */
export function RunStatus({ status }: { status: string | null }) {
  return status === null || status === ""
    ? <Tip value help={statusHelp(status)} className="muted">—</Tip>
    : <StatusBadge value={status} help={statusHelp(status)} />;
}

function passes(count: number): string {
  return count === 1 ? "1 pass" : `${count} passes`;
}

function matches(run: RunSummary, filter: string): boolean {
  const wanted = filter.trim().toLowerCase();
  return wanted === "" || [run.id, run.work, run.status ?? "", run.state].some((value) => value.toLowerCase().includes(wanted));
}

export function RunsPage() {
  const { data, error } = useLoad<RunSummary[]>("/api/admin/runs");
  const [filter, setFilter] = useState("");
  if (data === null && error !== "") {
    return <ErrorState error={error} />;
  }
  if (data === null) {
    return <Loading>Loading runs.</Loading>;
  }
  const shown = data.filter((run) => matches(run, filter));
  return (
    <>
      {error !== "" ? <ErrorState error={error} /> : null}
      <PageHeader
        title="Runs"
        help={fields.runs}
        lede="Every pass the factory stored. Open one for its memory, its judgments and the conversation kept for learning."
        meta={<span>{data.length === shown.length ? passes(data.length) : `${shown.length} of ${passes(data.length)}`}</span>}
      />
      {data.length === 0 ? <Empty>No pass is stored yet.</Empty> : (
        <>
          <div className="toolbar">
            <label htmlFor="run-filter" className="sr-only">Filter passes</label>
            <input
              id="run-filter"
              type="search"
              placeholder="Filter by id, work, status or state"
              value={filter}
              onChange={(event) => setFilter(event.target.value)}
            />
          </div>
          <Card flush>
            <TableWrap>
              <table className="stack">
                <thead>
                  <tr>
                    <th><Tip value help={fields.links}>Run</Tip></th>
                    <th><Tip value help={fields.work}>Work</Tip></th>
                    <th><Tip value help={fields.status}>Status</Tip></th>
                    <th><Tip value help={fields.state}>State</Tip></th>
                    <th><Tip value help={fields.opened}>Opened</Tip></th>
                    <th className="number"><Tip value help={fields.sessionTokens}>Session tokens</Tip></th>
                  </tr>
                </thead>
                <tbody>
                  {shown.map((run) => (
                    <tr key={run.id}>
                      <td className="mono">
                        <Link to={`/runs/${run.id}`} aria-label={`Run ${run.id}`}>{run.id}</Link>
                      </td>
                      <td className="mono" data-label="Work"><Link to={`/works/${encodeURIComponent(run.work)}`}>{run.work}</Link></td>
                      <td data-label="Status"><RunStatus status={run.status} /></td>
                      <td data-label="State"><StatusBadge value={run.state} help={stateHelp(run.state)} /></td>
                      <td className="nowrap muted" data-label="Opened">{run.opened}</td>
                      <td className="number" data-label="Session tokens">{run.memory.tokensSpent ?? "none yet"}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </TableWrap>
            {shown.length === 0 ? <Empty>No pass matches the filter.</Empty> : null}
          </Card>
        </>
      )}
    </>
  );
}
