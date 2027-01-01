import { useParams } from "react-router-dom";
import type { WorkView } from "../api";
import { fields } from "../explain";
import { useLoad } from "../load";
import { HumanRequests } from "../parts/HumanRequests";
import { RunLinks } from "../parts/Links";
import { MemoryView } from "../parts/MemoryView";
import { Card } from "../ui/Card";
import { PageHeader } from "../ui/PageHeader";
import { ErrorState, Loading } from "../ui/States";
import { SubNav, useTab, type Tab } from "../ui/SubNav";

const tabs: Tab[] = [
  { id: "memory", label: "Memory" },
  { id: "requests", label: "Requests for a person" },
];

export function WorkPage() {
  const work = useParams()["*"] ?? "";
  const { data, error } = useLoad<WorkView>(`/api/admin/works/${encodeURIComponent(work)}`);
  const tab = useTab(tabs);
  if (data === null && error !== "") {
    return <ErrorState error={error} />;
  }
  if (data === null) {
    return <Loading>Loading the work.</Loading>;
  }
  return (
    <>
      {error !== "" ? <ErrorState error={error} /> : null}
      <PageHeader
        title={data.work}
        help={fields.work}
        lede="The board for this work, and the passes linked to it. Long-term memory stays on the contexts."
      />
      <SubNav label="Sections of this work" tabs={tabs} current={tab} />
      {tab === "memory" ? (
        <>
          <Card title="Passes linked here" help={fields.links}>
            <RunLinks runs={data.runs} />
          </Card>
          <MemoryView memory={data.memory} />
        </>
      ) : <HumanRequests work={data.work} />}
    </>
  );
}
