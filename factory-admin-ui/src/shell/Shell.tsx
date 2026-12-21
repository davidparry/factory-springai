import { useEffect, useRef, useState, type ReactNode } from "react";
import { useLocation } from "react-router-dom";
import { locate, titleOf } from "./nav";
import { Sidebar } from "./Sidebar";
import { TopBar } from "./TopBar";

/** The sidebar, the top bar and the screen. Below 900px the sidebar is a drawer behind the Menu button. */
export function Shell({ bearer, onBearer, children }: {
  bearer: string;
  onBearer: (bearer: string) => void;
  children: ReactNode;
}) {
  const { pathname } = useLocation();
  const place = locate(pathname);
  const [open, setOpen] = useState(false);
  const returnFocus = useRef(false);
  const menu = useRef<HTMLButtonElement>(null);
  const sidebar = useRef<HTMLDivElement>(null);

  function dismiss() {
    returnFocus.current = true;
    setOpen(false);
  }

  useEffect(() => {
    document.title = titleOf(locate(pathname));
    setOpen(false);
    window.scrollTo(0, 0);
  }, [pathname]);

  useEffect(() => {
    const wide = window.matchMedia("(min-width: 900px)");
    const closeOnWide = () => {
      if (wide.matches) {
        setOpen(false);
      }
    };
    wide.addEventListener("change", closeOnWide);
    return () => wide.removeEventListener("change", closeOnWide);
  }, []);

  useEffect(() => {
    if (!open) {
      if (returnFocus.current) {
        returnFocus.current = false;
        menu.current?.focus();
      }
      return;
    }
    const links = sidebar.current;
    (links?.querySelector<HTMLElement>("a[aria-current='page']") ?? links?.querySelector<HTMLElement>("a"))?.focus();
    const close = (event: KeyboardEvent) => {
      if (event.key === "Escape") {
        dismiss();
      }
    };
    document.addEventListener("keydown", close);
    return () => document.removeEventListener("keydown", close);
  }, [open]);

  return (
    <>
      <a
        className="skip-link"
        href="#main"
        onClick={(event) => {
          event.preventDefault();
          document.getElementById("main")?.focus();
        }}
      >
        Skip to content
      </a>
      <Sidebar open={open} place={place} onNavigate={() => setOpen(false)} ref={sidebar} />
      <div className={open ? "scrim open" : "scrim"} aria-hidden="true" onClick={dismiss} />
      <div className="frame" inert={open}>
        <TopBar
          place={place}
          open={open}
          onMenu={() => setOpen(true)}
          bearer={bearer}
          onBearer={onBearer}
          menuRef={menu}
        />
        <main id="main" tabIndex={-1}>{children}</main>
      </div>
    </>
  );
}
