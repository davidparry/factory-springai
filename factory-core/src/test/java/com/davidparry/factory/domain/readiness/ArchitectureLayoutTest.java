package com.davidparry.factory.domain.readiness;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.domain.readiness.ArchitectureLayout.Planned;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ArchitectureLayoutTest {

    @Test
    void aMavenReactorBecomesOneAreaPerModuleAndTheFingerprintFollowsTheCommit() {
        List<SourceFile> files = List.of(file("billing/src/Bill.java", "aaa", "Bill"),
                file("catalog/src/Item.java", "bbb", "Item"), file("pom.xml", "ccc", ""));
        Map<String, String> markers = Map.of("pom.xml", """
                <modules>
                  <module>billing</module>
                  <module>catalog</module>
                </modules>
                """, "billing/pom.xml", "<project/>", "catalog/README.md", "The catalog.");

        List<Planned> areas = ArchitectureLayout.areas(files, markers);

        assertThat(areas).extracting(Planned::id).containsExactly("billing", "catalog", "root");
        assertThat(areas.getFirst().files()).extracting(SourceFile::path).containsExactly("billing/src/Bill.java");
        String fingerprint = ArchitectureLayout.fingerprint("abc", areas.stream().map(Planned::area).toList());
        assertThat(ArchitectureLayout.fingerprint("abc", areas.stream().map(Planned::area).toList())).isEqualTo(fingerprint);
        assertThat(ArchitectureLayout.fingerprint("def", areas.stream().map(Planned::area).toList())).isNotEqualTo(fingerprint);

        List<SourceFile> edited = List.of(file("billing/src/Bill.java", "zzz", "Bill"),
                file("catalog/src/Item.java", "bbb", "Item"), file("pom.xml", "ccc", ""));
        List<Planned> again = ArchitectureLayout.areas(edited, markers);
        assertThat(again.getFirst().sourceHash()).isNotEqualTo(areas.getFirst().sourceHash());
        assertThat(again.get(1).sourceHash()).isEqualTo(areas.get(1).sourceHash());
    }

    @Test
    void anAreaWhoseExcerptDoesNotFitIsSplitAtTheNextDirectory() {
        String type = "A".repeat(3_000);
        List<SourceFile> files = List.of(file("src/billing/Bill.java", "aaa", type),
                file("src/catalog/Item.java", "bbb", type), file("src/catalog/Price.java", "ccc", type));
        Map<String, String> markers = Map.of("README.md", "A monolith.");

        List<Planned> areas = ArchitectureLayout.areas(files, markers);

        assertThat(areas).extracting(Planned::id).contains("src/billing", "src/catalog");
        assertThat(areas).noneMatch(area -> area.id().equals("root"));
        assertThat(ArchitectureLayout.excerpt("build", "readme", List.of("A".repeat(ArchitectureLayout.EXCERPT_LIMIT))))
                .hasSizeLessThanOrEqualTo(ArchitectureLayout.EXCERPT_LIMIT);
    }

    @Test
    void theUnderstandingHashCoversTheNarrativeAndEveryBriefInAnyOrder() {
        AreaBrief billing = new AreaBrief("https://github.com/acme/widget", "billing", "aaa", "bills");
        AreaBrief catalog = new AreaBrief("https://github.com/acme/widget", "catalog", "bbb", "items");
        String hash = ArchitectureLayout.understanding("a modular monolith", List.of(billing, catalog));

        assertThat(ArchitectureLayout.understanding("a modular monolith", List.of(catalog, billing))).isEqualTo(hash);
        assertThat(ArchitectureLayout.understanding("a modular monolith", List.of(billing))).isNotEqualTo(hash);
        assertThat(ArchitectureLayout.understanding("a service", List.of(billing, catalog))).isNotEqualTo(hash);
    }

    @Test
    void aRecordRoundTripsAndABriefRoundTrips() {
        ArchitectureArea billing = new ArchitectureArea("billing", "billing (1 files)", "abc");
        String understanding = ArchitectureLayout.understanding("boundaries stay", List.of());
        ArchitectureRecord record = new ArchitectureRecord("https://github.com/acme/widget", "CL:01", "commit",
                ArchitectureLayout.fingerprint("commit", List.of(billing)), understanding, "boundaries stay",
                List.of(billing));

        assertThat(ArchitectureRecord.parse(record.text())).isEqualTo(record);
        assertThat(record.preface()).contains("source-fingerprint: " + record.fingerprint())
                .contains("understanding-hash: " + understanding)
                .contains("billing")
                .contains("boundaries stay");

        AreaBrief brief = new AreaBrief(record.url(), "billing", "abc", "Build:\npom");
        assertThat(AreaBrief.parse(brief.stored())).isEqualTo(brief);
        assertThatThrownBy(() -> ArchitectureRecord.parse("url: x\n")).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void buildOutputAndAJavaTypeAreReadTheWayTheIndexNeeds() {
        assertThat(ArchitectureLayout.areas(List.of(file("target/classes/Bill.java", "aaa", "Bill"),
                file("src/Bill.java", "bbb", "Bill")), Map.of())).singleElement()
                .satisfies(area -> assertThat(area.files()).extracting(SourceFile::path).containsExactly("src/Bill.java"));
        assertThat(ArchitectureLayout.typeName("src/Bill.java", "public record Bill(String id) {}")).isEqualTo("Bill");
        assertThat(ArchitectureLayout.typeName("src/Bill.java", "package app;\n")).isEmpty();
    }

    @Test
    void gradleNpmAndGoModulesBecomeAreasAndUnsafeNamesAreDropped() {
        List<SourceFile> gradleFiles = List.of(file("billing/src/Bill.java", "aaa", "Bill"),
                file("catalog/api/Item.java", "bbb", "Item"), file("settings.gradle.kts", "ccc", ""));
        List<Planned> gradle = ArchitectureLayout.areas(gradleFiles, Map.of("settings.gradle.kts", """
                include(":billing", ":catalog:api", "../secret", ":", "")
                """));
        assertThat(gradle).extracting(Planned::id).containsExactly("billing", "catalog/api", "root");

        List<SourceFile> npmFiles = List.of(file("billing/Bill.ts", "aaa", "Bill"), file("catalog/Item.ts", "bbb", "Item"));
        List<Planned> npm = ArchitectureLayout.areas(npmFiles,
                Map.of("package.json", "{\"workspaces\":[\"billing\",\"catalog\",\"../nope\",\"\"]}"));
        assertThat(npm).extracting(Planned::id).containsExactly("billing", "catalog");

        Map<String, String> glob = Map.of("package.json", "{\"workspaces\":{\"packages\":[\"packages/*\"]}}",
                "packages/billing/package.json", "{}", "packages/catalog/package.json", "{}");
        List<Planned> packages = ArchitectureLayout.areas(
                List.of(file("packages/billing/src/Bill.ts", "aaa", "Bill"), file("packages/catalog/src/Item.ts", "bbb", "Item")),
                glob);
        assertThat(packages).extracting(Planned::id).containsExactly("packages/billing", "packages/catalog");

        List<Planned> go = ArchitectureLayout.areas(
                List.of(file("services/billing/Bill.go", "aaa", "Bill"), file("cmd/shop/Main.go", "bbb", "Main"),
                        file("go.mod", "ccc", "")),
                Map.of("go.mod", "module shop", "services/billing/go.mod", "module billing", "cmd/shop/go.mod", "module shop"));
        assertThat(go).extracting(Planned::id).contains("cmd/shop", "services/billing");

        List<Planned> roots = ArchitectureLayout.areas(
                List.of(file("src/Bill.java", "aaa", "Bill"), file("app/Shop.java", "bbb", "Shop")),
                Map.of("pom.xml", "<modules><module>only-one</module><module>../nope</module></modules>"));
        assertThat(roots).extracting(Planned::id).containsExactly("app", "src");

        assertThat(ArchitectureLayout.areas(List.of(file("src/Bill.java", "aaa", "Bill")),
                Map.of("package.json", "{not json", "settings.gradle", "include unquoted", "pom.xml", "   ")))
                .extracting(Planned::id).containsExactly("root");
        assertThat(ArchitectureLayout.areas(null, null)).extracting(Planned::id).containsExactly("root");
        assertThat(ArchitectureLayout.areas(List.of(), Map.of("pom.xml", """
                <modules><module>billing</module><module>catalog</module></modules>
                """))).extracting(Planned::id).containsExactly("root");
        assertThat(ArchitectureLayout.areas(
                List.of(file("billing/A.java", "aaa", "A"), file("catalog/B.java", "bbb", "B")),
                Map.of("pom.xml", "<modules><module>billing/</module><module>catalog/</module></modules>")))
                .extracting(Planned::id).containsExactly("billing", "catalog");
        assertThat(ArchitectureLayout.areas(List.of(file("src/Bill.java", "aaa", "Bill")),
                Map.of("package.json", "{\"workspaces\":{\"nope\":true}}"))).extracting(Planned::id).containsExactly("root");
        assertThat(ArchitectureLayout.areas(
                List.of(file("billing/A.java", "aaa", "A"), file("catalog/B.java", "bbb", "B")),
                Map.of("pom.xml", "<modules><module>/abs</module><module>billing</module><module>catalog</module></modules>")))
                .extracting(Planned::id).containsExactly("billing", "catalog");
        assertThat(ArchitectureLayout.areas(List.of(file("Bill.java", "aaa", "Bill"), file("docs/Note.java", "bbb", "Note")),
                Map.of())).extracting(Planned::id).containsExactly("root");
        assertThat(ArchitectureLayout.areas(
                List.of(file("billing/A.java", "aaa", "A"), file("catalog/B.java", "bbb", "B")),
                Map.of("package.json", "{\"workspaces\":{\"packages\":[\"/*\"]}}", "billing/package.json", "{}",
                        "catalog/package.json", "{}", "loose", "x")))
                .extracting(Planned::id).contains("billing", "catalog");
        assertThat(ArchitectureLayout.areas(List.of(file("cmd/shop/Main.go", "aaa", "Main")),
                Map.of("go.mod", "module shop", "cmd/shop/go.mod", "module shop", "../sneaky/go.mod", "module sneaky",
                        "foo.go.mod", "module foo"))).extracting(Planned::id).contains("cmd/shop");
        assertThat(ArchitectureLayout.areas(
                List.of(file("packages/billing/src/Bill.ts", "aaa", "Bill"), file("packages/catalog/src/Item.ts", "bbb", "Item")),
                Map.of("package.json", "{\"workspaces\":{\"packages\":[\"packages/*\"]}}", "packages/", "x",
                        "other/nope.txt", "x", "packages/billing/package.json", "{}", "packages/catalog/package.json", "{}")))
                .extracting(Planned::id).containsExactly("packages/billing", "packages/catalog");
    }

    @Test
    void oneDirectoryWithFilesBesideItSplitsAndASingleDeepDirectoryStaysOneLeaf() {
        String type = "A".repeat(3_000);
        List<Planned> beside = ArchitectureLayout.areas(List.of(file("src/Root.java", "aaa", type),
                file("src/billing/Bill.java", "bbb", type), file("src/catalog/Item.java", "ccc", type)), Map.of());
        assertThat(beside).extracting(Planned::id).containsExactly("src", "src/billing", "src/catalog");

        List<Planned> deep = ArchitectureLayout.areas(
                List.of(file("src/billing/api/Bill.java", "aaa", "A".repeat(4_500))), Map.of());
        assertThat(deep).extracting(Planned::id).containsExactly("src/billing/api");

        List<Planned> besideOne = ArchitectureLayout.areas(List.of(file("src/Root.java", "aaa", type),
                file("src/billing/Bill.java", "bbb", type)), Map.of());
        assertThat(besideOne).extracting(Planned::id).containsExactly("src", "src/billing");

        String huge = "A".repeat(4_500);
        List<Planned> splitModules = ArchitectureLayout.areas(List.of(file("billing/a/A.java", "aaa", huge),
                file("billing/b/B.java", "bbb", huge), file("catalog/a/C.java", "ccc", huge),
                file("catalog/b/D.java", "ddd", huge)), Map.of("pom.xml", """
                        <modules><module>billing</module><module>catalog</module></modules>
                        """));
        assertThat(splitModules).extracting(Planned::id).containsExactly("billing/a", "billing/b", "catalog/a", "catalog/b");
    }

    @Test
    void hashesMarkersAndTypeNamesCoverTheEmptyAndCappedCases() throws Exception {
        assertThat(ArchitectureLayout.fingerprint(null, null)).isEqualTo(ArchitectureLayout.fingerprint("", List.of()));
        assertThat(ArchitectureLayout.understanding(null, null)).isEqualTo(ArchitectureLayout.understanding("", List.of()));
        assertThat(ArchitectureLayout.marker("billing/", Map.of("billing/pom.xml", "   ", "billing/build.gradle", "gradle",
                "billing/build.gradle.kts", "kts", "billing/package.json", "npm", "billing/go.mod", "go"))).isEqualTo("gradle");
        assertThat(ArchitectureLayout.marker("missing/", Map.of())).isEmpty();
        assertThat(ArchitectureLayout.readme("", Map.of("README.md", "  ", "README.rst", "rst", "README", "plain")))
                .isEqualTo("rst");
        assertThat(ArchitectureLayout.readme("missing/", Map.of())).isEmpty();
        assertThat(ArchitectureLayout.excerpt(null, null, null)).isEmpty();
        assertThat(ArchitectureLayout.excerpt("pom", "read", Arrays.asList("", "  ", null, "Bill"))).contains("Bill");
        assertThat(ArchitectureLayout.excerpt("B".repeat(5_000), "R".repeat(5_000), List.of("T".repeat(5_000))))
                .hasSize(ArchitectureLayout.EXCERPT_LIMIT);
        assertThat(ArchitectureLayout.excerpt("B".repeat(3_987), "", List.of("Name")))
                .hasSize(ArchitectureLayout.EXCERPT_LIMIT);
        assertThat(ArchitectureLayout.areas(List.of(file("src/Bill.java", "aaa", "Bill")),
                Map.of("package.json", "   "))).extracting(Planned::id).containsExactly("root");
        assertThat(ArchitectureLayout.typeName("App.kt", "class App")).isEqualTo("App");
        assertThat(ArchitectureLayout.typeName("App.ts", "export class App {}")).isEqualTo("App");
        assertThat(ArchitectureLayout.typeName("App.tsx", "export function App() {}")).isEqualTo("App");
        assertThat(ArchitectureLayout.typeName("app.go", "type App struct {}")).isEqualTo("App");
        assertThat(ArchitectureLayout.typeName("notes.md", "class App")).isEmpty();
        assertThat(ArchitectureLayout.typeName(null, "class App")).isEmpty();
        assertThat(ArchitectureLayout.typeName("App.java", null)).isEmpty();
        assertThat(ArchitectureLayout.typeName("App.java", "   ")).isEmpty();
        for (String path : List.of(".git/config", "mod/target/x", "mod/build/x", "web/node_modules/x", "web/dist/x",
                "web/out/x", ".gradle/cache", "vendor/lib")) {
            assertThat(ArchitectureLayout.excluded(path)).isTrue();
        }
        assertThat(ArchitectureLayout.excluded("src/Bill.java")).isFalse();

        var constructor = ArchitectureLayout.class.getDeclaredConstructor();
        constructor.setAccessible(true);
        constructor.newInstance();
        Planned leaf = new Planned("root", "root (0 files)", "abc", null, null);
        assertThat(leaf.files()).isEmpty();
        assertThat(leaf.area().id()).isEqualTo("root");
        assertThatThrownBy(() -> new Planned(null, null, null, List.of(), List.of(leaf)).area())
                .isInstanceOf(NullPointerException.class);
    }

    private static SourceFile file(String path, String hash, String type) {
        return new SourceFile(path, hash, type);
    }
}
