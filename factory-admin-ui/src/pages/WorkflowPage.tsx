import { Fragment, useState } from "react";
import { Link, useParams } from "react-router-dom";
import type { HumanRequestView, Workflow, WorkflowAttempt, WorkflowDeliveryFinding, WorkflowListing, WorkflowNodeState, WorkflowReviewRound, WorkView } from "../api";
import { fields, nodeHelp, nodeStateHelp, statusHelp } from "../explain";
import { Tip } from "../help";
import { useLoad, livePollMs } from "../load";
import { AgentCard } from "../parts/AgentPack";
import { requestsPath, HumanRequests, RequestArticle, AWAIT_PERSON } from "../parts/HumanRequests";
import { RunLinks } from "../parts/Links";
import { MemoryView } from "../parts/MemoryView";
import { WorkflowGraph } from "../parts/WorkflowGraph";
import { Card, TableWrap } from "../ui/Card";
import { KeyValues } from "../ui/KeyValues";
import { PageHeader } from "../ui/PageHeader";
import { Empty, ErrorState, Loading } from "../ui/States";
import { StatusBadge, toneOf } from "../ui/StatusBadge";
import { SubNav, useTab, type Tab } from "../ui/SubNav";

const tabs: Tab[] = [
  { id: "run", label: "Run" },
  { id: "requests", label: "Requests for a person" },
  { id: "memory", label: "Memory" },
];

const deliveryReviews = new Set(["development.validate", "architecture.delivery-review"]);

export function WorkflowPage() {
  const work = useParams()["*"] ?? "";
  const { data, error } = useLoad<Workflow>(`/api/admin/workflows/${encodeURIComponent(work)}`, livePollMs);
  const shape = useLoad<WorkflowListing>("/api/admin/workflows", 0);
  const [picked, setPicked] = useState("");
  const tab = useTab(tabs);
  if ((data === null && error !== "") || (shape.data === null && shape.error !== "")) {
    return <ErrorState error={error !== "" ? error : shape.error} />;
  }
  if (data === null || shape.data === null) {
    return <Loading>Loading the session.</Loading>;
  }
  const states = new Map(data.nodes.map((node) => [node.id, node.state]));
  const selected = picked === "" ? data.active : picked;
  const node = data.nodes.find((item) => item.id === selected) ?? null;
  return (
    <>
      {error !== "" ? <ErrorState error={error} /> : null}
      {shape.error !== "" ? <ErrorState error={shape.error} /> : null}
      <PageHeader
        title={data.clientId ?? data.work}
        help={fields.workflow}
        lede="The node this run is on and what the agent there is made of, the requests it put to a person, and the memory behind it."
        meta={<StatusBadge value={data.status ?? "running"} help={statusHelp(data.status)} />}
      />
      <SubNav label="Sections of this session" tabs={tabs} current={tab} />
      {tab === "run" ? (
        <>
          {data.active === AWAIT_PERSON && selected !== AWAIT_PERSON ? (
            <p className="notice" role="status">
              {"The run is waiting for a person. "}
              <button type="button" onClick={() => setPicked(AWAIT_PERSON)}>Open the request</button>
            </p>
          ) : null}
          <Card title="Graph" help={fields.workflowGraph}>
            <WorkflowGraph shape={shape.data.shape} states={states} active={data.active} selected={selected} onPick={setPicked} />
          </Card>
          <div className="session-grid">
            <Card title="Facts" flush>
              <WorkflowFacts workflow={data} />
            </Card>
            {node === null ? null : node.id === AWAIT_PERSON
              ? <PersonPanel workflow={data} node={node} active={data.active === node.id} />
              : <NodePanel node={node} active={data.active === node.id} />}
          </div>
        </>
      ) : null}
      {tab === "requests" ? <HumanRequests work={data.work} answerable={false} /> : null}
      {tab === "memory" ? <WorkflowMemory work={data.work} /> : null}
    </>
  );
}

/** The node's id and state, and whether the run is on it. A node not reached yet reads as neither good nor bad. */
function NodeTitle({ node, active }: { node: WorkflowNodeState; active: boolean }) {
  return (
    <h2>
      <Tip value help={nodeHelp(node.id)} className="mono">{node.id}</Tip>
      <span className="muted">{" · "}</span>
      <Tip value help={nodeStateHelp(node.state)} className={`badge ${node.state === "pending" ? "plain" : toneOf(node.state)}`}>
        {node.state}
      </Tip>
      {active ? <span className="here">{" · the run is here"}</span> : null}
    </h2>
  );
}

/**
 * The node a run waits on for a person: each open request with why its step stopped, what that
 * step tried, the earlier answers sent back to it, and the form that sends the run on.
 */
function PersonPanel({ workflow, node, active }: { workflow: Workflow; node: WorkflowNodeState; active: boolean }) {
  const { data, error, reload } = useLoad<HumanRequestView[]>(requestsPath(workflow.work), livePollMs);
  const open = (data ?? []).filter((request) => request.status === "open");
  return (
    <section className="card node-panel" aria-label={`Node ${node.id}`}>
      <div className="card-head">
        <NodeTitle node={node} active={active} />
      </div>
      <div className="card-body">
        {error !== "" ? <ErrorState error={error} /> : null}
        {error === "" && data === null ? <Loading>Loading the requests for a person.</Loading> : null}
        {data !== null && open.length === 0 ? <Empty>No request is waiting for a person on this work.</Empty> : null}
        {open.map((request) => {
          const earlier = (data ?? []).filter((item) => item.agent === request.agent && item.status !== "open");
          const step = workflow.nodes.find((item) => item.id === request.agent);
          return (
            <RequestArticle key={request.id} work={workflow.work} request={request} onAnswered={reload} answerable>
              <h4>{`What ${request.agent} tried`}<Tip help={fields.attempts} /></h4>
              <AttemptsTable attempts={step?.attempts ?? []} />
              <ReviewRounds rounds={step?.rounds ?? []} level={4} delivery={deliveryReviews.has(request.agent)} />
              {earlier.length === 0 ? null : (
                <>
                  <h4>Earlier answers on this step<Tip help={fields.earlierAnswers} /></h4>
                  {earlier.map((item) => (
                    <RequestArticle key={item.id} work={workflow.work} request={item} onAnswered={reload} answerable={false} />
                  ))}
                </>
              )}
            </RequestArticle>
          );
        })}
      </div>
    </section>
  );
}

function WorkflowFacts({ workflow }: { workflow: Workflow }) {
  return (
    <KeyValues
      pairs={[
        {
          label: "On",
          help: fields.workflowGraph,
          value: (
            <span className="on-node">
              <Tip value help={nodeHelp(workflow.active)} className="mono">{workflow.active}</Tip>
              <span className="muted">{" · "}</span>
              <Tip value help={nodeStateHelp(workflow.activeState)} className={`badge ${toneOf(workflow.activeState)}`}>
                {workflow.activeState}
              </Tip>
              {workflow.activeReason === "" ? null : <span className="muted">{` · ${workflow.activeReason}`}</span>}
            </span>
          ),
        },
        {
          label: "Status",
          help: fields.status,
          value: (
            <>
              <StatusBadge value={workflow.status ?? "running"} help={statusHelp(workflow.status)} />
              {workflow.reason === null || workflow.reason === "" ? "" : ` · ${workflow.reason}`}
            </>
          ),
        },
        {
          label: "Work",
          help: fields.work,
          value: (
            <span className="links">
              <Link to={`/works/${encodeURIComponent(workflow.work)}`} title={workflow.work}>{workflow.work}</Link>
            </span>
          ),
        },
        { label: "Session tokens", help: fields.sessionTokens, value: workflow.tokensSpent },
        { label: "Steps started", help: fields.workflowProgress, value: workflow.stepsRun },
        { label: "Checkpoints", help: fields.workflowCheckpoints, value: workflow.checkpoints },
        {
          label: "Contexts",
          help: fields.contextMemory,
          value: workflow.contexts.length === 0 ? "none" : (
            <span className="links">
              {workflow.contexts.map((context) => (
                <Link key={context} to={`/contexts/${encodeURIComponent(context)}`}>{context}</Link>
              ))}
            </span>
          ),
        },
      ]}
    />
  );
}

function money(value: number): string {
  return new Intl.NumberFormat("en-US", { style: "currency", currency: "USD", maximumFractionDigits: 4 })
    .format(value);
}

function NodePanel({ node, active }: { node: WorkflowNodeState; active: boolean }) {
  return (
    <section className="card node-panel" aria-label={`Node ${node.id}`}>
      <div className="card-head">
        <NodeTitle node={node} active={active} />
      </div>
      <div className="card-body">
        {node.id === "build.check"
          ? <p>{nodeHelp(node.id).text} No model runs on this step.</p>
          : <AgentCard id={node.id} />}
        <ReviewRounds rounds={node.rounds ?? []} level={3} delivery={deliveryReviews.has(node.id)} />
        <h3>Attempts<Tip help={fields.attempts} /></h3>
        <AttemptsTable attempts={node.attempts} />
        {node.attempts.filter((attempt) => attempt.routing.length > 0).map((attempt) => (
          <p className="muted" key={`${attempt.step}-${attempt.number}-routing`}>
            {`${attempt.step}, try ${attempt.number}, chose its model: ${attempt.routing.join(", ")}`}
          </p>
        ))}
      </div>
    </section>
  );
}

/** Each round of a review, oldest first: its verdict, where it sent the run, and what it found. */
function ReviewRounds({ rounds, level, delivery }: { rounds: WorkflowReviewRound[]; level: 3 | 4; delivery: boolean }) {
  if (rounds.length === 0) {
    return null;
  }
  const heading = <>Review rounds<Tip help={fields.reviewRounds} /></>;
  return (
    <section className="rounds" aria-label="Review rounds">
      {level === 3 ? <h3>{heading}</h3> : <h4>{heading}</h4>}
      {rounds.map((round) => (
        <Fragment key={round.round}>
          <p className="round-line">{roundLine(round, delivery)}</p>
          {delivery ? <DeliveryFindings round={round.round} findings={round.deliveryFindings ?? []} />
            : round.findings.length === 0 ? null : (
            <TableWrap>
              <table aria-label={`Round ${round.round} findings`}>
                <thead>
                  <tr>
                    <th>Target</th>
                    <th>Ref</th>
                    <th>Requirement</th>
                    <th>Kind</th>
                    <th>Problem</th>
                    <th>Change</th>
                  </tr>
                </thead>
                <tbody>
                  {round.findings.map((finding, index) => (
                    <tr key={`${round.round}-${index}`}>
                      <td>{finding.target}</td>
                      <td className="mono">{finding.ref}</td>
                      <td className="mono">{finding.requirementId}</td>
                      <td>{finding.kind}</td>
                      <td>{finding.problem}</td>
                      <td>{finding.change}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </TableWrap>
          )}
        </Fragment>
      ))}
    </section>
  );
}

function DeliveryFindings({ round, findings }: { round: number; findings: WorkflowDeliveryFinding[] }) {
  if (findings.length === 0) {
    return null;
  }
  return (
    <TableWrap>
      <table aria-label={`Round ${round} findings`}>
        <thead>
          <tr>
            <th>Repository</th>
            <th>Requirement</th>
            <th>Changed path</th>
            <th>Test</th>
            <th>Explanation</th>
          </tr>
        </thead>
        <tbody>
          {findings.map((finding, index) => (
            <tr key={index}>
              <td>{finding.repository}</td>
              <td className="mono">{finding.requirementId}</td>
              <td className="mono">{finding.path}</td>
              <td className="mono">{finding.test}</td>
              <td>{finding.explanation}</td>
            </tr>
          ))}
        </tbody>
      </table>
    </TableWrap>
  );
}

function roundLine(round: WorkflowReviewRound, delivery: boolean): string {
  const where = round.sentTo !== "" ? ` · sent back to ${round.sentTo}`
    : round.last ? (delivery ? " · delivery rounds spent" : " · asked a person") : "";
  return `Round ${round.round} · ${round.verdict}${where}`;
}

/** Every attempt at a step, oldest first, with what a failed one said under its code. */
function AttemptsTable({ attempts }: { attempts: WorkflowAttempt[] }) {
  if (attempts.length === 0) {
    return <Empty>No attempt has been recorded on this node.</Empty>;
  }
  return (
    <TableWrap>
      <table className="attempts">
        <thead>
          <tr>
            <th>Step</th>
            <th>Result</th>
            <th>Model</th>
            <th>Calls</th>
            <th>Tokens</th>
            <th className="number">Cost</th>
            <th>Failure</th>
          </tr>
        </thead>
        <tbody>
          {attempts.map((attempt) => (
            <tr key={`${attempt.step}-${attempt.number}`}>
              <td className="mono">{`${attempt.step}, try ${attempt.number}`}</td>
              <td><StatusBadge value={attempt.result} /></td>
              <td className="mono">{attempt.model ?? "none"}</td>
              <td>{`${attempt.modelCalls}${attempt.repairs === 0 ? "" : `, ${attempt.repairs} repaired`}`}</td>
              <td>{`${attempt.promptTokens} in, ${attempt.completionTokens} out`}</td>
              <td className="number">{money(attempt.costUsd)}</td>
              <td>
                {attempt.failureKind === null || attempt.failureKind === "" ? "none" : `${attempt.failureKind}: ${attempt.reason ?? ""}`}
                {attempt.detail === null || attempt.detail === "" ? null : <span className="why">{attempt.detail}</span>}
              </td>
            </tr>
          ))}
        </tbody>
      </table>
    </TableWrap>
  );
}

function WorkflowMemory({ work }: { work: string }) {
  const { data, error } = useLoad<WorkView>(`/api/admin/works/${encodeURIComponent(work)}`, livePollMs);
  if (data === null && error !== "") {
    return <ErrorState error={error} />;
  }
  if (data === null) {
    return <Loading>Loading the memory.</Loading>;
  }
  return (
    <>
      {error !== "" ? <ErrorState error={error} /> : null}
      <h2 className="section-title first">Memory</h2>
      <p className="page-lede">What this work's agents can read: the board they share now, the contexts that outlive it, and the long-term propositions drawn from both.</p>
      <Card title="Passes linked here" help={fields.links}>
        <RunLinks runs={data.runs} />
      </Card>
      <MemoryView memory={data.memory} />
    </>
  );
}
