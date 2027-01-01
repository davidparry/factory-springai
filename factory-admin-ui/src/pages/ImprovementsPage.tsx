import { Link } from "react-router-dom";
import type { Improvement } from "../api";

type Finding = { id: string; title: string; severity: string; status: string; category: string; action: string };
import { changeHelp, fields, stateHelp, verdictHelp } from "../explain";
import { Tip } from "../help";
import { useLoad } from "../load";
import { Publish, RemoteWarnings } from "../parts/Judgment";
import { Links } from "../parts/Links";
import { PageHeader } from "../ui/PageHeader";
import { Empty, ErrorState, Loading } from "../ui/States";
import { StatusBadge } from "../ui/StatusBadge";

export function suggestionPath(item: { passId: string; agent: string }): string {
  return `/improvements/${encodeURIComponent(item.passId)}/${encodeURIComponent(item.agent)}`;
}

export function ImprovementsPage() {
  const { data, error } = useLoad<Improvement[]>("/api/admin/improvements");
  const findings = useLoad<Finding[]>("/api/admin/findings");
  if (data === null && error !== "") {
    return <ErrorState error={error} />;
  }
  if (data === null) {
    return <Loading>Loading improvements.</Loading>;
  }
  return (
    <>
      {error !== "" ? <ErrorState error={error} /> : null}
      <PageHeader
        title="Improvements"
        help={fields.improvements}
        lede="What the improvement judge suggested after each stopped pass. Open a suggestion for its change, the prompt that applies it, and the evidence it read."
        meta={<span>{data.length === 1 ? "1 suggestion" : `${data.length} suggestions`}</span>}
      />
      <RemoteWarnings notes={data.map((item) => item.publishNote)} />
      {findings.data && findings.data.length > 0 ? (
        <div className="suggestions">
          {findings.data.map((finding) => (
            <div className="card suggestion-card" key={finding.id}>
              <div className="card-head">
                <h2 className="judgment-title">{finding.title}<StatusBadge value={finding.severity} /></h2>
                <StatusBadge value={finding.status} />
              </div>
              <div className="card-body"><p className="suggestion">{finding.action}</p></div>
            </div>
          ))}
        </div>
      ) : null}
      {data.length === 0 ? <Empty>No suggestions stored.</Empty> : (
        <div className="suggestions">
          {data.map((item) => (
            <div className="card suggestion-card" key={`${item.passId}-${item.agent}`}>
              <div className="card-head">
                <h2 className="judgment-title">
                  <Link to={suggestionPath(item)}>{item.agent}</Link>
                  <StatusBadge value={item.verdict} help={verdictHelp(item.verdict)} />
                  <Tip value help={changeHelp(item.changeKind)} className="badge plain">{item.changeKind}</Tip>
                </h2>
                <StatusBadge value={item.state} help={stateHelp(item.state)} />
              </div>
              <div className="card-body">
                <p className="suggestion">{item.suggestion}</p>
                {item.pullRequest ? <Publish item={item} /> : null}
                <Links passId={item.passId} work={item.work} contexts={item.contexts} />
              </div>
            </div>
          ))}
        </div>
      )}
    </>
  );
}
