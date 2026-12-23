package com.davidparry.factory.specmcp.tools;

import java.util.List;
import java.util.Map;

import com.davidparry.factory.specmcp.catalog.SpecException;
import com.davidparry.factory.specmcp.features.FeatureEdit;
import com.davidparry.factory.specmcp.project.Inspection;
import com.davidparry.factory.specmcp.project.MemberStubs;
import com.davidparry.factory.specmcp.project.ProjectInspector;
import com.davidparry.factory.specmcp.project.Stubs;
import com.davidparry.factory.specmcp.project.TestSetup;
import com.davidparry.factory.specmcp.project.TestSources;
import com.davidparry.factory.specmcp.project.Unit;
import com.davidparry.factory.specmcp.project.runner.TestRunner;

/**
 * The tools that change the project rather than its catalog: a recipe's test setup in a unit's build, the
 * feature files and their scenarios, test sources, production stubs, stub methods on an existing type, and
 * the test run. The factory calls them between its agents' turns; an agent is never given one.
 */
final class ProjectWrites {

    private final ProjectInspector inspector;

    private final FeatureEdit features;

    private final TestSetup setup;

    private final TestSources sources;

    private final Stubs stubs;

    private final MemberStubs members;

    private final TestRunner runner;

    ProjectWrites(ProjectInspector inspector, FeatureEdit features, TestSetup setup, TestSources sources, Stubs stubs,
            MemberStubs members, TestRunner runner) {
        this.inspector = inspector;
        this.features = features;
        this.setup = setup;
        this.sources = sources;
        this.stubs = stubs;
        this.members = members;
        this.runner = runner;
    }

    /** Apply a recipe to a unit. */
    Map<String, Object> setup(Arguments arguments) {
        Arguments options = arguments.object("options");
        return this.setup.apply(unit(arguments.required("unit")), arguments.required("recipe"),
                options.optionalFlag("spring"), options.text("glue"));
    }

    /** Create an empty feature file. */
    Map<String, Object> featureCreate(Arguments arguments) {
        return this.features.create(arguments.required("path"), arguments.required("name"));
    }

    /** Add a scenario to a feature file. */
    Map<String, Object> scenarioAdd(Arguments arguments) {
        return this.features.addScenario(arguments.required("feature"), arguments.required("req"),
                arguments.required("name"), arguments.texts("steps"));
    }

    /** Retag a scenario, replace its steps, or both. */
    Map<String, Object> scenarioUpdate(Arguments arguments) {
        return this.features.updateScenario(arguments.required("feature"), arguments.required("name"),
                arguments.text("req"), arguments.optionalTexts("steps"));
    }

    /** Delete a scenario. */
    Map<String, Object> scenarioDelete(Arguments arguments) {
        return this.features.deleteScenario(arguments.required("feature"), arguments.required("name"));
    }

    /** Write a test source or a feature file. */
    Map<String, Object> sourceWrite(Arguments arguments) {
        return this.sources.write(unit(arguments.required("unit")), arguments.required("path"),
                arguments.required("content"), arguments.flag("replace"));
    }

    /** Write a production stub. */
    Map<String, Object> stubWrite(Arguments arguments) {
        String kind = arguments.text("kind");
        List<List<Stubs.Parameter>> constructors = arguments.objects("constructors").stream()
            .map(constructor -> parameters(constructor.objects("parameters"))).toList();
        return this.stubs.write(unit(arguments.required("unit")), arguments.required("type"),
                kind == null ? Stubs.CLASS : kind, arguments.texts("imports"), constructors, methods(arguments));
    }

    /** Add stub methods to a production type that exists. */
    Map<String, Object> stubMethodsAdd(Arguments arguments) {
        return this.members.add(unit(arguments.required("unit")), arguments.required("type"),
                arguments.texts("imports"), methods(arguments));
    }

    /** Run a unit's tests or its clean verification lifecycle. */
    Map<String, Object> runTests(Arguments arguments) {
        Inspection inspection = this.inspector.inspect();
        String id = arguments.text("unit");
        return this.runner.run(id == null ? testableUnit(inspection) : inspection.unit(id), arguments.flag("verify"));
    }

    private Unit unit(String id) {
        return this.inspector.inspect().unit(id);
    }

    private static List<Stubs.Method> methods(Arguments arguments) {
        return arguments.objects("methods").stream()
            .map(method -> new Stubs.Method(method.required("name"),
                    method.text("returns") == null ? "void" : method.text("returns"),
                    parameters(method.objects("parameters")), method.flag("static")))
            .toList();
    }

    private static List<Stubs.Parameter> parameters(List<Arguments> parameters) {
        return parameters.stream()
            .map(parameter -> new Stubs.Parameter(parameter.required("type"), parameter.required("name")))
            .toList();
    }

    private static Unit testableUnit(Inspection inspection) {
        List<Unit> units = inspection.units().stream().filter(Unit::testable).toList();
        if (units.isEmpty()) {
            throw new SpecException("No unit here is one the factory runs tests for: call project_inspect to see "
                    + "what this root builds.");
        }
        if (units.size() > 1) {
            throw new SpecException("Name the unit: tests run one unit at a time, and the units the factory tests here "
                    + "are " + units.stream().map(Unit::id).toList() + ".");
        }
        return units.getFirst();
    }
}
