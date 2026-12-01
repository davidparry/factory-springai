import { useEffect, useRef, useState, type ReactNode } from "react";
import { Link, useParams } from "react-router-dom";
import type { Help } from "./explain";

const delayMs = 1000;

/** Shows an explanation after the pointer has rested on the icon for one second, with a chapter link when one exists. */
export function Tip({ help, children }: { help?: Help; children: ReactNode }) {
  const [open, setOpen] = useState(false);
  const [place, setPlace] = useState({ left: 0, top: 0 });
  const timer = useRef<number | null>(null);
  const host = useRef<HTMLSpanElement>(null);
  const body = useRef<HTMLSpanElement>(null);

  function arm() {
    const box = host.current?.getBoundingClientRect();
    if (timer.current !== null) {
      window.clearTimeout(timer.current);
    }
    timer.current = window.setTimeout(() => {
      if (box !== undefined) {
        setPlace(withinView(box, 22 * 16, 8 * 16));
      }
      setOpen(true);
    }, delayMs);
  }

  function disarm() {
    if (timer.current !== null) {
      window.clearTimeout(timer.current);
      timer.current = null;
    }
    setOpen(false);
  }

  useEffect(() => () => {
    if (timer.current !== null) {
      window.clearTimeout(timer.current);
    }
  }, []);

  useEffect(() => {
    if (!open || host.current === null || body.current === null) {
      return;
    }
    const anchor = host.current.getBoundingClientRect();
    const tip = body.current.getBoundingClientRect();
    setPlace(withinView(anchor, tip.width, tip.height));
  }, [open]);

  if (help === undefined || help.text === "") {
    return <>{children}</>;
  }
  const chapterName = help.chapter?.split("/").pop();
  return (
    <>
      {children}
      <span className="tip" ref={host} onPointerEnter={arm} onPointerLeave={disarm} aria-label="Explain">
        <svg className="tip-mark" viewBox="0 0 16 16" aria-hidden="true">
          <circle cx="8" cy="8" r="6.25" fill="none" stroke="currentColor" strokeWidth="1.4" />
          <circle cx="8" cy="5.1" r="0.9" fill="currentColor" />
          <path d="M8 7.5v3.6" stroke="currentColor" strokeWidth="1.5" strokeLinecap="round" />
        </svg>
        {open ? (
          <span className="tip-body" role="tooltip" ref={body} style={{ left: place.left, top: place.top }}>
            <span>{help.text}</span>
            {help.chapter !== undefined && chapterName !== undefined ? (
              <Link to={`/chapters/${help.chapter}`}>{chapterName}</Link>
            ) : null}
          </span>
        ) : null}
      </span>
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
    return <p>Loading the chapter.</p>;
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
