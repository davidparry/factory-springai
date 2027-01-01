package com.davidparry.factory.specmcp.project;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * What {@code security_inspect} reports: a bounded, deterministic scan of the project root. Build output,
 * {@code .git}, {@code node_modules} and symbolic links are skipped. Secret values are redacted. {@code
 * critical} is used only for a private key block or an AWS-style access key.
 */
public final class SecurityInspector {

    static final int FILES = 400;

    static final int BYTES = 256 * 1024;

    static final int FINDINGS = 40;

    static final int SUMMARY = 4000;

    static final int DEPTH = 12;

    private static final Set<String> SKIPPED = Set.of("target", "build", "node_modules", "bin", "obj", "out", "dist",
            "vendor", "venv", "__pycache__", ".git");

    private static final Set<String> TEXT = Set.of(".java", ".kt", ".kts", ".xml", ".yml", ".yaml", ".properties",
            ".json", ".env", ".pem", ".gradle", ".md", ".txt", ".conf", ".cfg", ".ini", ".toml", ".py", ".js", ".ts",
            ".go", ".rs", ".cs", ".html");

    private static final Pattern PRIVATE_KEY = Pattern
            .compile("-----BEGIN(?: [A-Z]+)? PRIVATE KEY-----");

    private static final Pattern AWS_KEY = Pattern.compile("AKIA[0-9A-Z]{16}");

    private static final Pattern SECRET_ASSIGNMENT = Pattern.compile(
            "(?i)(password|passwd|secret|api[_-]?key|token)\\s*[:=]\\s*['\"]?(?!\\$\\{)([^\\s'\"]{6,})");

    private static final Pattern ACTUATOR_ALL = Pattern
            .compile("(?i)management\\.endpoints\\.web\\.exposure\\.include\\s*[:=]\\s*['\"]?\\*");

    private static final Pattern H2_CONSOLE = Pattern.compile("(?i)spring\\.h2\\.console\\.enabled\\s*[:=]\\s*true");

    private static final Pattern PERMIT_ALL = Pattern.compile("(?i)permitAll\\s*\\(");

    private static final Pattern CSRF_OFF = Pattern.compile("(?i)csrf\\s*\\(\\s*[^)]*disable");

    private static final Pattern LOG_SECRET = Pattern
            .compile("(?i)(log|logger|logging)\\w*\\s*\\.\\s*\\w+\\s*\\([^;\\n]*(password|secret|token|api[_-]?key)");

    private static final Pattern CORS_ANY = Pattern.compile("(?i)allowedOrigins\\s*\\(\\s*\"\\*\"");

    private static final Pattern ACTUATOR = Pattern.compile("(?i)management\\.endpoints");

    private static final Pattern MAIN_TEST_IMPORT = Pattern.compile(
            "(?m)^[ \\t]*import[ \\t]+(?:static[ \\t]+)?(?:org\\.junit|org\\.mockito|org\\.assertj|io\\.cucumber)\\b");

    private static final Set<String> TEST_LIBS = Set.of("junit", "junit-jupiter", "mockito-core", "assertj-core",
            "cucumber-java");

    private final Path root;

    private final int files;

    private final int bytes;

    private final int findings;

    private final int summary;

    /** The inspector of the project at {@code root}, a real path. */
    public SecurityInspector(Path root) {
        this(root, FILES, BYTES, FINDINGS, SUMMARY);
    }

    SecurityInspector(Path root, int files, int bytes, int findings, int summary) {
        this.root = root;
        this.files = files;
        this.bytes = bytes;
        this.findings = findings;
        this.summary = summary;
    }

    /** The summary and findings of this root. */
    public Map<String, Object> inspect() {
        List<Path> scanned = new ArrayList<>();
        collect(this.root, 0, scanned);
        scanned.sort(Comparator.comparing(this::relative));
        List<Map<String, String>> found = new ArrayList<>();
        int critical = 0;
        int high = 0;
        int medium = 0;
        int info = 0;
        for (Path file : scanned) {
            String text = read(file);
            if (text != null) {
                scan(relative(file), text, found);
            }
        }
        found.sort(Comparator.comparing((Map<String, String> finding) -> finding.get("area"))
                .thenComparing(finding -> finding.get("severity")).thenComparing(finding -> finding.get("title"))
                .thenComparing(finding -> finding.get("evidence")));
        if (found.size() > this.findings) {
            found = new ArrayList<>(found.subList(0, this.findings));
        }
        for (Map<String, String> finding : found) {
            String severity = finding.get("severity");
            if ("critical".equals(severity)) {
                critical++;
            }
            else if ("high".equals(severity)) {
                high++;
            }
            else if ("medium".equals(severity)) {
                medium++;
            }
            else {
                info++;
            }
        }
        String text = "Scanned " + scanned.size() + " files. Found " + found.size() + " findings (" + critical
                + " critical, " + high + " high, " + medium + " medium, " + info + " info).";
        if (text.length() > this.summary) {
            text = text.substring(0, this.summary);
        }
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("summary", text);
        body.put("findings", List.copyOf(found));
        return body;
    }

    private void scan(String path, String text, List<Map<String, String>> found) {
        hit(found, PRIVATE_KEY, text, "secrets", "critical", "Private key in source", path,
                "Remove the private key from the repository and rotate it.");
        hit(found, AWS_KEY, text, "secrets", "critical", "AWS access key in source", path,
                "Remove the access key from the repository and rotate it.");
        Matcher secret = SECRET_ASSIGNMENT.matcher(text);
        if (secret.find()) {
            add(found, "secrets", "high", "Credential assignment in source", path + ": " + secret.group(1) + "=[redacted]",
                    "Move the credential to a secret store and keep it out of tracked files.");
        }
        hit(found, ACTUATOR_ALL, text, "configuration", "high", "Actuator endpoints fully exposed", path,
                "Expose only the actuator endpoints the service needs.");
        hit(found, H2_CONSOLE, text, "configuration", "medium", "H2 console enabled", path,
                "Disable the H2 console outside local development.");
        hit(found, PERMIT_ALL, text, "auth", "high", "Request authorization permits every caller", path,
                "Require authentication on endpoints that are not public.");
        hit(found, CSRF_OFF, text, "auth", "medium", "CSRF protection disabled", path,
                "Keep CSRF protection on for browser sessions.");
        hit(found, LOG_SECRET, text, "logging", "medium", "Secret written to a log", path,
                "Log a redacted marker instead of the secret.");
        hit(found, CORS_ANY, text, "exposure", "high", "CORS allows every origin", path,
                "Name the origins that may call the service.");
        hit(found, ACTUATOR, text, "exposure", "info", "Actuator endpoints configured", path,
                "Confirm only the intended actuator endpoints are reachable.");
        if (productionJava(path) && MAIN_TEST_IMPORT.matcher(text).find()) {
            add(found, "dependencies", "high", "Production code imports a test framework", path,
                    "Move the test framework import to src/test.");
        }
        if (pom(path) && compileTestLibrary(text)) {
            add(found, "dependencies", "medium", "Test library on the compile classpath", path,
                    "Give the test library test scope.");
        }
    }

    private static void hit(List<Map<String, String>> found, Pattern pattern, String text, String area, String severity,
            String title, String path, String remediation) {
        if (pattern.matcher(text).find()) {
            add(found, area, severity, title, path, remediation);
        }
    }

    private static void add(List<Map<String, String>> found, String area, String severity, String title, String evidence,
            String remediation) {
        Map<String, String> finding = new LinkedHashMap<>();
        finding.put("area", area);
        finding.put("severity", severity);
        finding.put("title", title);
        finding.put("evidence", evidence);
        finding.put("remediation", remediation);
        found.add(finding);
    }

    private static boolean productionJava(String path) {
        return path.endsWith(".java") && (path.startsWith("src/main/java/") || path.contains("/src/main/java/"));
    }

    private static boolean pom(String path) {
        return path.equals("pom.xml") || path.endsWith("/pom.xml");
    }

    private static boolean compileTestLibrary(String text) {
        int from = 0;
        while (true) {
            int start = text.indexOf("<dependency>", from);
            if (start < 0) {
                return false;
            }
            int end = text.indexOf("</dependency>", start);
            if (end < 0) {
                return false;
            }
            String block = text.substring(start, end);
            if (testLibrary(block) && !block.contains("<scope>test</scope>")
                    && !block.contains("<scope>provided</scope>")) {
                return true;
            }
            from = end + 1;
        }
    }

    private static boolean testLibrary(String block) {
        for (String library : TEST_LIBS) {
            if (block.contains("<artifactId>" + library + "</artifactId>")) {
                return true;
            }
        }
        return false;
    }

    private void collect(Path dir, int depth, List<Path> found) {
        if (depth > DEPTH) {
            return;
        }
        for (Path entry : entries(dir)) {
            if (found.size() >= this.files) {
                return;
            }
            if (Files.isSymbolicLink(entry)) {
                continue;
            }
            if (Files.isDirectory(entry, LinkOption.NOFOLLOW_LINKS)) {
                if (!skipped(entry)) {
                    collect(entry, depth + 1, found);
                }
            }
            else if (Files.isRegularFile(entry, LinkOption.NOFOLLOW_LINKS) && readable(entry)) {
                found.add(entry);
            }
        }
    }

    private static boolean skipped(Path dir) {
        String name = dir.getFileName().toString();
        return name.startsWith(".") || SKIPPED.contains(name);
    }

    private boolean readable(Path file) {
        if (file.toFile().length() > this.bytes) {
            return false;
        }
        String name = file.getFileName().toString();
        if (name.equals(".env") || name.endsWith(".pem") || name.equals("id_rsa") || name.equals("credentials")) {
            return true;
        }
        int dot = name.lastIndexOf('.');
        return dot >= 0 && TEXT.contains(name.substring(dot).toLowerCase());
    }

    private String read(Path file) {
        try {
            return Files.readString(file, StandardCharsets.UTF_8);
        }
        catch (IOException ex) {
            return null;
        }
    }

    private String relative(Path file) {
        return this.root.relativize(file).toString().replace('\\', '/');
    }

    private static List<Path> entries(Path dir) {
        List<Path> entries = new ArrayList<>();
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(dir)) {
            stream.forEach(entries::add);
        }
        catch (IOException ex) {
            return List.of();
        }
        entries.sort(Comparator.comparing(entry -> entry.getFileName().toString()));
        return entries;
    }
}
