package com.davidparry.factory.specmcp.project;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import com.davidparry.factory.specmcp.catalog.ProjectFiles;
import com.davidparry.factory.specmcp.catalog.SpecException;

/**
 * Test sources and feature files written for one unit, and only there: a source under one of the unit's test
 * roots with an extension its build compiles, or a feature file under its test resources or its features
 * directory. A build file, production code, the phase log and the catalog are never in reach, and an
 * existing file is replaced only when the caller says so.
 */
public final class TestSources {

    static final int LIMIT = 128 * 1024;

    private final ProjectFiles files;

    /** The test sources of the project at {@code root}, a real path. */
    public TestSources(Path root) {
        this.files = new ProjectFiles(root);
    }

    /** Write {@code content} to {@code path} in {@code unit}, over an existing file only when {@code replace}. */
    public Map<String, Object> write(Unit unit, String path, String content, boolean replace) {
        if (!unit.testable()) {
            throw new SpecException("Unit " + unit.id() + " is not one the factory writes tests for.");
        }
        int bytes = content.getBytes(StandardCharsets.UTF_8).length;
        if (bytes > LIMIT) {
            throw new SpecException(path + ": " + bytes + " bytes is over the " + LIMIT + "-byte limit for one test "
                    + "source.");
        }
        String normalized = Path.of(path).normalize().toString();
        List<String> roots = unit.paths().tests();
        List<String> featureRoots = Stream.concat(unit.paths().testResources().stream(), Stream.of(unit.paths().features()))
            .toList();
        boolean source = roots.stream().anyMatch(root -> normalized.startsWith(root + "/"))
                && unit.ecosystem().extensions().keySet().stream().anyMatch(normalized::endsWith);
        boolean feature = normalized.endsWith(".feature")
                && featureRoots.stream().anyMatch(root -> normalized.startsWith(root + "/"));
        if (!source && !feature) {
            throw new SpecException(path + ": unit " + unit.id() + " takes test sources under " + roots + " ending in "
                    + unit.ecosystem().extensions().keySet() + ", and feature files under " + featureRoots
                    + "; this path is neither.");
        }
        boolean existed = this.files.exists(normalized);
        if (existed && !replace) {
            throw new SpecException(normalized + ": already exists. Pass replace=true to write over it.");
        }
        this.files.write(normalized, content);
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("unit", unit.id());
        body.put("path", normalized);
        body.put("bytes", bytes);
        body.put("replaced", existed);
        body.put("nextStep", feature ? "Call step_definitions_find to see which of its steps lack a definition."
                : "Call run_tests when every test is written: each new test must fail until the production code exists.");
        return body;
    }
}
