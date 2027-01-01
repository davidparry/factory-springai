import { Link } from "react-router-dom";
import type { Overview } from "../api";
import { backendHelp, componentHelp, fields, meterHelp, stateHelp } from "../explain";
import { Tip } from "../help";
import { useLoad } from "../load";
import { RunConnections } from "../parts/Links";
import { Card } from "../ui/Card";
import { KeyValues } from "../ui/KeyValues";
import { PageHeader } from "../ui/PageHeader";
import { Empty, ErrorState, Loading } from "../ui/States";
import { StatusBadge } from "../ui/StatusBadge";

export function OverviewPage() {
  const { data, error } = useLoad<Overview>("/api/admin/overview");
  if (data === null && error !== "") {
    return <ErrorState error={error} />;
  }
  if (data === null) {
    return <Loading>Loading the factory.</Loading>;
  }
  const counts = Object.entries(data.runsByState);
  const total = counts.reduce((sum, [, count]) => sum + count, 0);
  const max = Math.max(1, ...counts.map(([, count]) => count));
  return (
    <>
      {error !== "" ? <ErrorState error={error} /> : null}
      <PageHeader
        title="Overview"
        help={fields.overview}
        lede="Where the passes stand, the ids that connect them, the store behind each part of the factory, and the meters it records."
      />
      <div className="grid">
        <Card title="Passes by state" help={fields.passes} actions={<span className="muted">{`${total} stored`}</span>}>
          {counts.length === 0 ? <Empty>No pass is stored yet.</Empty> : (
            <div className="bars" aria-label="Passes by state">
              {counts.map(([state, count]) => (
                <div className="bar" key={state}>
                  <div className="bar-label"><StatusBadge value={state} help={stateHelp(state)} /></div>
                  <div className="bar-track">
                    <div className="bar-fill" style={{ width: `${(count / max) * 100}%` }} />
                  </div>
                  <div className="bar-count">{count}</div>
                </div>
              ))}
            </div>
          )}
        </Card>
        <Card title="Backends" help={fields.backends} flush>
          <KeyValues
            pairs={Object.entries(data.backends).map(([component, selected]) => ({
              label: component,
              help: componentHelp(component),
              value: <Tip value help={backendHelp(component, selected)}>{selected === "" ? "none" : selected}</Tip>,
            }))}
          />
        </Card>
      </div>
      <Card title="Run ids" help={fields.links} flush actions={<Link to="/run-ids">All run ids</Link>}>
        <RunConnections />
      </Card>
      <Card title="Meters" help={fields.metersHeading}>
        {data.meters.length === 0 ? <Empty>No meter is recorded yet.</Empty> : (
          <ul className="meters">
            {data.meters.map((meter) => (
              <li key={meter}><Tip value help={meterHelp(meter)}>{meter}</Tip></li>
            ))}
          </ul>
        )}
      </Card>
    </>
  );
}
