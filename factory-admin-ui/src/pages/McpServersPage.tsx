import type { AgentDirectory } from "../api";
import { fields } from "../explain";
import { useLoad } from "../load";
import { agentsPath, McpServerTable } from "../parts/AgentPack";
import { Card } from "../ui/Card";
import { PageHeader } from "../ui/PageHeader";
import { ErrorState, Loading } from "../ui/States";

export function McpServersPage() {
  const { data, error } = useLoad<AgentDirectory>(agentsPath);
  if (data === null && error !== "") {
    return <ErrorState error={error} />;
  }
  if (data === null) {
    return <Loading>Loading the MCP servers.</Loading>;
  }
  return (
    <>
      {error !== "" ? <ErrorState error={error} /> : null}
      <PageHeader
        title="MCP servers"
        help={fields.mcpServers}
        lede="The MCP servers this process is connected to, and the tools each one offers the agents."
      />
      <Card flush>
        <McpServerTable servers={data.servers} />
      </Card>
    </>
  );
}
