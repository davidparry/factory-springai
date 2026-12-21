import { useState, type Ref } from "react";
import { Link } from "react-router-dom";
import { saveToken } from "../api";
import { fields } from "../explain";
import { Tip } from "../help";
import { Icon } from "./icons";
import type { Place } from "./nav";

/** The id of the admin token field, which an error for a refused token points to. */
export const tokenFieldId = "admin-token";

export function TopBar({ place, open, onMenu, bearer, onBearer, menuRef }: {
  place: Place;
  open: boolean;
  onMenu: () => void;
  bearer: string;
  onBearer: (bearer: string) => void;
  menuRef?: Ref<HTMLButtonElement>;
}) {
  const [shown, setShown] = useState(false);
  return (
    <header className="topbar">
      <button
        type="button"
        className="menu-button"
        aria-controls="sidebar"
        aria-expanded={open}
        onClick={onMenu}
        ref={menuRef}
      >
        <Icon name="menu" />
        Menu
      </button>
      <nav aria-label="Breadcrumb">
        <ol className="crumbs">
          {place.group === "" ? null : <li>{place.group}</li>}
          {place.screen === undefined ? null : (
            <li>
              {place.item === undefined
                ? <span aria-current="page">{place.screen.label}</span>
                : <Link to={place.screen.to}>{place.screen.label}</Link>}
            </li>
          )}
          {place.item === undefined ? null : (
            <li><span aria-current="page" title={place.item}>{place.item}</span></li>
          )}
        </ol>
      </nav>
      <div className="token">
        <label htmlFor={tokenFieldId}>Admin token</label>
        <Tip help={fields.token} />
        <div className="token-field">
          <input
            id={tokenFieldId}
            type={shown ? "text" : "password"}
            autoComplete="off"
            spellCheck={false}
            placeholder="Paste the token"
            value={bearer}
            onChange={(event) => {
              saveToken(event.target.value);
              onBearer(event.target.value);
            }}
          />
          <button type="button" aria-label="Show token" aria-pressed={shown} onClick={() => setShown(!shown)}>
            <Icon name={shown ? "eyeOff" : "eye"} />
          </button>
        </div>
        <span className={bearer === "" ? "token-note" : "token-note set"}>{bearer === "" ? "No token" : "Token set"}</span>
      </div>
    </header>
  );
}
