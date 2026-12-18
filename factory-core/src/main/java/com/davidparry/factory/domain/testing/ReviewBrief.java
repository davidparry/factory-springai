package com.davidparry.factory.domain.testing;

import java.util.List;
import java.util.stream.Collectors;

import com.davidparry.factory.domain.design.TechnicalDesign;

/**
 * What the architecture review is shown: the requirements, after the survey's picture of the
 * repository, the requirements this run wrote with their acceptance criteria, the technical design,
 * the newest project facts, the scenarios, the unit step's tests, stubs and methods, the conventions
 * and the outline of the code they touch as the spec server read it, and the factory's notes.
 */
public record ReviewBrief(String requirements, List<SpecRequirement> written, TechnicalDesign design,
        ProjectFacts facts, ScenarioDraft scenarios, RedTests tests, String outline, List<String> notes) {

    public ReviewBrief {
        requirements = requirements == null ? "" : requirements;
        written = written == null ? List.of() : List.copyOf(written);
        design = design == null ? new TechnicalDesign(List.of(), "") : design;
        facts = facts == null ? ProjectFacts.none() : facts;
        scenarios = scenarios == null ? new ScenarioDraft(List.of()) : scenarios;
        tests = tests == null ? new RedTests(List.of(), List.of(), null) : tests;
        outline = outline == null ? "" : outline;
        notes = notes == null ? List.of() : List.copyOf(notes);
    }

    /** The same brief, with the requirements this run wrote, the newest facts, the outline the factory read and its notes. */
    public ReviewBrief with(List<SpecRequirement> found, ProjectFacts newest, String read, List<String> added) {
        return new ReviewBrief(this.requirements, found, this.design, newest, this.scenarios, this.tests, read, added);
    }

    /** The agent's user message, leaving out each part the brief does not hold. */
    public String render() {
        StringBuilder text = new StringBuilder(new TestingBrief(this.requirements, this.written, this.design,
                this.facts, this.scenarios, List.of()).render());
        if (!this.tests.files().isEmpty()) {
            text.append("\nTests written:\n");
        }
        for (RedTests.TestFile file : this.tests.files()) {
            text.append("--- ").append(file.path()).append(" in unit ").append(file.unit())
                .append(file.requirementIds().isEmpty() ? "" : ", for " + String.join(", ", file.requirementIds()))
                .append('\n').append(file.content().strip()).append('\n');
        }
        if (!this.tests.stubs().isEmpty()) {
            text.append("\nStubs written, every member throwing until the code is written:\n");
        }
        for (RedTests.Stub stub : this.tests.stubs()) {
            String simple = stub.type().substring(stub.type().lastIndexOf('.') + 1);
            text.append("- ").append(stub.kind()).append(' ').append(stub.type()).append(" in unit ").append(stub.unit())
                .append('\n');
            stub.constructors().forEach(constructor -> text.append("    ").append(simple)
                .append(parameters(constructor.parameters())).append('\n'));
            stub.methods().forEach(method -> text.append("    ").append(signature(method)).append('\n'));
        }
        if (!this.tests.members().isEmpty()) {
            text.append("\nMethods added to types that exist, each throwing until the code is written:\n");
        }
        for (RedTests.Members members : this.tests.members()) {
            text.append("- ").append(members.type()).append(" in unit ").append(members.unit()).append('\n');
            members.methods().forEach(method -> text.append("    ").append(signature(method)).append('\n'));
        }
        if (!this.outline.isBlank()) {
            text.append("\nThe code they touch, as the spec server outlines it:\n").append(this.outline.strip()).append('\n');
        }
        if (!this.notes.isEmpty()) {
            text.append("\nNotes:\n");
        }
        this.notes.forEach(note -> text.append("- ").append(note).append('\n'));
        return text.toString();
    }

    private static String signature(RedTests.Method method) {
        return (method.isStatic() ? "static " : "") + method.returns() + " " + method.name() + parameters(method.parameters());
    }

    private static String parameters(List<RedTests.Parameter> parameters) {
        return parameters.stream().map(parameter -> parameter.type() + " " + parameter.name())
            .collect(Collectors.joining(", ", "(", ")"));
    }
}
