package com.davidparry.factory.specmcp.project;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.StreamSupport;

import com.davidparry.factory.specmcp.catalog.SpecException;

/**
 * What {@code source_read} gives: lines of one file of a unit, a file under its production, test or
 * test-resource roots or its features directory, or its build file. A hidden path, such as {@code .git} or
 * {@code .spec}, and every other path are refused, and one read stops at {@value #LINES} lines and about
 * {@value #LIMIT} characters, a longer line cut at that limit, saying where to read on. Nothing here writes a
 * file.
 */
public final class SourceReader {

    /** The most lines one read gives. */
    static final int LINES = 400;

    /** The most characters one read gives. */
    static final int LIMIT = 32 * 1024;

    private final ProjectTree tree;

    /** The reads of the project at {@code root}, a real path. */
    public SourceReader(Path root) {
        this.tree = new ProjectTree(root, ProjectTree.Limits.DEFAULT);
    }

    /**
     * Lines {@code from} to {@code to} of {@code path}, relative to the project root: from the first line when
     * {@code from} is null, and {@value #LINES} lines on when {@code to} is.
     */
    public Map<String, Object> read(Unit unit, String path, Long from, Long to) {
        String file = Path.of(path).normalize().toString();
        List<String> roots = new ArrayList<>(unit.paths().production());
        roots.addAll(unit.paths().tests());
        roots.addAll(unit.paths().testResources());
        roots.add(unit.paths().features());
        boolean hidden = StreamSupport.stream(Path.of(file).spliterator(), false)
            .anyMatch(name -> name.toString().startsWith("."));
        boolean reachable = file.equals(unit.build().file())
                || roots.stream().anyMatch(root -> file.startsWith((root + "/").replaceFirst("^\\./", "")));
        if (hidden || !reachable) {
            throw new SpecException(path + " is not a file source_read reads: it reads the production, test and "
                    + "test-resource roots of unit '" + unit.id() + "', its features directory and its build file, and "
                    + "never a hidden path such as .git or .spec.");
        }
        List<String> lines = this.tree.read(file)
            .orElseThrow(() -> new SpecException(path + " is not a text file of at most 1 MiB in unit '" + unit.id()
                    + "'."))
            .lines().toList();
        long first = from == null ? 1 : from;
        long last = Math.min(to == null ? Long.MAX_VALUE : to, first + LINES - 1);
        if (first < 1 || first > Math.max(lines.size(), 1) || last < first) {
            throw new SpecException("Lines " + first + " to " + last + " are not in " + file + ", which has "
                    + lines.size() + " lines.");
        }
        StringBuilder content = new StringBuilder();
        int shown = (int) first - 1;
        while (shown < Math.min(last, lines.size())
                && (content.isEmpty() || content.length() + lines.get(shown).length() < LIMIT)) {
            String line = lines.get(shown);
            content.append(line, 0, Math.min(line.length(), LIMIT)).append('\n');
            shown++;
        }
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("unit", unit.id());
        body.put("path", file);
        body.put("from", first);
        body.put("to", shown);
        body.put("lines", lines.size());
        body.put("content", content.toString());
        body.put("nextStep", shown < lines.size() ? "Call source_read again with from " + (shown + 1) + " to read on."
                : "That is the end of the file.");
        return body;
    }
}
