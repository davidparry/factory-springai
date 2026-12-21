import { createContext, createElement, Fragment, useContext, useEffect, useRef, useState, type FormEvent, type KeyboardEvent, type ReactNode } from "react";
import { Link, Route, Routes, useParams } from "react-router-dom";
import { deleteJson, getJson, postAnswer, postJson, postJsonBody, saveToken, token, type AgentDirectory, type AgentView, type ContextEntry, type ContextView, type HumanRequestView, type Improvement, type McpServerView, type MemoryAreas, type MemoryScope, type NewLink, type Overview, type PrometheusSeries, type PrometheusView, type PropositionItem, type RunDetail, type RunLink, type RunSummary, type SessionSummary, type SessionView, type TurnView, type Workflow, type WorkflowAttempt, type WorkflowEdge, type WorkflowListing, type WorkflowNode, type WorkflowNodeState, type WorkflowReviewRound, type WorkflowShape, type WorkView, type FactoryEvent } from "./api";
import { agentHelp, backendHelp, changeHelp, componentHelp, deliveryHelp, eventHelp, fields, kindHelp, meterHelp, nodeHelp, nodeStateHelp, requestStatusHelp, stateHelp, statusHelp, verdictHelp } from "./explain";
import { harnessPrompt } from "./harness";
import { ChapterPage, Tip } from "./help";

const TokenContext = createContext("");

export function App() {
  const [bearer, setBearer] = useState(token());
  return (
    <TokenContext.Provider value={bearer}>
      <header>
        <strong>Factory</strong>
        <Tip help={fields.overview}><Link to="/">Overview</Link></Tip>
        <Tip help={fields.runs}><Link to="/runs">Runs</Link></Tip>
        <Tip help={fields.workflow}><Link to="/workflow">Workflow</Link></Tip>
        <Tip help={fields.client}><Link to="/client">Requirements</Link></Tip>
        <Tip help={fields.improvements}><Link to="/improvements">Improvements</Link></Tip>
        <Tip help={fields.events}><Link to="/events">Events</Link></Tip>
        <Tip help={fields.prometheus}><Link to="/prometheus">Prometheus</Link></Tip>
        <Tip help={fields.token}>
          <input
            aria-label="Admin token"
            placeholder="Admin token"
            value={bearer}
            onChange={(event) => {
              saveToken(event.target.value);
              setBearer(event.target.value);
            }}
          />
        </Tip>
      </header>
      <main>
        <Routes>
          <Route path="/" element={<OverviewPage />} />
          <Route path="/runs" element={<RunsPage />} />
          <Route path="/workflow" element={<WorkflowsPage />} />
          <Route path="/workflow/*" element={<WorkflowPage />} />
          <Route path="/client" element={<ClientPage />} />
          <Route path="/runs/:id" element={<RunPage />} />
          <Route path="/works/*" element={<WorkPage />} />
          <Route path="/contexts/*" element={<ContextPage />} />
          <Route path="/improvements" element={<ImprovementsPage />} />
          <Route path="/events" element={<EventsPage />} />
          <Route path="/prometheus" element={<PrometheusPage />} />
          <Route path="/chapters/*" element={<ChapterPage />} />
        </Routes>
      </main>
    </TokenContext.Provider>
  );
}

function useLoad<T>(path: string, refreshMs = 0): { data: T | null; error: string; reload: () => void } {
  const [data, setData] = useState<T | null>(null);
  const [error, setError] = useState("");
  const [tick, setTick] = useState(0);
  const bearer = useContext(TokenContext);
  useEffect(() => {
    let live = true;
    setError("");
    getJson<T>(path).then(
      (value) => {
        if (live) {
          setData(value);
          setError("");
        }
      },
      (reason: unknown) => {
        if (live) {
          setData(null);
          setError(reason instanceof Error ? reason.message : "request failed");
        }
      },
    );
    return () => {
      live = false;
    };
  }, [path, bearer, tick]);
  useEffect(() => {
    if (refreshMs <= 0) {
      return;
    }
    const id = window.setInterval(() => setTick((value) => value + 1), refreshMs);
    return () => window.clearInterval(id);
  }, [refreshMs]);
  return { data, error, reload: () => setTick((value) => value + 1) };
}

function OverviewPage() {
  const { data, error } = useLoad<Overview>("/api/admin/overview");
  if (error !== "") {
    return <p className="error">{error}</p>;
  }
  if (data === null) {
    return <p>Loading the factory.</p>;
  }
  const counts = Object.entries(data.runsByState);
  const max = Math.max(1, ...counts.map(([, count]) => count));
  return (
    <>
      <h1><Tip help={fields.overview}>Overview</Tip></h1>
      <h2><Tip help={fields.links}>Run ids</Tip></h2>
      <RunConnections />
      <div className="bars" aria-label="Passes by state">
        {counts.map(([state, count]) => (
          <div className="bar" key={state}>
            <div className="bar-label"><Tip help={stateHelp(state)}>{state}</Tip></div>
            <div className="bar-track">
              <div className="bar-fill" style={{ width: `${(count / max) * 100}%` }} />
            </div>
            <div className="bar-count"><Tip help={stateHelp(state)}>{count}</Tip></div>
          </div>
        ))}
      </div>
      <h2><Tip help={fields.backends}>Backends</Tip></h2>
      <table className="pairs">
        <tbody>
          {Object.entries(data.backends).map(([component, selected]) => (
            <tr key={component}>
              <th><Tip help={componentHelp(component)}>{component}</Tip></th>
              <td><Tip help={backendHelp(component, selected)}>{selected === "" ? "none" : selected}</Tip></td>
            </tr>
          ))}
        </tbody>
      </table>
      <h2><Tip help={fields.metersHeading}>Meters</Tip></h2>
      <ul className="meters">
        {data.meters.map((meter) => (
          <li key={meter}><Tip help={meterHelp(meter)}>{meter}</Tip></li>
        ))}
      </ul>
    </>
  );
}

function RunsPage() {
  const { data, error } = useLoad<RunSummary[]>("/api/admin/runs");
  if (error !== "") {
    return <p className="error">{error}</p>;
  }
  if (data === null) {
    return <p>Loading runs.</p>;
  }
  return (
    <>
      <h1><Tip help={fields.runs}>Runs</Tip></h1>
      <Connections runs={data} />
      <table>
        <thead>
          <tr>
            <th><Tip help={fields.links}>Run</Tip></th>
            <th><Tip help={fields.work}>Work</Tip></th>
            <th><Tip help={fields.status}>Status</Tip></th>
            <th><Tip help={fields.state}>State</Tip></th>
            <th><Tip help={fields.opened}>Opened</Tip></th>
            <th><Tip help={fields.sessionTokens}>Session tokens</Tip></th>
          </tr>
        </thead>
        <tbody>
          {data.map((run) => (
            <tr key={run.id}>
              <td><Tip help={fields.links}><Link to={`/runs/${run.id}`}>{run.id}</Link></Tip></td>
              <td>
                <Tip help={fields.work}><Link to={`/works/${encodeURIComponent(run.work)}`}>{run.work}</Link></Tip>
              </td>
              <td><Tip help={statusHelp(run.status)}>{run.status}</Tip></td>
              <td><Tip help={stateHelp(run.state)}>{run.state}</Tip></td>
              <td><Tip help={fields.opened}>{run.opened}</Tip></td>
              <td><Tip help={fields.sessionTokens}>{run.memory.tokensSpent ?? "none yet"}</Tip></td>
            </tr>
          ))}
        </tbody>
      </table>
      {data.map((run) => (
        <article className="run" key={run.id}>
          <h2>
            <Tip help={fields.links}><Link to={`/runs/${run.id}`}>{`Run ${run.id}`}</Link></Tip>
          </h2>
          <Links passId={run.id} work={run.work} contexts={run.memory.sessionContexts} />
          <MemoryView memory={run.memory} />
        </article>
      ))}
    </>
  );
}

function RunPage() {
  const id = window.location.pathname.split("/").pop() ?? "";
  const { data, error, reload } = useLoad<RunDetail>(`/api/admin/runs/${id}`);
  const runs = useLoad<RunSummary[]>("/api/admin/runs");
  if (error !== "") {
    return <p className="error">{error}</p>;
  }
  if (data === null) {
    return <p>Loading the run.</p>;
  }
  return (
    <>
      <h1><Tip help={fields.links}>{`Run ${data.run.id}`}</Tip></h1>
      <Links passId={data.run.id} work={data.run.work} contexts={data.run.memory.sessionContexts} />
      {runs.data === null ? null : <Connections runs={runs.data} only={data.run.id} />}
      <p>
        <Tip help={statusHelp(data.run.status)}>{data.run.status}</Tip>
        {" · "}
        <Tip help={stateHelp(data.run.state)}>{data.run.state}</Tip>
      </p>
      <RemoteWarnings notes={data.judgments.map((judgment) => judgment.publishNote)} />
      <p><Tip help={fields.metrics}>{data.run.metrics}</Tip></p>
      <MemoryView memory={data.run.memory} />
      <h2><Tip help={fields.judgments}>Judgments</Tip></h2>
      {data.judgments.length === 0 ? <p>No suggestions on this pass.</p> : data.judgments.map((judgment) => (
        <JudgmentBlock
          key={judgment.agent}
          passId={data.run.id}
          work={data.run.work}
          contexts={data.run.memory.sessionContexts}
          state={data.run.state}
          evidence={data.turns}
          judgment={judgment}
          onDeleted={reload}
        />
      ))}
      <h2><Tip help={fields.replayHeading}>Conversation stored for learning</Tip></h2>
      <Evidence turns={data.turns} />
    </>
  );
}

function ImprovementsPage() {
  const { data, error, reload } = useLoad<Improvement[]>("/api/admin/improvements");
  if (error !== "") {
    return <p className="error">{error}</p>;
  }
  if (data === null) {
    return <p>Loading improvements.</p>;
  }
  return (
    <>
      <h1><Tip help={fields.improvements}>Improvements</Tip></h1>
      <RemoteWarnings notes={data.map((item) => item.publishNote)} />
      {data.length === 0 ? <p>No suggestions stored.</p> : data.map((item) => (
        <article className="run" key={`${item.passId}-${item.agent}`}>
          <h2>
            <Tip help={agentHelp(item.agent)}>{item.agent}</Tip>
            {": "}
            <Tip help={verdictHelp(item.verdict)}>{item.verdict}</Tip>
            {" ("}
            <Tip help={changeHelp(item.changeKind)}>{item.changeKind}</Tip>
            {")"}
          </h2>
          <Links passId={item.passId} work={item.work} contexts={item.contexts} />
          <p><Tip help={fields.suggestion}>{item.suggestion}</Tip></p>
          <HarnessPrompt text={harnessPrompt(item)} />
          <Publish item={item} />
          <LocalChange branch={item.branch} diff={item.diff} />
          {item.edits.length === 0 ? null : item.edits.map((edit) => (
            <section key={edit.path}>
              <h3>{edit.path}</h3>
              <pre>{edit.content}</pre>
            </section>
          ))}
          <h3><Tip help={fields.evidence}>Evidence</Tip></h3>
          <Evidence turns={item.evidence} />
          {item.state === "OPEN" ? null : (
            <DeleteSuggestion passId={item.passId} agent={item.agent} onDeleted={reload} />
          )}
        </article>
      ))}
    </>
  );
}

function EventsPage() {
  const { data, error } = useLoad<FactoryEvent[]>("/api/admin/events");
  if (error !== "") {
    return <p className="error">{error}</p>;
  }
  if (data === null) {
    return <p>Loading events.</p>;
  }
  return (
    <>
      <h1><Tip help={fields.events}>Events</Tip></h1>
      <table>
        <thead>
          <tr>
            <th><Tip help={fields.links}>Run</Tip></th>
            <th><Tip help={fields.work}>Work</Tip></th>
            <th><Tip help={fields.sequence}>Sequence</Tip></th>
            <th><Tip help={fields.detail}>Detail</Tip></th>
          </tr>
        </thead>
        <tbody>
          {data.map((event) => (
            <tr key={`${event.passId}-${event.sequence}`}>
              <td>
                <Tip help={fields.links}><Link to={`/runs/${event.passId}`}>{event.passId}</Link></Tip>
              </td>
              <td>
                <Tip help={fields.work}><Link to={`/works/${encodeURIComponent(event.work)}`}>{event.work}</Link></Tip>
              </td>
              <td><Tip help={fields.sequence}>{event.sequence}</Tip></td>
              <td><Tip help={eventHelp(event.detail)}>{event.detail}</Tip></td>
            </tr>
          ))}
        </tbody>
      </table>
    </>
  );
}

const prometheusWindows = ["5m", "15m", "1h", "6h"];

const seriesColors = ["#c2410c", "#0f766e", "#1d4ed8", "#a16207", "#7c3aed", "#be123c", "#1c1917"];

const metricGroups = ["Factory", "HTTP", "Process", "Prometheus", "Other"];

function PrometheusPage() {
  const [selected, setSelected] = useState("15m");
  const [filter, setFilter] = useState("");
  const { data, error } = useLoad<PrometheusView>(`/api/admin/prometheus?window=${selected}`, 15000);
  if (error !== "") {
    return <p className="error">{error}</p>;
  }
  if (data === null) {
    return <p>Loading Prometheus.</p>;
  }
  const needle = filter.trim().toLowerCase();
  const visible = data.series.filter((series) => needle === "" || series.name.toLowerCase().includes(needle));
  const grouped = new Map<string, Map<string, PrometheusSeries[]>>();
  for (const series of visible) {
    const group = metricGroup(series.name);
    const metrics = grouped.get(group) ?? new Map<string, PrometheusSeries[]>();
    const rows = metrics.get(series.name) ?? [];
    rows.push(series);
    metrics.set(series.name, rows);
    grouped.set(group, metrics);
  }
  return (
    <>
      <h1><Tip help={fields.prometheus}>Prometheus</Tip></h1>
      <div className="choices">
        {prometheusWindows.map((windowName) => (
          <button
            key={windowName}
            type="button"
            aria-pressed={selected === windowName}
            onClick={() => setSelected(windowName)}
          >
            {windowName}
          </button>
        ))}
        <input
          aria-label="Filter metrics"
          placeholder="Filter metrics"
          value={filter}
          onChange={(event) => setFilter(event.target.value)}
        />
      </div>
      {data.available ? null : <p className="error">{data.message}</p>}
      <p>{`${data.series.length} series across ${new Set(data.series.map((series) => series.name)).size} metrics`}</p>
      <h2><Tip help={fields.alerts}>Alerts</Tip></h2>
      {data.alerts.length === 0 ? <p>No alerts are firing or pending.</p> : (
        <ul className="alerts">
          {data.alerts.map((alert) => (
            <li key={`${alert.name}-${alert.activeAt}-${alert.summary}`} className={alert.state}>
              <strong>{alert.name === "" ? "alert" : alert.name}</strong>
              {" "}
              {alert.state}
              {alert.severity === "" ? "" : ` · ${alert.severity}`}
              {alert.summary === "" ? "" : ` — ${alert.summary}`}
            </li>
          ))}
        </ul>
      )}
      {metricGroups.map((group) => {
        const metrics = grouped.get(group);
        if (metrics === undefined) {
          return null;
        }
        return (
          <section key={group}>
            <h2><Tip help={fields.samples}>{group}</Tip></h2>
            <div className="metric-grid">
              {[...metrics].map(([name, series]) => <MetricChart key={name} name={name} series={series} />)}
            </div>
          </section>
        );
      })}
    </>
  );
}

function metricGroup(name: string): string {
  if (name.startsWith("app_ai_") || name.startsWith("factory_")) {
    return "Factory";
  }
  if (name.startsWith("http_") || name.startsWith("tomcat_") || name.startsWith("spring_")) {
    return "HTTP";
  }
  if (name.startsWith("jvm_") || name.startsWith("process_") || name.startsWith("system_") || name.startsWith("disk_")) {
    return "Process";
  }
  if (name.startsWith("prometheus_")) {
    return "Prometheus";
  }
  return "Other";
}

function MetricChart({ name, series }: { name: string; series: PrometheusSeries[] }) {
  const width = 320;
  const height = 96;
  const pad = 6;
  const times = series.flatMap((item) => item.points.map((point) => point.time));
  const values = series.flatMap((item) => item.points.map((point) => point.value));
  const t0 = Math.min(...times);
  const t1 = Math.max(...times);
  const v0 = Math.min(...values);
  const v1 = Math.max(...values);
  const x = (time: number) => (t1 === t0 ? width / 2 : pad + ((time - t0) / (t1 - t0)) * (width - pad * 2));
  const y = (value: number) => (v1 === v0 ? height / 2 : pad + (1 - (value - v0) / (v1 - v0)) * (height - pad * 2));
  return (
    <article className="metric">
      <h3>{name}</h3>
      <svg viewBox={`0 0 ${width} ${height}`} role="img" aria-label={name}>
        {series.map((item, index) => {
          const color = seriesColors[index % seriesColors.length];
          if (item.points.length === 1) {
            const point = item.points[0];
            return <circle key={`${index}-${labelText(item.labels)}`} cx={x(point.time)} cy={y(point.value)} r="2.5" fill={color} />;
          }
          const points = item.points.map((point) => `${x(point.time)},${y(point.value)}`).join(" ");
          return <polyline key={`${index}-${labelText(item.labels)}`} fill="none" stroke={color} strokeWidth="1.75" points={points} />;
        })}
      </svg>
      <ul className="legend">
        {series.map((item, index) => {
          const latest = item.points[item.points.length - 1];
          return (
            <li key={labelText(item.labels)}>
              <span className="swatch" style={{ background: seriesColors[index % seriesColors.length] }} />
              {`${labelText(item.labels)} ${formatSample(latest.value)}`}
            </li>
          );
        })}
      </ul>
    </article>
  );
}

function labelText(labels: Record<string, string>): string {
  const parts = Object.entries(labels).map(([key, value]) => `${key}=${value}`);
  return parts.length === 0 ? "no labels" : parts.join(" ");
}

function formatSample(value: number): string {
  const abs = Math.abs(value);
  if (abs !== 0 && (abs >= 1000 || abs < 0.01)) {
    return value.toExponential(2);
  }
  return new Intl.NumberFormat("en-US", { maximumFractionDigits: 3 }).format(value);
}

function contextLine(entry: ContextEntry) {
  return `${entry.slice} · ${entry.producer}${entry.origin === null ? "" : ` · from ${entry.origin}`}\n${entry.payload}`;
}

function propositionLine(item: PropositionItem) {
  return `${item.subject} · ${item.type} · ${item.authority} · ${item.status}\n${item.text}`;
}

function scopeLine(scope: MemoryScope) {
  return [scope.tenant, scope.factory, scope.project, scope.repository].filter((part) => part !== null).join(" / ");
}

function MemoryView({ memory }: { memory: MemoryAreas }) {
  const slices = new Map<string, MemoryAreas["board"]>();
  for (const entry of memory.board) {
    const list = slices.get(entry.slice) ?? [];
    list.push(entry);
    slices.set(entry.slice, list);
  }
  return (
    <div className="levels">
      <p>
        <Tip help={fields.sessionTokens}>Session tokens</Tip>
        {": "}
        <Tip help={fields.sessionTokens}>{memory.tokensSpent ?? "none yet"}</Tip>
      </p>
      <p>
        <Tip help={fields.memoryScope}>Scope</Tip>
        {`: ${scopeLine(memory.scope)}`}
      </p>
      <p>
        <Tip help={fields.sessionGeneration}>Session generation</Tip>
        {`: ${memory.sessionGeneration ?? "no projection yet"}`}
      </p>
      <section className="level">
        <h3><Tip help={fields.board}>Board</Tip></h3>
        {memory.board.length === 0 ? <p>No board entries.</p> : [...slices].map(([slice, entries]) => (
          <section key={slice}>
            <h4>{slice}</h4>
            {entries.map((entry) => (
              <pre key={entry.sequence} className={entry.hidden ? "hidden" : undefined}>
                {`${entry.sequence}. ${entry.producer}${entry.hidden ? " hidden" : ""}\n${entry.payload}`}
              </pre>
            ))}
          </section>
        ))}
      </section>
      <section className="level">
        <h3><Tip help={fields.contextMemory}>Context</Tip></h3>
        {memory.contexts.length === 0 ? <p>No memory context on this session.</p> : memory.contexts.map((context) => (
          <section key={context.id}>
            <h4><Link to={`/contexts/${encodeURIComponent(context.id)}`}>{context.id}</Link></h4>
            {context.entries.length === 0 ? <p>Empty.</p> : context.entries.map((entry, index) => (
              <pre key={`${context.id}-${index}`}>{contextLine(entry)}</pre>
            ))}
          </section>
        ))}
      </section>
      <section className="level">
        <h3><Tip help={fields.longTerm}>Long-term</Tip></h3>
        {memory.longTerm.length === 0 ? <p>No long-term propositions.</p> : memory.longTerm.map((level) => (
          <section className="level" key={level.level}>
            <h4>Level {level.level}</h4>
            {level.propositions.map((item) => (
              <pre key={item.id} id={`p${item.id}`}>
                <Link to={`/contexts/${encodeURIComponent(item.context)}#p${item.id}`}>{`#${item.id}`}</Link>
                {` ${propositionLine(item)}`}
              </pre>
            ))}
          </section>
        ))}
      </section>
    </div>
  );
}

function remoteBlocked(note: string | null): boolean {
  if (note === null) {
    return false;
  }
  const text = note.toLowerCase();
  return text.includes("no pull request can be completed on the remote")
    || text.includes("git publishing is off")
    || text.includes("github token is missing")
    || text.includes("missing configuration");
}

function RemoteWarnings({ notes }: { notes: (string | null)[] }) {
  const seen = new Set<string>();
  for (const note of notes) {
    if (note !== null && remoteBlocked(note)) {
      seen.add(note);
    }
  }
  return (
    <>
      {[...seen].map((note) => (
        <p className="warning" key={note}><Tip help={fields.publishNote}>{note}</Tip></p>
      ))}
    </>
  );
}

function Publish({ item }: { item: { pullRequest: string | null; publishNote: string | null } }) {
  if (item.pullRequest) {
    return <p><Tip help={fields.pullRequest}><a href={item.pullRequest}>Pull request</a></Tip></p>;
  }
  const note = item.publishNote ?? "No pull request.";
  return <p className={remoteBlocked(item.publishNote) ? "warning" : undefined}><Tip help={fields.publishNote}>{note}</Tip></p>;
}

function shown(value: string | null | undefined): string | null {
  return value === undefined || value === null || value === "" ? null : value;
}

function LocalChange({ branch, diff }: { branch: string | null; diff: string | null }) {
  const localBranch = shown(branch);
  const localDiff = shown(diff);
  if (localBranch === null && localDiff === null) {
    return null;
  }
  return (
    <>
      {localBranch === null ? null : (
        <p><Tip help={fields.branch}>Local branch</Tip>{" "}<code>{localBranch}</code></p>
      )}
      {localDiff === null ? null : (
        <>
          <h3><Tip help={fields.diff}>Diff</Tip></h3>
          <pre>{localDiff}</pre>
        </>
      )}
    </>
  );
}

function JudgmentBlock({ passId, work, contexts, state, evidence, judgment, onDeleted }: {
  passId: string;
  work: string;
  contexts: string[];
  state: string;
  evidence: TurnView[];
  judgment: { agent: string; verdict: string; changeKind: string; suggestion: string; pullRequest: string | null; publishNote: string | null; branch: string | null; diff: string | null; edits: { path: string; content: string }[] };
  onDeleted: () => void;
}) {
  return (
    <section>
      <h3>
        <Tip help={agentHelp(judgment.agent)}>{judgment.agent}</Tip>
        {": "}
        <Tip help={verdictHelp(judgment.verdict)}>{judgment.verdict}</Tip>
        {" ("}
        <Tip help={changeHelp(judgment.changeKind)}>{judgment.changeKind}</Tip>
        {")"}
      </h3>
      <p><Tip help={fields.suggestion}>{judgment.suggestion}</Tip></p>
      <HarnessPrompt text={harnessPrompt({
        passId,
        work,
        contexts,
        agent: judgment.agent,
        verdict: judgment.verdict,
        changeKind: judgment.changeKind,
        suggestion: judgment.suggestion,
        pullRequest: judgment.pullRequest,
        branch: judgment.branch,
        diff: judgment.diff,
        edits: judgment.edits ?? [],
        evidence,
      })} />
      <Publish item={judgment} />
      <LocalChange branch={judgment.branch} diff={judgment.diff} />
      {state === "OPEN" ? null : <DeleteSuggestion passId={passId} agent={judgment.agent} onDeleted={onDeleted} />}
    </section>
  );
}

function RunConnections() {
  const { data, error } = useLoad<RunSummary[]>("/api/admin/runs");
  if (error !== "") {
    return <p className="error">{error}</p>;
  }
  if (data === null) {
    return <p>Loading runs.</p>;
  }
  return <Connections runs={data} />;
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

function Connections({ runs, only }: { runs: RunSummary[]; only?: string }) {
  const rows = connections(runs).filter((row) => only === undefined || row.runs.includes(only));
  if (rows.length === 0) {
    return <p>No ids connect these runs yet.</p>;
  }
  return (
    <table>
      <thead>
        <tr>
          <th><Tip help={fields.links}>Kind</Tip></th>
          <th><Tip help={fields.links}>Id</Tip></th>
          <th><Tip help={fields.links}>Runs</Tip></th>
        </tr>
      </thead>
      <tbody>
        {rows.map((row) => (
          <tr key={`${row.kind}-${row.label}`}>
            <td>{row.kind}</td>
            <td><Link to={row.href}>{row.label}</Link></td>
            <td>
              {row.runs.map((id, index) => (
                <span key={id}>
                  {index > 0 ? ", " : ""}
                  <Link to={`/runs/${id}`}>{`Run ${id}`}</Link>
                </span>
              ))}
            </td>
          </tr>
        ))}
      </tbody>
    </table>
  );
}

function Links({ passId, work, contexts }: { passId: string; work: string; contexts: string[] }) {
  return (
    <p className="links">
      <Tip help={fields.links}><Link to={`/runs/${passId}`}>{`Run ${passId}`}</Link></Tip>
      <Tip help={fields.links}><Link to={`/works/${encodeURIComponent(work)}`}>{`Work ${work}`}</Link></Tip>
      {contexts.map((id) => (
        <Tip help={fields.contextMemory} key={id}>
          <Link to={`/contexts/${encodeURIComponent(id)}`}>{`Context ${id}`}</Link>
        </Tip>
      ))}
    </p>
  );
}

function HarnessPrompt({ text }: { text: string }) {
  const [copied, setCopied] = useState(false);
  return (
    <section>
      <h3>
        <Tip help={fields.harness}>Harness prompt</Tip>
        {" "}
        <button
          type="button"
          onClick={() => {
            const done = () => {
              setCopied(true);
              window.setTimeout(() => setCopied(false), 1500);
            };
            const fallback = () => {
              const area = document.createElement("textarea");
              area.value = text;
              document.body.appendChild(area);
              area.select();
              const ok = document.execCommand("copy");
              area.remove();
              if (ok) {
                done();
              }
            };
            const clipboard = navigator.clipboard;
            if (clipboard === undefined) {
              fallback();
              return;
            }
            clipboard.writeText(text).then(done, fallback);
          }}
        >
          {copied ? "Copied" : "Copy"}
        </button>
      </h3>
      <pre className="prompt">{text}</pre>
    </section>
  );
}

function Evidence({ turns }: { turns: TurnView[] }) {
  if (turns.length === 0) {
    return <p>No learning conversation is stored for this pass. The board and long-term memory are unchanged.</p>;
  }
  return (
    <>
      {turns.map((turn) => (
        <section key={turn.sequence}>
          <h3>
            <Tip help={fields.sequence}>{turn.sequence}</Tip>
            {". "}
            <Tip help={kindHelp(turn.kind)}>{turn.kind}</Tip>
            {turn.agent ? <> <Tip help={agentHelp(turn.agent)}>{turn.agent}</Tip></> : null}
            {turn.model ? <> <Tip help={fields.model}>{turn.model}</Tip></> : null}
          </h3>
          <Tip help={fields.payload}><pre>{turn.payload}</pre></Tip>
        </section>
      ))}
    </>
  );
}

function DeleteSuggestion({ passId, agent, onDeleted }: { passId: string; agent: string; onDeleted: () => void }) {
  const [error, setError] = useState("");
  return (
    <p>
      <button
        type="button"
        className="delete"
        onClick={() => {
          const confirmed = window.confirm(
            "Delete this suggestion? If it is the last one on the pass, the conversation stored for learning is removed. The board and long-term memory stay.",
          );
          if (!confirmed) {
            return;
          }
          deleteJson(`/api/admin/improvements/${passId}/${encodeURIComponent(agent)}`).then(onDeleted, (reason: unknown) => {
            setError(reason instanceof Error ? reason.message : "delete failed");
          });
        }}
      >
        Delete suggestion
      </button>
      <Tip help={fields.deleteSuggestion}>{""}</Tip>
      {error === "" ? null : <span className="error">{` ${error}`}</span>}
    </p>
  );
}

function WorkPage() {
  const work = decodeURIComponent(window.location.pathname.replace(/^\/works\//, ""));
  const { data, error } = useLoad<WorkView>(`/api/admin/works/${encodeURIComponent(work)}`);
  if (error !== "") {
    return <p className="error">{error}</p>;
  }
  if (data === null) {
    return <p>Loading the work.</p>;
  }
  return (
    <>
      <h1><Tip help={fields.work}>{data.work}</Tip></h1>
      <p>The board for this work, and the passes linked to it. Long-term memory stays on the contexts.</p>
      <RunLinks runs={data.runs} />
      <HumanRequests work={data.work} />
      <MemoryView memory={data.memory} />
    </>
  );
}

function requestsPath(work: string): string {
  return `/api/admin/works/${encodeURIComponent(work)}/human-requests`;
}

/**
 * Every request a pack opened on this work. Where the workflow page lists them, an open one is
 * answered on the node the run waits on, so the list offers no second form for it.
 */
function HumanRequests({ work, answerable = true }: { work: string; answerable?: boolean }) {
  const { data, error, reload } = useLoad<HumanRequestView[]>(requestsPath(work), answerable ? 0 : livePollMs);
  if (error !== "") {
    return <p className="error">{error}</p>;
  }
  if (data === null) {
    return <p>Loading the requests for a person.</p>;
  }
  return (
    <section className="level" aria-label="Requests for a person">
      <h2><Tip help={fields.humanRequests}>Requests for a person</Tip></h2>
      {data.length === 0 ? <p>No rule has asked a person about this work.</p> : data.map((request) => (
        <RequestArticle key={request.id} work={work} request={request} onAnswered={reload} answerable={answerable} />
      ))}
    </section>
  );
}

function RequestArticle({ work, request, onAnswered, answerable, children }: {
  work: string;
  request: HumanRequestView;
  onAnswered: () => void;
  answerable: boolean;
  children?: ReactNode;
}) {
  const open = request.status === "open";
  return (
    <article className="run" aria-label={`Request ${request.id}`}>
      <h3>
        <Tip help={fields.humanRequest}>{request.title}</Tip>
        {" · "}
        <Tip help={requestStatusHelp(request.status)}>{request.status}</Tip>
      </h3>
      <table className="pairs">
        <tbody>
          <tr><th><Tip help={agentHelp(request.agent)}>Step</Tip></th><td>{request.step}</td></tr>
          <tr><th><Tip help={fields.requestRule}>Rule</Tip></th><td>{`${request.rule}, ask[${request.position}]`}</td></tr>
          {request.reason === "" ? null : (
            <tr>
              <th><Tip help={fields.requestReason}>Reason</Tip></th>
              <td>{request.tries > 0 ? `${request.reason}, after ${request.tries} tries` : request.reason}</td>
            </tr>
          )}
          <tr><th><Tip help={fields.requestOutcomes}>Outcomes</Tip></th><td>{request.outcomes.join(", ")}</td></tr>
          <tr><th><Tip help={fields.requestExpires}>Open</Tip></th><td>{`${request.openedAt} until ${request.expiresAt}`}</td></tr>
          <tr>
            <th><Tip help={fields.requestDecision}>Decision</Tip></th>
            <td>{request.outcome === null ? "none yet" : `${request.outcome} at ${request.decidedAt}`}</td>
          </tr>
        </tbody>
      </table>
      <Question request={request} />
      <Deliveries request={request} />
      {children}
      {open && answerable ? <AnswerForm work={work} request={request} onAnswered={onAnswered} /> : null}
      {open && answerable ? <NewLinkButton work={work} request={request.id} onIssued={onAnswered} /> : null}
      {open && !answerable ? <p>{`Answer it on the ${AWAIT_PERSON} node above.`}</p> : null}
    </article>
  );
}

const ANSWERS: Record<string, { label: string; meaning: string }> = {
  proceed: { label: "Proceed", meaning: "Run this step again without a note." },
  "needs-info": { label: "Needs more info", meaning: "Run this step again with the note below." },
  approve: { label: "Approve", meaning: "Keep this output and let the run go on." },
  reject: { label: "Reject", meaning: "Stop the run here." },
};

/** The tags the factory's Markdown pages are made of. */
const PAGE_TAGS = new Set(["p", "br", "hr", "ul", "ol", "li", "strong", "em", "code", "pre", "blockquote",
  "h1", "h2", "h3", "h4", "h5", "h6", "table", "thead", "tbody", "tr", "th", "td", "a"]);
/** A list or table holds no text of its own, so the white space between its rows is left out. */
const PAGE_HOLDERS = new Set(["ul", "ol", "table", "thead", "tbody", "tr"]);
const PAGE_DROPPED = new Set(["script", "style", "template", "noscript", "iframe", "object", "svg", "math"]);

/**
 * A request's page as the factory rendered it, every value escaped. It is drawn from the tags its
 * Markdown makes, with a link kept only to an http or https address; any other markup is dropped
 * and its text kept, and a script or frame is dropped whole.
 */
function PageHtml({ html }: { html: string }) {
  const body = new DOMParser().parseFromString(html, "text/html").body;
  return <div className="page">{drawn(body.childNodes, false)}</div>;
}

function drawn(nodes: NodeListOf<ChildNode>, holder: boolean): ReactNode[] {
  const parts: ReactNode[] = [];
  nodes.forEach((child, index) => {
    if (child.nodeType === Node.TEXT_NODE) {
      const text = child.textContent ?? "";
      if (!holder || text.trim() !== "") {
        parts.push(text);
      }
      return;
    }
    if (!(child instanceof Element)) {
      return;
    }
    const tag = child.tagName.toLowerCase();
    if (PAGE_DROPPED.has(tag)) {
      return;
    }
    const inner = drawn(child.childNodes, PAGE_HOLDERS.has(tag));
    const href = child.getAttribute("href") ?? "";
    if (!PAGE_TAGS.has(tag) || (tag === "a" && !/^https?:\/\//i.test(href))) {
      parts.push(<Fragment key={index}>{inner}</Fragment>);
    }
    else if (tag === "a") {
      parts.push(<a key={index} href={href} rel="nofollow noreferrer" target="_blank">{inner}</a>);
    }
    else {
      parts.push(createElement(tag, { key: index }, ...(tag === "br" || tag === "hr" ? [] : inner)));
    }
  });
  return parts;
}

function Question({ request }: { request: HumanRequestView }) {
  const question = (request.question ?? "").trim();
  const response = (request.response ?? "").trim();
  if (question === "" && response === "") {
    return null;
  }
  return (
    <>
      {question === "" ? null : (
        <blockquote className="hitl-question" aria-label="Question">
          <p className="who">Question</p>
          <PageHtml html={question} />
        </blockquote>
      )}
      {request.status === "answered" ? (
        <blockquote className="hitl-response" aria-label="Response">
          <p className="who">Response</p>
          <p>{response === "" ? "No note was sent with this decision." : response}</p>
        </blockquote>
      ) : null}
    </>
  );
}

function AnswerForm({ work, request, onAnswered }: { work: string; request: HumanRequestView; onAnswered: () => void }) {
  const [outcome, setOutcome] = useState("");
  const [note, setNote] = useState("");
  const [error, setError] = useState("");
  const [sending, setSending] = useState(false);
  const key = useRef(crypto.randomUUID());
  const needsNote = outcome === "needs-info";
  async function send(event: FormEvent) {
    event.preventDefault();
    if (sending || outcome === "" || (needsNote && note.trim() === "")) {
      return;
    }
    setSending(true);
    setError("");
    try {
      await postAnswer(`/api/admin/works/${encodeURIComponent(work)}/human-requests/${encodeURIComponent(request.id)}/answer`,
        { outcome, comment: note }, key.current);
      onAnswered();
    }
    catch (reason: unknown) {
      setError(reason instanceof Error ? reason.message : "the answer was not recorded");
    }
    finally {
      setSending(false);
    }
  }
  return (
    <form className="hitl" onSubmit={send} aria-label="Your answer" aria-busy={sending}>
      <fieldset disabled={sending}>
        <legend>Your answer</legend>
        {request.outcomes.map((code) => {
          const described = ANSWERS[code] ?? { label: code, meaning: "" };
          return (
            <label key={code}>
              <input
                type="radio"
                name={`outcome-${request.id}`}
                value={code}
                checked={outcome === code}
                onChange={() => setOutcome(code)}
              />
              <span>
                <strong>{described.label}</strong>
                {described.meaning === "" ? null : <span className="hint">{described.meaning}</span>}
              </span>
            </label>
          );
        })}
      </fieldset>
      <label>
        Note for the step
        <span className="hint">{needsNote
          ? "This note is required. The step reads it on its next try, so say what it got wrong or what to do instead."
          : "Optional, unless you choose Needs more info."}</span>
        <textarea
          aria-label="Note for the step"
          placeholder="What the step should know, or do differently"
          value={note}
          onChange={(event) => setNote(event.target.value)}
          disabled={sending}
        />
      </label>
      <button type="submit" disabled={sending || outcome === "" || (needsNote && note.trim() === "")}>Send answer</button>
      {error === "" ? null : <p className="error">{error}</p>}
    </form>
  );
}

function Deliveries({ request }: { request: HumanRequestView }) {
  if (request.deliveries.length === 0) {
    return <p><Tip help={fields.deliveries}>{`No notice has been recorded yet for ${request.inboxes.join(", ")}.`}</Tip></p>;
  }
  return (
    <table>
      <thead>
        <tr>
          <th><Tip help={fields.deliveries}>Inbox</Tip></th>
          <th>Event</th>
          <th>Outcome</th>
          <th>Attempts</th>
          <th>Error</th>
          <th>At</th>
        </tr>
      </thead>
      <tbody>
        {request.deliveries.map((delivery, index) => (
          <tr key={`${delivery.inbox}-${delivery.event}-${index}`}>
            <td>{`${delivery.inbox} (${delivery.type})`}</td>
            <td>{delivery.event}</td>
            <td><Tip help={deliveryHelp(delivery.outcome)}>{delivery.outcome}</Tip></td>
            <td>{delivery.attempts}</td>
            <td>{delivery.error === "" ? "none" : delivery.error}</td>
            <td>{delivery.at}</td>
          </tr>
        ))}
      </tbody>
    </table>
  );
}

function NewLinkButton({ work, request, onIssued }: { work: string; request: string; onIssued: () => void }) {
  const [issued, setIssued] = useState<NewLink | null>(null);
  const [error, setError] = useState("");
  return (
    <p>
      <button
        type="button"
        onClick={() => {
          const confirmed = window.confirm(
            "Make a new link for this request? The old link stops working, and the new one goes to the request's inboxes.",
          );
          if (!confirmed) {
            return;
          }
          setError("");
          postJson<NewLink>(`/api/admin/works/${encodeURIComponent(work)}/human-requests/${encodeURIComponent(request)}/link`)
            .then((link) => {
              setIssued(link);
              onIssued();
            }, (reason: unknown) => {
              setError(reason instanceof Error ? reason.message : "the link was not made");
            });
        }}
      >
        New link
      </button>
      <Tip help={fields.newLink}>{""}</Tip>
      {issued === null ? null : issued.link === null
        ? <span className="warning">{` The request is ${issued.status}, so no link was made.`}</span>
        : <input aria-label="New link" readOnly value={issued.link} onFocus={(event) => event.target.select()} />}
      {error === "" ? null : <span className="error">{` ${error}`}</span>}
    </p>
  );
}

function ContextPage() {
  const id = decodeURIComponent(window.location.pathname.replace(/^\/contexts\//, ""));
  const { data, error } = useLoad<ContextView>(`/api/admin/contexts/${encodeURIComponent(id)}`);
  if (error !== "") {
    return <p className="error">{error}</p>;
  }
  if (data === null) {
    return <p>Loading the context.</p>;
  }
  return (
    <>
      <h1><Tip help={fields.contextMemory}>{data.id}</Tip></h1>
      <p>Memory that outlives one board, the long-term propositions for it, and the passes whose session includes it.</p>
      <RunLinks runs={data.runs} />
      <section className="level">
        <h2>Context</h2>
        <p>
          <Tip help={fields.contextVersion}>Version</Tip>
          {`: ${data.version ?? "not stored"}`}
        </p>
        {data.entries.length === 0 ? <p>No entries stored.</p> : data.entries.map((entry, index) => (
          <pre key={`${entry.slice}-${index}`}>{contextLine(entry)}</pre>
        ))}
      </section>
      <section className="level">
        <h2><Tip help={fields.longTerm}>Long-term</Tip></h2>
        {data.longTerm.length === 0 ? <p>No long-term propositions.</p> : data.longTerm.map((level) => (
          <section className="level" key={level.level}>
            <h3>Level {level.level}</h3>
            {level.propositions.map((item) => (
              <pre key={item.id} id={`p${item.id}`}>
                {`#${item.id} ${propositionLine(item)}`}
              </pre>
            ))}
          </section>
        ))}
      </section>
    </>
  );
}

const refreshMs = 15000;

function ClientPage() {
  const list = useLoad<SessionSummary[]>("/api/admin/sessions", refreshMs);
  const [openId, setOpenId] = useState("");
  const [lookup, setLookup] = useState("");
  const [clientId, setClientId] = useState("");
  const [owner, setOwner] = useState("");
  const [requirements, setRequirements] = useState("");
  const [starting, setStarting] = useState("");
  const [submitting, setSubmitting] = useState(false);
  const submitLock = useRef(false);
  async function start(event: FormEvent) {
    event.preventDefault();
    if (submitLock.current) {
      return;
    }
    submitLock.current = true;
    setSubmitting(true);
    setStarting("");
    try {
      const session = await postJsonBody<SessionView>("/api/admin/sessions", {
        clientId,
        text: requirements,
        owner,
      });
      setOpenId(session.serverSessionId);
      setClientId("");
      setOwner("");
      setRequirements("");
      list.reload();
    }
    catch (reason: unknown) {
      setStarting(reason instanceof Error ? reason.message : "request failed");
    }
    finally {
      submitLock.current = false;
      setSubmitting(false);
    }
  }
  return (
    <div className="client-shell">
      <section className="session-list" aria-label="Conversations">
        <h1><Tip help={fields.client}>Requirements</Tip></h1>
        <p className="lede">Submit a requirement. The agent asks what is still open, and the thread is the brainstorm.</p>
        <form className="lookup" onSubmit={(event) => {
          event.preventDefault();
          setOpenId(lookup.trim());
        }}>
          <label>
            Conversation
            <span className="hint">A client id needs to be unique, or every matching conversation is returned. The server session id is unique and opens one.</span>
            <input
              aria-label="Client or server session id"
              placeholder="Client id or server session id"
              value={lookup}
              onChange={(event) => setLookup(event.target.value)}
            />
          </label>
          <button type="submit">Open</button>
        </form>
        <form className="requirement" onSubmit={start} aria-busy={submitting}>
          <h2>New requirement</h2>
          <label>
            <span className="ask">Client id. What name will you use to open this chat later?</span>
            <span className="hint">A client id needs to be unique. The same name on more than one requirement returns every matching conversation. The server session id is unique and opens one of them.</span>
            <input aria-label="Client id. What name will you use to open this chat later?" placeholder="for example, billing-cleanup" value={clientId} onChange={(event) => setClientId(event.target.value)} disabled={submitting} />
          </label>
          <label>
            <span className="ask">Owner. Who is accountable for this requirement?</span>
            <span className="hint">The person who answers for it. A requirement needs an owner.</span>
            <input aria-label="Owner. Who is accountable for this requirement?" placeholder="for example, Ada Lovelace" value={owner} onChange={(event) => setOwner(event.target.value)} disabled={submitting} />
          </label>
          <label>
            Requirement
            <textarea aria-label="Requirements" placeholder="What should be true when this is done" value={requirements} onChange={(event) => setRequirements(event.target.value)} disabled={submitting} />
          </label>
          <button type="submit" disabled={submitting}>Submit requirement</button>
        </form>
        {starting === "" ? null : <p className="error">{starting}</p>}
        <h2><Tip help={fields.sessions}>Conversations</Tip></h2>
        {list.error !== "" ? <p className="error">{list.error}</p> : null}
        {list.data === null ? (list.error === "" ? <p>Loading conversations.</p> : null) : list.data.length === 0 ? <p>No conversations yet.</p> : (
          <div className="sessions">
            {list.data.map((session) => (
              <button
                type="button"
                className="session"
                key={session.serverSessionId}
                aria-current={openId === session.serverSessionId ? "true" : undefined}
                onClick={() => setOpenId(session.serverSessionId)}
              >
                <strong>{session.clientId ?? "no client id"}</strong>
                <span>{session.serverSessionId}</span>
                <em className={`pill-${session.status ?? "none"}`}>{session.status ?? "no status"}</em>
              </button>
            ))}
          </div>
        )}
      </section>
      {openId === "" ? (
        <section className="conversation empty">
          <p>Submit a requirement, or open a conversation.</p>
        </section>
      ) : <SessionThread id={openId} onOpen={setOpenId} />}
    </div>
  );
}

function matchesOf(value: SessionView | SessionView[] | null): SessionView[] {
  if (value === null) {
    return [];
  }
  return Array.isArray(value) ? value : [value];
}

function SessionThread({ id, onOpen }: { id: string; onOpen: (serverSessionId: string) => void }) {
  const { data, error, reload } = useLoad<SessionView | SessionView[]>(`/api/admin/sessions/${encodeURIComponent(id)}`, refreshMs);
  const [draft, setDraft] = useState("");
  const [sending, setSending] = useState("");
  const [posting, setPosting] = useState(false);
  const sendLock = useRef(false);
  const threadEnd = useRef<HTMLDivElement>(null);
  const loaded = matchesOf(data);
  const threadLength = loaded.length === 1 ? loaded[0].interactions.length : 0;
  useEffect(() => {
    threadEnd.current?.scrollIntoView({ block: "end" });
  }, [threadLength]);
  function onComposerKey(event: KeyboardEvent<HTMLTextAreaElement>) {
    if (event.key === "Enter" && !event.shiftKey) {
      event.preventDefault();
      event.currentTarget.form?.requestSubmit();
    }
  }
  async function send(event: FormEvent) {
    event.preventDefault();
    if (sendLock.current || draft.trim() === "") {
      return;
    }
    sendLock.current = true;
    setPosting(true);
    setSending("");
    try {
      const sessionId = matchesOf(data)[0]?.serverSessionId ?? id;
      await postJsonBody<SessionView>(`/api/admin/sessions/${encodeURIComponent(sessionId)}/interactions`, { text: draft });
      setDraft("");
      reload();
    }
    catch (reason: unknown) {
      setSending(reason instanceof Error ? reason.message : "request failed");
    }
    finally {
      sendLock.current = false;
      setPosting(false);
    }
  }
  if (error !== "") {
    return <p className="error">{error}</p>;
  }
  if (data === null) {
    return <p>Loading the conversation.</p>;
  }
  const matches = matchesOf(data);
  if (matches.length > 1) {
    return (
      <section className="conversation matches" aria-label="Matching conversations">
        <p>This client id matches more than one conversation. The server session id is unique. Open one of these.</p>
        <div className="sessions">
          {matches.map((session) => (
            <button
              type="button"
              className="session"
              key={session.serverSessionId}
              onClick={() => onOpen(session.serverSessionId)}
            >
              <strong>{session.clientId ?? "no client id"}</strong>
              <span>{session.serverSessionId}</span>
              <em>{session.status ?? "no status"}</em>
            </button>
          ))}
        </div>
      </section>
    );
  }
  const session = matches[0];
  if (session === undefined) {
    return <p className="error">No conversation for {id}.</p>;
  }
  const status = session.status ?? "no status";
  return (
    <section className="conversation" aria-label="Conversation">
      <p className="session-meta">
        <span className="conversation-name">{session.clientId ?? "no client id"}</span>
        <span className={`status status-${status}`}><Tip help={statusHelp(session.status)}>{status}</Tip></span>
        {session.owner === null ? null : <span>{session.owner}</span>}
        {session.riskTier === null ? null : <span>{session.riskTier}</span>}
      </p>
      <h2><Tip help={fields.sessionId}>{session.serverSessionId}</Tip></h2>
      <div className="thread">
        {session.interactions.map((interaction) => (
          <article className={interaction.side === "agent" ? "bubble agent" : "bubble posting"} key={interaction.sequence}>
            <p className="who">{interaction.side === "agent" ? "Agent" : interaction.kind === "requirements" ? "Requirement" : "You"}</p>
            <p>{interaction.text}</p>
            {interaction.questions.length === 0 ? null : (
              <ul>
                {interaction.questions.map((question) => <li key={question}>{question}</li>)}
              </ul>
            )}
          </article>
        ))}
        <div ref={threadEnd} />
      </div>
      <form className="composer" onSubmit={send} aria-busy={posting}>
        <textarea
          aria-label="New interaction"
          placeholder="Answer, or add to the requirement. Enter sends."
          value={draft}
          onChange={(event) => setDraft(event.target.value)}
          onKeyDown={onComposerKey}
          disabled={posting}
        />
        <button type="submit" disabled={posting || draft.trim() === ""}>Send</button>
      </form>
      {sending === "" ? null : <p className="error">{sending}</p>}
    </section>
  );
}

function RunLinks({ runs }: { runs: RunLink[] }) {
  if (runs.length === 0) {
    return <p>No passes are linked here.</p>;
  }
  return (
    <ul className="meters">
      {runs.map((run) => (
        <li key={run.id}>
          <Link to={`/runs/${run.id}`}>{`Run ${run.id}`}</Link>
          {` · ${run.work} · ${run.status ?? "open"} · ${run.state}`}
        </li>
      ))}
    </ul>
  );
}

const livePollMs = 3000;

function WorkflowsPage() {
  const { data, error } = useLoad<WorkflowListing>("/api/admin/workflows", livePollMs);
  if (error !== "") {
    return <p className="error">{error}</p>;
  }
  if (data === null) {
    return <p>Loading the workflows.</p>;
  }
  return (
    <>
      <h1><Tip help={fields.workflow}>Workflow</Tip></h1>
      <p>The workflow every run walks. Open a session to see the node it is on, what its agents are made of, and the memory they are working from.</p>
      <WorkflowGraph shape={data.shape} states={new Map()} />
      <h2><Tip help={fields.sessions}>Sessions</Tip></h2>
      {data.workflows.length === 0 ? <p>No requirement has been posted yet.</p> : (
        <table>
          <thead>
            <tr>
              <th><Tip help={fields.sessionId}>Session</Tip></th>
              <th>Client id</th>
              <th><Tip help={fields.status}>Status</Tip></th>
              <th><Tip help={fields.workflowGraph}>On</Tip></th>
              <th><Tip help={fields.workflowProgress}>Steps done</Tip></th>
            </tr>
          </thead>
          <tbody>
            {data.workflows.map((workflow) => (
              <tr key={workflow.work}>
                <td><Link to={`/workflow/${encodeURIComponent(workflow.work)}`}>{workflow.work}</Link></td>
                <td>{workflow.clientId ?? "none"}</td>
                <td><Tip help={statusHelp(workflow.status)}>{workflow.status ?? "running"}</Tip></td>
                <td>
                  <Tip help={nodeHelp(workflow.active)}>{workflow.active}</Tip>
                  {" · "}
                  <Tip help={nodeStateHelp(workflow.activeState)}>{workflow.activeState}</Tip>
                </td>
                <td>{`${workflow.done} of ${workflow.steps}`}</td>
              </tr>
            ))}
          </tbody>
        </table>
      )}
      <AgentDirectoryView />
    </>
  );
}

function WorkflowPage() {
  const params = useParams();
  const work = decodeURIComponent(params["*"] ?? "");
  const path = `/api/admin/workflows/${encodeURIComponent(work)}`;
  const { data, error } = useLoad<Workflow>(path, livePollMs);
  const shape = useLoad<WorkflowListing>("/api/admin/workflows", 0);
  const [picked, setPicked] = useState("");
  if (error !== "") {
    return <p className="error">{error}</p>;
  }
  if (data === null || shape.data === null) {
    return <p>Loading the workflow.</p>;
  }
  const states = new Map(data.nodes.map((node) => [node.id, node.state]));
  const selected = picked === "" ? data.active : picked;
  const node = data.nodes.find((item) => item.id === selected) ?? null;
  return (
    <>
      <h1><Tip help={fields.workflow}>{data.clientId ?? data.work}</Tip></h1>
      <WorkflowFacts workflow={data} />
      {data.active === AWAIT_PERSON && selected !== AWAIT_PERSON ? (
        <p className="notice" role="status">
          {"The run is waiting for a person. "}
          <button type="button" onClick={() => setPicked(AWAIT_PERSON)}>Open the request</button>
        </p>
      ) : null}
      <WorkflowGraph shape={shape.data.shape} states={states} active={data.active} selected={selected} onPick={setPicked} />
      {node === null ? null : node.id === AWAIT_PERSON
        ? <PersonPanel workflow={data} node={node} active={data.active === node.id} />
        : <NodePanel node={node} active={data.active === node.id} />}
      <WorkflowMemory work={data.work} />
    </>
  );
}

/** The node a run waits on while a step's pack asks a person. */
const AWAIT_PERSON = "await-person";

/**
 * The node a run waits on for a person: each open request with why its step stopped, what that
 * step tried, the earlier answers sent back to it, and the form that sends the run on.
 */
function PersonPanel({ workflow, node, active }: { workflow: Workflow; node: WorkflowNodeState; active: boolean }) {
  const { data, error, reload } = useLoad<HumanRequestView[]>(requestsPath(workflow.work), livePollMs);
  const open = (data ?? []).filter((request) => request.status === "open");
  return (
    <section className="level" aria-label={`Node ${node.id}`}>
      <h2>
        <Tip help={nodeHelp(node.id)}>{node.id}</Tip>
        {" · "}
        <Tip help={nodeStateHelp(node.state)}>{node.state}</Tip>
        {active ? " · the run is here" : ""}
      </h2>
      {error !== "" ? <p className="error">{error}</p> : null}
      {error === "" && data === null ? <p>Loading the requests for a person.</p> : null}
      {data !== null && open.length === 0 ? <p>No request is waiting for a person on this work.</p> : null}
      {open.map((request) => {
        const earlier = (data ?? []).filter((item) => item.agent === request.agent && item.status !== "open");
        return (
          <RequestArticle key={request.id} work={workflow.work} request={request} onAnswered={reload} answerable>
            <h4><Tip help={fields.attempts}>{`What ${request.agent} tried`}</Tip></h4>
            <AttemptsTable attempts={workflow.nodes.find((item) => item.id === request.agent)?.attempts ?? []} />
            <ReviewRounds rounds={workflow.nodes.find((item) => item.id === request.agent)?.rounds ?? []} level={4} />
            {earlier.length === 0 ? null : (
              <>
                <h4><Tip help={fields.earlierAnswers}>Earlier answers on this step</Tip></h4>
                {earlier.map((item) => (
                  <RequestArticle key={item.id} work={workflow.work} request={item} onAnswered={reload} answerable={false} />
                ))}
              </>
            )}
          </RequestArticle>
        );
      })}
    </section>
  );
}

function WorkflowFacts({ workflow }: { workflow: Workflow }) {
  return (
    <table className="pairs">
      <tbody>
        <tr>
          <th><Tip help={fields.workflowGraph}>On</Tip></th>
          <td>
            <Tip help={nodeHelp(workflow.active)}>{workflow.active}</Tip>
            {" · "}
            <Tip help={nodeStateHelp(workflow.activeState)}>{workflow.activeState}</Tip>
            {workflow.activeReason === "" ? "" : ` · ${workflow.activeReason}`}
          </td>
        </tr>
        <tr>
          <th><Tip help={fields.status}>Status</Tip></th>
          <td>
            <Tip help={statusHelp(workflow.status)}>{workflow.status ?? "running"}</Tip>
            {workflow.reason === null || workflow.reason === "" ? "" : ` · ${workflow.reason}`}
          </td>
        </tr>
        <tr><th><Tip help={fields.work}>Work</Tip></th><td><Link to={`/works/${encodeURIComponent(workflow.work)}`}>{workflow.work}</Link></td></tr>
        <tr><th><Tip help={fields.sessionTokens}>Session tokens</Tip></th><td>{workflow.tokensSpent}</td></tr>
        <tr><th><Tip help={fields.workflowProgress}>Steps started</Tip></th><td>{workflow.stepsRun}</td></tr>
        <tr><th><Tip help={fields.workflowCheckpoints}>Checkpoints</Tip></th><td>{workflow.checkpoints}</td></tr>
        <tr>
          <th><Tip help={fields.contextMemory}>Contexts</Tip></th>
          <td>{workflow.contexts.length === 0 ? "none" : workflow.contexts.map((context) => (
            <span key={context}>
              <Link to={`/contexts/${encodeURIComponent(context)}`}>{context}</Link>
              {" "}
            </span>
          ))}</td>
        </tr>
      </tbody>
    </table>
  );
}

const nodeWidth = 132;
const nodeHeight = 46;
const columnGap = 26;
const rowGap = 124;
const graphPad = 14;
const labelBand = 28;

type Spot = { x: number; y: number };
type Placed = { node: WorkflowNode; spot: Spot };

/** The start, the steps and the complete node, by their column on the step row. */
function stepRow(shape: WorkflowShape): Map<string, number> {
  const main = shape.nodes.filter((node) => node.id === "start" || node.kind === "step" || node.id === "complete");
  return new Map(main.map((node, index) => [node.id, index]));
}

/** How many columns a route along the step row spans when it skips a node, or 0 for any other route. */
function skipped(row: Map<string, number>, edge: WorkflowEdge): number {
  const from = row.get(edge.from);
  const to = row.get(edge.to);
  if (from === undefined || to === undefined) {
    return 0;
  }
  const span = Math.abs(to - from);
  return span < 2 ? 0 : span;
}

/** How high above the step row an arc over `span` columns reaches; a wider arc clears the label of one nested in it. */
function arcRise(span: number): number {
  return 20 * span;
}

/** Steps run left to right; a node a run can stop on sits under the node that routes to it. */
function placeNodes(shape: WorkflowShape, row: Map<string, number>, band: number): Placed[] {
  const column = new Map(row);
  const below = new Set<number>();
  for (const node of shape.nodes) {
    if (column.has(node.id)) {
      continue;
    }
    const from = shape.edges.find((edge) => edge.to === node.id && column.has(edge.from));
    let slot = from === undefined ? 0 : (column.get(from.from) ?? 0);
    while (below.has(slot)) {
      slot += 1;
    }
    below.add(slot);
    column.set(node.id, slot);
  }
  return shape.nodes.map((node) => {
    const index = column.get(node.id) ?? 0;
    const second = !row.has(node.id);
    return {
      node,
      spot: {
        x: graphPad + index * (nodeWidth + columnGap) + nodeWidth / 2,
        y: band + (second ? rowGap : 0) + nodeHeight / 2,
      },
    };
  });
}

function money(value: number): string {
  return new Intl.NumberFormat("en-US", { style: "currency", currency: "USD", maximumFractionDigits: 4 })
    .format(value);
}

/** A point part of the way along the curve between two nodes. */
function along(from: Spot, bend: Spot, to: Spot, at: number): Spot {
  const rest = 1 - at;
  return {
    x: rest * rest * from.x + 2 * rest * at * bend.x + at * at * to.x,
    y: rest * rest * from.y + 2 * rest * at * bend.y + at * at * to.y,
  };
}

/** Where the line between two nodes meets the second one's box. */
function onBorder(from: Spot, to: Spot): Spot {
  const dx = to.x - from.x;
  const dy = to.y - from.y;
  const byX = dx === 0 ? Number.POSITIVE_INFINITY : (nodeWidth / 2 + 5) / Math.abs(dx);
  const byY = dy === 0 ? Number.POSITIVE_INFINITY : (nodeHeight / 2 + 5) / Math.abs(dy);
  const scale = Math.min(byX, byY, 0.5);
  return { x: to.x - dx * scale, y: to.y - dy * scale };
}

/** Labels on the routes off the main line are set at different heights so they do not collide. */
const labelAt = [0.3, 0.52, 0.74];

function WorkflowGraph({ shape, states, active, selected, onPick }: {
  shape: WorkflowShape;
  states: Map<string, string>;
  active?: string;
  selected?: string;
  onPick?: (id: string) => void;
}) {
  const row = stepRow(shape);
  const band = Math.max(labelBand, ...shape.edges.map((edge) => arcRise(skipped(row, edge)) + 16));
  const placed = placeNodes(shape, row, band);
  const spots = new Map(placed.map((item) => [item.node.id, item.spot]));
  const columns = Math.max(...placed.map((item) => item.spot.x)) + nodeWidth / 2 + graphPad;
  const rows = band + rowGap + nodeHeight + graphPad;
  const leaving = shape.edges.filter((edge) => (spots.get(edge.from)?.y ?? 0) !== (spots.get(edge.to)?.y ?? 0));
  return (
    <svg className="workflow" viewBox={`0 0 ${columns} ${rows}`} role="group" aria-label="Workflow">
      {shape.edges.map((edge) => {
        const from = spots.get(edge.from);
        const to = spots.get(edge.to);
        if (from === undefined || to === undefined) {
          return null;
        }
        const skips = skipped(row, edge);
        if (skips > 0) {
          const top = from.y - nodeHeight / 2;
          const rise = arcRise(skips);
          const middle = (from.x + to.x) / 2;
          return (
            <g className="edge arc" key={`${edge.from}-${edge.to}`}>
              <path d={`M ${from.x} ${top} Q ${middle} ${top - 2 * rise} ${to.x} ${top - 4}`} fill="none" />
              <circle cx={to.x} cy={top - 4} r="3" />
              {edge.label === "" ? null : (
                <text className="edge-label" x={middle} y={top - rise - 4} textAnchor="middle">{edge.label}</text>
              )}
            </g>
          );
        }
        const head = onBorder(to, from);
        const tail = onBorder(from, to);
        const back = shape.edges.some((other) => other.from === edge.to && other.to === edge.from
          && skipped(row, other) === 0);
        const bow = back ? 18 : 0;
        const span = Math.hypot(tail.x - head.x, tail.y - head.y);
        const bend = {
          x: (head.x + tail.x) / 2 + ((tail.y - head.y) / span) * bow,
          y: (head.y + tail.y) / 2 - ((tail.x - head.x) / span) * bow,
        };
        const off = leaving.indexOf(edge);
        const label = off < 0
          ? { x: (head.x + tail.x) / 2, y: from.y - nodeHeight / 2 - 8 }
          : along(head, bend, tail, labelAt[off % labelAt.length]);
        const side = !back ? "middle" : bend.x >= (head.x + tail.x) / 2 ? "start" : "end";
        return (
          <g className="edge" key={`${edge.from}-${edge.to}`}>
            <path d={`M ${head.x} ${head.y} Q ${bend.x} ${bend.y} ${tail.x} ${tail.y}`} fill="none" />
            <circle cx={tail.x} cy={tail.y} r="3" />
            {edge.label === "" ? null : (
              <text className="edge-label" x={label.x} y={label.y} textAnchor={side}>{edge.label}</text>
            )}
          </g>
        );
      })}
      {placed.map(({ node, spot }) => {
        const state = states.get(node.id) ?? "pending";
        const lines = nodeLines(node.title);
        return (
          <g
            key={node.id}
            className={`node ${state}${node.id === active ? " on" : ""}`}
            role={onPick === undefined ? undefined : "button"}
            tabIndex={onPick === undefined ? undefined : 0}
            aria-current={node.id === selected ? "true" : undefined}
            aria-label={`${node.id} ${state}`}
            onClick={onPick === undefined ? undefined : () => onPick(node.id)}
            onKeyDown={onPick === undefined ? undefined : (event) => {
              if (event.key === "Enter" || event.key === " ") {
                event.preventDefault();
                onPick(node.id);
              }
            }}
          >
            <rect
              x={spot.x - nodeWidth / 2}
              y={spot.y - nodeHeight / 2}
              width={nodeWidth}
              height={nodeHeight}
              rx="7"
            />
            {lines.map((line, index) => (
              <text key={line} x={spot.x} y={spot.y + (lines.length === 1 ? 4 : index * 13 - 2)} textAnchor="middle">
                {line}
              </text>
            ))}
          </g>
        );
      })}
    </svg>
  );
}

function nodeLines(title: string): string[] {
  if (title.length <= 14) {
    return [title];
  }
  const dot = title.indexOf(".");
  if (dot > 0) {
    return [title.slice(0, dot + 1), title.slice(dot + 1)];
  }
  const space = title.indexOf(" ");
  return space > 0 ? [title.slice(0, space), title.slice(space + 1)] : [title];
}

function NodePanel({ node, active }: { node: WorkflowNodeState; active: boolean }) {
  return (
    <section className="level" aria-label={`Node ${node.id}`}>
      <h2>
        <Tip help={nodeHelp(node.id)}>{node.id}</Tip>
        {" · "}
        <Tip help={nodeStateHelp(node.state)}>{node.state}</Tip>
        {active ? " · the run is here" : ""}
      </h2>
      <AgentCard id={node.id} />
      <ReviewRounds rounds={node.rounds ?? []} level={3} />
      <h3><Tip help={fields.attempts}>Attempts</Tip></h3>
      <AttemptsTable attempts={node.attempts} />
      {node.attempts.filter((attempt) => attempt.routing.length > 0).map((attempt) => (
        <p key={`${attempt.step}-${attempt.number}-routing`}>
          {`${attempt.step}, try ${attempt.number}, chose its model: ${attempt.routing.join(", ")}`}
        </p>
      ))}
    </section>
  );
}

/** Each round of a review, oldest first: its verdict, where it sent the run, and what it found. */
function ReviewRounds({ rounds, level }: { rounds: WorkflowReviewRound[]; level: 3 | 4 }) {
  if (rounds.length === 0) {
    return null;
  }
  const heading = <Tip help={fields.reviewRounds}>Review rounds</Tip>;
  return (
    <section aria-label="Review rounds">
      {level === 3 ? <h3>{heading}</h3> : <h4>{heading}</h4>}
      {rounds.map((round) => (
        <Fragment key={round.round}>
          <p>{roundLine(round)}</p>
          {round.findings.length === 0 ? null : (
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
                    <td>{finding.ref}</td>
                    <td>{finding.requirementId}</td>
                    <td>{finding.kind}</td>
                    <td>{finding.problem}</td>
                    <td>{finding.change}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          )}
        </Fragment>
      ))}
    </section>
  );
}

/** "Round 1 · revise · sent back to design.components", or "asked a person" on a last round. */
function roundLine(round: WorkflowReviewRound): string {
  const where = round.sentTo !== "" ? ` · sent back to ${round.sentTo}` : round.last ? " · asked a person" : "";
  return `Round ${round.round} · ${round.verdict}${where}`;
}

/** Every attempt at a step, oldest first, with what a failed one said under its code. */
function AttemptsTable({ attempts }: { attempts: WorkflowAttempt[] }) {
  if (attempts.length === 0) {
    return <p>No attempt has been recorded on this node.</p>;
  }
  return (
    <table>
      <thead>
        <tr>
          <th>Step</th>
          <th>Result</th>
          <th>Model</th>
          <th>Calls</th>
          <th>Tokens</th>
          <th>Cost</th>
          <th>Failure</th>
        </tr>
      </thead>
      <tbody>
        {attempts.map((attempt) => (
          <tr key={`${attempt.step}-${attempt.number}`}>
            <td>{`${attempt.step}, try ${attempt.number}`}</td>
            <td>{attempt.result}</td>
            <td>{attempt.model ?? "none"}</td>
            <td>{`${attempt.modelCalls}${attempt.repairs === 0 ? "" : `, ${attempt.repairs} repaired`}`}</td>
            <td>{`${attempt.promptTokens} in, ${attempt.completionTokens} out`}</td>
            <td>{money(attempt.costUsd)}</td>
            <td>
              {attempt.failureKind === null || attempt.failureKind === "" ? "none" : `${attempt.failureKind}: ${attempt.reason ?? ""}`}
              {attempt.detail === null || attempt.detail === "" ? null : <span className="why">{attempt.detail}</span>}
            </td>
          </tr>
        ))}
      </tbody>
    </table>
  );
}

function AgentCard({ id }: { id: string }) {
  const { data, error } = useLoad<AgentDirectory>("/api/admin/workflows/agents");
  if (error !== "") {
    return <p className="error">{error}</p>;
  }
  if (data === null) {
    return <p>Loading the agent.</p>;
  }
  const agent = data.agents.find((item) => item.id === id);
  if (agent === undefined) {
    return <p>No agent runs on this node; it only routes.</p>;
  }
  return <AgentPack agent={agent} servers={data.servers} />;
}

function AgentPack({ agent, servers }: { agent: AgentView; servers: McpServerView[] }) {
  const offered = new Map<string, string>();
  for (const server of servers) {
    for (const tool of server.tools) {
      offered.set(tool, server.name);
    }
  }
  return (
    <>
      <table className="pairs">
        <tbody>
          <tr><th><Tip help={fields.agentPack}>Model role</Tip></th><td>{agent.modelRole}</td></tr>
          <tr><th>Scope</th><td>{agent.scope === null || agent.scope === "" ? "none" : agent.scope}</td></tr>
          <tr>
            <th><Tip help={fields.agentGuard}>Guard</Tip></th>
            <td>{agent.guard === null ? "none, the output is taken as it comes" : agent.guard}</td>
          </tr>
          <tr><th>Tools</th><td>{agent.tools.length === 0 ? "none" : agent.tools.join(", ")}</td></tr>
          <tr>
            <th><Tip help={fields.mcpServers}>MCP tools</Tip></th>
            <td>{agent.mcpTools.length === 0 ? "none" : agent.mcpTools.map((tool) => `${tool} (${offered.get(tool) ?? "unknown server"})`).join(", ")}</td>
          </tr>
          <tr>
            <th><Tip help={fields.board}>Reads</Tip></th>
            <td>{agent.reads.length === 0 ? "nothing" : agent.reads.map((read) => `${read.slice} ${read.mode}/${read.priority}`).join(", ")}</td>
          </tr>
          <tr><th><Tip help={fields.board}>Writes</Tip></th><td>{agent.writes.length === 0 ? "nothing" : agent.writes.join(", ")}</td></tr>
          <tr>
            <th><Tip help={fields.longTerm}>Long-term</Tip></th>
            <td>{agent.longTermTopic === null || agent.longTermTopic === "" ? "no topic" : agent.longTermTopic}{agent.memorySearch ? ", may search memory" : ""}</td>
          </tr>
        </tbody>
      </table>
      <h3><Tip help={fields.agentSkills}>Skills</Tip></h3>
      {agent.skills.length === 0 ? <p>No skill is appended to this prompt.</p> : agent.skills.map((skill) => (
        <pre key={skill.id}>{`${skill.title}\n${skill.body}`}</pre>
      ))}
      <h3><Tip help={fields.mcpServers}>MCP servers</Tip></h3>
      <McpServersGiven agent={agent} servers={servers} />
      <h3>System prompt</h3>
      <pre>{agent.systemPrompt}</pre>
    </>
  );
}

/** The MCP servers this agent is given, and the tools from each one. A tool no server lists is shown on its own. */
function McpServersGiven({ agent, servers }: { agent: AgentView; servers: McpServerView[] }) {
  const claimed = new Set<string>();
  const groups: { name: string; tools: string[] }[] = [];
  for (const server of servers) {
    const tools = server.tools.filter((tool) => agent.mcpTools.includes(tool));
    for (const tool of tools) {
      claimed.add(tool);
    }
    if (tools.length > 0) {
      groups.push({ name: server.name, tools });
    }
  }
  const unknown = agent.mcpTools.filter((tool) => !claimed.has(tool));
  if (unknown.length > 0) {
    groups.push({ name: "unknown server", tools: unknown });
  }
  if (groups.length === 0) {
    return <p>No MCP server is given to this agent.</p>;
  }
  return (
    <table>
      <thead>
        <tr><th>Server</th><th>Tools</th></tr>
      </thead>
      <tbody>
        {groups.map((group) => (
          <tr key={group.name}>
            <td>{group.name}</td>
            <td>{group.tools.join(", ")}</td>
          </tr>
        ))}
      </tbody>
    </table>
  );
}

function AgentDirectoryView() {
  const { data, error } = useLoad<AgentDirectory>("/api/admin/workflows/agents");
  if (error !== "") {
    return <p className="error">{error}</p>;
  }
  if (data === null) {
    return <p>Loading the agents.</p>;
  }
  return (
    <>
      <h2><Tip help={fields.mcpServers}>MCP servers</Tip></h2>
      {data.servers.length === 0 ? <p>This process is connected to no MCP server.</p> : (
        <table>
          <thead>
            <tr><th>Server</th><th>Version</th><th>Tools</th></tr>
          </thead>
          <tbody>
            {data.servers.map((server) => (
              <tr key={server.name}>
                <td>{server.name}</td>
                <td>{server.version}</td>
                <td>{server.tools.length === 0 ? "none" : server.tools.join(", ")}</td>
              </tr>
            ))}
          </tbody>
        </table>
      )}
      <h2><Tip help={fields.agentPack}>Agents</Tip></h2>
      <table>
        <thead>
          <tr>
            <th>Agent</th>
            <th>Model role</th>
            <th><Tip help={fields.agentGuard}>Guard</Tip></th>
            <th><Tip help={fields.agentSkills}>Skills</Tip></th>
            <th>Tools</th>
            <th>On the workflow</th>
          </tr>
        </thead>
        <tbody>
          {data.agents.map((agent) => (
            <tr key={agent.id}>
              <td><Tip help={agentHelp(agent.id)}>{agent.id}</Tip></td>
              <td>{agent.modelRole}</td>
              <td>{agent.guard ?? "none"}</td>
              <td>{agent.skills.length === 0 ? "none" : agent.skills.map((skill) => skill.id).join(", ")}</td>
              <td>{[...agent.tools, ...agent.mcpTools].join(", ") || "none"}</td>
              <td>{agent.improvement ? "no, it judges finished passes" : "yes"}</td>
            </tr>
          ))}
        </tbody>
      </table>
    </>
  );
}

function WorkflowMemory({ work }: { work: string }) {
  const { data, error } = useLoad<WorkView>(`/api/admin/works/${encodeURIComponent(work)}`, livePollMs);
  if (error !== "") {
    return <p className="error">{error}</p>;
  }
  if (data === null) {
    return <p>Loading the memory.</p>;
  }
  return (
    <>
      <h2>Memory</h2>
      <p>What this work's agents can read: the board they share now, the contexts that outlive it, and the long-term propositions drawn from both.</p>
      <RunLinks runs={data.runs} />
      <HumanRequests work={data.work} answerable={false} />
      <MemoryView memory={data.memory} />
    </>
  );
}
