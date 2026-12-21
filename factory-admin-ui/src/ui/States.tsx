import type { ReactNode } from "react";
import { tokenFieldId } from "../shell/TopBar";

export function Loading({ children }: { children: ReactNode }) {
  return <p className="loading">{children}</p>;
}

export function Empty({ children }: { children: ReactNode }) {
  return <p className="empty">{children}</p>;
}

/** A call that failed. A refused token says where the token goes. */
export function ErrorState({ error }: { error: string }) {
  const refused = /^40[13]\b/.test(error);
  return (
    <div className="error-state">
      <p className="error">{error}</p>
      {refused ? (
        <p className="error-hint">
          The factory refused the admin token.
          <button type="button" className="button secondary" onClick={() => document.getElementById(tokenFieldId)?.focus()}>
            Enter the token
          </button>
        </p>
      ) : null}
    </div>
  );
}
