package com.davidparry.factory.domain.testing;

import java.util.List;

import com.davidparry.factory.domain.design.TechnicalDesign;

/**
 * What the testing agents are shown: the requirements, the requirements this run wrote with their
 * acceptance criteria, the technical design, the newest project facts, for the unit step the
 * scenarios already written, and the factory's notes, such as the steps that still lack a definition
 * or why the last attempt was not RED. The setup step's brief holds only the requirements, the facts
 * and the notes, since it chooses recipes from the facts and runs on the judge's small window.
 */
public record TestingBrief(String requirements, List<SpecRequirement> written, TechnicalDesign design,
        ProjectFacts facts, ScenarioDraft scenarios, List<String> notes) {

    public TestingBrief {
        requirements = requirements == null ? "" : requirements;
        written = written == null ? List.of() : List.copyOf(written);
        design = design == null ? new TechnicalDesign(List.of(), "") : design;
        facts = facts == null ? ProjectFacts.none() : facts;
        scenarios = scenarios == null ? new ScenarioDraft(List.of()) : scenarios;
        notes = notes == null ? List.of() : List.copyOf(notes);
    }

    /** The same brief, with the requirements this run wrote, the newest facts and the factory's notes. */
    public TestingBrief with(List<SpecRequirement> found, ProjectFacts newest, List<String> added) {
        return new TestingBrief(this.requirements, found, this.design, newest, this.scenarios, added);
    }

    /** The agent's user message, leaving out each part the brief does not hold. */
    public String render() {
        StringBuilder text = new StringBuilder("Requirements:\n").append(this.requirements.strip()).append('\n');
        if (!this.written.isEmpty()) {
            text.append("\nRequirements this run wrote:\n");
        }
        for (SpecRequirement requirement : this.written) {
            text.append("- ").append(requirement.id()).append(" in ").append(requirement.repository()).append(": ")
                .append(requirement.title()).append('\n');
            for (int i = 0; i < requirement.criteria().size(); i++) {
                text.append("  ").append(i + 1).append(". ").append(requirement.criteria().get(i)).append('\n');
            }
        }
        if (!this.design.design().isBlank()) {
            text.append("\nTechnical design:\n").append(this.design.design().strip()).append('\n');
        }
        for (TechnicalDesign.Change change : this.design.changes()) {
            text.append("- ").append(change.requirementId()).append(": ").append(change.work()).append('\n');
        }
        text.append('\n').append(this.facts.text());
        if (!this.scenarios.features().isEmpty()) {
            text.append("\nScenarios written:\n");
        }
        for (ScenarioDraft.Feature feature : this.scenarios.features()) {
            text.append(feature.path()).append(" in unit ").append(feature.unit()).append(": Feature: ")
                .append(feature.name()).append('\n');
            for (ScenarioDraft.Scenario scenario : feature.scenarios()) {
                text.append("  @").append(scenario.requirementId()).append(" Scenario: ").append(scenario.name())
                    .append(" (criterion ").append(scenario.criterion()).append(")\n");
                scenario.steps().forEach(step -> text.append("    ").append(step).append('\n'));
            }
        }
        if (!this.notes.isEmpty()) {
            text.append("\nNotes:\n");
        }
        this.notes.forEach(note -> text.append("- ").append(note).append('\n'));
        return text.toString();
    }
}
