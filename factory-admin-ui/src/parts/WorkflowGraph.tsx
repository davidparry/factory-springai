import { useLayoutEffect, useRef } from "react";
import type { WorkflowEdge, WorkflowNode, WorkflowShape } from "../api";

/** The drawing is never squeezed below this share of its size, so its labels stay legible; the box scrolls instead. */
const smallestScale = 0.9;

const nodeWidth = 132;

const nodeHeight = 46;

const columnGap = 26;

const rowGap = 124;

const graphPad = 14;

const labelBand = 28;

type Spot = { x: number; y: number };

type Placed = { node: WorkflowNode; spot: Spot };

/** The start, the steps and the complete node, by their column on the step row. */
function stepRow(shape: WorkflowShape): Map<string, number> {
  const main = shape.nodes.filter((node) => node.id === "start" || node.kind === "step" || node.id === "complete");
  return new Map(main.map((node, index) => [node.id, index]));
}

/** How many columns a route along the step row spans when it skips a node, or 0 for any other route. */
function skipped(row: Map<string, number>, edge: WorkflowEdge): number {
  const from = row.get(edge.from);
  const to = row.get(edge.to);
  if (from === undefined || to === undefined) {
    return 0;
  }
  const span = Math.abs(to - from);
  return span < 2 ? 0 : span;
}

/** How high above the step row an arc over `span` columns reaches; a wider arc clears the label of one nested in it. */
function arcRise(span: number): number {
  return 20 * span;
}

/** Steps run left to right; a node a run can stop on sits under the node that routes to it. */
function placeNodes(shape: WorkflowShape, row: Map<string, number>, band: number): Placed[] {
  const column = new Map(row);
  const below = new Set<number>();
  for (const node of shape.nodes) {
    if (column.has(node.id)) {
      continue;
    }
    const from = shape.edges.find((edge) => edge.to === node.id && column.has(edge.from));
    let slot = from === undefined ? 0 : (column.get(from.from) ?? 0);
    while (below.has(slot)) {
      slot += 1;
    }
    below.add(slot);
    column.set(node.id, slot);
  }
  return shape.nodes.map((node) => {
    const index = column.get(node.id) ?? 0;
    const second = !row.has(node.id);
    return {
      node,
      spot: {
        x: graphPad + index * (nodeWidth + columnGap) + nodeWidth / 2,
        y: band + (second ? rowGap : 0) + nodeHeight / 2,
      },
    };
  });
}

/** A point part of the way along the curve between two nodes. */
function along(from: Spot, bend: Spot, to: Spot, at: number): Spot {
  const rest = 1 - at;
  return {
    x: rest * rest * from.x + 2 * rest * at * bend.x + at * at * to.x,
    y: rest * rest * from.y + 2 * rest * at * bend.y + at * at * to.y,
  };
}

/** Where the line between two nodes meets the second one's box. */
function onBorder(from: Spot, to: Spot): Spot {
  const dx = to.x - from.x;
  const dy = to.y - from.y;
  const byX = dx === 0 ? Number.POSITIVE_INFINITY : (nodeWidth / 2 + 5) / Math.abs(dx);
  const byY = dy === 0 ? Number.POSITIVE_INFINITY : (nodeHeight / 2 + 5) / Math.abs(dy);
  const scale = Math.min(byX, byY, 0.5);
  return { x: to.x - dx * scale, y: to.y - dy * scale };
}

/** Labels on the routes off the main line are set at different heights so they do not collide. */
const labelAt = [0.3, 0.52, 0.74];

type GraphProps = {
  shape: WorkflowShape;
  states: Map<string, string>;
  active?: string;
  selected?: string;
  onPick?: (id: string) => void;
};

/** The drawing in a box that scrolls sideways, kept on the picked node, with a key to what its colours mean. */
export function WorkflowGraph(props: GraphProps) {
  const scroller = useRef<HTMLDivElement>(null);
  const shown = props.selected ?? props.active;
  useLayoutEffect(() => {
    const box = scroller.current;
    const target = shown === undefined ? null : box?.querySelector(`[data-node="${CSS.escape(shown)}"]`);
    if (box === null || target === null || target === undefined) {
      return;
    }
    const view = box.getBoundingClientRect();
    const spot = target.getBoundingClientRect();
    if (spot.left < view.left || spot.right > view.right) {
      box.scrollLeft += spot.left - view.left - (view.width - spot.width) / 2;
    }
  }, [shown]);
  return (
    <>
      <div className="graph-scroll" ref={scroller}>
        <GraphDrawing {...props} />
      </div>
      <ul className="graph-legend">
        <li><i className="done" />Done</li>
        <li><i className="active" />Running or waiting</li>
        <li><i className="failed" />Failed</li>
        <li><i />Not reached</li>
        <li><i className="loop" />A route that skips or loops back</li>
      </ul>
    </>
  );
}

function GraphDrawing({ shape, states, active, selected, onPick }: GraphProps) {
  const row = stepRow(shape);
  const band = Math.max(labelBand, ...shape.edges.map((edge) => arcRise(skipped(row, edge)) + 16));
  const placed = placeNodes(shape, row, band);
  const spots = new Map(placed.map((item) => [item.node.id, item.spot]));
  const columns = Math.max(...placed.map((item) => item.spot.x)) + nodeWidth / 2 + graphPad;
  const rows = band + rowGap + nodeHeight + graphPad;
  const leaving = shape.edges.filter((edge) => (spots.get(edge.from)?.y ?? 0) !== (spots.get(edge.to)?.y ?? 0));
  return (
    <svg
      className="workflow"
      viewBox={`0 0 ${columns} ${rows}`}
      style={{ minWidth: `${Math.round(columns * smallestScale)}px` }}
      role="group"
      aria-label="Workflow"
    >
      {shape.edges.map((edge) => {
        const from = spots.get(edge.from);
        const to = spots.get(edge.to);
        if (from === undefined || to === undefined) {
          return null;
        }
        const skips = skipped(row, edge);
        if (skips > 0) {
          const top = from.y - nodeHeight / 2;
          const rise = arcRise(skips);
          const middle = (from.x + to.x) / 2;
          return (
            <g className="edge arc" key={`${edge.from}-${edge.to}`} data-from={edge.from} data-to={edge.to}>
              <path d={`M ${from.x} ${top} Q ${middle} ${top - 2 * rise} ${to.x} ${top - 4}`} fill="none" />
              <circle cx={to.x} cy={top - 4} r="3" />
              {edge.label === "" ? null : (
                <text className="edge-label" x={middle} y={top - rise - 4} textAnchor="middle">{edge.label}</text>
              )}
            </g>
          );
        }
        const head = onBorder(to, from);
        const tail = onBorder(from, to);
        const back = shape.edges.some((other) => other.from === edge.to && other.to === edge.from
          && skipped(row, other) === 0);
        const bow = back ? 18 : 0;
        const span = Math.hypot(tail.x - head.x, tail.y - head.y);
        const bend = {
          x: (head.x + tail.x) / 2 + ((tail.y - head.y) / span) * bow,
          y: (head.y + tail.y) / 2 - ((tail.x - head.x) / span) * bow,
        };
        const off = leaving.indexOf(edge);
        const label = off < 0
          ? { x: (head.x + tail.x) / 2, y: from.y - nodeHeight / 2 - 8 }
          : along(head, bend, tail, labelAt[off % labelAt.length]);
        const side = !back ? "middle" : bend.x >= (head.x + tail.x) / 2 ? "start" : "end";
        return (
          <g className="edge" key={`${edge.from}-${edge.to}`} data-from={edge.from} data-to={edge.to}>
            <path d={`M ${head.x} ${head.y} Q ${bend.x} ${bend.y} ${tail.x} ${tail.y}`} fill="none" />
            <circle cx={tail.x} cy={tail.y} r="3" />
            {edge.label === "" ? null : (
              <text className="edge-label" x={label.x} y={label.y} textAnchor={side}>{edge.label}</text>
            )}
          </g>
        );
      })}
      {placed.map(({ node, spot }) => {
        const state = states.get(node.id) ?? "pending";
        const lines = nodeLines(node.title);
        return (
          <g
            key={node.id}
            data-node={node.id}
            className={`node ${state}${node.id === active ? " on" : ""}`}
            role={onPick === undefined ? undefined : "button"}
            tabIndex={onPick === undefined ? undefined : 0}
            aria-current={node.id === selected ? "true" : undefined}
            aria-label={`${node.id} ${state}`}
            aria-description={node.title !== node.id ? node.title : undefined}
            onClick={onPick === undefined ? undefined : () => onPick(node.id)}
            onKeyDown={onPick === undefined ? undefined : (event) => {
              if (event.key === "Enter" || event.key === " ") {
                event.preventDefault();
                onPick(node.id);
              }
            }}
          >
            <rect
              x={spot.x - nodeWidth / 2}
              y={spot.y - nodeHeight / 2}
              width={nodeWidth}
              height={nodeHeight}
              rx="7"
            />
            {lines.map((line, index) => (
              <text key={line} x={spot.x} y={spot.y + (lines.length === 1 ? 4 : index * 13 - 2)} textAnchor="middle">
                {line}
              </text>
            ))}
          </g>
        );
      })}
    </svg>
  );
}

function nodeLines(title: string): string[] {
  if (title.length <= 14) {
    return [title];
  }
  const dot = title.indexOf(".");
  if (dot > 0) {
    return [title.slice(0, dot + 1), title.slice(dot + 1)];
  }
  const space = title.indexOf(" ");
  return space > 0 ? [title.slice(0, space), title.slice(space + 1)] : [title];
}
