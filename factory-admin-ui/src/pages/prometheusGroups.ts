// Display order. More specific prefixes belong before the families they overlap.
export const metricGroups = [
  { id: "factory", label: "Factory", prefixes: ["app_ai_", "factory_", "spring_ai_", "gen_ai_"] },
  { id: "process", label: "Process", prefixes: ["process_", "system_", "disk_"] },
  { id: "threads", label: "Threads", prefixes: ["jvm_threads_", "executor_", "tomcat_threads_"] },
  {
    id: "jvm", label: "JVM", prefixes: ["jvm_"],
    names: ["application_started_time_seconds", "application_ready_time_seconds"],
  },
  { id: "http", label: "HTTP", prefixes: ["http_", "tomcat_", "okhttp_"] },
  {
    id: "data", label: "Data & Messaging",
    prefixes: ["jdbc_", "hikaricp_", "lettuce_", "kafka_", "spring_kafka_"],
  },
  { id: "logging", label: "Logging", prefixes: ["logback_"] },
  {
    id: "prometheus", label: "Prometheus",
    prefixes: ["prometheus_", "promhttp_", "scrape_", "go_", "net_conntrack_"],
    names: ["up", "ALERTS", "ALERTS_FOR_STATE"],
  },
  { id: "other", label: "Other", prefixes: [] },
] as const;

export type MetricGroup = (typeof metricGroups)[number]["id"];

export function metricGroup(name: string): MetricGroup {
  return metricGroups.find((group) =>
    group.prefixes.some((prefix) => name.startsWith(prefix)) ||
    ("names" in group && group.names.some((metric) => metric === name)),
  )?.id ?? "other";
}
