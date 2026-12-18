package com.davidparry.factory.specmcp.project;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.specmcp.project.JavaOutline.Import;
import com.davidparry.factory.specmcp.project.JavaOutline.Member;
import com.davidparry.factory.specmcp.project.JavaOutline.Type;

import static org.assertj.core.api.Assertions.assertThat;

class JavaOutlineTest {

    private static final String CART = """
            package com.shop.cart;

            import java.util.List;
            import static java.util.Objects.requireNonNull;

            /** A cart. { not a brace } */
            @Service
            @Scope(value = "prototype", proxyMode = ScopedProxyMode.NO)
            public final class Cart<T extends Comparable<T>> extends Base implements Iterable<T>, java.io.Serializable {

                // a comment with class Fake {
                private static final String NAME = "cart } { \\" quoted";
                private final java.util.Map<String, T> items = new java.util.HashMap<String, T>();
                int count, total;
                char brace = '{', slash = '\\\\';
                String block = \"""
                        class Hidden { }
                        \""";
                ;
                static {
                    System.out.println("static");
                }

                public Cart(@NonNull List<T> items, final int... counts) {
                    this.items.addAll(items);
                }

                @Override
                public <R> List<R> map(java.util.function.Function<? super T, ? extends R> mapper) throws IllegalStateException, java.io.IOException {
                    return List.of();
                }

                abstract void run();

                protected static class Line {
                    void price() {
                    }
                }
            }
            ;
            """;

    private static final String KINDS = """
            public enum Status implements Labeled {
                @Deprecated NEW("n") {
                    @Override public String label() { return "new"; }
                },
                PAID("p"),
                ;

                private final String code;

                Status(String code) {
                    this.code = code;
                }
            }

            record Money(long cents, String currency) implements Comparable<Money> {
                public Money {
                    if (cents < 0) throw new IllegalArgumentException();
                }

                public int compareTo(Money other) { return 0; }
            }

            sealed interface Shape permits Circle, Square {
                double area();

                default String name() { return "shape"; }
            }

            non-sealed class Circle implements Shape {
                public double area() { return 0; }
            }

            @java.lang.annotation.Documented
            @interface Marker {
                String value() default "";

                int[] codes() default {1, 2};
            }

            enum Empty { }

            enum Bare { A, B }
            """;

    @Test
    void aClassGivesItsPackageImportsDeclarationAndMembersWithTheirLines() {
        JavaOutline outline = JavaOutline.of(CART);

        assertThat(outline.pkg()).isEqualTo("com.shop.cart");
        assertThat(outline.packageEnd()).isEqualTo(CART.indexOf(';') + 1);
        assertThat(outline.imports()).containsExactly(new Import("java.util.List", CART.indexOf("List;") + 5),
                new Import("static java.util.Objects.requireNonNull", CART.indexOf("NonNull;") + 8));
        Type cart = outline.type("Cart").orElseThrow();
        assertThat(outline.types()).containsExactly(cart);
        assertThat(cart.kind()).isEqualTo("class");
        assertThat(cart.line()).isEqualTo(7);
        assertThat(cart.close()).isEqualTo(CART.lastIndexOf('}'));
        assertThat(cart.declaration()).isEqualTo("@Service @Scope(value=\"prototype\", proxyMode=ScopedProxyMode.NO) "
                + "public final class Cart<T extends Comparable<T>> extends Base implements Iterable<T>, java.io.Serializable");
        assertThat(cart.constants()).isEmpty();
        assertThat(cart.fields()).extracting(Member::shown).containsExactly("12: private static final String NAME",
                "13: private final java.util.Map<String, T> items", "14: int count", "14: int total", "15: char brace", "15: char slash",
                "16: String block");
        assertThat(cart.constructors()).containsExactly(new Member(24, "Cart", List.of("List<T>", "int..."),
                "public Cart(@NonNull List<T> items, final int... counts)"));
        assertThat(cart.methods()).extracting(Member::shown).containsExactly("28: @Override public <R> List<R> "
                + "map(java.util.function.Function<? super T, ? extends R> mapper) throws IllegalStateException, "
                + "java.io.IOException", "33: abstract void run()");
        assertThat(cart.methods().getFirst().parameters())
            .containsExactly("java.util.function.Function<? super T, ? extends R>");
        assertThat(cart.nested()).extracting(Member::shown).containsExactly("35: protected static class Line");
        assertThat(outline.type("Line")).isEmpty();
        assertThat(cart.tree("com.shop.cart")).containsExactly(Map.entry("type", "com.shop.cart.Cart"),
                Map.entry("kind", "class"), Map.entry("line", 7), Map.entry("declaration", cart.declaration()),
                Map.entry("fields", cart.fields().stream().map(Member::shown).toList()),
                Map.entry("constructors", List.of("24: public Cart(@NonNull List<T> items, final int... counts)")),
                Map.entry("methods", cart.methods().stream().map(Member::shown).toList()),
                Map.entry("nested", List.of("35: protected static class Line")));
    }

    @Test
    void enumsRecordsSealedInterfacesAndAnnotationTypesAreRead() {
        JavaOutline outline = JavaOutline.of(KINDS);

        assertThat(outline.pkg()).isNull();
        assertThat(outline.packageEnd()).isZero();
        assertThat(outline.imports()).isEmpty();
        assertThat(outline.types()).extracting(Type::name, Type::kind, Type::line).containsExactly(
                tuple("Status", "enum", 1), tuple("Money", "record", 15), tuple("Shape", "interface", 23),
                tuple("Circle", "class", 29), tuple("Marker", "@interface", 33), tuple("Empty", "enum", 40),
                tuple("Bare", "enum", 42));
        Type status = outline.type("Status").orElseThrow();
        assertThat(status.declaration()).isEqualTo("public enum Status implements Labeled");
        assertThat(status.constants()).containsExactly("NEW", "PAID");
        assertThat(status.fields()).extracting(Member::shown).containsExactly("8: private final String code");
        assertThat(status.constructors()).extracting(Member::shown).containsExactly("10: Status(String code)");
        assertThat(status.tree(null)).containsEntry("type", "Status").containsEntry("constants", List.of("NEW", "PAID"))
            .doesNotContainKeys("methods", "nested");
        Type money = outline.type("Money").orElseThrow();
        assertThat(money.declaration())
            .isEqualTo("record Money(long cents, String currency) implements Comparable<Money>");
        assertThat(money.constructors()).extracting(Member::shown).containsExactly("16: public Money");
        assertThat(money.methods()).extracting(Member::shown).containsExactly("20: public int compareTo(Money other)");
        Type shape = outline.type("Shape").orElseThrow();
        assertThat(shape.declaration()).isEqualTo("sealed interface Shape permits Circle, Square");
        assertThat(shape.methods()).extracting(Member::shown).containsExactly("24: double area()",
                "26: default String name()");
        assertThat(outline.type("Circle").orElseThrow().declaration())
            .isEqualTo("non-sealed class Circle implements Shape");
        Type marker = outline.type("Marker").orElseThrow();
        assertThat(marker.declaration()).isEqualTo("@java.lang.annotation.Documented @interface Marker");
        assertThat(marker.methods()).extracting(Member::shown).containsExactly("35: String value() default \"\"",
                "37: int[] codes() default");
        assertThat(outline.type("Empty").orElseThrow().constants()).isEmpty();
        assertThat(outline.type("Bare").orElseThrow().constants()).containsExactly("A", "B");
    }

    @Test
    void sourceTheScannerCannotFollowGivesAPartialOutline() {
        String broken = "@Deprecated\npackage com.odd;\n;\nclass Broken {\n    void broken(@Marker) {\n    }\n    = ;\n"
                + "    int x";
        JavaOutline outline = JavaOutline.of(broken);

        assertThat(outline.pkg()).isEqualTo("com.odd");
        Type type = outline.type("Broken").orElseThrow();
        assertThat(type.methods()).containsExactly(new Member(5, "broken", List.of(), "void broken()"));
        assertThat(type.fields()).extracting(Member::shown).containsExactly("8: int x");
        assertThat(type.close()).isEqualTo(broken.length());

        assertThat(JavaOutline.of("class Open { String s = \"never closed").type("Open").orElseThrow().fields())
            .extracting(Member::shown).containsExactly("1: String s");
        assertThat(JavaOutline.of("class Note { } /* never closed").types()).extracting(Type::name)
            .containsExactly("Note");
        assertThat(JavaOutline.of("class Unfinished { void f() { if (x) {").type("Unfinished").orElseThrow()
            .methods()).extracting(Member::shown).containsExactly("1: void f()");
        assertThat(JavaOutline.of("interface Head").type("Head").orElseThrow().declaration()).isEqualTo("interface Head");
        assertThat(JavaOutline.of("class Generic<T").type("Generic").orElseThrow().declaration())
            .isEqualTo("class Generic<T");
        assertThat(JavaOutline.of("enum Open { A, B").type("Open").orElseThrow().constants()).containsExactly("A", "B");
        assertThat(JavaOutline.of("class P { void f(int a").type("P").orElseThrow().methods())
            .containsExactly(new Member(1, "f", List.of("int"), "void f(int a)"));
        assertThat(JavaOutline.of("// only a comment").types()).isEmpty();
        assertThat(JavaOutline.of("@").types()).isEmpty();
    }

    @Test
    void linesAreCountedFromOneAndReadBackWithoutTheirBreaks() {
        Lines lines = Lines.of("a\nbc\n");

        assertThat(List.of(lines.at(0), lines.at(1), lines.at(2), lines.at(4))).containsExactly(1, 1, 2, 2);
        assertThat(List.of(lines.text(1), lines.text(2), lines.text(3))).containsExactly("a", "bc", "");
    }

    private static org.assertj.core.groups.Tuple tuple(Object... values) {
        return org.assertj.core.groups.Tuple.tuple(values);
    }
}
