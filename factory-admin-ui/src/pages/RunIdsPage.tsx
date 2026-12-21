import { fields } from "../explain";
import { RunConnections } from "../parts/Links";
import { Card } from "../ui/Card";
import { PageHeader } from "../ui/PageHeader";

export function RunIdsPage() {
  return (
    <>
      <PageHeader
        title="Run ids"
        help={fields.links}
        lede="The work, context and proposition ids that connect passes. Open an id for its memory, or a run for its pass."
      />
      <Card flush>
        <RunConnections />
      </Card>
    </>
  );
}
