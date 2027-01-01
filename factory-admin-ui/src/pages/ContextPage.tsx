import { useParams } from "react-router-dom";
import type { ContextView } from "../api";
import { fields } from "../explain";
import { Tip } from "../help";
import { useLoad } from "../load";
import { RunLinks } from "../parts/Links";
import { contextLine, propositionLine } from "../parts/MemoryView";
import { Card } from "../ui/Card";
import { PageHeader } from "../ui/PageHeader";
import { Empty, ErrorState, Loading } from "../ui/States";
import { useHashScroll } from "../ui/useHashScroll";

export function ContextPage() {
  const id = useParams()["*"] ?? "";
  const { data, error } = useLoad<ContextView>(`/api/admin/contexts/${encodeURIComponent(id)}`);
  useHashScroll(data !== null);
  if (data === null && error !== "") {
    return <ErrorState error={error} />;
  }
  if (data === null) {
    return <Loading>Loading the context.</Loading>;
  }
  return (
    <>
      {error !== "" ? <ErrorState error={error} /> : null}
      <PageHeader
        title={data.id}
        help={fields.contextMemory}
        lede="Memory that outlives one board, the long-term propositions for it, and the passes whose session includes it."
        meta={<p><Tip value help={fields.contextVersion}>Version</Tip>{`: ${data.version ?? "not stored"}`}</p>}
      />
      <Card title="Passes linked here" help={fields.links}>
        <RunLinks runs={data.runs} />
      </Card>
      <div className="grid">
        <Card title="Entries" help={fields.contextMemory}>
          {data.entries.length === 0 ? <Empty>No entries stored.</Empty> : data.entries.map((entry, index) => (
            <pre key={`${entry.slice}-${index}`}>{contextLine(entry)}</pre>
          ))}
        </Card>
        <Card title="Long-term" help={fields.longTerm}>
          {data.longTerm.length === 0 ? <Empty>No long-term propositions.</Empty> : data.longTerm.map((level) => (
            <section className="slice" key={level.level}>
              <h3>Level {level.level}</h3>
              {level.propositions.map((item) => (
                <pre key={item.id} id={`p${item.id}`}>
                  {`#${item.id} ${propositionLine(item)}`}
                </pre>
              ))}
            </section>
          ))}
        </Card>
      </div>
    </>
  );
}
