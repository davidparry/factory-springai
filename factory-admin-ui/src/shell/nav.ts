export type IconName =
  | "overview"
  | "events"
  | "prometheus"
  | "requirements"
  | "workflow"
  | "runs"
  | "links"
  | "agents"
  | "servers"
  | "improvements";

export type NavItem = { label: string; to: string; icon: IconName };

export type NavGroup = { label: string; items: NavItem[] };

export const groups: NavGroup[] = [
  {
    label: "Monitor",
    items: [
      { label: "Overview", to: "/", icon: "overview" },
      { label: "Events", to: "/events", icon: "events" },
      { label: "Prometheus", to: "/prometheus", icon: "prometheus" },
    ],
  },
  {
    label: "Pipeline",
    items: [
      { label: "Requirements", to: "/client", icon: "requirements" },
      { label: "Workflow", to: "/workflow", icon: "workflow" },
      { label: "Runs", to: "/runs", icon: "runs" },
      { label: "Run ids", to: "/run-ids", icon: "links" },
    ],
  },
  {
    label: "Agents and tools",
    items: [
      { label: "Agents", to: "/agents", icon: "agents" },
      { label: "MCP servers", to: "/mcp-servers", icon: "servers" },
    ],
  },
  {
    label: "Learning",
    items: [{ label: "Improvements", to: "/improvements", icon: "improvements" }],
  },
];

/** Where a path sits: its group, the screen the sidebar marks for it, and the item a detail screen shows. */
export type Place = { group: string; screen?: NavItem; item?: string };

/** Detail screens, and the list screen each one belongs under. */
const details: { prefix: string; screen: string; item: (rest: string[]) => string }[] = [
  { prefix: "/runs/", screen: "/runs", item: ([id]) => `Run ${id}` },
  { prefix: "/workflow/", screen: "/workflow", item: (rest) => `Session ${rest.join("/")}` },
  { prefix: "/works/", screen: "/run-ids", item: (rest) => `Work ${rest.join("/")}` },
  { prefix: "/contexts/", screen: "/run-ids", item: (rest) => `Context ${rest.join("/")}` },
  { prefix: "/agents/", screen: "/agents", item: (rest) => rest.join("/") },
  { prefix: "/improvements/", screen: "/improvements", item: ([, agent]) => `Suggestion ${agent ?? ""}`.trim() },
];

function decoded(part: string): string {
  try {
    return decodeURIComponent(part);
  }
  catch {
    return part;
  }
}

export function locate(pathname: string): Place {
  for (const group of groups) {
    const screen = group.items.find((item) => item.to === pathname);
    if (screen !== undefined) {
      return { group: group.label, screen };
    }
  }
  for (const detail of details) {
    if (pathname.startsWith(detail.prefix) && pathname.length > detail.prefix.length) {
      const group = groups.find((each) => each.items.some((item) => item.to === detail.screen));
      const screen = group?.items.find((item) => item.to === detail.screen);
      const rest = pathname.slice(detail.prefix.length).split("/").filter((part) => part !== "").map(decoded);
      return { group: group?.label ?? "", screen, item: detail.item(rest) };
    }
  }
  if (pathname.startsWith("/chapters/")) {
    return { group: "Book", item: decoded(pathname.slice("/chapters/".length)) };
  }
  return { group: "" };
}

/** The window title for a place: the item on a detail screen, the screen otherwise. */
export function titleOf(place: Place): string {
  const name = place.item ?? place.screen?.label;
  return name === undefined ? "Factory" : `${name} · Factory`;
}
