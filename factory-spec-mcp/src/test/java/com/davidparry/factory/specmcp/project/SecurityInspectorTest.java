package com.davidparry.factory.specmcp.project;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.assertj.core.api.Assertions.assertThat;

class SecurityInspectorTest {

    @TempDir
    Path dir;

    @Test
    void anEmptyRootHasASummaryAndNoFindings() throws Exception {
        Path root = this.dir.toRealPath();

        Map<String, Object> report = new SecurityInspector(root).inspect();

        assertThat(report.get("summary")).asString().startsWith("Scanned 0 files. Found 0 findings");
        assertThat(report.get("findings")).isEqualTo(List.of());
    }

    @Test
    void aPrivateKeyAndAnAwsKeyAreCriticalAndRedacted() throws Exception {
        Path root = this.dir.toRealPath();
        Files.writeString(root.resolve("id_rsa"), "-----BEGIN OPENSSH PRIVATE KEY-----\nMIIB secret-bytes\n-----END OPENSSH PRIVATE KEY-----\n");
        Files.createDirectories(root.resolve("src/main/resources"));
        Files.writeString(root.resolve("src/main/resources/application.yml"), "aws: AKIAIOSFODNN7EXAMPLE\n");

        Map<String, Object> report = new SecurityInspector(root).inspect();

        assertThat(findings(report)).extracting(finding -> finding.get("severity")).contains("critical");
        assertThat(report.toString()).doesNotContain("MIIB secret-bytes").doesNotContain("AKIAIOSFODNN7EXAMPLE");
        assertThat(findings(report)).extracting(finding -> finding.get("title"))
                .contains("Private key in source", "AWS access key in source");
    }

    @Test
    void credentialsConfigurationAuthLoggingExposureAndDependenciesAreReported() throws Exception {
        Path root = this.dir.toRealPath();
        Files.writeString(root.resolve("application.properties"), """
                password="hunter2secret"
                management.endpoints.web.exposure.include=*
                spring.h2.console.enabled=true
                management.endpoints.web.base-path=/actuator
                """);
        Files.createDirectories(root.resolve("src/main/java/com/shop"));
        Files.writeString(root.resolve("src/main/java/com/shop/Api.java"), """
                package com.shop;
                import org.junit.jupiter.api.Test;
                class Api {
                    void open() { http.permitAll(); }
                    void csrf() { http.csrf(c -> c.disable()); }
                    void cors() { cors.allowedOrigins("*"); }
                    void log() { logger.info("password=" + password); }
                }
                """);
        Files.writeString(root.resolve("pom.xml"), """
                <project><dependencies>
                  <dependency><groupId>junit</groupId><artifactId>junit</artifactId></dependency>
                </dependencies></project>
                """);

        List<Map<String, String>> findings = findings(new SecurityInspector(root).inspect());

        assertThat(findings).extracting(finding -> finding.get("area")).contains("secrets", "configuration", "auth",
                "logging", "exposure", "dependencies");
        assertThat(findings).extracting(finding -> finding.get("severity")).contains("high", "medium", "info");
        assertThat(findings.toString()).doesNotContain("hunter2secret");
    }

    @Test
    void skippedTreesSymlinksAndOversizedFilesAreLeftOut() throws Exception {
        Path root = this.dir.toRealPath();
        Files.createDirectories(root.resolve("target"));
        Files.writeString(root.resolve("target/secret.txt"), "AKIAIOSFODNN7EXAMPLE");
        Files.createDirectories(root.resolve(".git"));
        Files.writeString(root.resolve(".git/config"), "AKIAIOSFODNN7EXAMPLE");
        Files.createDirectories(root.resolve("node_modules"));
        Files.writeString(root.resolve("node_modules/pkg.js"), "AKIAIOSFODNN7EXAMPLE");
        Path outside = this.dir.getParent().resolve("outside-secret.txt");
        Files.writeString(outside, "AKIAIOSFODNN7EXAMPLE");
        Files.createSymbolicLink(root.resolve("link.txt"), outside);
        Files.writeString(root.resolve("notes.bin"), "AKIAIOSFODNN7EXAMPLE");
        Files.writeString(root.resolve("huge.txt"), "x".repeat(64));
        Files.writeString(root.resolve("ok.txt"), "hello");
        Files.writeString(root.resolve("NOTES.TXT"), "hello");
        Files.writeString(root.resolve("Makefile"), "all:");
        new ProcessBuilder("mkfifo", root.resolve("pipe").toString()).start().waitFor();
        Path deep = root;
        for (int i = 0; i < 14; i++) {
            deep = deep.resolve("d" + i);
        }
        Files.createDirectories(deep);
        Files.writeString(deep.resolve("late.txt"), "AKIAIOSFODNN7EXAMPLE");
        Files.createDirectories(root.resolve(".hidden"));
        Files.writeString(root.resolve(".hidden/secret.txt"), "AKIAIOSFODNN7EXAMPLE");

        Map<String, Object> report = new SecurityInspector(root, 400, 16, 40, 4000).inspect();

        assertThat(findings(report)).isEmpty();
        assertThat(report.get("summary")).asString().contains("Scanned 2 files");
        Files.deleteIfExists(outside);
        Files.deleteIfExists(root.resolve("pipe"));
    }

    @Test
    void scansStopAtTheFileFindingAndSummaryLimits() throws Exception {
        Path root = this.dir.toRealPath();
        Files.writeString(root.resolve("a.txt"), "-----BEGIN PRIVATE KEY-----\nxx\n-----END PRIVATE KEY-----\n");
        Files.writeString(root.resolve("b.txt"), "AKIAIOSFODNN7EXAMPLE");
        Files.writeString(root.resolve("c.txt"), "plain");
        Files.createDirectories(root.resolve("sub"));
        Files.writeString(root.resolve("sub/d.txt"), "plain");

        Map<String, Object> files = new SecurityInspector(root, 1, 256 * 1024, 40, 4000).inspect();
        Map<String, Object> findings = new SecurityInspector(root, 400, 256 * 1024, 1, 4000).inspect();
        Map<String, Object> summary = new SecurityInspector(root, 400, 256 * 1024, 40, 12).inspect();

        assertThat(files.get("summary")).asString().startsWith("Scanned 1 files");
        assertThat(findings(findings)).hasSize(1);
        assertThat(summary.get("summary")).asString().hasSize(12);
    }

    @Test
    void aPlaceholderCredentialATestScopedLibraryAndAPublicKeyAreNotCritical() throws Exception {
        Path root = this.dir.toRealPath();
        Files.writeString(root.resolve("application.yml"), "password: ${DB_PASSWORD}\n");
        Files.writeString(root.resolve("notes.bin"), "not scanned");
        Files.writeString(root.resolve("README"), "plain");
        Files.writeString(root.resolve("cert.pem"), "-----BEGIN PUBLIC KEY-----\nMIIB\n-----END PUBLIC KEY-----\n");
        Files.writeString(root.resolve("pom.xml"), """
                <project><dependencies>
                  <dependency><groupId>org.junit.jupiter</groupId><artifactId>junit-jupiter</artifactId>
                    <scope>test</scope></dependency>
                  <dependency><groupId>org.mockito</groupId><artifactId>mockito-core</artifactId>
                    <scope>provided</scope></dependency>
                  <dependency><groupId>com.shop</groupId><artifactId>cart</artifactId></dependency>
                </dependencies></project>
                """);
        Files.createDirectories(root.resolve("src/test/java"));
        Files.writeString(root.resolve("src/test/java/CartTest.java"), "import org.junit.jupiter.api.Test;\nclass CartTest {}\n");
        Files.createDirectories(root.resolve("module/src/main/java"));
        Files.writeString(root.resolve("module/src/main/java/Cart.java"), "class Cart {}\n");
        Files.writeString(root.resolve("module/pom.xml"), "<project></project>");
        Files.createDirectories(root.resolve("src/main/java"));
        Files.writeString(root.resolve("src/main/java/Broken.java"), new String(new byte[] { (byte) 0xC3, (byte) 0x28 }));
        Path locked = root.resolve("locked.txt");
        Files.writeString(locked, "secret");
        Files.setPosixFilePermissions(locked, java.util.Set.of());

        try {
            Map<String, Object> report = new SecurityInspector(root).inspect();

            assertThat(findings(report)).noneMatch(finding -> "critical".equals(finding.get("severity")));
            assertThat(findings(report))
                    .noneMatch(finding -> "Test library on the compile classpath".equals(finding.get("title")));
        }
        finally {
            Files.setPosixFilePermissions(locked, java.util.Set.of(
                    java.nio.file.attribute.PosixFilePermission.OWNER_READ,
                    java.nio.file.attribute.PosixFilePermission.OWNER_WRITE));
        }
    }

    @Test
    void anUnclosedDependencyAndAMissingDirectoryDoNotStopTheScan() throws Exception {
        Path root = this.dir.toRealPath();
        Files.writeString(root.resolve("pom.xml"), "<project><dependency><artifactId>junit</artifactId>");
        Files.writeString(root.resolve(".env"), "TOKEN=plain-value\n");
        Files.writeString(root.resolve("credentials"), "user=shop\n");
        Files.createDirectories(root.resolve("docs"));

        Map<String, Object> report = new SecurityInspector(root).inspect();

        assertThat(report.get("summary")).asString().contains("Scanned");
        Files.setPosixFilePermissions(root.resolve("docs"), java.util.Set.of());
        try {
            assertThat(new SecurityInspector(root).inspect().get("summary")).asString().contains("Scanned");
        }
        finally {
            Files.setPosixFilePermissions(root.resolve("docs"), java.util.Set.of(
                    java.nio.file.attribute.PosixFilePermission.OWNER_READ,
                    java.nio.file.attribute.PosixFilePermission.OWNER_WRITE,
                    java.nio.file.attribute.PosixFilePermission.OWNER_EXECUTE));
        }
    }

    @SuppressWarnings("unchecked")
    private static List<Map<String, String>> findings(Map<String, Object> report) {
        return (List<Map<String, String>>) report.get("findings");
    }
}
