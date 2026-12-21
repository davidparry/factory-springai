import { useState } from "react";
import { Link, Route, Routes } from "react-router-dom";
import { token } from "./api";
import { ChapterPage } from "./help";
import { TokenContext } from "./load";
import { AgentPage } from "./pages/AgentPage";
import { AgentsPage } from "./pages/AgentsPage";
import { ClientPage } from "./pages/ClientPage";
import { ContextPage } from "./pages/ContextPage";
import { EventsPage } from "./pages/EventsPage";
import { ImprovementsPage } from "./pages/ImprovementsPage";
import { McpServersPage } from "./pages/McpServersPage";
import { OverviewPage } from "./pages/OverviewPage";
import { PrometheusPage } from "./pages/PrometheusPage";
import { RunIdsPage } from "./pages/RunIdsPage";
import { RunPage } from "./pages/RunPage";
import { RunsPage } from "./pages/RunsPage";
import { SuggestionPage } from "./pages/SuggestionPage";
import { WorkPage } from "./pages/WorkPage";
import { WorkflowPage } from "./pages/WorkflowPage";
import { WorkflowsPage } from "./pages/WorkflowsPage";
import { Shell } from "./shell/Shell";

export function App() {
  const [bearer, setBearer] = useState(token());
  return (
    <TokenContext.Provider value={bearer}>
      <Shell bearer={bearer} onBearer={setBearer}>
        <Routes>
          <Route path="/" element={<OverviewPage />} />
          <Route path="/runs" element={<RunsPage />} />
          <Route path="/workflow" element={<WorkflowsPage />} />
          <Route path="/workflow/*" element={<WorkflowPage />} />
          <Route path="/client" element={<ClientPage />} />
          <Route path="/runs/:id" element={<RunPage />} />
          <Route path="/run-ids" element={<RunIdsPage />} />
          <Route path="/works/*" element={<WorkPage />} />
          <Route path="/contexts/*" element={<ContextPage />} />
          <Route path="/agents" element={<AgentsPage />} />
          <Route path="/agents/*" element={<AgentPage />} />
          <Route path="/mcp-servers" element={<McpServersPage />} />
          <Route path="/improvements" element={<ImprovementsPage />} />
          <Route path="/improvements/:pass/:agent" element={<SuggestionPage />} />
          <Route path="/events" element={<EventsPage />} />
          <Route path="/prometheus" element={<PrometheusPage />} />
          <Route path="/chapters/*" element={<ChapterPage />} />
          <Route path="*" element={<NotFound />} />
        </Routes>
      </Shell>
    </TokenContext.Provider>
  );
}

function NotFound() {
  return (
    <>
      <h1>No screen here</h1>
      <p className="empty">This address does not name a screen of the console. <Link to="/">Go to the overview.</Link></p>
    </>
  );
}
