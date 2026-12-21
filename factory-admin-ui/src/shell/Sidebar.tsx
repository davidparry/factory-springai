import type { Ref } from "react";
import { Link } from "react-router-dom";
import { Icon } from "./icons";
import { groups, type Place } from "./nav";

/** The grouped screens. A detail screen marks the list it belongs under. */
export function Sidebar({ open, place, onNavigate, ref }: {
  open: boolean;
  place: Place;
  onNavigate: () => void;
  ref?: Ref<HTMLDivElement>;
}) {
  return (
    <div id="sidebar" className={open ? "sidebar open" : "sidebar"} ref={ref}>
      <Link className="brand" to="/" onClick={onNavigate}>
        <img src="/favicon.svg" alt="" width="26" height="26" />
        Factory
      </Link>
      <nav className="nav" aria-label="Main">
        {groups.map((group) => (
          <div className="nav-group" key={group.label}>
            <p className="nav-label">{group.label}</p>
            <ul>
              {group.items.map((item) => (
                <li key={item.to}>
                  <Link
                    to={item.to}
                    aria-current={place.screen?.to === item.to ? "page" : undefined}
                    onClick={onNavigate}
                  >
                    <Icon name={item.icon} />
                    {item.label}
                  </Link>
                </li>
              ))}
            </ul>
          </div>
        ))}
      </nav>
    </div>
  );
}
