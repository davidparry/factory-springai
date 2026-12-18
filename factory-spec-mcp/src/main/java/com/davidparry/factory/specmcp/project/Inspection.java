package com.davidparry.factory.specmcp.project;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.davidparry.factory.specmcp.catalog.SpecException;

/**
 * What {@code project_inspect} found at a root: the units, whether the root is a git checkout and on which
 * branch, and a fingerprint of every build file read, which changes whenever a build file does.
 */
public record Inspection(String root, String fingerprint, boolean repository, String branch, List<Unit> units) {

    public Inspection {
        units = List.copyOf(units);
    }

    /** The unit with {@code id}; a refusal names the units there are. */
    public Unit unit(String id) {
        return find(id).orElseThrow(() -> new SpecException("No unit '" + id + "' at this root. The units are "
                + this.units.stream().map(Unit::id).toList() + "; call project_inspect to see them."));
    }

    /** The unit with {@code id}, if there is one. */
    public Optional<Unit> find(String id) {
        return this.units.stream().filter(unit -> unit.id().equals(id)).findFirst();
    }

    /** What to do with what was found. */
    public String nextStep() {
        if (this.units.isEmpty()) {
            return "No build file was found at this root, so there is nothing to set up or test here.";
        }
        if (this.units.stream().noneMatch(Unit::testable)) {
            return "No unit here is one the factory sets up tests for yet: only Maven and Gradle units with Java "
                    + "code are. Report what was found and stop.";
        }
        if (this.units.stream().filter(Unit::testable).anyMatch(unit -> !unit.gaps().isEmpty())) {
            return "Each unit with gaps lists the recipes that close them. Plan the setup with those recipes, "
                    + "then write the scenarios and tests in the layout the unit reports.";
        }
        return "Unit tests and Cucumber are wired in every unit the factory tests. Write the scenarios and tests "
                + "in the layout each unit reports.";
    }

    /** The inspection as {@code project_inspect} reports it. */
    public Map<String, Object> tree() {
        Map<String, Object> git = new LinkedHashMap<>();
        git.put("repository", this.repository);
        git.put("branch", this.branch);
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("root", this.root);
        body.put("fingerprint", this.fingerprint);
        body.put("git", git);
        body.put("units", this.units.stream().map(Unit::tree).toList());
        body.put("nextStep", nextStep());
        return body;
    }
}
