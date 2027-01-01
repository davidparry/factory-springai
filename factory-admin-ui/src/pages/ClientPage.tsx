import { useEffect, useRef, useState, type FormEvent, type KeyboardEvent } from "react";
import { postJsonBody, type SessionSummary, type SessionView } from "../api";
import { fields, statusHelp } from "../explain";
import { Tip } from "../help";
import { useLoad } from "../load";

const refreshMs = 15000;

export function ClientPage() {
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
  if (data === null && error !== "") {
    return <p className="error">{error}</p>;
  }
  if (data === null) {
    return <p>Loading the conversation.</p>;
  }
  const matches = matchesOf(data);
  if (matches.length > 1) {
    return (
      <section className="conversation matches" aria-label="Matching conversations">
        {error !== "" ? <p className="error">{error}</p> : null}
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
      {error !== "" ? <p className="error">{error}</p> : null}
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
