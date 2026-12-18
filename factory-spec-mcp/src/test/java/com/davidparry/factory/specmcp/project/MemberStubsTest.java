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

class MemberStubsTest {

    private static final String CART = "src/main/java/com/shop/cart/Cart.java";

    private static final String CART_SOURCE = """
            package com.shop.cart;

            import java.util.List;

            public class Cart {

                private final List<String> items = List.of();

                public int size() {
                    return items.size();
                }

                void add(java.util.List<String> more) {
                }

                void put(final String... keys) {
                }
            }
            """;

    @TempDir
    Path dir;

    Disk disk;

    Unit unit;

    MemberStubs members;

    @BeforeEach
    void project() {
        this.disk = ProjectInspectorTest.bootProject(new Disk(this.dir)).file(CART, CART_SOURCE);
        this.unit = new ProjectInspector(this.disk.root, RunSettings.OFF).inspect().unit(".");
        this.members = new MemberStubs(this.disk.root);
    }

    @Test
    void aClassGetsPublicMethodsThatThrowAndTheImportsItLacks() throws IOException {
        assertThat(this.members.add(this.unit, "com.shop.cart.Cart", List.of("java.util.List", "java.util.Map",
                "java.util.Map"), List.of(new Method("total", "long", List.of(new Parameter("Map<String, Integer>",
                        "prices")), false), new Method("empty", " Cart ", List.of(), true))))
            .containsEntry("unit", ".").containsEntry("type", "com.shop.cart.Cart").containsEntry("path", CART)
            .containsEntry("added", List.of("total(Map<String, Integer> prices)", "empty()"))
            .containsEntry("imports", List.of("java.util.Map"))
            .containsEntry("nextStep", "Write the tests that call them, then call run_tests: each test that reaches one "
                    + "fails with UnsupportedOperationException until the production code is written.");
        assertThat(Files.readString(this.disk.root.resolve(CART))).isEqualTo("""
                package com.shop.cart;

                import java.util.List;
                import java.util.Map;

                public class Cart {

                    private final List<String> items = List.of();

                    public int size() {
                        return items.size();
                    }

                    void add(java.util.List<String> more) {
                    }

                    void put(final String... keys) {
                    }

                    public long total(Map<String, Integer> prices) {
                        throw new UnsupportedOperationException("not implemented: Cart.total");
                    }

                    public static Cart empty() {
                        throw new UnsupportedOperationException("not implemented: Cart.empty");
                    }
                }
                """);
    }

    @Test
    void anInterfaceGetsDefaultOrStaticMethodsAndARecordKeepsItsAccessors() throws IOException {
        this.disk.file("src/main/java/com/shop/pay/Gateway.java", """
                package com.shop.pay;

                public interface Gateway {
                    boolean charge(long cents);
                }
                """).file("src/main/java/com/shop/cart/Money.java", """
                package com.shop.cart;

                public record Money(long cents, String currency) {
                }
                """);

        this.members.add(this.unit, "com.shop.pay.Gateway", List.of("java.math.BigDecimal"), List.of(
                new Method("refund", "boolean", List.of(new Parameter("BigDecimal", "amount")), false),
                new Method("noop", "Gateway", List.of(), true)));
        assertThat(this.members.add(this.unit, "com.shop.cart.Money", List.of(), List.of(new Method("plus", "Money",
                List.of(new Parameter("Money", "other")), false), new Method("cents", "long", List.of(
                        new Parameter("int", "scale")), false)))).containsEntry("imports", List.of());

        assertThat(Files.readString(this.disk.root.resolve("src/main/java/com/shop/pay/Gateway.java"))).isEqualTo("""
                package com.shop.pay;

                import java.math.BigDecimal;

                public interface Gateway {
                    boolean charge(long cents);

                    default boolean refund(BigDecimal amount) {
                        throw new UnsupportedOperationException("not implemented: Gateway.refund");
                    }

                    static Gateway noop() {
                        throw new UnsupportedOperationException("not implemented: Gateway.noop");
                    }
                }
                """);
        assertThat(Files.readString(this.disk.root.resolve("src/main/java/com/shop/cart/Money.java"))).isEqualTo("""
                package com.shop.cart;

                public record Money(long cents, String currency) {

                    public Money plus(Money other) {
                        throw new UnsupportedOperationException("not implemented: Money.plus");
                    }

                    public long cents(int scale) {
                        throw new UnsupportedOperationException("not implemented: Money.cents");
                    }
                }
                """);
        assertThatThrownBy(() -> this.members.add(this.unit, "com.shop.cart.Money", List.of(),
                List.of(new Method("currency", "String", List.of(), false))))
            .hasMessage("Money.currency() is declared already or listed twice; add only a method Money does not have, "
                    + "or give it other parameter types.");
    }

    @Test
    void aMethodTheTypeDeclaresOrOneListedTwiceIsRefusedAndNothingIsWritten() throws IOException {
        refused(List.of(), List.of(method("size")), "Cart.size() is declared already or listed twice; add only a method "
                + "Cart does not have, or give it other parameter types.");
        refused(List.of(), List.of(method("add", new Parameter("List<Integer>", "other"))),
                "Cart.add(List) is declared already or listed twice; add only a method Cart does not have, or give it "
                        + "other parameter types.");
        refused(List.of(), List.of(method("put", new Parameter("String []", "names"))),
                "Cart.put(String[]) is declared already or listed twice; add only a method Cart does not have, or give "
                        + "it other parameter types.");
        refused(List.of(), List.of(method("of", new Parameter("List<String>", "a")),
                method("of", new Parameter("List<Long>", "b"))), "Cart.of(List) is declared already or listed twice; "
                        + "add only a method Cart does not have, or give it other parameter types.");
        refused(List.of(), List.of(method("of"), method("of")), "of() is listed twice.");
        refused(List.of(), List.of(), "Name at least one method to add to com.shop.cart.Cart.");
        refused(List.of(), List.of(method("1x")), "method name \"1x\" is not a Java identifier.");
        refused(List.of("List"), List.of(method("go")), "import \"List\" is not a qualified name.");
        assertThatThrownBy(() -> this.members.add(this.unit, "Cart", List.of(), List.of(method("go"))))
            .hasMessage("type \"Cart\" is not a fully qualified Java type name such as com.shop.cart.PriceCalculator.");
        assertThat(Files.readString(this.disk.root.resolve(CART))).isEqualTo(CART_SOURCE);
    }

    @Test
    void onlyATopLevelClassInterfaceOrRecordThatIsThereAndEndsGetsMethods() {
        this.disk.file("src/main/java/com/shop/cart/Moved.java", "package com.other;\npublic class Moved {}\n")
            .file("src/main/java/com/shop/cart/Renamed.java", "package com.shop.cart;\nclass Something {}\n")
            .file("src/main/java/com/shop/cart/Size.java", "package com.shop.cart;\npublic enum Size { S, M }\n")
            .file("src/main/java/com/shop/cart/Marker.java", "package com.shop.cart;\npublic @interface Marker {}\n")
            .file("src/main/java/com/shop/cart/Open.java", "package com.shop.cart;\npublic class Open {\n    void f() {}\n");

        for (String type : new String[] { "com.shop.cart.Ghost", "com.shop.cart.Cart.Line", "com.shop.cart.Moved",
                "com.shop.cart.Renamed" }) {
            String path = "src/main/java/" + type.replace('.', '/') + ".java";
            assertThatThrownBy(() -> this.members.add(this.unit, type, List.of(), List.of(method("go"))))
                .hasMessage(path + ": no top-level type " + type + " is declared there. stub_methods_add adds methods "
                        + "to a class, an interface or a record that exists; stub_write writes a new type.");
        }
        assertThatThrownBy(() -> this.members.add(this.unit, "com.shop.cart.Size", List.of(), List.of(method("go"))))
            .hasMessage("com.shop.cart.Size is an enum; methods are added only to a class, an interface or a record.");
        assertThatThrownBy(() -> this.members.add(this.unit, "com.shop.cart.Marker", List.of(), List.of(method("go"))))
            .hasMessage("com.shop.cart.Marker is an @interface; methods are added only to a class, an interface or a "
                    + "record.");
        assertThatThrownBy(() -> this.members.add(this.unit, "com.shop.cart.Open", List.of(), List.of(method("go"))))
            .hasMessage("src/main/java/com/shop/cart/Open.java: the end of com.shop.cart.Open could not be found, so no "
                    + "method was added. Make the source compile first.");
    }

    @Test
    void parameterTypesAreComparedWithoutTypeArgumentsSpacesOrPackages() {
        assertThat(MemberStubs.erasure("java.util.Map<String, List<Integer>>")).isEqualTo("Map");
        assertThat(MemberStubs.erasure("com.shop.Item [ ]")).isEqualTo("Item[]");
        assertThat(MemberStubs.erasure("int...")).isEqualTo("int[]");
        assertThat(MemberStubs.erased("find", List.of("Class<? extends T>", "long"))).isEqualTo("find(Class,long)");
        assertThat(MemberStubs.erased("reset", List.of())).isEqualTo("reset()");
    }

    private static Method method(String name, Parameter... parameters) {
        return new Method(name, "void", List.of(parameters), false);
    }

    private void refused(List<String> imports, List<Method> methods, String message) {
        assertThatThrownBy(() -> this.members.add(this.unit, "com.shop.cart.Cart", imports, methods)).hasMessage(message);
    }
}
