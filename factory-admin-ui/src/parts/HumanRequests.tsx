import { createElement, Fragment, useRef, useState, type FormEvent, type ReactNode } from "react";
import { Link } from "react-router-dom";
import { postAnswer, postJson, type HumanRequestView, type NewLink } from "../api";
import { agentHelp, deliveryHelp, fields, requestStatusHelp } from "../explain";
import { Tip } from "../help";
import { useLoad, livePollMs } from "../load";
import { TableWrap } from "../ui/Card";
import { KeyValues } from "../ui/KeyValues";
import { Empty, ErrorState, Loading } from "../ui/States";
import { StatusBadge } from "../ui/StatusBadge";

export function requestsPath(work: string): string {
  return `/api/admin/works/${encodeURIComponent(work)}/human-requests`;
}

/**
 * Every request a pack opened on this work. Where the workflow page lists them, an open one is
 * answered on the node the run waits on, so the list offers no second form for it.
 */
export function HumanRequests({ work, answerable = true }: { work: string; answerable?: boolean }) {
  const { data, error, reload } = useLoad<HumanRequestView[]>(requestsPath(work), answerable ? 0 : livePollMs);
  if (data === null && error !== "") {
    return <ErrorState error={error} />;
  }
  if (data === null) {
    return <Loading>Loading the requests for a person.</Loading>;
  }
  return (
    <section className="requests" aria-label="Requests for a person">
      {error !== "" ? <ErrorState error={error} /> : null}
      <h2 className="section-title">Requests for a person<Tip help={fields.humanRequests} /></h2>
      {data.length === 0 ? <Empty>No rule has asked a person about this work.</Empty> : data.map((request) => (
        <RequestArticle key={request.id} work={work} request={request} onAnswered={reload} answerable={answerable} />
      ))}
    </section>
  );
}

export function RequestArticle({ work, request, onAnswered, answerable, children }: {
  work: string;
  request: HumanRequestView;
  onAnswered: () => void;
  answerable: boolean;
  children?: ReactNode;
}) {
  const open = request.status === "open";
  return (
    <article className="request" aria-label={`Request ${request.id}`}>
      <h3>
        <Tip value help={fields.humanRequest}>{request.title}</Tip>
        <span className="muted">{" · "}</span>
        <StatusBadge value={request.status} help={requestStatusHelp(request.status)} />
      </h3>
      <KeyValues
        pairs={[
          { label: "Step", help: agentHelp(request.agent), value: request.step },
          { label: "Rule", help: fields.requestRule, value: `${request.rule}, ask[${request.position}]` },
          ...(request.reason === "" ? [] : [{
            label: "Reason",
            help: fields.requestReason,
            value: request.tries > 0 ? `${request.reason}, after ${request.tries} tries` : request.reason,
          }]),
          { label: "Outcomes", help: fields.requestOutcomes, value: request.outcomes.join(", ") },
          { label: "Open", help: fields.requestExpires, value: `${request.openedAt} until ${request.expiresAt}` },
          {
            label: "Decision",
            help: fields.requestDecision,
            value: request.outcome === null ? "none yet" : `${request.outcome} at ${request.decidedAt}`,
          },
        ]}
      />
      <Question request={request} />
      <Deliveries request={request} />
      {children}
      {open && answerable ? <AnswerForm work={work} request={request} onAnswered={onAnswered} /> : null}
      {open && answerable ? <NewLinkButton work={work} request={request.id} onIssued={onAnswered} /> : null}
      {open && !answerable ? (
        <p className="muted">
          {"Answer it on the "}
          <Link to={{ search: "" }}>{`${AWAIT_PERSON} node`}</Link>
          {" of the run."}
        </p>
      ) : null}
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
    return (
      <p className="muted">
        {`No notice has been recorded yet for ${request.inboxes.join(", ")}.`}
        <Tip help={fields.deliveries} />
      </p>
    );
  }
  return (
    <TableWrap>
      <table className="deliveries">
        <thead>
          <tr>
            <th><Tip value help={fields.deliveries}>Inbox</Tip></th>
            <th>Event</th>
            <th>Outcome</th>
            <th className="number">Attempts</th>
            <th>Error</th>
            <th>At</th>
          </tr>
        </thead>
        <tbody>
          {request.deliveries.map((delivery, index) => (
            <tr key={`${delivery.inbox}-${delivery.event}-${index}`}>
              <td>{`${delivery.inbox} (${delivery.type})`}</td>
              <td>{delivery.event}</td>
              <td><StatusBadge value={delivery.outcome} help={deliveryHelp(delivery.outcome)} /></td>
              <td className="number">{delivery.attempts}</td>
              <td>{delivery.error === "" ? "none" : delivery.error}</td>
              <td className="mono">{delivery.at}</td>
            </tr>
          ))}
        </tbody>
      </table>
    </TableWrap>
  );
}

function NewLinkButton({ work, request, onIssued }: { work: string; request: string; onIssued: () => void }) {
  const [issued, setIssued] = useState<NewLink | null>(null);
  const [error, setError] = useState("");
  return (
    <div className="new-link">
      <button
        type="button"
        className="button secondary"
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
      <Tip help={fields.newLink} />
      {issued === null ? null : issued.link === null
        ? <span className="warning">{` The request is ${issued.status}, so no link was made.`}</span>
        : <input aria-label="New link" readOnly value={issued.link} onFocus={(event) => event.target.select()} />}
      {error === "" ? null : <span className="error">{` ${error}`}</span>}
    </div>
  );
}

/** The node a run waits on while a step's pack asks a person. */
export const AWAIT_PERSON = "await-person";
