package com.davidparry.factory.specmcp.project;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.assertj.core.api.Assertions.assertThat;

class SourceScanTest {

    private static final String PACKAGE = "^\\s*package\\s+([A-Za-z_][\\w.]*)";

    private static final Map<String, String> JVM = Map.of(".java", "java", ".kt", "kotlin");

    @TempDir
    Path dir;

    @Test
    void oneReadOfEachSourceFindsLanguagesTypesTextAndCaptures() {
        Disk disk = new Disk(this.dir)
            .file("src/main/java/com/shop/App.java", "package com.shop;\n@SpringBootApplication\nclass App {}")
            .file("src/main/java/com/shop/cart/Cart.java", "package com.shop.cart;\nclass Cart {}")
            .file("src/main/kotlin/com/shop/Pay.kt", "package com.shop\nclass Pay")
            .file("src/main/kotlin/com/shop/Ship.kt", "package com.shop\nclass Ship")
            .file("src/main/kotlin/com/shop/Bill.kt", "package com.shop\nclass Bill")
            .file("src/main/kotlin/com/shop/Tax.kt", "package com.shop\nclass Tax")
            .file("src/test/java/com/shop/RunCucumberTest.java",
                    "package com.shop;\n@IncludeEngines(\"cucumber\")\n@ConfigurationParameter(key = GLUE_PROPERTY_NAME, "
                            + "value = \"com.shop.steps\")\nclass RunCucumberTest {}")
            .file("src/test/resources/junit-platform.properties", "cucumber.glue=com.other\n");
        ProjectTree tree = disk.tree();
        String glue = "GLUE_PROPERTY_NAME\\s*,\\s*value\\s*=\\s*\"([\\w.]+)\"";
        String properties = "cucumber\\.glue\\s*=\\s*([\\w.]+)";
        SourceScan scan = new SourceScan(tree, JVM, PACKAGE, List.of("@SpringBootApplication", "@IncludeEngines(\"cucumber\")",
                "never"), List.of(glue, properties));
        scan.scan(tree.sources("src/main/java", JVM.keySet()), true).scan(tree.sources("src/main/kotlin", JVM.keySet()), true)
            .scan(tree.sources("src/test/java", JVM.keySet()), false)
            .captureFile("src/test/resources/junit-platform.properties").captureFile("src/test/resources/missing.properties");
        assertThat(scan.languages()).containsExactly("kotlin", "java");
        assertThat(scan.productionTypes()).containsExactly("com.shop.App", "com.shop.cart.Cart", "com.shop.Bill",
                "com.shop.Pay", "com.shop.Ship", "com.shop.Tax");
        assertThat(scan.testTypes()).containsExactly("com.shop.RunCucumberTest");
        assertThat(scan.productionFiles()).isEqualTo(6);
        assertThat(scan.testFiles()).isEqualTo(1);
        assertThat(scan.hit("@SpringBootApplication")).contains(new SourceScan.Hit("src/main/java/com/shop/App.java",
                "com.shop.App", true));
        assertThat(scan.hit("@IncludeEngines(\"cucumber\")").orElseThrow().production()).isFalse();
        assertThat(scan.hit("never")).isEmpty();
        assertThat(scan.captured(glue)).contains("com.shop.steps");
        assertThat(scan.captured(properties)).contains("com.other");
        assertThat(scan.captured("other")).isEmpty();
        assertThat(scan.commonPackage()).contains("com.shop");
    }

    @Test
    void sourcesWithoutPackagesAreNamedByPathAndShareNoPackage() {
        Disk disk = new Disk(this.dir).file("src/app.ts", "export const a = 1;").file("src/b.ts", "package x");
        ProjectTree tree = disk.tree();
        SourceScan scan = new SourceScan(tree, Map.of(".ts", "typescript"), null, List.of(), List.of())
            .scan(tree.sources("src", List.of(".ts")), true);
        assertThat(scan.productionTypes()).containsExactly("src/app.ts", "src/b.ts");
        assertThat(scan.commonPackage()).isEmpty();
    }

    @Test
    void theCommonPackageIsTheLongestEveryProductionSourceSitsIn() {
        Disk disk = new Disk(this.dir).file("a/A.java", "package com.shop.cart;").file("a/B.java", "package com.shop;")
            .file("a/C.java", "class C {}").file("b/D.java", "package org.other;");
        ProjectTree tree = disk.tree();
        SourceScan shared = new SourceScan(tree, JVM, PACKAGE, List.of(), List.of())
            .scan(tree.sources("a", JVM.keySet()), true);
        assertThat(shared.commonPackage()).contains("com.shop");
        assertThat(shared.productionTypes()).containsExactly("com.shop.cart.A", "com.shop.B", "a/C.java");
        SourceScan apart = new SourceScan(tree, JVM, PACKAGE, List.of(), List.of())
            .scan(tree.sources("a", JVM.keySet()), true).scan(tree.sources("b", JVM.keySet()), true);
        assertThat(apart.commonPackage()).isEmpty();
    }

    @Test
    void onlyTheFirstTypesAreListedButEverySourceIsCounted() {
        Disk disk = new Disk(this.dir);
        IntStream.range(0, SourceScan.TYPES + 5).forEach(i -> disk.file("t/T" + (1000 + i) + ".java", "class T {}"));
        ProjectTree tree = disk.tree();
        SourceScan scan = new SourceScan(tree, JVM, PACKAGE, List.of(), List.of()).scan(tree.sources("t", JVM.keySet()),
                false);
        assertThat(scan.testTypes()).hasSize(SourceScan.TYPES);
        assertThat(scan.testFiles()).isEqualTo(SourceScan.TYPES + 5);
    }
}
