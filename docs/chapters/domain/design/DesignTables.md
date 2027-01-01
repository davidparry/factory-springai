# DesignTables

Package `com.davidparry.factory.domain.design`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/design/DesignTables.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/design/DesignTables.java).

## The type

The lines the design briefs show a draft, a plan and the notes in.

Package-private and protected members:

- `static void components(StringBuilder text, String heading, ComponentDraft draft)`: A heading, then one line per component: its id, name, responsibility and the ids it cites.
- `static void tasks(StringBuilder text, String heading, TaskPlan plan)`: A heading, then one line per task: its id, the requirement id it cites and its summary.
- `static void notes(StringBuilder text, List<String> notes)`: The notes under their heading, one per line; nothing when there are none.

## Training

1. What is `DesignTables` responsible for?
2. Which package-private or protected methods does `DesignTables` declare?
3. Which project types use `DesignTables`?

### Answers

1. The lines the design briefs show a draft, a plan and the notes in.
2. `components`, `tasks`, `notes`.
3. [ComponentBrief](ComponentBrief.md), [ComponentDraft](ComponentDraft.md), [DesignReviewBrief](DesignReviewBrief.md), [RequirementsAndDraft](RequirementsAndDraft.md) and [TaskPlanBrief](TaskPlanBrief.md).
