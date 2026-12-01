// The package index also exports a test registry that imports the ajv8 validator, which needs eval.
import Form, { type IChangeEvent } from "@rjsf/core/lib/components/Form.js";
import type { ErrorSchema, ErrorTransformer } from "@rjsf/utils";
import validator from "@rjsf/validator-cfworker";
import DOMPurify from "dompurify";
import { Fragment, useCallback, useEffect, useMemo, useState, type FormEvent } from "react";
import { read, send, type Answer, type FieldError, type Problem, type Reply, type RequestView } from "./api";
import { draft, forget, idempotencyKey, keepDraft, takeToken } from "./session";

type Screen =
  | { name: "reading" }
  | { name: "missing" }
  | { name: "unreachable" }
  | { name: "request"; view: RequestView };

const OUTCOMES: Record<string, { label: string; meaning: string }> = {
  proceed: { label: "Proceed", meaning: "Run the step again as it is." },
  "needs-info": { label: "Needs more info", meaning: "Run the step again with your note." },
  approve: { label: "Approve", meaning: "Keep the output, and let the run go on." },
  reject: { label: "Reject", meaning: "Fail the run here." },
};

export function App() {
  const [token] = useState(takeToken);
  const [screen, setScreen] = useState<Screen>(token === "" ? { name: "missing" } : { name: "reading" });

  const load = useCallback(() => {
    setScreen({ name: "reading" });
    read(token).then(
      (reply) => setScreen(shown(reply)),
      () => setScreen({ name: "unreachable" }),
    );
  }, [token]);

  useEffect(() => {
    if (token !== "") {
      load();
    }
  }, [token, load]);

  useEffect(() => {
    document.title = screen.name === "request" ? screen.view.title : "Factory request";
  }, [screen]);

  return (
    <main>
      {screen.name === "reading" && <p role="status">Reading the request…</p>}
      {screen.name === "missing" && (
        <section className="ended">
          <h1>This link does not open a request</h1>
          <p>It may be incomplete, or a newer link for the same request has replaced it.</p>
        </section>
      )}
      {screen.name === "unreachable" && (
        <section className="ended">
          <h1>The factory could not be reached</h1>
          <p>Nothing was sent.</p>
          <button type="button" onClick={load}>
            Try again
          </button>
        </section>
      )}
      {screen.name === "request" && (
        <Request
          view={screen.view}
          token={token}
          onView={(view) => setScreen({ name: "request", view })}
          onMissing={() => setScreen({ name: "missing" })}
          onReload={load}
        />
      )}
    </main>
  );
}

function shown(reply: Reply): Screen {
  if ("view" in reply) {
    return { name: "request", view: reply.view };
  }
  return reply.problem.status === 404 ? { name: "missing" } : { name: "unreachable" };
}

type RequestProps = {
  view: RequestView;
  token: string;
  onView: (view: RequestView) => void;
  onMissing: () => void;
  onReload: () => void;
};

function Request(props: RequestProps) {
  const { view } = props;
  const content = useMemo(() => DOMPurify.sanitize(view.contentHtml), [view.contentHtml]);

  useEffect(() => {
    if (view.status !== "open") {
      forget(view.id);
    }
  }, [view.id, view.status]);

  return (
    <article aria-labelledby="request-title">
      <h1 id="request-title">{view.title}</h1>
      <p className="meta">
        {view.agent} · {view.step} ·{" "}
        {view.status === "open" ? (
          <>
            open until <When at={view.expiresAt} />
          </>
        ) : (
          view.status
        )}
      </p>
      <div className="content" aria-label="Request" dangerouslySetInnerHTML={{ __html: content }} />
      {view.status === "open" && <Answering {...props} />}
      {view.status === "answered" && <Answered view={view} />}
      {view.status === "expired" && (
        <p className="ended" role="status">
          This request expired at <When at={view.expiresAt} />. An answer can no longer be sent with this link.
        </p>
      )}
      {view.status === "closed" && (
        <p className="ended" role="status">
          The run has moved on from this request, so it no longer takes an answer.
        </p>
      )}
    </article>
  );
}

function Answering({ view, token, onView, onMissing, onReload }: RequestProps) {
  const [restored] = useState(() => {
    const kept = draft(view.id);
    return kept !== undefined && filled(kept) ? kept : undefined;
  });
  const [data, setData] = useState<Answer>(restored ?? {});
  const [sending, setSending] = useState<string | null>(null);
  const [errors, setErrors] = useState<ErrorSchema>({});
  const [faults, setFaults] = useState<string[]>([]);
  const [notice, setNotice] = useState(restored === undefined ? "" : "Your unsent answer was restored.");

  const refused = (problem: Problem) => {
    switch (problem.code) {
      case "invalid":
        setErrors(errorSchema(problem.errors));
        setFaults(problem.errors.map((error) => `${title(view, error.pointer.split("/")[1])}: ${error.message}`));
        return;
      case "too-large":
        setNotice("This answer is longer than the factory takes. Shorten it, then send it again.");
        return;
      case "not-found":
        onMissing();
        return;
      case "unknown":
        setNotice(`The factory did not record the answer (${problem.status}). It is kept here; send it again.`);
        return;
      default:
        onReload();
    }
  };

  const choose = (outcome: string, formData: Answer | undefined) => {
    if (!view.outcomes.includes(outcome)) {
      return;
    }
    const answer: Answer = { ...formData, outcome };
    const checked = validator.validateFormData(answer, view.schema, undefined, friendly, view.ui);
    if (checked.errors.length > 0) {
      setErrors(checked.errorSchema);
      setFaults(checked.errors.map((error) => `${title(view, error.property?.replace(/^\./, ""))}: ${error.message}`));
      return;
    }
    setErrors({});
    setFaults([]);
    setNotice("");
    setSending(outcome);
    send(token, idempotencyKey(view.id), answer).then(
      (reply) => {
        setSending(null);
        if ("view" in reply) {
          forget(view.id);
          onView(reply.view);
          return;
        }
        refused(reply.problem);
      },
      () => {
        setSending(null);
        setNotice("The factory could not be reached. Your answer is kept here; send it again.");
      },
    );
  };

  const changed = (event: IChangeEvent<Answer>) => {
    const next = event.formData ?? {};
    setData(next);
    keepDraft(view.id, next);
  };

  return (
    <section className="answering" aria-label="Your answer">
      {notice !== "" && (
        <p className="notice" role="status">
          {notice}
        </p>
      )}
      <Form
        schema={view.schema}
        uiSchema={view.ui}
        validator={validator}
        formData={data}
        onChange={changed}
        onSubmit={(event, submit) => choose(submitted(submit), event.formData)}
        extraErrors={errors}
        disabled={sending !== null}
        showErrorList={false}
        noValidate
        noHtml5Validate
      >
        {faults.length > 0 && (
          <ul className="faults" role="alert">
            {faults.map((fault) => (
              <li key={fault}>{fault}</li>
            ))}
          </ul>
        )}
        <button type="submit" disabled hidden aria-hidden="true" />
        <div className="outcomes">
          {view.outcomes.map((outcome) => (
            <button key={outcome} type="submit" name="outcome" value={outcome} disabled={sending !== null}>
              {sending === outcome ? `Sending ${label(outcome)}…` : label(outcome)}
            </button>
          ))}
        </div>
        <dl className="meanings">
          {view.outcomes.map((outcome) => (
            <Fragment key={outcome}>
              <dt>{label(outcome)}</dt>
              <dd>{OUTCOMES[outcome]?.meaning ?? outcome}</dd>
            </Fragment>
          ))}
        </dl>
      </Form>
    </section>
  );
}

function Answered({ view }: { view: RequestView }) {
  const decision = view.decision;
  if (decision === undefined) {
    return (
      <p className="ended" role="status">
        This request has been answered.
      </p>
    );
  }
  const fields = Object.entries(decision.answer).filter(([name]) => name !== "outcome");
  return (
    <section className="answered" aria-label="Decision">
      <h2>Decision recorded: {label(decision.outcome)}</h2>
      <p>
        Recorded at <When at={decision.decidedAt} />. The run goes on from this decision, and the link takes no
        other answer.
      </p>
      {fields.length > 0 && (
        <dl>
          {fields.map(([name, value]) => (
            <Fragment key={name}>
              <dt>{title(view, name)}</dt>
              <dd>{typeof value === "string" ? value : JSON.stringify(value)}</dd>
            </Fragment>
          ))}
        </dl>
      )}
    </section>
  );
}

function When({ at }: { at: string }) {
  return <time dateTime={at}>{new Date(at).toLocaleString()}</time>;
}

function label(outcome: string): string {
  return OUTCOMES[outcome]?.label ?? outcome;
}

/** The field's title from the form, or its name; the whole answer when there is no field. */
function title(view: RequestView, field: string | undefined): string {
  if (field === undefined || field === "") {
    return "The answer";
  }
  const property = view.schema.properties?.[field];
  return typeof property === "object" && typeof property.title === "string" ? property.title : field;
}

/** The outcome button that sent the form. Enter in a field picks none, because the default button is disabled. */
function submitted(submit: FormEvent): string {
  const button = (submit.nativeEvent as SubmitEvent).submitter;
  return button instanceof HTMLButtonElement ? button.value : "";
}

/** The keywords that only wrap another failure, which is reported at its own field. */
const WRAPPERS = new Set(["allOf", "if", "then", "else"]);

const friendly: ErrorTransformer = (errors) =>
  errors
    .filter((error) => !WRAPPERS.has(error.name ?? ""))
    .map((error) =>
      error.name === "required" || (error.name === "pattern" && error.params?.pattern === "\\S")
        ? { ...error, message: "is needed for this decision" }
        : error,
    );

function filled(answer: Answer): boolean {
  return Object.values(answer).some((value) => value !== undefined && value !== null && value !== "");
}

/** The factory's field pointers as the form's error schema, so each message shows at its field. */
function errorSchema(errors: FieldError[]): ErrorSchema {
  const root: Record<string, unknown> = {};
  for (const error of errors) {
    let node = root;
    for (const part of error.pointer.split("/").slice(1)) {
      const name = part.replaceAll("~1", "/").replaceAll("~0", "~");
      node = (node[name] ??= {}) as Record<string, unknown>;
    }
    ((node.__errors ??= []) as string[]).push(error.message);
  }
  return root as ErrorSchema;
}
