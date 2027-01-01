import { Link } from "react-router-dom";
import type { WorkflowListing } from "../api";
import { fields, nodeHelp, nodeStateHelp, statusHelp } from "../explain";
import { Tip } from "../help";
import { useLoad, livePollMs } from "../load";
import { WorkflowGraph } from "../parts/WorkflowGraph";
import { Card, TableWrap } from "../ui/Card";
import { PageHeader } from "../ui/PageHeader";
import { Empty, ErrorState, Loading } from "../ui/States";
import { StatusBadge, toneOf } from "../ui/StatusBadge";

export function WorkflowsPage() {
  const { data, error } = useLoad<WorkflowListing>("/api/admin/workflows", livePollMs);
  if (data === null && error !== "") {
    return <ErrorState error={error} />;
  }
  if (data === null) {
    return <Loading>Loading the workflows.</Loading>;
  }
  return (
    <>
      {error !== "" ? <ErrorState error={error} /> : null}
      <PageHeader
        title="Workflow"
        help={fields.workflow}
        lede="The workflow every run walks. Open a session to see the node it is on, what its agents are made of, and the memory they are working from."
      />
      <Card
        title="Sessions"
        help={fields.sessions}
        flush
        actions={<span className="muted">{data.workflows.length === 1 ? "1 session" : `${data.workflows.length} sessions`}</span>}
      >
        {data.workflows.length === 0 ? <Empty>No requirement has been posted yet.</Empty> : (
          <TableWrap>
            <table className="stack">
              <thead>
                <tr>
                  <th><Tip value help={fields.sessionId}>Session</Tip></th>
                  <th>Client id</th>
                  <th><Tip value help={fields.status}>Status</Tip></th>
                  <th><Tip value help={fields.workflowGraph}>On</Tip></th>
                  <th><Tip value help={fields.workflowProgress}>Steps done</Tip></th>
                </tr>
              </thead>
              <tbody>
                {data.workflows.map((workflow) => (
                  <tr key={workflow.work}>
                    <td className="mono"><Link to={`/workflow/${encodeURIComponent(workflow.work)}`}>{workflow.work}</Link></td>
                    <td data-label="Client id">{workflow.clientId ?? "none"}</td>
                    <td data-label="Status">
                      <StatusBadge value={workflow.status ?? "running"} help={statusHelp(workflow.status)} />
                    </td>
                    <td data-label="On">
                      <span className="on-node">
                        <Tip value help={nodeHelp(workflow.active)} className="mono">{workflow.active}</Tip>
                        <span className="muted">{" · "}</span>
                        <Tip value help={nodeStateHelp(workflow.activeState)} className={`badge ${toneOf(workflow.activeState)}`}>
                          {workflow.activeState}
                        </Tip>
                      </span>
                    </td>
                    <td data-label="Steps done">
                      <span className="progress">
                        <span className="progress-track" aria-hidden="true">
                          <span
                            className="progress-fill"
                            style={{ width: `${workflow.steps === 0 ? 0 : Math.round((100 * workflow.done) / workflow.steps)}%` }}
                          />
                        </span>
                        {`${workflow.done} of ${workflow.steps}`}
                      </span>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </TableWrap>
        )}
      </Card>
      <Card title="Graph" help={fields.workflowGraph}>
        <WorkflowGraph shape={data.shape} states={new Map()} />
      </Card>
    </>
  );
}
