import { Link, useSearchParams } from "react-router-dom";

export type Tab = { id: string; label: string; count?: number };

/** The section the query names, or the first one when it names none of them. */
export function useTab(tabs: Tab[], param = "tab"): string {
  const [params] = useSearchParams();
  const asked = params.get(param);
  return tabs.find((tab) => tab.id === asked)?.id ?? tabs[0].id;
}

/** The sections of one screen. Each is an address, so a section can be shared and Back returns to the last one. */
export function SubNav({ label, tabs, current, param = "tab" }: {
  label: string;
  tabs: Tab[];
  current: string;
  param?: string;
}) {
  return (
    <nav className="subnav" aria-label={label}>
      {tabs.map((tab, index) => (
        <Link
          key={tab.id}
          to={{ search: index === 0 ? "" : `?${param}=${encodeURIComponent(tab.id)}` }}
          aria-current={tab.id === current ? "page" : undefined}
        >
          {tab.label}
          {tab.count === undefined ? null : <> <span className="count">{tab.count}</span></>}
        </Link>
      ))}
    </nav>
  );
}
