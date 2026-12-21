import { useState } from "react";
import type { PrometheusSeries, PrometheusView } from "../api";
import { fields } from "../explain";
import { useLoad } from "../load";
import { Card } from "../ui/Card";
import { PageHeader } from "../ui/PageHeader";
import { Empty, ErrorState, Loading } from "../ui/States";
import { SubNav, useTab, type Tab } from "../ui/SubNav";

const prometheusWindows = ["5m", "15m", "1h", "6h"];

const seriesColors = ["#c2410c", "#0f766e", "#1d4ed8", "#a16207", "#7c3aed", "#be123c", "#1c1917"];

const metricGroups = ["Factory", "HTTP", "Process", "Prometheus", "Other"];

export function PrometheusPage() {
  const [selected, setSelected] = useState("15m");
  const [filter, setFilter] = useState("");
  const { data, error } = useLoad<PrometheusView>(`/api/admin/prometheus?window=${selected}`, 15000);
  const needle = filter.trim().toLowerCase();
  const visible = (data?.series ?? []).filter((series) => needle === "" || series.name.toLowerCase().includes(needle));
  const grouped = new Map<string, Map<string, PrometheusSeries[]>>();
  for (const series of visible) {
    const group = metricGroup(series.name);
    const metrics = grouped.get(group) ?? new Map<string, PrometheusSeries[]>();
    const rows = metrics.get(series.name) ?? [];
    rows.push(series);
    metrics.set(series.name, rows);
    grouped.set(group, metrics);
  }
  const tabs: Tab[] = [
    { id: "all", label: "All", count: [...grouped.values()].reduce((sum, metrics) => sum + metrics.size, 0) },
    ...metricGroups.map((group) => ({ id: group.toLowerCase(), label: group, count: grouped.get(group)?.size ?? 0 })),
  ];
  const tab = useTab(tabs, "group");
  if (error !== "") {
    return <ErrorState error={error} />;
  }
  if (data === null) {
    return <Loading>Loading Prometheus.</Loading>;
  }
  const shownGroups = metricGroups.filter((group) => (tab === "all" || tab === group.toLowerCase()) && grouped.has(group));
  return (
    <>
      <PageHeader
        title="Prometheus"
        help={fields.prometheus}
        lede="The alerts and the metrics Prometheus holds for this factory, over the window you choose."
        meta={<span>{`${data.series.length} series across ${new Set(data.series.map((series) => series.name)).size} metrics`}</span>}
      />
      {data.available ? null : <p className="error">{data.message}</p>}
      <div className="toolbar">
        <div className="choices" role="group" aria-label="Window">
          {prometheusWindows.map((windowName) => (
            <button
              key={windowName}
              type="button"
              aria-pressed={selected === windowName}
              onClick={() => setSelected(windowName)}
            >
              {windowName}
            </button>
          ))}
        </div>
        <input
          type="search"
          aria-label="Filter metrics"
          placeholder="Filter metrics"
          value={filter}
          onChange={(event) => setFilter(event.target.value)}
        />
      </div>
      <Card title="Alerts" help={fields.alerts}>
        {data.alerts.length === 0 ? <Empty>No alerts are firing or pending.</Empty> : (
          <ul className="alerts">
            {data.alerts.map((alert) => (
              <li key={`${alert.name}-${alert.activeAt}-${alert.summary}`} className={alert.state}>
                <strong>{alert.name === "" ? "alert" : alert.name}</strong>
                {" "}
                {alert.state}
                {alert.severity === "" ? "" : ` · ${alert.severity}`}
                {alert.summary === "" ? "" : ` — ${alert.summary}`}
              </li>
            ))}
          </ul>
        )}
      </Card>
      <SubNav label="Metric groups" tabs={tabs} current={tab} param="group" />
      {shownGroups.length === 0 ? <Empty>No metric matches.</Empty> : shownGroups.map((group) => (
        <section className="metric-group" key={group}>
          {tab === "all" ? <h2 className="section-title">{group}</h2> : null}
          <div className="metric-grid">
            {[...(grouped.get(group) ?? new Map<string, PrometheusSeries[]>())].map(([name, series]) => (
              <MetricChart key={name} name={name} series={series} />
            ))}
          </div>
        </section>
      ))}
    </>
  );
}

function metricGroup(name: string): string {
  if (name.startsWith("app_ai_") || name.startsWith("factory_")) {
    return "Factory";
  }
  if (name.startsWith("http_") || name.startsWith("tomcat_") || name.startsWith("spring_")) {
    return "HTTP";
  }
  if (name.startsWith("jvm_") || name.startsWith("process_") || name.startsWith("system_") || name.startsWith("disk_")) {
    return "Process";
  }
  if (name.startsWith("prometheus_")) {
    return "Prometheus";
  }
  return "Other";
}

function MetricChart({ name, series }: { name: string; series: PrometheusSeries[] }) {
  const width = 320;
  const height = 96;
  const pad = 6;
  const times = series.flatMap((item) => item.points.map((point) => point.time));
  const values = series.flatMap((item) => item.points.map((point) => point.value));
  const t0 = Math.min(...times);
  const t1 = Math.max(...times);
  const v0 = Math.min(...values);
  const v1 = Math.max(...values);
  const x = (time: number) => (t1 === t0 ? width / 2 : pad + ((time - t0) / (t1 - t0)) * (width - pad * 2));
  const y = (value: number) => (v1 === v0 ? height / 2 : pad + (1 - (value - v0) / (v1 - v0)) * (height - pad * 2));
  return (
    <article className="metric">
      <h3>{name}</h3>
      <svg viewBox={`0 0 ${width} ${height}`} role="img" aria-label={name} preserveAspectRatio="none">
        {series.map((item, index) => {
          const color = seriesColors[index % seriesColors.length];
          if (item.points.length === 1) {
            const point = item.points[0];
            return <circle key={`${index}-${labelText(item.labels)}`} cx={x(point.time)} cy={y(point.value)} r="2.5" fill={color} />;
          }
          const points = item.points.map((point) => `${x(point.time)},${y(point.value)}`).join(" ");
          return (
            <polyline
              key={`${index}-${labelText(item.labels)}`}
              fill="none"
              stroke={color}
              strokeWidth="1.75"
              vectorEffect="non-scaling-stroke"
              points={points}
            />
          );
        })}
      </svg>
      <ul className="legend">
        {series.map((item, index) => {
          const latest = item.points[item.points.length - 1];
          return (
            <li key={labelText(item.labels)}>
              <span className="swatch" style={{ background: seriesColors[index % seriesColors.length] }} />
              {`${labelText(item.labels)} ${formatSample(latest.value)}`}
            </li>
          );
        })}
      </ul>
    </article>
  );
}

function labelText(labels: Record<string, string>): string {
  const parts = Object.entries(labels).map(([key, value]) => `${key}=${value}`);
  return parts.length === 0 ? "no labels" : parts.join(" ");
}

function formatSample(value: number): string {
  const abs = Math.abs(value);
  if (abs !== 0 && (abs >= 1000 || abs < 0.01)) {
    return value.toExponential(2);
  }
  return new Intl.NumberFormat("en-US", { maximumFractionDigits: 3 }).format(value);
}
