import { Link, useParams } from "react-router-dom";
import type { AgentDirectory } from "../api";
import { agentHelp } from "../explain";
import { useLoad } from "../load";
import { AgentPack, agentsPath } from "../parts/AgentPack";
import { Card } from "../ui/Card";
import { PageHeader } from "../ui/PageHeader";
import { Empty, ErrorState, Loading } from "../ui/States";

export function AgentPage() {
  const id = useParams()["*"] ?? "";
  const { data, error } = useLoad<AgentDirectory>(agentsPath);
  if (data === null && error !== "") {
    return <ErrorState error={error} />;
  }
  if (data === null) {
    return <Loading>Loading the agent.</Loading>;
  }
  const agent = data.agents.find((item) => item.id === id);
  if (agent === undefined) {
    return (
      <>
        {error !== "" ? <ErrorState error={error} /> : null}
        <PageHeader title={id} />
        <Empty>
          {"No agent in the packs has this id. "}
          <Link to="/agents">Back to the agents.</Link>
        </Empty>
      </>
    );
  }
  return (
    <>
      {error !== "" ? <ErrorState error={error} /> : null}
      <PageHeader
        title={agent.id}
        help={agentHelp(agent.id)}
        lede={agent.improvement ? "Judges finished passes; it does not run on the workflow." : "Runs on the workflow."}
      />
      <Card>
        <AgentPack agent={agent} servers={data.servers} promptOpen />
      </Card>
    </>
  );
}
