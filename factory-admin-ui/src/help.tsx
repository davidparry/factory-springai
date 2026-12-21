import {
  useEffect,
  useId,
  useLayoutEffect,
  useRef,
  useState,
  type FocusEvent,
  type KeyboardEvent,
  type PointerEvent,
  type ReactNode,
} from "react";
import { Link, useParams } from "react-router-dom";
import type { Help } from "./explain";

const openDelayMs = 400;
const closeDelayMs = 150;

/**
 * An explanation behind a button, with a chapter link when one exists. Resting the pointer opens it after a moment;
 * keyboard focus or a tap opens it at once; Escape, leaving it or a press elsewhere closes it. On a heading, label or
 * column the button is an icon named Explain. On an enumerated value the value itself is the button.
 */
export function Tip({ help, children, value = false, className }: {
  help?: Help;
  children?: ReactNode;
  value?: boolean;
  className?: string;
}) {
  const [open, setOpen] = useState(false);
  const [place, setPlace] = useState<{ left: number; top: number } | null>(null);
  const timer = useRef<number | null>(null);
  const returning = useRef(false);
  const host = useRef<HTMLButtonElement>(null);
  const bubble = useRef<HTMLSpanElement>(null);
  const id = useId();

  function clear() {
    if (timer.current !== null) {
      window.clearTimeout(timer.current);
      timer.current = null;
    }
  }

  function show() {
    clear();
    setOpen(true);
  }

  function hide() {
    clear();
    setOpen(false);
  }

  function later(action: () => void, ms: number) {
    clear();
    timer.current = window.setTimeout(action, ms);
  }

  function within(node: EventTarget | null): boolean {
    return node instanceof Node && (host.current?.contains(node) === true || bubble.current?.contains(node) === true);
  }

  useEffect(() => clear, []);

  useLayoutEffect(() => {
    if (!open) {
      setPlace(null);
      return;
    }
    if (host.current !== null && bubble.current !== null) {
      const box = bubble.current.getBoundingClientRect();
      setPlace(withinView(host.current.getBoundingClientRect(), box.width, box.height));
    }
  }, [open]);

  useEffect(() => {
    if (!open) {
      return;
    }
    const press = (event: Event) => {
      if (!within(event.target)) {
        hide();
      }
    };
    const scroll = (event: Event) => {
      if (!within(event.target)) {
        hide();
      }
    };
    document.addEventListener("pointerdown", press);
    window.addEventListener("scroll", scroll, true);
    window.addEventListener("resize", hide);
    return () => {
      document.removeEventListener("pointerdown", press);
      window.removeEventListener("scroll", scroll, true);
      window.removeEventListener("resize", hide);
    };
  }, [open]);

  if (help === undefined || help.text === "") {
    return <>{children}</>;
  }

  const handlers = {
    onClick: () => (open ? hide() : show()),
    onFocus: (event: FocusEvent<HTMLButtonElement>) => {
      if (returning.current) {
        returning.current = false;
      }
      else if (event.currentTarget.matches(":focus-visible")) {
        show();
      }
    },
    onBlur: (event: FocusEvent<HTMLButtonElement>) => {
      if (!within(event.relatedTarget)) {
        hide();
      }
    },
    onKeyDown: (event: KeyboardEvent<HTMLButtonElement>) => {
      if (event.key === "Escape" && open) {
        event.stopPropagation();
        hide();
      }
    },
    onPointerEnter: (event: PointerEvent<HTMLButtonElement>) => {
      if (event.pointerType !== "touch") {
        later(show, openDelayMs);
      }
    },
    onPointerLeave: (event: PointerEvent<HTMLButtonElement>) => {
      if (event.pointerType !== "touch") {
        later(hide, closeDelayMs);
      }
    },
  };
  const chapterName = help.chapter?.split("/").pop();
  const shown = open ? (
    <span
      className="tip-bubble"
      id={id}
      role="tooltip"
      ref={bubble}
      style={place === null ? { left: 0, top: 0, visibility: "hidden" } : place}
      onPointerEnter={clear}
      onPointerLeave={(event) => {
        if (event.pointerType !== "touch") {
          later(hide, closeDelayMs);
        }
      }}
      onBlur={(event) => {
        if (!within(event.relatedTarget)) {
          hide();
        }
      }}
      onKeyDown={(event) => {
        if (event.key === "Escape") {
          event.stopPropagation();
          hide();
          returning.current = true;
          host.current?.focus();
        }
      }}
    >
      <span>{help.text}</span>
      {help.chapter !== undefined && chapterName !== undefined ? (
        <Link to={`/chapters/${help.chapter}`}>{chapterName}</Link>
      ) : null}
    </span>
  ) : null;

  if (value) {
    return (
      <>
        <button
          type="button"
          className={className === undefined ? "tip-value" : `${className} tip-value`}
          ref={host}
          aria-expanded={open}
          aria-describedby={open ? id : undefined}
          {...handlers}
        >
          {children}
        </button>
        {shown}
      </>
    );
  }
  return (
    <>
      {children}
      <button
        type="button"
        className="tip"
        ref={host}
        aria-label="Explain"
        aria-expanded={open}
        aria-describedby={open ? id : undefined}
        {...handlers}
      >
        <svg viewBox="0 0 16 16" aria-hidden="true" focusable="false">
          <circle cx="8" cy="8" r="6.25" fill="none" stroke="currentColor" strokeWidth="1.4" />
          <circle cx="8" cy="5.1" r="0.9" fill="currentColor" />
          <path d="M8 7.5v3.6" stroke="currentColor" strokeWidth="1.5" strokeLinecap="round" />
        </svg>
      </button>
      {shown}
    </>
  );
}

function withinView(anchor: DOMRect, width: number, height: number) {
  const margin = 8;
  const room = window.innerWidth - margin * 2;
  const used = Math.min(width, room);
  let left = anchor.left;
  if (left + used > window.innerWidth - margin) {
    left = window.innerWidth - margin - used;
  }
  left = Math.max(margin, left);
  let top = anchor.bottom + 6;
  if (top + height > window.innerHeight - margin) {
    top = Math.max(margin, anchor.top - height - 6);
  }
  return { left, top };
}

type Block =
  | { kind: "h"; level: number; text: string }
  | { kind: "p"; text: string }
  | { kind: "pre"; text: string };

/** The chapter named by the route, served from the book's generated chapters. */
export function ChapterPage() {
  const params = useParams();
  const name = params["*"] ?? "";
  const [text, setText] = useState<string | null>(null);
  const [error, setError] = useState("");

  useEffect(() => {
    let live = true;
    setText(null);
    setError("");
    fetch(`/factory-chapters/${name}.md`)
      .then(async (response) => {
        if (!response.ok) {
          throw new Error(`${response.status} ${response.statusText}`);
        }
        return response.text();
      })
      .then(
        (body) => {
          if (live) {
            setText(body);
          }
        },
        (reason: unknown) => {
          if (live) {
            setError(reason instanceof Error ? reason.message : "The chapter could not be loaded.");
          }
        },
      );
    return () => {
      live = false;
    };
  }, [name]);

  if (error !== "") {
    return <p className="error">{error}</p>;
  }
  if (text === null) {
    return <p className="loading">Loading the chapter.</p>;
  }
  return (
    <article className="chapter">
      {blocks(text).map((block, index) => {
        if (block.kind === "h") {
          const Tag = `h${block.level}` as "h1" | "h2" | "h3";
          return <Tag key={index}>{inline(block.text, name)}</Tag>;
        }
        if (block.kind === "pre") {
          return <pre key={index}>{block.text}</pre>;
        }
        return <p key={index}>{inline(block.text, name)}</p>;
      })}
    </article>
  );
}

function blocks(markdown: string): Block[] {
  const out: Block[] = [];
  const lines = markdown.split("\n");
  let paragraph = "";
  let code: string[] | null = null;
  function flush() {
    if (paragraph !== "") {
      out.push({ kind: "p", text: paragraph.trim() });
      paragraph = "";
    }
  }
  for (const line of lines) {
    if (code !== null) {
      if (line.startsWith("```")) {
        out.push({ kind: "pre", text: code.join("\n") });
        code = null;
      } else {
        code.push(line);
      }
      continue;
    }
    if (line.startsWith("```")) {
      flush();
      code = [];
      continue;
    }
    const heading = /^(#{1,3}) /.exec(line);
    if (heading !== null) {
      flush();
      out.push({ kind: "h", level: heading[1].length, text: line.slice(heading[1].length + 1) });
      continue;
    }
    if (line.trim().startsWith("- ")) {
      flush();
      out.push({ kind: "p", text: line.trim() });
      continue;
    }
    paragraph = paragraph === "" ? line : `${paragraph} ${line}`;
  }
  flush();
  return out;
}

function inline(text: string, from: string): ReactNode[] {
  const nodes: ReactNode[] = [];
  const pattern = /\[([^\]]+)\]\(([^)]+)\)|`([^`]+)`/g;
  let cursor = 0;
  for (const match of text.matchAll(pattern)) {
    const index = match.index ?? 0;
    if (index > cursor) {
      nodes.push(text.slice(cursor, index));
    }
    if (match[3] !== undefined) {
      nodes.push(<code key={index}>{match[3]}</code>);
    } else {
      const href = chapterHref(from, match[2]);
      nodes.push(
        href.startsWith("/") ? (
          <Link key={index} to={href}>{match[1]}</Link>
        ) : href.startsWith("http://") || href.startsWith("https://") ? (
          <a key={index} href={href}>{match[1]}</a>
        ) : (
          match[1]
        ),
      );
    }
    cursor = index + match[0].length;
  }
  if (cursor < text.length) {
    nodes.push(text.slice(cursor));
  }
  return nodes;
}

function chapterHref(from: string, href: string): string {
  if (href.startsWith("http://") || href.startsWith("https://")) {
    return href;
  }
  if (!href.endsWith(".md")) {
    return href;
  }
  const parts = from.split("/");
  parts.pop();
  for (const part of href.split("/")) {
    if (part === "..") {
      parts.pop();
    } else if (part !== "." && part !== "") {
      parts.push(part.replace(/\.md$/, ""));
    }
  }
  return `/chapters/${parts.join("/")}`;
}
