package com.davidparry.factory.domain.testing;

import java.time.Clock;
import java.util.List;

import org.assertj.core.api.ThrowableAssert.ThrowingCallable;

import com.davidparry.factory.adapter.memory.InMemoryMemoryStore;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.AttemptContext;
import com.davidparry.factory.domain.agent.ReasonCode;
import com.davidparry.factory.domain.agent.StepAttempt;
import com.davidparry.factory.domain.agent.StepFailure;
import com.davidparry.factory.domain.agent.StepFailureException;
import com.davidparry.factory.domain.agent.StepKey;
import com.davidparry.factory.domain.memory.BoardView;
import com.davidparry.factory.domain.memory.MemoryCodec;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.Producer;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.testsupport.JsonFixtures;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

/** A board to record facts and runs on, and the shop checkout the testing tests work against. */
final class TestingFixtures {

    static final WorkId WORK = new WorkId("REQ-1");

    static final String REPOSITORY = "shop";

    private final InMemoryMemoryStore memory = new InMemoryMemoryStore(Clock.systemUTC());

    private final MemoryCodec codec = JsonFixtures.codec();

    BoardView board() {
        return new BoardView(this.memory, this.codec, WORK);
    }

    TestingFixtures record(MemoryId slice, Object value) {
        this.memory.append(WORK, this.memory.head(WORK), Producer.source("project-inspect"),
                List.of(this.codec.entry(slice, value)));
        return this;
    }

    /** Records the success of {@code agent}'s step on round {@code round}, with {@code output}, as a run records it. */
    TestingFixtures succeeded(AgentId agent, int round, Object output) {
        return record(MemoryId.ATTEMPTS, StepAttempt.succeeded(AttemptContext.first(StepKey.of(agent, round)), agent,
                this.codec.typeOf(output.getClass()), this.codec.encode(output)));
    }

    /** Records a failed attempt at {@code agent}'s step on round {@code round}. */
    TestingFixtures failed(AgentId agent, int round) {
        return record(MemoryId.ATTEMPTS, StepAttempt.failed(AttemptContext.first(StepKey.of(agent, round)), agent,
                new StepFailure.Semantic(ReasonCode.TESTS_NOT_RED, "a test passed")));
    }

    /** A Maven unit of the shop with JUnit wired, its base package and the gaps and recipes given. */
    static ProjectFacts.Unit unit(String id, String basePackage, List<String> gaps, List<String> recipes,
            boolean testable) {
        return new ProjectFacts.Unit(id, "maven", List.of("java"), new ProjectFacts.Build("pom.xml", "mvnw", true,
                List.of()), basePackage, List.of("com.shop.Cart"), List.of("com.shop.CartTest"),
                List.of(new ProjectFacts.Framework("junit-jupiter", "unit", true, List.of("pom.xml"))),
                new ProjectFacts.Layout(List.of("src/main/java"), List.of("src/test/java"), List.of("src/test/resources"),
                        "src/test/resources/features", ""),
                gaps, recipes, testable);
    }

    /** The shop checkout with {@code units}. */
    static ProjectFacts facts(ProjectFacts.Unit... units) {
        return new ProjectFacts(List.of(new ProjectFacts.Checkout(REPOSITORY, "https://github.com/acme/shop.git", "f1",
                List.of(units), "")));
    }

    /** The shop's one unit, testable, with Cucumber still to set up. */
    static ProjectFacts shop() {
        return facts(unit(".", "com.shop", List.of("bdd-missing"), List.of("maven-cucumber"), true));
    }

    static SpecRequirement requirement(String id, String... criteria) {
        return new SpecRequirement(REPOSITORY, id, "Title of " + id, List.of(criteria));
    }

    /** The detail of the schema-invalid failure {@code call} throws. */
    static String rejection(ThrowingCallable call) {
        Throwable thrown = catchThrowable(call);
        assertThat(thrown).isInstanceOf(StepFailureException.class);
        StepFailure failure = ((StepFailureException) thrown).failure();
        assertThat(failure).isInstanceOf(StepFailure.Semantic.class);
        assertThat(((StepFailure.Semantic) failure).reason()).isEqualTo(ReasonCode.SCHEMA_INVALID.code());
        return ((StepFailure.Semantic) failure).detail();
    }
}
