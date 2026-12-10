package com.davidparry.factory.admin;

import java.util.List;

import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.davidparry.factory.adapter.agent.AgentDirectory;
import com.davidparry.factory.adapter.graph.WorkflowView;
import com.davidparry.factory.domain.memory.WorkId;

/**
 * The workflow a run walks: the graph itself, where each run is on it, and what every agent on it
 * is made of. Everything here reads; nothing drives a run.
 */
@RestController
@RequestMapping("/api/admin/workflows")
@CrossOrigin(origins = { "http://localhost:5173", "http://127.0.0.1:5173" })
public class WorkflowController {

    private final WorkflowView workflows;

    private final AgentDirectory agents;

    public WorkflowController(WorkflowView workflows, AgentDirectory agents) {
        this.workflows = workflows;
        this.agents = agents;
    }

    /** Every requirements session and the node it is on, with the graph they all walk. */
    @GetMapping
    public Listing list() {
        return new Listing(WorkflowView.shape(), this.workflows.list());
    }

    /** Every agent this factory knows and every MCP server it is connected to. */
    @GetMapping("/agents")
    public AgentDirectory.Directory agents() {
        return this.agents.read();
    }

    /** One run's workflow: where it is, what it spent, and the state of every node. */
    @GetMapping("/{work}")
    public WorkflowView.Workflow workflow(@PathVariable String work) {
        return this.workflows.of(new WorkId(work))
                .orElseThrow(() -> new AdminController.NotFound("No workflow " + work));
    }

    /** The graph every run walks, and the runs walking it. */
    public record Listing(WorkflowView.Shape shape, List<WorkflowView.Summary> workflows) {
    }
}
