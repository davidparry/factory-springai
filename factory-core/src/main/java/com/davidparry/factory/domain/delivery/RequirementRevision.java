package com.davidparry.factory.domain.delivery;

import java.util.Arrays;
import java.util.List;
import java.util.regex.Pattern;

/** A person's correction written to the catalog; prior design and test evidence predates it. */
public record RequirementRevision(String request, String repository, String requirementId, List<String> criteria) {

    public static final String CRITERIA_REQUIRED =
            "Provide the complete replacement Given/When/Then criteria, one per line";

    private static final Pattern CRITERION = Pattern.compile("(?i)Given\\s+\\S.*\\bWhen\\s+\\S.*\\bThen\\s+\\S.*");

    public RequirementRevision {
        criteria = List.copyOf(criteria);
    }

    /** A free-form note is not a catalog correction; every nonblank line must be a criterion. */
    public static List<String> replacementCriteria(String note) {
        List<String> lines = Arrays.stream(note.split("\\R")).map(String::strip)
                .filter(line -> !line.isBlank()).toList();
        return lines.stream().allMatch(line -> CRITERION.matcher(line).matches()) ? lines : List.of();
    }

    public String instruction() {
        return "The person replaced the criteria of " + repository + " " + requirementId + " with:\n"
                + String.join("\n", criteria) + "\nUse these criteria where the original story disagrees.";
    }
}
