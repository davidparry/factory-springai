import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/**
 * Fails the build when the aggregate JaCoCo report has a module below its line or branch floor, or
 * a class below its line floor.
 *
 * <p>The build runs it with the source launcher:
 *
 * <pre>java CoverageGate.java jacoco.csv module-line module-branch class-line [excluded-class...]</pre>
 */
public class CoverageGate {

    public static void main(String[] args) throws IOException {
        if (args.length < 4) {
            System.err.println("usage: java CoverageGate.java <jacoco.csv> <module-line> <module-branch> <class-line>"
                    + " [excluded-class...]");
            System.exit(2);
        }
        Path report = Path.of(args[0]);
        if (Files.notExists(report)) {
            System.out.println("coverage gate: no report at " + report + ", as no tests ran; nothing to check");
            return;
        }
        List<String> rows = Files.readAllLines(report);
        double moduleLine = Double.parseDouble(args[1]);
        double moduleBranch = Double.parseDouble(args[2]);
        double classLine = Double.parseDouble(args[3]);
        Set<String> excluded = Set.copyOf(Arrays.asList(args).subList(4, args.length));

        List<String> header = List.of(rows.getFirst().split(","));
        int group = header.indexOf("GROUP");
        int pkg = header.indexOf("PACKAGE");
        int type = header.indexOf("CLASS");
        int lineMissed = header.indexOf("LINE_MISSED");
        int lineCovered = header.indexOf("LINE_COVERED");
        int branchMissed = header.indexOf("BRANCH_MISSED");
        int branchCovered = header.indexOf("BRANCH_COVERED");

        Map<String, long[]> modules = new TreeMap<>();
        List<String> failures = new ArrayList<>();
        for (String row : rows.subList(1, rows.size())) {
            String[] cell = row.split(",", -1);
            String name = cell[pkg] + "." + cell[type];
            if (excluded.contains(name)) {
                continue;
            }
            long lm = Long.parseLong(cell[lineMissed]);
            long lc = Long.parseLong(cell[lineCovered]);
            long bm = Long.parseLong(cell[branchMissed]);
            long bc = Long.parseLong(cell[branchCovered]);
            long[] totals = modules.computeIfAbsent(module(cell[group]), key -> new long[4]);
            totals[0] += lm;
            totals[1] += lc;
            totals[2] += bm;
            totals[3] += bc;
            if (ratio(lc, lm) < classLine) {
                failures.add("class  %-88s line %s < %s".formatted(name, percent(ratio(lc, lm)), percent(classLine)));
            }
        }

        for (Map.Entry<String, long[]> module : modules.entrySet()) {
            long[] t = module.getValue();
            double line = ratio(t[1], t[0]);
            double branch = ratio(t[3], t[2]);
            System.out.printf("coverage gate: %-18s line %s  branch %s%n", module.getKey(), percent(line), percent(branch));
            if (line < moduleLine) {
                failures.add("module %s line %s < %s".formatted(module.getKey(), percent(line), percent(moduleLine)));
            }
            if (branch < moduleBranch) {
                failures.add("module %s branch %s < %s".formatted(module.getKey(), percent(branch), percent(moduleBranch)));
            }
        }
        if (!failures.isEmpty()) {
            failures.forEach(failure -> System.err.println("coverage gate: " + failure));
            System.err.printf("coverage gate: %d below the floor of %s line and %s branch per module, %s line per class%n",
                    failures.size(), percent(moduleLine), percent(moduleBranch), percent(classLine));
            System.exit(1);
        }
    }

    /** The aggregate report names a group after the reporting module and the measured one: {@code factory-app/factory-core}. */
    private static String module(String group) {
        return group.substring(group.lastIndexOf('/') + 1);
    }

    /** Nothing to cover counts as covered. */
    private static double ratio(long covered, long missed) {
        return covered + missed == 0 ? 1.0 : (double) covered / (covered + missed);
    }

    private static String percent(double ratio) {
        return "%.1f%%".formatted(ratio * 100);
    }
}
