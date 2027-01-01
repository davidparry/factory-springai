import { useState } from "react";
import { Link } from "react-router-dom";
import type { FactoryEvent } from "../api";
import { eventHelp, fields } from "../explain";
import { Tip } from "../help";
import { useLoad } from "../load";
import { Card, TableWrap } from "../ui/Card";
import { PageHeader } from "../ui/PageHeader";
import { Empty, ErrorState, Loading } from "../ui/States";

function matches(event: FactoryEvent, filter: string): boolean {
  const wanted = filter.trim().toLowerCase();
  return wanted === "" || [event.passId, event.work, event.detail].some((value) => value.toLowerCase().includes(wanted));
}

export function EventsPage() {
  const { data, error } = useLoad<FactoryEvent[]>("/api/admin/events");
  const [filter, setFilter] = useState("");
  if (data === null && error !== "") {
    return <ErrorState error={error} />;
  }
  if (data === null) {
    return <Loading>Loading events.</Loading>;
  }
  const shown = data.filter((event) => matches(event, filter));
  return (
    <>
      {error !== "" ? <ErrorState error={error} /> : null}
      <PageHeader
        title="Events"
        help={fields.events}
        lede="What happened to each finished pass, in order: its dossier stored, its judgment written, then a pull request or the instructions. Open the run or the work an event names."
        meta={<span>{data.length === shown.length ? `${data.length} events` : `${shown.length} of ${data.length} events`}</span>}
      />
      {data.length === 0 ? <Empty>No event is stored yet.</Empty> : (
        <>
          <div className="toolbar">
            <label htmlFor="event-filter" className="sr-only">Filter events</label>
            <input
              id="event-filter"
              type="search"
              placeholder="Filter by run, work or detail"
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
                    <th className="number"><Tip value help={fields.sequence}>Sequence</Tip></th>
                    <th><Tip value help={fields.detail}>Detail</Tip></th>
                  </tr>
                </thead>
                <tbody>
                  {shown.map((event) => (
                    <tr key={`${event.passId}-${event.sequence}`}>
                      <td className="mono"><Link to={`/runs/${event.passId}`}>{event.passId}</Link></td>
                      <td className="mono" data-label="Work">
                        <Link to={`/works/${encodeURIComponent(event.work)}`}>{event.work}</Link>
                      </td>
                      <td className="number" data-label="Sequence">{event.sequence}</td>
                      <td data-label="Detail"><Tip value help={eventHelp(event.detail)}>{event.detail}</Tip></td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </TableWrap>
            {shown.length === 0 ? <Empty>No event matches the filter.</Empty> : null}
          </Card>
        </>
      )}
    </>
  );
}
