package com.davidparry.factory.specmcp.project;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.davidparry.factory.specmcp.project.Stubs.Method;
import com.davidparry.factory.specmcp.project.Stubs.Parameter;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class StubsTest {

    private static final String TYPE = "com.shop.cart.PriceCalculator";

    @TempDir
    Path dir;

    Disk disk;

    Unit unit;

    Stubs stubs;

    @BeforeEach
    void project() {
        this.disk = ProjectInspectorTest.bootProject(new Disk(this.dir));
        this.unit = new ProjectInspector(this.disk.root, RunSettings.OFF).inspect().unit(".");
        this.stubs = new Stubs(this.disk.root);
    }

    @Test
    void aClassStubThrowsFromEveryConstructorAndMethod() throws IOException {
        assertThat(this.stubs.write(this.unit, TYPE, Stubs.CLASS, List.of("java.util.List", "java.util.Map",
                "java.util.List"), List.of(List.of(), List.of(new Parameter("Map<String, Integer>", "prices"))),
                List.of(new Method("total", "long", List.of(new Parameter("List<? extends Item>", "items")), false),
                        new Method("of", "PriceCalculator", List.of(new Parameter(" int[] ", "cents"),
                                new Parameter("Outer$Inner_1", "x")), true),
                        new Method("reset", "void", List.of(), false))))
            .containsEntry("unit", ".").containsEntry("type", TYPE).containsEntry("kind", "class")
            .containsEntry("path", "src/main/java/com/shop/cart/PriceCalculator.java").containsEntry("members", 5)
            .containsEntry("nextStep", "Write the tests that call it with test_source_write, then call run_tests: each "
                    + "test that reaches it fails with UnsupportedOperationException until the production code is written.");
        assertThat(Files.readString(this.disk.root.resolve("src/main/java/com/shop/cart/PriceCalculator.java")))
            .isEqualTo("""
                    package com.shop.cart;

                    import java.util.List;
                    import java.util.Map;

                    /** Not implemented yet: the tests are written against it before the production code. */
                    public class PriceCalculator {

                        public PriceCalculator() {
                            throw new UnsupportedOperationException("not implemented: PriceCalculator");
                        }

                        public PriceCalculator(Map<String, Integer> prices) {
                            throw new UnsupportedOperationException("not implemented: PriceCalculator");
                        }

                        public long total(List<? extends Item> items) {
                            throw new UnsupportedOperationException("not implemented: PriceCalculator.total");
                        }

                        public static PriceCalculator of(int[] cents, Outer$Inner_1 x) {
                            throw new UnsupportedOperationException("not implemented: PriceCalculator.of");
                        }

                        public void reset() {
                            throw new UnsupportedOperationException("not implemented: PriceCalculator.reset");
                        }
                    }
                    """);
    }

    @Test
    void anInterfaceStubDeclaresItsMethodsAndThrowsOnlyFromStaticOnes() throws IOException {
        this.stubs.write(this.unit, "com.shop.pay.Gateway", Stubs.INTERFACE, List.of("java.util.*"), List.of(),
                List.of(new Method("charge", "boolean", List.of(new Parameter("java.math.BigDecimal", "amount")), false),
                        new Method("noop", "Gateway", List.of(), true),
                        new Method("all", "List<? super Gateway>", List.of(new Parameter("Map<?, ?>", "m")), false)));

        assertThat(Files.readString(this.disk.root.resolve("src/main/java/com/shop/pay/Gateway.java"))).isEqualTo("""
                package com.shop.pay;

                import java.util.*;

                /** Not implemented yet: the tests are written against it before the production code. */
                public interface Gateway {

                    boolean charge(java.math.BigDecimal amount);

                    static Gateway noop() {
                        throw new UnsupportedOperationException("not implemented: Gateway.noop");
                    }

                    List<? super Gateway> all(Map<?, ?> m);
                }
                """);
        this.stubs.write(this.unit, "com.shop.pay.Empty", Stubs.CLASS, List.of(), List.of(), List.of());
        assertThat(Files.readString(this.disk.root.resolve("src/main/java/com/shop/pay/Empty.java")))
            .isEqualTo("package com.shop.pay;\n\n/** Not implemented yet: the tests are written against it before the "
                    + "production code. */\npublic class Empty {\n}\n");
    }

    @Test
    void aNameOrTypeOutsideJavasGrammarIsRefusedBeforeAnythingIsWritten() {
        refused("PriceCalculator", Stubs.CLASS, List.of(), List.of(), List.of(), "type \"PriceCalculator\" is not a fully "
                + "qualified Java type name such as com.shop.cart.PriceCalculator.");
        refused("com.1shop.X", Stubs.CLASS, List.of(), List.of(), List.of(), "type \"com.1shop.X\" is not a fully "
                + "qualified Java type name such as com.shop.cart.PriceCalculator.");
        refused("com.shop.class", Stubs.CLASS, List.of(), List.of(), List.of(), "type \"com.shop.class\" is not a fully "
                + "qualified Java type name such as com.shop.cart.PriceCalculator.");
        refused(TYPE, "enum", List.of(), List.of(), List.of(), "kind \"enum\" is neither class nor interface.");
        refused(TYPE, Stubs.INTERFACE, List.of(), List.of(List.of()), List.of(),
                "An interface has no constructors; leave constructors out of " + TYPE + ".");
        refused(TYPE, Stubs.CLASS, List.of("List"), List.of(), List.of(), "import \"List\" is not a qualified name.");
        refused(TYPE, Stubs.CLASS, List.of("java..util"), List.of(), List.of(), "import \"java..util\" is not a qualified "
                + "name.");
        refused(TYPE, Stubs.CLASS, List.of(), List.of(), List.of(method("1go", "void")),
                "method name \"1go\" is not a Java identifier.");
        refused(TYPE, Stubs.CLASS, List.of(), List.of(), List.of(method("go", "List<")),
                "go: the return type \"List<\" is not a Java type.");
        refused(TYPE, Stubs.CLASS, List.of(), List.of(List.of(new Parameter("int", "1x"))), List.of(),
                "PriceCalculator: the parameter name \"1x\" is not a Java identifier, or is used twice.");
        refused(TYPE, Stubs.CLASS, List.of(), List.of(List.of(new Parameter("int", "x"), new Parameter("long", "x"))),
                List.of(), "PriceCalculator: the parameter name \"x\" is not a Java identifier, or is used twice.");
        refused(TYPE, Stubs.CLASS, List.of(), List.of(List.of(new Parameter("Map<String,Integer>", "a")),
                List.of(new Parameter("Map<String, Integer>", "b"))), List.of(),
                "PriceCalculator(Map<String,Integer>) is listed twice.");
        for (String type : new String[] { "", "1x", "class", "java.", "List<>", "List<String", "List<String>>", "int[",
                "int x", "int...", "@Nullable String", "List<? extends >", "List<? extendsItem>" }) {
            refused(TYPE, Stubs.CLASS, List.of(), List.of(List.of(new Parameter(type, "p"))), List.of(),
                    "PriceCalculator: the parameter type \"" + type + "\" is not a Java type.");
        }
        assertThat(Files.exists(this.disk.root.resolve("src/main/java/com/shop/cart/PriceCalculator.java"))).isFalse();
    }

    @Test
    void anExistingTypeOrAUnitWithoutJavaProductionCodeGetsNoStub() {
        refused("com.shop.cart.Cart", Stubs.CLASS, List.of(), List.of(), List.of(), "src/main/java/com/shop/cart/Cart.java: "
                + "com.shop.cart.Cart already exists, and a stub is only ever a new type. Write the test against the type "
                + "that is there.");
        Unit.Code code = this.unit.code();
        Unit ghost = with(new Unit.Code(code.languages(), code.languageVersion(), code.basePackage(), code.entryPoints(),
                List.of("com.shop.Ghost"), code.testTypes(), 1, 0), this.unit.paths(), true);
        assertThatThrownBy(() -> this.stubs.write(ghost, "com.shop.Ghost", Stubs.CLASS, List.of(), List.of(), List.of()))
            .hasMessageStartingWith("src/main/java/com/shop/Ghost.java: com.shop.Ghost already exists");
        Unit.Paths paths = this.unit.paths();
        Unit kotlin = with(code, new Unit.Paths(List.of("src/main/kotlin"), paths.tests(), paths.testResources(),
                paths.features(), paths.glue()), true);
        assertThatThrownBy(() -> this.stubs.write(kotlin, TYPE, Stubs.CLASS, List.of(), List.of(), List.of()))
            .hasMessage("Stubs are written in Java, and unit . keeps its production code in [src/main/kotlin].");
        Unit untestable = with(code, paths, false);
        assertThatThrownBy(() -> this.stubs.write(untestable, TYPE, Stubs.CLASS, List.of(), List.of(), List.of()))
            .hasMessage("Unit . is not one the factory writes stubs for.");
    }

    private Unit with(Unit.Code code, Unit.Paths paths, boolean testable) {
        return new Unit(this.unit.id(), this.unit.dir(), this.unit.ecosystem(), this.unit.build(), code,
                this.unit.frameworks(), paths, this.unit.gaps(), this.unit.recipes(), testable);
    }

    private static Method method(String name, String returns) {
        return new Method(name, returns, List.of(), false);
    }

    private void refused(String type, String kind, List<String> imports, List<List<Parameter>> constructors,
            List<Method> methods, String message) {
        assertThatThrownBy(() -> this.stubs.write(this.unit, type, kind, imports, constructors, methods))
            .hasMessage(message);
    }
}
