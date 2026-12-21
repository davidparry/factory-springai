import type { ReactNode } from "react";
import type { Help } from "../explain";
import { Tip } from "../help";

/**
 * One block of a screen. A card has no accessible name of its own, so its heading is the only one; leave the title
 * off when what it holds brings its own heading. Flush cards hold a table edge to edge.
 */
export function Card({ title, help, actions, flush = false, className, children }: {
  title?: ReactNode;
  help?: Help;
  actions?: ReactNode;
  flush?: boolean;
  className?: string;
  children: ReactNode;
}) {
  const classes = ["card", flush ? "flush" : "", className ?? ""].filter((name) => name !== "").join(" ");
  return (
    <div className={classes}>
      {title === undefined && actions === undefined ? null : (
        <div className="card-head">
          {title === undefined ? <span /> : <h2>{title}{help === undefined ? null : <Tip help={help} />}</h2>}
          {actions}
        </div>
      )}
      <div className="card-body">{children}</div>
    </div>
  );
}

/** Lets a wide table scroll sideways inside its card instead of widening the screen. */
export function TableWrap({ children }: { children: ReactNode }) {
  return <div className="table-wrap">{children}</div>;
}

/** Text the factory stored or produced, kept as written. */
export function CodeBlock({ className, children, id }: { className?: string; children: ReactNode; id?: string }) {
  return <pre className={className === undefined ? "code-block" : `code-block ${className}`} id={id}>{children}</pre>;
}
