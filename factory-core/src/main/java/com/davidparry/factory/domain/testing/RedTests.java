package com.davidparry.factory.domain.testing;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonProperty;
import org.jspecify.annotations.Nullable;

/**
 * Structured output of the {@code tests.unit} agent: the test sources to write, each naming the
 * requirements its tests cover, the production stubs the tests call, each a new type whose every
 * member throws {@code UnsupportedOperationException("not implemented: ...")}, and the methods the
 * tests call on types that exist, each added so it throws the same way. The factory writes them
 * through the spec server, runs the unit's tests and fills {@link #run()} with that run, so the run is
 * optional in the agent's schema, and whatever the agent put there is dropped. The methods are
 * optional too, as most tests add none.
 */
public record RedTests(List<TestFile> files, List<Stub> stubs, @JsonProperty(required = false) List<Members> members,
        @Nullable TestRun run, @JsonProperty(required = false) List<TestRun> runs,
        @JsonProperty(required = false) String fingerprint) {

    public RedTests {
        files = files == null ? List.of() : List.copyOf(files);
        stubs = stubs == null ? List.of() : List.copyOf(stubs);
        members = members == null ? List.of() : List.copyOf(members);
        runs = runs == null ? List.of() : List.copyOf(runs);
        fingerprint = fingerprint == null ? "" : fingerprint;
    }

    public RedTests(List<TestFile> files, List<Stub> stubs, List<Members> members, @Nullable TestRun run) {
        this(files, stubs, members, run, List.of(), "");
    }

    /** Test files and stubs that add no method to a type that exists. */
    public RedTests(List<TestFile> files, List<Stub> stubs, @Nullable TestRun run) {
        this(files, stubs, List.of(), run);
    }

    /** The same files, stubs and methods, with the run the factory made of them, or with none. */
    public RedTests withRun(@Nullable TestRun made) {
        return withRuns(made, List.of(), "");
    }

    /** The observed runs of this round, with one summary for existing readers. */
    public RedTests withRuns(@Nullable TestRun shown, List<TestRun> observed, String snapshot) {
        return new RedTests(this.files, this.stubs, this.members, shown, observed, snapshot);
    }

    /**
     * A test source: a unit test or a step definition class, under one of the unit's test roots. Each
     * unit test carries {@code @Tag("REQ-...")} for the requirement it covers, and the file lists those
     * ids; a step definition class may list none.
     */
    public record TestFile(String repository, String unit, String path, String content, List<String> requirementIds) {

        public TestFile {
            repository = repository == null ? "" : repository.strip();
            unit = unit == null ? "" : unit.strip();
            path = path == null ? "" : path.strip();
            content = content == null ? "" : content;
            requirementIds = requirementIds == null ? List.of()
                    : requirementIds.stream().map(id -> id == null ? "" : id.strip()).toList();
        }

        /** The ids the file lists and also tags with {@code @Tag("...")}: the requirements its unit tests cover. */
        public List<String> tagged() {
            return this.requirementIds.stream().filter(id -> this.content.contains("@Tag(\"" + id + "\")")).toList();
        }
    }

    /**
     * A production type the tests call that does not exist yet: its fully qualified name, whether it
     * is a {@code class} or an {@code interface}, its imports, constructors and methods.
     */
    public record Stub(String repository, String unit, String type, String kind, List<String> imports,
            List<Constructor> constructors, List<Method> methods) {

        public Stub {
            repository = repository == null ? "" : repository.strip();
            unit = unit == null ? "" : unit.strip();
            type = type == null ? "" : type.strip();
            kind = kind == null || kind.isBlank() ? "class" : kind.strip();
            imports = imports == null ? List.of() : List.copyOf(imports);
            constructors = constructors == null ? List.of() : List.copyOf(constructors);
            methods = methods == null ? List.of() : List.copyOf(methods);
        }
    }

    /**
     * Methods the tests call on a production type that exists already: its fully qualified name, the
     * imports the methods need, and the methods. In a class or a record each is added public and
     * throwing, and in an interface as a default method that throws, or a static one.
     */
    public record Members(String repository, String unit, String type, List<String> imports, List<Method> methods) {

        public Members {
            repository = repository == null ? "" : repository.strip();
            unit = unit == null ? "" : unit.strip();
            type = type == null ? "" : type.strip();
            imports = imports == null ? List.of() : List.copyOf(imports);
            methods = methods == null ? List.of() : List.copyOf(methods);
        }
    }

    /** A constructor's parameters. */
    public record Constructor(List<Parameter> parameters) {

        public Constructor {
            parameters = parameters == null ? List.of() : List.copyOf(parameters);
        }
    }

    /** A method: its name, its return type ({@code void} when blank), its parameters, and whether it is static. */
    public record Method(String name, String returns, List<Parameter> parameters, boolean isStatic) {

        public Method {
            name = name == null ? "" : name.strip();
            returns = returns == null || returns.isBlank() ? "void" : returns.strip();
            parameters = parameters == null ? List.of() : List.copyOf(parameters);
        }
    }

    /** A parameter: its Java type and its name. */
    public record Parameter(String type, String name) {

        public Parameter {
            type = type == null ? "" : type.strip();
            name = name == null ? "" : name.strip();
        }
    }
}
