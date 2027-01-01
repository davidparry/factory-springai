package com.davidparry.factory.specmcp.tools;

import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.davidparry.factory.specmcp.catalog.SpecException;
import com.davidparry.factory.specmcp.catalog.TddLog;
import com.davidparry.factory.specmcp.features.ProjectFeatures;
import com.davidparry.factory.specmcp.project.Inspection;
import com.davidparry.factory.specmcp.project.ProjectInspector;
import com.davidparry.factory.specmcp.project.SecurityInspector;
import com.davidparry.factory.specmcp.project.SourceOutline;
import com.davidparry.factory.specmcp.project.SourceReader;
import com.davidparry.factory.specmcp.project.StepMatcher;
import com.davidparry.factory.specmcp.project.Unit;

/**
 * The tools that read the project rather than its catalog: the root, the test-driven phase, what the build
 * and its test frameworks are, which steps lack a definition, how a unit's code is organized, and the lines
 * of one of its files. Nothing here writes a file or starts a process.
 */
final class ProjectReads {

    private final Path root;

    private final ProjectInspector inspector;

    private final ProjectFeatures features;

    private final SourceOutline outline;

    private final SourceReader reader;

    private final SecurityInspector security;

    ProjectReads(Path root, ProjectInspector inspector, ProjectFeatures features) {
        this.root = root;
        this.inspector = inspector;
        this.features = features;
        this.outline = new SourceOutline(root);
        this.reader = new SourceReader(root);
        this.security = new SecurityInspector(root);
    }

    /** The root every path is relative to. */
    Map<String, Object> root(Arguments arguments) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("nextStep", "Call list_requirements to see the backlog at this root.");
        body.put("root", this.root.toString());
        return body;
    }

    /** The phase the test runs left, with the newest counts and entries. */
    Map<String, Object> tddState(Arguments arguments) {
        return TddLog.report(this.root);
    }

    /** The units, their builds and test frameworks, and what this host lacks to run their tests. */
    Map<String, Object> inspect(Arguments arguments) {
        return this.inspector.inspect().tree();
    }

    /** The steps of a unit's feature files no step definition matches. */
    Map<String, Object> steps(Arguments arguments) {
        Inspection inspection = this.inspector.inspect();
        String id = arguments.text("unit");
        Unit unit = id == null ? cucumberUnit(inspection) : inspection.unit(id);
        return new StepMatcher(this.root, this.features).find(unit, arguments.texts("features"));
    }

    /** The conventions for a unit's languages and frameworks, and an outline of its source files. */
    Map<String, Object> outline(Arguments arguments) {
        return this.outline.outline(this.inspector.inspect().unit(arguments.required("unit")),
                arguments.texts("packages"), arguments.texts("types"));
    }

    /** Lines of one file under a unit's source and test roots, or of its build file. */
    Map<String, Object> read(Arguments arguments) {
        return this.reader.read(this.inspector.inspect().unit(arguments.required("unit")), arguments.required("path"),
                arguments.optionalNumber("from"), arguments.optionalNumber("to"));
    }

    /** Deterministic security evidence of the project root. */
    Map<String, Object> security(Arguments arguments) {
        return this.security.inspect();
    }

    private static Unit cucumberUnit(Inspection inspection) {
        List<Unit> units = inspection.units().stream()
            .filter(unit -> unit.ecosystem().frameworks().stream().anyMatch(framework -> framework.steps() != null))
            .toList();
        if (units.size() != 1) {
            throw new SpecException("Name the unit: step definitions are matched one unit at a time, and the Cucumber "
                    + "JVM units here are " + units.stream().map(Unit::id).toList() + ".");
        }
        return units.getFirst();
    }
}
