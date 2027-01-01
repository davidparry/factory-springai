import { Link } from "react-router-dom";
import type { AgentDirectory, AgentView, McpServerView } from "../api";
import { fields } from "../explain";
import { Tip } from "../help";
import { useLoad } from "../load";
import { TableWrap } from "../ui/Card";
import { KeyValues } from "../ui/KeyValues";
import { Empty, ErrorState, Loading } from "../ui/States";

export const agentsPath = "/api/admin/workflows/agents";

export function AgentCard({ id }: { id: string }) {
  const { data, error } = useLoad<AgentDirectory>(agentsPath);
  if (data === null && error !== "") {
    return <ErrorState error={error} />;
  }
  if (data === null) {
    return <Loading>Loading the agent.</Loading>;
  }
  const agent = data.agents.find((item) => item.id === id);
  if (agent === undefined) {
    return <Empty>No agent runs on this node; it only routes.</Empty>;
  }
  return (
    <>
      {error !== "" ? <ErrorState error={error} /> : null}
      <AgentPack agent={agent} servers={data.servers} />
      <p className="more-link"><Link to={`/agents/${encodeURIComponent(agent.id)}`}>{`Open the ${agent.id} pack`}</Link></p>
    </>
  );
}

/** What an agent's pack is made of: its role and guard, what it reads and writes, its skills, its MCP servers and its prompt. */
export function AgentPack({ agent, servers, promptOpen = false }: { agent: AgentView; servers: McpServerView[]; promptOpen?: boolean }) {
  const offered = new Map<string, string>();
  for (const server of servers) {
    for (const tool of server.tools) {
      offered.set(tool, server.name);
    }
  }
  return (
    <>
      <KeyValues
        pairs={[
          { label: "Model role", help: fields.agentPack, value: agent.modelRole },
          { label: "Scope", value: agent.scope === null || agent.scope === "" ? "none" : agent.scope },
          { label: "Guard", help: fields.agentGuard, value: agent.guard === null ? "none, the output is taken as it comes" : agent.guard },
          { label: "Tools", value: agent.tools.length === 0 ? "none" : agent.tools.join(", ") },
          {
            label: "MCP tools",
            help: fields.mcpServers,
            value: agent.mcpTools.length === 0 ? "none" : agent.mcpTools.map((tool) => `${tool} (${offered.get(tool) ?? "unknown server"})`).join(", "),
          },
          {
            label: "Reads",
            help: fields.board,
            value: agent.reads.length === 0 ? "nothing" : agent.reads.map((read) => `${read.slice} ${read.mode}/${read.priority}`).join(", "),
          },
          { label: "Writes", help: fields.board, value: agent.writes.length === 0 ? "nothing" : agent.writes.join(", ") },
          {
            label: "Long-term",
            help: fields.longTerm,
            value: `${agent.longTermTopic === null || agent.longTermTopic === "" ? "no topic" : agent.longTermTopic}${agent.memorySearch ? ", may search memory" : ""}`,
          },
        ]}
      />
      <h3>Skills<Tip help={fields.agentSkills} /></h3>
      {agent.skills.length === 0 ? <Empty>No skill is appended to this prompt.</Empty> : agent.skills.map((skill) => (
        <pre key={skill.id}>{`${skill.title}\n${skill.body}`}</pre>
      ))}
      <h3>MCP servers<Tip help={fields.mcpServers} /></h3>
      <McpServersGiven agent={agent} servers={servers} />
      <details className="more" open={promptOpen}>
        <summary>System prompt</summary>
        <pre className="code-block">{agent.systemPrompt}</pre>
      </details>
    </>
  );
}

/** The MCP servers this agent is given, and the tools from each one. A tool no server lists is shown on its own. */
function McpServersGiven({ agent, servers }: { agent: AgentView; servers: McpServerView[] }) {
  const claimed = new Set<string>();
  const groups: { name: string; tools: string[] }[] = [];
  for (const server of servers) {
    const tools = server.tools.filter((tool) => agent.mcpTools.includes(tool));
    for (const tool of tools) {
      claimed.add(tool);
    }
    if (tools.length > 0) {
      groups.push({ name: server.name, tools });
    }
  }
  const unknown = agent.mcpTools.filter((tool) => !claimed.has(tool));
  if (unknown.length > 0) {
    groups.push({ name: "unknown server", tools: unknown });
  }
  if (groups.length === 0) {
    return <Empty>No MCP server is given to this agent.</Empty>;
  }
  return (
    <TableWrap>
      <table>
        <thead>
          <tr><th>Server</th><th>Tools</th></tr>
        </thead>
        <tbody>
          {groups.map((group) => (
            <tr key={group.name}>
              <td>{group.name}</td>
              <td>{group.tools.join(", ")}</td>
            </tr>
          ))}
        </tbody>
      </table>
    </TableWrap>
  );
}

/** Every MCP server this process is connected to, with its version and the tools it offers. */
export function McpServerTable({ servers }: { servers: McpServerView[] }) {
  if (servers.length === 0) {
    return <Empty>This process is connected to no MCP server.</Empty>;
  }
  return (
    <TableWrap>
      <table className="stack">
        <thead>
          <tr><th>Server</th><th>Version</th><th>Tools</th></tr>
        </thead>
        <tbody>
          {servers.map((server) => (
            <tr key={server.name}>
              <td className="mono">{server.name}</td>
              <td data-label="Version">{server.version}</td>
              <td data-label="Tools">{server.tools.length === 0 ? "none" : server.tools.join(", ")}</td>
            </tr>
          ))}
        </tbody>
      </table>
    </TableWrap>
  );
}

/** Every agent in the packs, with what it is made of at a glance and whether it runs on the workflow. */
export function AgentTable({ agents }: { agents: AgentView[] }) {
  return (
    <TableWrap>
      <table className="stack">
        <thead>
          <tr>
            <th>Agent</th>
            <th>Model role</th>
            <th><Tip value help={fields.agentGuard}>Guard</Tip></th>
            <th><Tip value help={fields.agentSkills}>Skills</Tip></th>
            <th>Tools</th>
            <th>On the workflow</th>
          </tr>
        </thead>
        <tbody>
          {agents.map((agent) => (
            <tr key={agent.id}>
              <td className="mono"><Link to={`/agents/${encodeURIComponent(agent.id)}`}>{agent.id}</Link></td>
              <td data-label="Model role">{agent.modelRole}</td>
              <td data-label="Guard">{agent.guard ?? "none"}</td>
              <td data-label="Skills">{agent.skills.length === 0 ? "none" : agent.skills.map((skill) => skill.id).join(", ")}</td>
              <td data-label="Tools">{[...agent.tools, ...agent.mcpTools].join(", ") || "none"}</td>
              <td data-label="On the workflow">{agent.improvement ? "no, it judges finished passes" : "yes"}</td>
            </tr>
          ))}
        </tbody>
      </table>
    </TableWrap>
  );
}
