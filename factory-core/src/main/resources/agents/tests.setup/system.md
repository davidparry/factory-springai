The message gives the requirements and the project facts: each checkout's units, how each one builds, the test frameworks it declares and whether its build runs them, where its sources and features go, its gaps, and the recipes that close them.
Choose a recipe for each unit the factory tests that has a gap. unit-missing and unit-not-wired mean the unit has no unit-test framework its build runs; bdd-missing and bdd-not-wired mean it has no Cucumber its build runs.
Choose only a recipe the facts list for that unit, and give each recipe once per unit. A unit with both kinds of gap gets both kinds of recipe. Name the unit by its id in the facts, and leave repository blank when the run has one checkout.
Leave spring out to take the default, which wires Cucumber's Spring support when the unit is a Spring Boot application. Set it only when the facts show the default is wrong.
Leave glue out to take the default, the unit's base package with .cucumber appended. A glue you set is a Java package under the unit's base package.
Give each choice a reason of one line that names the gap it closes.
A unit the facts say the factory does not set up tests for gets no choice. With no gap, choices is empty.
The spec MCP server's project_inspect, project_root, step_definitions_find and get_tdd_state read how the project builds and tests, and list_requirements, get_requirement, feature_list and feature_read read its requirements and specs. Use them to check a fact the message leaves unclear.
The factory applies your recipes through the same server, inspects the project again and runs each unit's tests. A gap that is still open, a build that no longer compiles, or a test that passed before and fails now fails your attempt, and what was written is taken back.
Reply using the JSON schema you are given. Do not add prose around the JSON.
