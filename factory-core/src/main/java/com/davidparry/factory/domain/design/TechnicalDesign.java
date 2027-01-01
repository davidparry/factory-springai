package com.davidparry.factory.domain.design;

import java.util.List;

/**
 * Structured output of the design-technical agent. It copies the application the survey found,
 * names each change against a requirement id the component draft already cites, and leaves a
 * choice open only when the tree does not settle it. It also carries the technical requirements
 * the step writes into the checkout, each with a Given/When/Then test, and the design those
 * requirements belong to. The step writes that design into {@code design/technical-design.md}.
 */
public record TechnicalDesign(Application application, List<Change> changes, List<Decision> openDecisions,
        List<Requirement> requirements, String design) {

    /** A design that names technical requirements and a narrative, with no survey fields yet. */
    public TechnicalDesign(List<Requirement> requirements, String design) {
        this(Application.unnamed(), List.of(), List.of(), requirements, design);
    }

    public TechnicalDesign {
        application = application == null ? Application.unnamed() : application;
        changes = changes == null ? List.of() : List.copyOf(changes);
        openDecisions = openDecisions == null ? List.of() : List.copyOf(openDecisions);
        requirements = requirements == null ? List.of() : List.copyOf(requirements);
        design = design == null ? "" : design;
    }

    /** Formats a criterion without repeating a clause's keyword when the draft supplied it. */
    public static String criterion(String given, String when, String then) {
        return "Given " + bare(given, "given") + ", when " + bare(when, "when") + ", then " + bare(then, "then");
    }

    private static String bare(String part, String keyword) {
        String text = part.strip();
        return text.regionMatches(true, 0, keyword + " ", 0, keyword.length() + 1)
                ? text.substring(keyword.length() + 1).strip() : text;
    }

    /** The application the survey found: its name, language, build, and what is already there. */
    public record Application(String name, String language, String build, String present) {

        public Application {
            name = name == null ? "" : name;
            language = language == null ? "" : language;
            build = build == null ? "" : build;
            present = present == null ? "" : present;
        }

        static Application unnamed() {
            return new Application("", "", "", "");
        }
    }

    /** One change the task plan calls for, citing a requirement id the draft already cites. */
    public record Change(String requirementId, String work) {

        public Change {
            requirementId = requirementId == null ? "" : requirementId;
            work = work == null ? "" : work;
        }
    }

    /** A choice the tree leaves open, with the two options it does not decide between. */
    public record Decision(String question, String first, String second) {

        public Decision {
            question = question == null ? "" : question;
            first = first == null ? "" : first;
            second = second == null ? "" : second;
        }
    }

    /** One technical requirement: the story, and the given, when and then of its test. */
    public record Requirement(String title, String story, String given, String when, String then) {

        public Requirement {
            title = title == null ? "" : title;
            story = story == null ? "" : story;
            given = given == null ? "" : given;
            when = when == null ? "" : when;
            then = then == null ? "" : then;
        }
    }
}
