import type { ReactNode } from "react";
import type { Help } from "../explain";
import { Tip } from "../help";

/** The title of a screen, a line on what it shows, the facts that place it, and its actions. */
export function PageHeader({ title, help, lede, meta, actions }: {
  title: ReactNode;
  help?: Help;
  lede?: ReactNode;
  meta?: ReactNode;
  actions?: ReactNode;
}) {
  return (
    <div className="page-header">
      <div className="page-title">
        <h1>{title}{help === undefined ? null : <Tip help={help} />}</h1>
        {lede === undefined ? null : <p className="page-lede">{lede}</p>}
        {meta === undefined ? null : <div className="page-meta">{meta}</div>}
      </div>
      {actions === undefined ? null : <div className="page-actions">{actions}</div>}
    </div>
  );
}
