package com.davidparry.factory.specmcp.project;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.davidparry.factory.specmcp.project.Architecture.Declaration;
import com.davidparry.factory.specmcp.project.Architecture.Language;

import static org.assertj.core.api.Assertions.assertThat;

class SourceOutlineTest {

    @TempDir
    Path dir;

    @Test
    void theConventionsComeFirstThenEachSourceOfTheUnitWithItsTypesAndMembers() {
        Disk disk = ProjectInspectorTest.bootProject(new Disk(this.dir));

        Map<String, Object> outline = new SourceOutline(disk.root).outline(unit(disk), List.of(), List.of());

        assertThat(outline).containsEntry("unit", ".").containsEntry("omitted", 0).containsEntry("nextStep",
                "Call source_read with a file's path and a line range to read a declaration in full.");
        assertThat(conventions(outline).keySet()).containsExactly("java", "spring-boot", "junit-jupiter",
                "dependencies");
        assertThat(conventions(outline).get("java")).isEqualTo(
                Architecture.load().language("java").orElseThrow().conventions());
        assertThat(conventions(outline).get("dependencies")).isEqualTo(Architecture.load().forbidden());
        assertThat(files(outline)).containsExactly(Map.of("path", "src/main/java/com/shop/ShopApplication.java",
                "language", "java", "types", List.of(Map.of("type", "com.shop.ShopApplication", "kind", "class",
                        "line", 3, "declaration", "@SpringBootApplication public class ShopApplication", "methods",
                        List.of("5: public static void main(String[] args)")))),
                Map.of("path", "src/main/java/com/shop/cart/Cart.java", "language", "java", "types",
                        List.of(Map.of("type", "com.shop.cart.Cart", "kind", "class", "line", 2, "declaration",
                                "public class Cart"))),
                Map.of("path", "src/test/java/com/shop/ShopApplicationTests.java", "language", "java", "types",
                        List.of(Map.of("type", "com.shop.ShopApplicationTests", "kind", "class", "line", 2,
                                "declaration", "class ShopApplicationTests"))));
    }

    @Test
    void packagesAndTypesNarrowTheFilesOutlined() {
        Disk disk = ProjectInspectorTest.bootProject(new Disk(this.dir));
        SourceOutline sources = new SourceOutline(disk.root);
        Unit unit = unit(disk);

        assertThat(paths(sources.outline(unit, List.of("com.shop.cart"), List.of())))
            .containsExactly("src/main/java/com/shop/cart/Cart.java");
        assertThat(paths(sources.outline(unit, List.of(), List.of("com.shop.ShopApplication"))))
            .containsExactly("src/main/java/com/shop/ShopApplication.java");
        assertThat(paths(sources.outline(unit, List.of("com.shop.cart"), List.of("ShopApplicationTests"))))
            .containsExactly("src/main/java/com/shop/cart/Cart.java", "src/test/java/com/shop/ShopApplicationTests.java");
        assertThat(paths(sources.outline(unit, List.of("com.shop.ca"), List.of("Nope")))).isEmpty();
    }

    @Test
    void aReplyStopsAtItsLimitAndSaysHowManyFilesItLeftOut() {
        Disk disk = ProjectInspectorTest.bootProject(new Disk(this.dir));
        Unit unit = unit(disk);
        Map<String, Object> first = files(new SourceOutline(disk.root).outline(unit, List.of(), List.of())).getFirst();

        Map<String, Object> outline = new SourceOutline(disk.root, Architecture.load(), first.toString().length())
            .outline(unit, List.of(), List.of());

        assertThat(files(outline)).containsExactly(first);
        assertThat(outline).containsEntry("omitted", 2).containsEntry("nextStep", "2 more files match, left out to "
                + "keep the reply small; call source_outline again with fewer packages or types to outline them, or "
                + "source_read to read one.");
    }

    @Test
    void aSourceInAnotherLanguageGivesTheLinesItsDeclarationPatternsMatch() {
        Disk disk = new Disk(this.dir).file("requirements.txt", "pytest\n").file("pytest.ini", "[pytest]\n")
            .file("src/shop/cart.py", "class Cart:\n    def add(self, item):\n        pass\n\n\ndef total(cart):\n"
                    + "    return 0\n")
            .file("tests/test_cart.py", "def test_" + "a".repeat(200) + "():\n    pass\n");

        Map<String, Object> outline = new SourceOutline(disk.root).outline(unit(disk), List.of("shop"),
                List.of("test_" + "a".repeat(200)));

        assertThat(conventions(outline)).containsKeys("python", "pytest");
        assertThat(files(outline)).containsExactly(Map.of("path", "src/shop/cart.py", "language", "python",
                "declarations", List.of("1: class Cart:", "2:     def add(self, item):", "6: def total(cart):")),
                Map.of("path", "tests/test_cart.py", "language", "python", "declarations",
                        List.of("1: " + ("def test_" + "a".repeat(200)).substring(0, SourceOutline.LINE - 1) + "…")));
    }

    @Test
    void aLanguageWithoutPatternsOrAPatternWhoseNameDidNotMatchDeclaresNothing() {
        Disk disk = ProjectInspectorTest.bootProject(new Disk(this.dir))
            .file("src/main/groovy/com/shop/Util.groovy", "class Util {}\n")
            .file("src/main/kotlin/com/shop/Price.kt", "class Price\nobject Prices\n");
        Architecture optional = new Architecture(List.of(new Language("kotlin", List.of(),
                List.of(new Declaration("type", "^(?:class[ \\t]+([A-Z]\\w*)|object[ \\t]+\\w+)")))), List.of(),
                List.of());

        Map<String, Object> outline = new SourceOutline(disk.root, optional, SourceOutline.LIMIT).outline(unit(disk),
                List.of(), List.of("Price", "Prices", "Util"));

        assertThat(conventions(outline)).containsOnlyKeys("kotlin");
        assertThat(files(outline)).containsExactly(Map.of("path", "src/main/kotlin/com/shop/Price.kt", "language",
                "kotlin", "declarations", List.of("1: class Price")));
    }

    private static Unit unit(Disk disk) {
        return new ProjectInspector(disk.root, RunSettings.OFF).inspect().unit(".");
    }

    @SuppressWarnings("unchecked")
    private static Map<String, List<String>> conventions(Map<String, Object> outline) {
        return (Map<String, List<String>>) outline.get("conventions");
    }

    @SuppressWarnings("unchecked")
    private static List<Map<String, Object>> files(Map<String, Object> outline) {
        return (List<Map<String, Object>>) outline.get("files");
    }

    private static List<Object> paths(Map<String, Object> outline) {
        return files(outline).stream().map(file -> file.get("path")).toList();
    }
}
