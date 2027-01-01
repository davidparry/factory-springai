package com.davidparry.factory.adapter.agent;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.TimeUnit;

import io.modelcontextprotocol.client.McpSyncClient;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import com.davidparry.factory.adapter.memory.InMemoryMemoryStore;
import com.davidparry.factory.adapter.readiness.SpecCalls;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.AgentObserver;
import com.davidparry.factory.domain.agent.StepKey;
import com.davidparry.factory.domain.delivery.DeliveryBuild;
import com.davidparry.factory.domain.delivery.DeliveryEvidence;
import com.davidparry.factory.domain.delivery.DevelopmentDraft;
import com.davidparry.factory.domain.memory.MemoryCodec;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.Producer;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.run.RunBoard;
import com.davidparry.factory.domain.testing.ProjectFacts;
import com.davidparry.factory.domain.testing.RedCheck;
import com.davidparry.factory.domain.testing.RedTests;
import com.davidparry.factory.domain.testing.ScenarioDraft;
import com.davidparry.factory.domain.testing.SpecRequirement;
import com.davidparry.factory.domain.testing.TestRun;
import com.davidparry.factory.domain.testing.TestSetupPlan;
import com.davidparry.factory.testsupport.JsonFixtures;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

/**
 * The test branch's calls on the spec server factory-app carries, on a Maven project of its own and
 * with the mvn of this host: the facts before and after setup, both recipes, a feature file, a tagged
 * unit test with its step definitions and a stub, and the runs before setup, after it and of the new
 * tests, which {@link RedCheck} finds RED for the missing production code. The stub's constructor
 * throws, so Cucumber cannot create the step definitions and reports its own exception, which wraps
 * the stub's. Then the round an architecture review would send back: the first round is taken back,
 * the second adds a method to the Pet record that is there and fails RED on it, and the outline the
 * review reads shows the method on Pet. Delivery makes those same tests pass, but verification
 * still rejects a failing build gate. Once verification passes, delivery marks the requirement
 * implemented; taking back delivery and then the second round leaves Pet as it was.
 * FakeSpecServer answers these calls everywhere else, so a recipe whose build does not run, or a
 * report the factory cannot read, fails here and nowhere else.
 */
@Timeout(value = 8, unit = TimeUnit.MINUTES)
class TestChainIT {

    private static final WorkId WORK = new WorkId("CHAIN-1");

    private static final String REPOSITORY = "petstore";

    private static final String UNIT = ".";

    private static final AgentObserver OBSERVER = AgentObserver.none();

    private static final String FEATURE = "src/test/resources/features/adopt-a-pet.feature";

    private static final String TEST = "src/test/java/com/shop/petstore/adoption/AdoptionsTest.java";

    private static final String STUB = "com.shop.petstore.adoption.Adoptions";

    private static final String STEPS = "src/test/java/com/shop/petstore/cucumber/AdoptionSteps.java";

    private static final String PET_TYPE = "com.shop.petstore.pet.Pet";

    private static final String PET_PATH = "src/main/java/com/shop/petstore/pet/Pet.java";

    private static final String PET_TEST_PATH = "src/test/java/com/shop/petstore/pet/PetTest.java";

    private static final String CATALOG = "requirements/requirements.json";

    private static final String POM = """
            <?xml version="1.0" encoding="UTF-8"?>
            <project xmlns="http://maven.apache.org/POM/4.0.0" xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
                     xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 https://maven.apache.org/xsd/maven-4.0.0.xsd">
                <modelVersion>4.0.0</modelVersion>
                <groupId>com.shop</groupId>
                <artifactId>petstore</artifactId>
                <version>1.0.0</version>
                <properties>
                    <maven.compiler.release>21</maven.compiler.release>
                    <project.build.sourceEncoding>UTF-8</project.build.sourceEncoding>
                </properties>
                <build>
                    <plugins>
                        <plugin>
                            <groupId>org.apache.maven.plugins</groupId>
                            <artifactId>maven-resources-plugin</artifactId>
                            <version>3.5.0</version>
                        </plugin>
                        <plugin>
                            <groupId>org.apache.maven.plugins</groupId>
                            <artifactId>maven-compiler-plugin</artifactId>
                            <version>3.16.0</version>
                        </plugin>
                        <plugin>
                            <groupId>org.apache.maven.plugins</groupId>
                            <artifactId>maven-surefire-plugin</artifactId>
                            <version>3.6.1</version>
                        </plugin>
                    </plugins>
                </build>
            </project>
            """;

    private static final String VERIFY_GATE = """
            <plugin>
                <groupId>org.apache.maven.plugins</groupId>
                <artifactId>maven-enforcer-plugin</artifactId>
                <version>3.6.3</version>
                <executions>
                    <execution>
                        <id>fixture-delivery-gate</id>
                        <phase>verify</phase>
                        <goals><goal>enforce</goal></goals>
                        <configuration>
                            <rules>
                                <requireProperty>
                                    <property>project.artifactId</property>
                                    <regex>not-the-fixture-artifact</regex>
                                    <regexMessage>The fixture delivery gate rejected this build.</regexMessage>
                                </requireProperty>
                            </rules>
                        </configuration>
                    </execution>
                </executions>
            </plugin>
            """;

    private static final String PETSTORE = """
            package com.shop.petstore;

            public final class Petstore {

                private Petstore() {
                }
            }
            """;

    private static final String PET = """
            package com.shop.petstore.pet;

            public record Pet(String name, boolean adopted) {
            }
            """;

    private static final String ADOPTABLE_PET = """
            package com.shop.petstore.pet;

            public record Pet(String name, boolean adopted) {

                public Pet adopt() {
                    return this.adopted ? this : new Pet(this.name, true);
                }
            }
            """;

    private static final String ADOPTIONS_TEST = """
            package com.shop.petstore.adoption;

            import org.junit.jupiter.api.Tag;
            import org.junit.jupiter.api.Test;

            import static org.junit.jupiter.api.Assertions.assertEquals;

            @Tag("%s")
            class AdoptionsTest {

                @Test
                void anAvailablePetIsMarkedAdopted() {
                    assertEquals("adopted", new Adoptions().adopt("Rex"));
                }
            }
            """;

    private static final String ADOPTION_STEPS = """
            package com.shop.petstore.cucumber;

            import com.shop.petstore.adoption.Adoptions;
            import io.cucumber.java.en.Given;
            import io.cucumber.java.en.Then;
            import io.cucumber.java.en.When;

            import static org.junit.jupiter.api.Assertions.assertEquals;

            public class AdoptionSteps {

                private final Adoptions adoptions = new Adoptions();

                private String result;

                @Given("a pet that is available")
                public void aPetThatIsAvailable() {
                }

                @When("a shopper adopts it")
                public void aShopperAdoptsIt() {
                    this.result = this.adoptions.adopt("Rex");
                }

                @Then("it is marked adopted")
                public void itIsMarkedAdopted() {
                    assertEquals("adopted", this.result);
                }
            }
            """;

    private static final String PET_TEST = """
            package com.shop.petstore.pet;

            import org.junit.jupiter.api.Tag;
            import org.junit.jupiter.api.Test;

            import static org.junit.jupiter.api.Assertions.assertTrue;

            @Tag("%s")
            class PetTest {

                @Test
                void anAvailablePetIsMarkedAdopted() {
                    assertTrue(new Pet("Rex", false).adopt().adopted());
                }
            }
            """;

    private static final String PET_STEPS = """
            package com.shop.petstore.cucumber;

            import com.shop.petstore.pet.Pet;
            import io.cucumber.java.en.Given;
            import io.cucumber.java.en.Then;
            import io.cucumber.java.en.When;

            import static org.junit.jupiter.api.Assertions.assertTrue;

            public class AdoptionSteps {

                private Pet pet;

                @Given("a pet that is available")
                public void aPetThatIsAvailable() {
                    this.pet = new Pet("Rex", false);
                }

                @When("a shopper adopts it")
                public void aShopperAdoptsIt() {
                    this.pet = this.pet.adopt();
                }

                @Then("it is marked adopted")
                public void itIsMarkedAdopted() {
                    assertTrue(this.pet.adopted());
                }
            }
            """;

    @TempDir
    Path sandbox;

    @Test
    void aBareMavenProjectProvesRedThenDeliversTheSameTestsGreen() throws IOException {
        Path checkout = project();
        MemoryCodec codec = JsonFixtures.codec();
        InMemoryMemoryStore memory = new InMemoryMemoryStore(Clock.systemUTC());
        memory.append(WORK, memory.head(WORK), Producer.source("requirements-fetcher"), List.of(codec.entry(
                MemoryId.REQUIREMENTS, "Shoppers adopt pets.\n\nRepository: https://github.com/davidparry/petstore")));
        RunBoard board = new RunBoard(memory, codec, WORK);

        try (SpecSessions spec = SpecSessions.start(new SpecJar(SpecJar.BUNDLED), Duration.ofMinutes(5),
                new StdioSpecClient.Runs(true, Duration.ofMinutes(4), "host"))) {
            McpSyncClient server = spec.client(checkout)
                    .orElseThrow(() -> new AssertionError(spec.require(checkout).orElse("no spec server")));
            String ask = SpecCalls.ask(server, "Shoppers adopt pets.", "", AgentId.REQUIREMENTS_CATALOG, OBSERVER);
            String adopt = SpecCalls.create(server, ask, "Adopt a pet",
                    "As a shopper, I want to adopt a pet, so that it has a home.",
                    List.of("Given a pet that is available, when a shopper adopts it, then it is marked adopted"), "",
                    AgentId.REQUIREMENTS_CATALOG, OBSERVER);
            board.recordAsks(List.of(REPOSITORY + " " + ask));
            CheckoutSessions sessions = new CheckoutSessions(List.of(), this.sandbox.toString(), spec);

            ProjectFacts before = sessions.inspect(board.view());
            ProjectFacts.Target bare = before.target(REPOSITORY, UNIT).orElseThrow();
            assertThat(bare.unit().ecosystem()).isEqualTo("maven");
            assertThat(bare.unit().build().runnable()).as("mvn is on this host's path").isTrue();
            assertThat(bare.unit().gaps()).containsExactly("unit-missing", "bdd-missing");
            assertThat(bare.unit().recipes()).containsExactly("maven-junit-jupiter", "maven-cucumber");
            board.recordProject(before);
            TestRun baseline = sessions.runTests(board.view(), bare, TestRun.BASELINE);
            assertThat(baseline.compiled()).as(baseline.output()).isTrue();
            assertThat(baseline.status()).isEqualTo(TestRun.NO_TESTS);
            board.recordTestRun(baseline);

            sessions.beginTests(board.view(), StepKey.of(AgentId.TESTS_SETUP, 1));
            List<String> applied = sessions.applySetup(board.view(), new TestSetupPlan(List.of(
                    new TestSetupPlan.Choice(REPOSITORY, UNIT, "maven-junit-jupiter", null, null, "no unit tests"),
                    new TestSetupPlan.Choice(REPOSITORY, UNIT, "maven-cucumber", false, null, "no Cucumber"))));
            assertThat(applied).hasSize(2).allSatisfy(line -> assertThat(line).contains("pom.xml"));
            ProjectFacts after = sessions.inspect(board.view());
            ProjectFacts.Target target = after.target(REPOSITORY, UNIT).orElseThrow();
            assertThat(target.unit().gaps()).isEmpty();
            assertThat(target.unit().frameworks()).extracting(ProjectFacts.Framework::id)
                    .contains("junit-jupiter", "cucumber-jvm");
            assertThat(target.unit().layout().glue()).isEqualTo("com.shop.petstore.cucumber");
            board.recordProject(after);
            TestRun setup = sessions.runTests(board.view(), target, TestRun.SETUP);
            assertThat(setup.compiled()).as(setup.output()).isTrue();
            assertThat(setup.newFailures(baseline)).isEmpty();
            board.recordTestRun(setup);

            assertThat(sessions.written(board.view())).extracting(SpecRequirement::id, SpecRequirement::title)
                    .containsExactly(tuple(adopt, "Adopt a pet"));
            ScenarioDraft draft = new ScenarioDraft(List.of(new ScenarioDraft.Feature(REPOSITORY, UNIT, FEATURE,
                    "Adopt a pet", List.of(new ScenarioDraft.Scenario(adopt, 1, "An available pet is adopted",
                            List.of("Given a pet that is available", "When a shopper adopts it",
                                    "Then it is marked adopted"))))));
            sessions.beginTests(board.view(), StepKey.of(AgentId.TESTS_SCENARIOS, 1));
            sessions.writeScenarios(board.view(), draft);
            assertThat(Files.readString(checkout.resolve(FEATURE))).contains("@" + adopt)
                    .contains("Scenario: An available pet is adopted");

            RedTests tests = new RedTests(List.of(
                    new RedTests.TestFile(REPOSITORY, UNIT, TEST, ADOPTIONS_TEST.formatted(adopt), List.of(adopt)),
                    new RedTests.TestFile(REPOSITORY, UNIT, STEPS, ADOPTION_STEPS, List.of())),
                    List.of(new RedTests.Stub(REPOSITORY, UNIT, STUB, "class", List.of(),
                            List.of(new RedTests.Constructor(List.of())), List.of(new RedTests.Method("adopt", "String",
                                    List.of(new RedTests.Parameter("String", "pet")), false)))),
                    null);
            sessions.beginTests(board.view(), StepKey.of(AgentId.TESTS_UNIT, 1));
            sessions.writeTests(board.view(), tests);
            Path stub = checkout.resolve("src/main/java/com/shop/petstore/adoption/Adoptions.java");
            assertThat(Files.readString(stub)).contains(RedCheck.NOT_IMPLEMENTED);
            assertThat(sessions.undefinedSteps(board.view(), draft)).isEmpty();
            TestRun red = sessions.runTests(board.view(), target, TestRun.RED);

            assertThat(red.compiled()).as(red.output()).isTrue();
            assertThat(red.status()).isEqualTo(TestRun.FAILED);
            assertThat(red.outcomes()).extracting(TestRun.Outcome::name)
                    .contains("anAvailablePetIsMarkedAdopted", "An available pet is adopted");
            String unsupported = "java.lang.UnsupportedOperationException";
            String invoke = "io.cucumber.core.exception.CucumberException";
            assertThat(red.newFailures(setup)).extracting(TestRun.Outcome::name, TestRun.Outcome::type)
                    .containsExactlyInAnyOrder(tuple("anAvailablePetIsMarkedAdopted", unsupported),
                            tuple("An available pet is adopted", invoke));
            assertThat(red.newFailures(setup)).filteredOn(failure -> failure.type().equals(unsupported))
                    .singleElement().extracting(TestRun.Outcome::message, TestRun.Outcome::cause)
                    .containsExactly(RedCheck.NOT_IMPLEMENTED + "Adoptions", "");
            assertThat(red.newFailures(setup)).filteredOn(failure -> failure.type().equals(invoke)).singleElement()
                    .as("step definitions Cucumber could not create, since the stub's constructor throws")
                    .satisfies(failure -> {
                        assertThat(failure.message()).contains("com.shop.petstore.cucumber.AdoptionSteps");
                        assertThat(failure.cause()).isEqualTo(unsupported + ": " + RedCheck.NOT_IMPLEMENTED + "Adoptions");
                    });
            RedCheck.Verdict verdict = RedCheck.judge(setup, red, RedCheck.expected(after, target, tests, draft));
            assertThat(verdict.problems()).isEmpty();
            assertThat(verdict.red()).isTrue();

            sessions.takeBack(board.view(), StepKey.of(AgentId.TESTS_UNIT, 1));
            assertThat(stub).as("the attempt's stub is taken back").doesNotExist();
            assertThat(checkout.resolve(TEST)).as("and its test").doesNotExist();
            assertThat(checkout.resolve(STEPS)).as("and its step definitions").doesNotExist();
            assertThat(checkout.resolve(FEATURE)).as("a feature an earlier attempt wrote stays").exists();

            RedTests members = new RedTests(List.of(
                    new RedTests.TestFile(REPOSITORY, UNIT, PET_TEST_PATH, PET_TEST.formatted(adopt), List.of(adopt)),
                    new RedTests.TestFile(REPOSITORY, UNIT, STEPS, PET_STEPS, List.of())),
                    List.of(), List.of(new RedTests.Members(REPOSITORY, UNIT, PET_TYPE, List.of(),
                            List.of(new RedTests.Method("adopt", "Pet", List.of(), false)))), null);
            sessions.beginTests(board.view(), StepKey.of(AgentId.TESTS_UNIT, 2));
            sessions.writeTests(board.view(), members);
            Path pet = checkout.resolve(PET_PATH);
            assertThat(Files.readString(pet)).contains("public Pet adopt()")
                    .contains(RedCheck.NOT_IMPLEMENTED + "Pet.adopt");
            assertThat(sessions.undefinedSteps(board.view(), draft)).isEmpty();
            // A replaced scenario can be gone from source but still present on Surefire's classpath.
            Path retired = checkout.resolve("target/test-classes/features/retired.feature");
            write(retired, Files.readString(checkout.resolve(FEATURE))
                    .replace("An available pet is adopted", "A retired scenario still runs"));
            TestRun again = sessions.runTests(board.view(), target, TestRun.RED);

            assertThat(retired).as("the fresh RED run clears copied features from previous drafts").doesNotExist();
            assertThat(again.compiled()).as(again.output()).isTrue();
            assertThat(again.status()).isEqualTo(TestRun.FAILED);
            assertThat(again.newFailures(setup)).extracting(TestRun.Outcome::name, TestRun.Outcome::type)
                    .containsExactlyInAnyOrder(tuple("anAvailablePetIsMarkedAdopted", unsupported),
                            tuple("An available pet is adopted", unsupported));
            RedCheck.Verdict added = RedCheck.judge(setup, again, RedCheck.expected(after, target, members, draft));
            assertThat(added.problems()).isEmpty();
            assertThat(added.red()).isTrue();
            board.recordTestRun(again);

            JsonNode outline = JsonMapper.builder().build()
                    .readTree(sessions.outline(board.view(), target, List.of(), List.of(PET_TYPE)));
            assertThat(outline.path("conventions").has("java")).isTrue();
            assertThat(outline.path("files")).singleElement().satisfies(file -> {
                assertThat(file.path("path").asString()).isEqualTo(PET_PATH);
                assertThat(file.path("types")).singleElement().satisfies(type -> {
                    assertThat(type.path("type").asString()).isEqualTo(PET_TYPE);
                    assertThat(type.path("kind").asString()).isEqualTo("record");
                    assertThat(type.path("methods").toString()).contains("public Pet adopt()");
                });
            });
            assertThat(sessions.typeExists(board.view(), target, PET_TYPE)).isTrue();
            assertThat(sessions.typeExists(board.view(), target, STUB)).as("the first round's stub is gone").isFalse();

            deliverAndTakeBack(checkout, sessions, board, target, adopt, again);

            sessions.takeBack(board.view(), StepKey.of(AgentId.TESTS_UNIT, 2));
            assertThat(Files.readString(pet)).as("the method added to Pet is taken back").isEqualTo(PET);
            assertThat(checkout.resolve(PET_TEST_PATH)).as("and the test that called it").doesNotExist();
            assertThat(checkout.resolve(STEPS)).as("and its step definitions").doesNotExist();
            assertThat(checkout.resolve(FEATURE)).as("the feature belongs to the earlier scenario step").exists();
        }
    }

    private static void deliverAndTakeBack(Path checkout, CheckoutSessions sessions, RunBoard board,
            ProjectFacts.Target target, String adopt, TestRun red) throws IOException {
        String redFingerprint = sessions.deliveryFingerprint(board.view());
        String stub = Files.readString(checkout.resolve(PET_PATH));
        Path catalog = checkout.resolve(CATALOG);
        String pending = Files.readString(catalog);
        List<String> reviewedTests = testInputs(checkout);
        StepKey implementation = StepKey.of(AgentId.DEVELOPMENT_IMPLEMENT, 1);
        sessions.beginTests(board.view(), implementation);
        DeliveryEvidence applied = sessions.applyDelivery(board.view(), new DevelopmentDraft(List.of(
                new DevelopmentDraft.Edit(REPOSITORY, UNIT, PET_PATH, ADOPTABLE_PET, List.of(adopt))), null, null));
        assertThat(applied.changes()).containsExactly(
                new DeliveryEvidence.Change(REPOSITORY, UNIT, PET_PATH, stub, ADOPTABLE_PET, List.of(adopt)));
        assertThat(applied.fingerprint()).isNotBlank().isNotEqualTo(redFingerprint)
                .isEqualTo(sessions.deliveryFingerprint(board.view()));

        rejectFailingVerifyGate(checkout, sessions, board, target, red);
        assertThat(sessions.deliveryFingerprint(board.view())).isEqualTo(applied.fingerprint());
        TestRun green = sessions.verifyDelivery(board.view(), target);
        DeliveryBuild build = DeliveryBuild.check(applied.fingerprint(), List.of(red), List.of(green));
        assertThat(build.problems()).isEmpty();
        assertThat(build.status()).isEqualTo(DeliveryBuild.Status.GREEN);
        assertThat(green.kind()).isEqualTo(TestRun.BUILD);
        assertThat(green.tests()).isEqualTo(2);
        assertThat(green.skipped()).isZero();
        assertThat(green.outcomes()).allMatch(TestRun.Outcome::passed).extracting(TestRun.Outcome::test)
                .containsExactlyInAnyOrderElementsOf(red.outcomes().stream().filter(TestRun.Outcome::failed)
                        .map(TestRun.Outcome::test).toList());
        assertThat(testInputs(checkout)).as("unit test, step definitions and feature are unchanged")
                .isEqualTo(reviewedTests);

        StepKey delivery = StepKey.of(AgentId.ARCHITECTURE_DELIVERY_REVIEW, 1);
        sessions.beginTests(board.view(), delivery);
        assertThat(sessions.deliveryFingerprint(board.view())).isEqualTo(build.fingerprint());
        sessions.markDelivered(board.view(), sessions.written(board.view()));
        JsonNode delivered = JsonMapper.builder().build().readTree(Files.readString(catalog));
        assertThat(delivered.path("requirements")).filteredOn(entry -> entry.path("id").asString().equals(adopt))
                .singleElement().satisfies(entry -> {
                    assertThat(entry.path("status").asString()).isEqualTo("implemented");
                    assertThat(entry.path("featureFile").asString()).isEqualTo(FEATURE);
                });
        assertThat(sessions.deliveryFingerprint(board.view())).isNotEqualTo(build.fingerprint());

        sessions.takeBack(board.view(), delivery);
        assertThat(Files.readString(catalog)).as("rolling back the catalog mark").isEqualTo(pending);
        assertThat(sessions.deliveryFingerprint(board.view())).isEqualTo(build.fingerprint());
        sessions.takeBack(board.view(), implementation);
        assertThat(Files.readString(checkout.resolve(PET_PATH))).as("rolling back only production").isEqualTo(stub);
        assertThat(sessions.deliveryFingerprint(board.view())).isEqualTo(redFingerprint);
    }

    private static void rejectFailingVerifyGate(Path checkout, CheckoutSessions sessions, RunBoard board,
            ProjectFacts.Target target, TestRun red) throws IOException {
        Path pom = checkout.resolve("pom.xml");
        String original = Files.readString(pom);
        Files.writeString(pom, original.replace("</plugins>", VERIFY_GATE + "</plugins>"));
        try {
            String fingerprint = sessions.deliveryFingerprint(board.view());
            TestRun rejected = sessions.verifyDelivery(board.view(), target);
            assertThat(rejected.status()).as(rejected.output()).isEqualTo(TestRun.BROKEN);
            assertThat(rejected.output()).contains("The fixture delivery gate rejected this build.");
            assertThat(rejected.outcomes()).hasSize(2).allMatch(TestRun.Outcome::passed);
            assertThat(DeliveryBuild.check(fingerprint, List.of(red), List.of(rejected)).status())
                    .isEqualTo(DeliveryBuild.Status.REVISE);
        }
        finally {
            Files.writeString(pom, original);
        }
    }

    private static List<String> testInputs(Path checkout) throws IOException {
        return List.of(Files.readString(checkout.resolve(PET_TEST_PATH)), Files.readString(checkout.resolve(STEPS)),
                Files.readString(checkout.resolve(FEATURE)));
    }

    /** The petstore checkout: a Maven build with two production types, no tests, and an empty catalog. */
    private Path project() throws IOException {
        Path checkout = this.sandbox.resolve(WORK.value()).resolve(REPOSITORY);
        write(checkout.resolve("pom.xml"), POM);
        write(checkout.resolve("src/main/java/com/shop/petstore/Petstore.java"), PETSTORE);
        write(checkout.resolve("src/main/java/com/shop/petstore/pet/Pet.java"), PET);
        write(checkout.resolve(CATALOG), "{\"project\":\"petstore\",\"requirements\":[]}");
        return checkout;
    }

    private static void write(Path file, String content) throws IOException {
        Files.createDirectories(file.getParent());
        Files.writeString(file, content);
    }
}
