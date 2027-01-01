import { Link, useNavigate, useParams } from "react-router-dom";
import type { Improvement } from "../api";
import { fields, stateHelp } from "../explain";
import { harnessPrompt } from "../harness";
import { Tip } from "../help";
import { useLoad } from "../load";
import { DeleteSuggestion, Evidence, HarnessPrompt, JudgmentTitle, LocalChange, Publish } from "../parts/Judgment";
import { Links } from "../parts/Links";
import { Card } from "../ui/Card";
import { PageHeader } from "../ui/PageHeader";
import { Empty, ErrorState, Loading } from "../ui/States";
import { StatusBadge } from "../ui/StatusBadge";
import { SubNav, useTab, type Tab } from "../ui/SubNav";

/** One suggestion: what to change, the change itself, and the conversation the judge read. */
export function SuggestionPage() {
  const { pass = "", agent = "" } = useParams();
  const navigate = useNavigate();
  const { data, error } = useLoad<Improvement[]>("/api/admin/improvements");
  const item = data?.find((each) => each.passId === pass && each.agent === agent);
  const tabs: Tab[] = [
    { id: "suggestion", label: "Suggestion" },
    { id: "change", label: "Change", count: item === undefined ? undefined : item.edits.length },
    { id: "evidence", label: "Evidence", count: item?.evidence.length },
  ];
  const tab = useTab(tabs);
  if (data === null && error !== "") {
    return <ErrorState error={error} />;
  }
  if (data === null) {
    return <Loading>Loading the suggestion.</Loading>;
  }
  if (item === undefined) {
    return (
      <>
        {error !== "" ? <ErrorState error={error} /> : null}
        <PageHeader title={agent} />
        <Empty>
          {"This suggestion is no longer stored. "}
          <Link to="/improvements">Back to the improvements.</Link>
        </Empty>
      </>
    );
  }
  return (
    <>
      {error !== "" ? <ErrorState error={error} /> : null}
      <PageHeader
        title={<JudgmentTitle judgment={item} />}
        meta={
          <>
            <StatusBadge value={item.state} help={stateHelp(item.state)} />
            <Links passId={item.passId} work={item.work} contexts={item.contexts} />
          </>
        }
      />
      <SubNav label="Sections of this suggestion" tabs={tabs} current={tab} />
      {tab === "suggestion" ? (
        <Card>
          <p className="suggestion">{item.suggestion}<Tip help={fields.suggestion} /></p>
          <Publish item={item} />
          <HarnessPrompt text={harnessPrompt(item)} />
          {item.state === "OPEN" ? null : (
            <DeleteSuggestion passId={item.passId} agent={item.agent} onDeleted={() => navigate("/improvements")} />
          )}
        </Card>
      ) : null}
      {tab === "change" ? (
        <Card>
          <LocalChange branch={item.branch} diff={item.diff} />
          {item.edits.length === 0 ? <Empty>The suggestion edits no file.</Empty> : item.edits.map((edit) => (
            <section className="edit" key={edit.path}>
              <h3 className="mono">{edit.path}</h3>
              <pre className="code-block">{edit.content}</pre>
            </section>
          ))}
        </Card>
      ) : null}
      {tab === "evidence" ? (
        <Card title="Evidence" help={fields.evidence}>
          <Evidence turns={item.evidence} />
        </Card>
      ) : null}
    </>
  );
}
