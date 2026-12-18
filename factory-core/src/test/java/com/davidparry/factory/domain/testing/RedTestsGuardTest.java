package com.davidparry.factory.domain.testing;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.domain.memory.BoardView;
import com.davidparry.factory.domain.memory.MemoryId;

import static com.davidparry.factory.domain.testing.TestingFixtures.rejection;
import static com.davidparry.factory.domain.testing.TestingFixtures.requirement;
import static com.davidparry.factory.domain.testing.TestingFixtures.unit;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

class RedTestsGuardTest {

    private static final String PATH = "src/test/java/com/shop/CheckoutTest.java";

    private static final String TAGGED = "@Tag(\"REQ-1\") class CheckoutTest {}";

    private final List<SpecRequirement> written = new ArrayList<>(List.of(requirement("REQ-1", "pay in full")));

    private final RedTestsGuard guard = new RedTestsGuard(board -> this.written);

    private static RedTests.TestFile file(String unit, String path, String content, String... ids) {
        return new RedTests.TestFile("", unit, path, content, List.of(ids));
    }

    private static RedTests.Stub stub(String unit, String type, String kind) {
        return new RedTests.Stub("", unit, type, kind, List.of(), List.of(), List.of());
    }

    private static RedTests tests(List<RedTests.TestFile> files, RedTests.Stub... stubs) {
        return new RedTests(files, List.of(stubs), null);
    }

    private static RedTests.Members members(String unit, String type, RedTests.Method... methods) {
        return new RedTests.Members(" ", unit, type, List.of(), List.of(methods));
    }

    private static RedTests.Method method(String name) {
        return new RedTests.Method(name, "int", List.of(), false);
    }

    private static BoardView board(ProjectFacts facts) {
        return new TestingFixtures().record(MemoryId.PROJECT, facts).board();
    }

    @Test
    void taggedTestsUnderTheTestSourcesWithNewStubsPassAndTheAgentsRunIsDropped() {
        RedTests tests = new RedTests(List.of(file(".", PATH, TAGGED, "REQ-1"),
                file(".", "src/test/java/com/shop/cucumber/Steps.java", "class Steps {}")),
                List.of(stub(".", "com.shop.Checkout", "class"), stub(".", "com.shop.Gateway", "interface")),
                new TestRun("shop", ".", TestRun.RED, TestRun.FAILED, true, 1, 1, 1, 0, 0, List.of(), ""));

        RedTests checked = this.guard.verify(tests, board(TestingFixtures.shop()));

        assertThat(checked.run()).isNull();
        assertThat(checked.files()).isEqualTo(tests.files());
        assertThat(this.guard.checks()).containsExactly(RedTestsGuard.CHECK);
        assertThat(RedTestsGuard.CHECK.value()).isEqualTo("red-tests-guard");
    }

    @Test
    void requirementsInACheckoutWithNoTestableUnitNeedNoTest() {
        this.written.add(new SpecRequirement("site", "REQ-9", "t", List.of("c")));

        assertThat(this.guard.verify(tests(List.of(file(".", PATH, TAGGED, "REQ-1"))), board(TestingFixtures.shop()))
            .files()).hasSize(1);
    }

    @Test
    void eachFileIsARelativeJavaSourceWithContentWrittenOnce() {
        for (String path : List.of("src/test/java/Cart.kt", "/src/test/java/Cart.java", "src\\test\\Cart.java",
                "src/test/java/../../pom/Cart.java")) {
            assertThat(rejection(() -> this.guard.verify(tests(List.of(file(".", path, TAGGED, "REQ-1"))))))
                .isEqualTo("the test file \"" + path + "\" is not a relative path to a Java source");
        }
        assertThat(rejection(() -> this.guard.verify(tests(List.of(file(".", PATH, " "))))))
            .isEqualTo("the test file " + PATH + " is 1 bytes; a test source has some content and at most 131072");
        assertThat(rejection(() -> this.guard.verify(tests(List.of(file(".", PATH, "x".repeat(RedTestsGuard.MAX_BYTES + 1)))))))
            .isEqualTo("the test file " + PATH + " is 131073 bytes; a test source has some content and at most 131072");
        assertThat(rejection(() -> this.guard.verify(tests(List.of(file(".", PATH, TAGGED), file(".", PATH, TAGGED))))))
            .isEqualTo("the test file " + PATH + " is written twice");
        assertThat(rejection(() -> this.guard.verify(tests(List.of()))))
            .isEqualTo("the step needs a test file");
        assertThatNullPointerException().isThrownBy(() -> this.guard.verify(null));
        assertThatNullPointerException().isThrownBy(() -> this.guard.verify(tests(List.of(file(".", PATH, TAGGED))),
                null));
        assertThatNullPointerException().isThrownBy(() -> new RedTestsGuard(null));
    }

    @Test
    void eachStubIsAQualifiedClassOrInterfaceWrittenOnce() {
        List<RedTests.TestFile> files = List.of(file(".", PATH, TAGGED, "REQ-1"));

        assertThat(rejection(() -> this.guard.verify(tests(files, stub(".", "Checkout", "class")))))
            .isEqualTo("the stub \"Checkout\" is not a fully qualified Java type name");
        assertThat(rejection(() -> this.guard.verify(tests(files, stub(".", "com.shop.Mode", "enum")))))
            .isEqualTo("the stub com.shop.Mode is a enum; a stub is a class or an interface");
        assertThat(rejection(() -> this.guard.verify(tests(files, stub(".", "com.shop.Checkout", "class"),
                stub(".", "com.shop.Checkout", "interface")))))
            .isEqualTo("the stub com.shop.Checkout is written twice");
    }

    @Test
    void methodsForATypeThatExistsNameAQualifiedTypeOnceThatIsNotAStubWithAtLeastOneMethod() {
        List<RedTests.TestFile> files = List.of(file(".", PATH, TAGGED, "REQ-1"));
        RedTests.Members cart = members(".", "com.shop.Cart", method("count"));

        RedTests checked = this.guard.verify(new RedTests(files, List.of(), List.of(cart), null),
                board(TestingFixtures.shop()));

        assertThat(checked.members()).containsExactly(cart);
        assertThat(rejection(() -> this.guard.verify(new RedTests(files, List.of(),
                List.of(members(".", "Cart", method("count"))), null))))
            .isEqualTo("the methods for \"Cart\" do not name a fully qualified Java type");
        assertThat(rejection(() -> this.guard.verify(new RedTests(files, List.of(), List.of(members(".", "com.shop.Cart")),
                null))))
            .isEqualTo("the entry for com.shop.Cart adds no method; give at least one or leave it out");
        assertThat(rejection(() -> this.guard.verify(new RedTests(files, List.of(stub(".", "com.shop.Cart", "class")),
                List.of(cart), null))))
            .isEqualTo("com.shop.Cart is a new stub; give its methods in the stub");
        assertThat(rejection(() -> this.guard.verify(new RedTests(files, List.of(), List.of(cart, cart), null))))
            .isEqualTo("the methods for com.shop.Cart are given twice; give them in one entry");
        assertThat(rejection(() -> this.guard.verify(new RedTests(files, List.of(),
                List.of(members("site", "com.shop.Cart", method("count"))), null),
                board(TestingFixtures.facts(unit(".", "com.shop", List.of(), List.of(), true),
                        unit("site", "", List.of(), List.of(), false))))))
            .isEqualTo("the methods for com.shop.Cart names unit site, which is not one the factory tests");
        assertThat(new RedTests(files, List.of(), null, null).members()).isEmpty();
        assertThat(new RedTests.Members(null, null, null, null, null))
            .isEqualTo(new RedTests.Members("", "", "", List.of(), List.of()));
        assertThat(new RedTests(files, List.of(), List.of(cart), null).withRun(null).members()).containsExactly(cart);
    }

    @Test
    void filesAndStubsBelongToATestableUnitAndAFileUnderItsTestSources() {
        ProjectFacts facts = TestingFixtures.facts(unit(".", "com.shop", List.of(), List.of(), true),
                unit("site", "", List.of(), List.of(), false));
        BoardView board = board(facts);

        assertThat(rejection(() -> this.guard.verify(tests(List.of(file("site", PATH, TAGGED, "REQ-1"))), board)))
            .isEqualTo("the test file " + PATH + " names unit site, which is not one the factory tests");
        assertThat(rejection(() -> this.guard.verify(tests(List.of(file(".", "src/main/java/com/shop/CheckoutTest.java",
                TAGGED, "REQ-1"))), board)))
            .isEqualTo("the test file src/main/java/com/shop/CheckoutTest.java is not under src/test/java, the test "
                    + "sources of unit .");
        assertThat(rejection(() -> this.guard.verify(tests(List.of(file(".", PATH, TAGGED, "REQ-1")),
                stub("site", "com.shop.Checkout", "class")), board)))
            .isEqualTo("the stub com.shop.Checkout names unit site, which is not one the factory tests");
        assertThat(rejection(() -> this.guard.verify(tests(List.of(file(".", PATH, TAGGED, "REQ-1")),
                stub(".", "com.shop.Cart", "class")), board)))
            .isEqualTo("com.shop.Cart is already a type of unit .; a stub is only ever a new type, so test the one that "
                    + "is there");
    }

    @Test
    void everyIdIsOneThisRunWroteAndEveryRequirementHasATaggedTest() {
        BoardView board = board(TestingFixtures.shop());

        assertThat(rejection(() -> this.guard.verify(tests(List.of(file(".", PATH, TAGGED, "REQ-1", "REQ-8"))), board)))
            .isEqualTo("the test file " + PATH + " names REQ-8, which this run did not write in shop; name one of REQ-1");
        assertThat(rejection(() -> this.guard.verify(tests(List.of(file(".", PATH, "class CheckoutTest {}", "REQ-1"))),
                board)))
            .isEqualTo("REQ-1 has no unit test tagged @Tag(\"REQ-1\") in a file that lists it");
        assertThat(rejection(() -> this.guard.verify(tests(List.of(file(".", PATH, TAGGED))), board)))
            .isEqualTo("REQ-1 has no unit test tagged @Tag(\"REQ-1\") in a file that lists it");

        this.written.clear();
        assertThat(rejection(() -> this.guard.verify(tests(List.of(file(".", PATH, TAGGED, "REQ-1"))), board)))
            .isEqualTo("this run wrote no requirement for the tests to cover");
    }
}
