import type { AgentDirectory } from "../api";
import { fields } from "../explain";
import { useLoad } from "../load";
import { AgentTable, agentsPath } from "../parts/AgentPack";
import { Card } from "../ui/Card";
import { PageHeader } from "../ui/PageHeader";
import { ErrorState, Loading } from "../ui/States";

export function AgentsPage() {
  const { data, error } = useLoad<AgentDirectory>(agentsPath);
  if (data === null && error !== "") {
    return <ErrorState error={error} />;
  }
  if (data === null) {
    return <Loading>Loading the agents.</Loading>;
  }
  return (
    <>
      {error !== "" ? <ErrorState error={error} /> : null}
      <PageHeader
        title="Agents"
        help={fields.agentPack}
        lede="Every agent in the packs: the model role it calls, the guard on its output, its skills and tools. Open one for its whole pack."
        meta={<span>{data.agents.length === 1 ? "1 agent" : `${data.agents.length} agents`}</span>}
      />
      <Card flush>
        <AgentTable agents={data.agents} />
      </Card>
    </>
  );
}
