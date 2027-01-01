import { Link, useParams } from "react-router-dom";
import type { RunDetail, RunSummary } from "../api";

type SecurityRating = { score: number; grade: string; confidence: number; blocked: boolean; checkpoints: number };
import { fields, stateHelp } from "../explain";
import { useLoad } from "../load";
import { Evidence, JudgmentBlock, JudgmentTitle, RemoteWarnings } from "../parts/Judgment";
import { Connections, Links } from "../parts/Links";
import { MemoryView } from "../parts/MemoryView";
import { Card, CodeBlock } from "../ui/Card";
import { KeyValues } from "../ui/KeyValues";
import { PageHeader } from "../ui/PageHeader";
import { Empty, ErrorState, Loading } from "../ui/States";
import { StatusBadge } from "../ui/StatusBadge";
import { SubNav, useTab, type Tab } from "../ui/SubNav";
import { useHashScroll } from "../ui/useHashScroll";
import { RunStatus } from "./RunsPage";

export function RunPage() {
  const id = useParams().id ?? "";
  const { data, error, reload } = useLoad<RunDetail>(`/api/admin/runs/${id}`);
  const runs = useLoad<RunSummary[]>("/api/admin/runs");
  const security = useLoad<SecurityRating>(`/api/admin/runs/${encodeURIComponent(data?.run.work ?? id)}/security`);
  const tabs: Tab[] = [
    { id: "summary", label: "Summary" },
    { id: "memory", label: "Memory" },
    { id: "judgments", label: "Judgments", count: data?.judgments.length },
    { id: "conversation", label: "Conversation", count: data?.turns.length },
  ];
  const tab = useTab(tabs);
  useHashScroll(data !== null, tab);
  if (data === null && error !== "") {
    return <ErrorState error={error} />;
  }
  if (data === null) {
    return <Loading>Loading the run.</Loading>;
  }
  const run = data.run;
  return (
    <>
      {error !== "" ? <ErrorState error={error} /> : null}
      <PageHeader
        title={`Run ${run.id}`}
        help={fields.links}
        meta={
          <>
            <p className="status-line">
              <RunStatus status={run.status} />
              {" · "}
              <StatusBadge value={run.state} help={stateHelp(run.state)} />
            </p>
            <Links work={run.work} contexts={run.memory.sessionContexts} />
          </>
        }
      />
      <SubNav label="Sections of this run" tabs={tabs} current={tab} />
      {tab === "summary" ? (
        <>
          <RemoteWarnings notes={data.judgments.map((judgment) => judgment.publishNote)} />
          <div className="grid">
            <Card title="Facts" flush>
              <KeyValues
                pairs={[
                  { label: "Work", help: fields.work, value: <span className="mono">{run.work}</span> },
                  { label: "Opened", help: fields.opened, value: run.opened },
                  { label: "Session tokens", help: fields.sessionTokens, value: run.memory.tokensSpent ?? "none yet" },
                  { label: "Security rating", help: fields.metrics, value: security.data === null ? "not reviewed" : `${security.data.score} (${security.data.grade})` },
                  { label: "Metrics", help: fields.metrics, value: run.metrics === null ? <span className="muted">—</span> : <CodeBlock>{run.metrics}</CodeBlock> },
                ]}
              />
            </Card>
            <Card title="Judgments" help={fields.judgments}>
              {data.judgments.length === 0 ? <Empty>No suggestions on this pass.</Empty> : (
                <ul className="judgment-list">
                  {data.judgments.map((judgment) => (
                    <li key={judgment.agent}>
                      <JudgmentTitle judgment={judgment} />
                      <Link to={{ search: "?tab=judgments", hash: `#judgment-${judgment.agent}` }}>Read the judgment</Link>
                    </li>
                  ))}
                </ul>
              )}
            </Card>
          </div>
          <Card title="Ids this run shares" help={fields.links} flush>
            {runs.data === null && runs.error !== "" ? <ErrorState error={runs.error} />
              : runs.data === null ? <Loading>Loading runs.</Loading>
              : (
                <>
                  {runs.error !== "" ? <ErrorState error={runs.error} /> : null}
                  <Connections runs={runs.data} only={run.id} />
                </>
              )}
          </Card>
        </>
      ) : null}
      {tab === "memory" ? <MemoryView memory={run.memory} /> : null}
      {tab === "judgments" ? (
        <>
          {data.judgments.length === 0 ? <Empty>No suggestions on this pass.</Empty> : data.judgments.map((judgment) => (
            <JudgmentBlock
              key={judgment.agent}
              passId={run.id}
              work={run.work}
              contexts={run.memory.sessionContexts}
              state={run.state}
              evidence={data.turns}
              judgment={judgment}
              onDeleted={reload}
            />
          ))}
        </>
      ) : null}
      {tab === "conversation" ? (
        <Card title="Conversation stored for learning" help={fields.replayHeading}>
          <Evidence turns={data.turns} />
        </Card>
      ) : null}
    </>
  );
}
