package com.davidparry.factory.adapter.readiness;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import com.davidparry.factory.domain.readiness.ArchitectureLayout;
import com.davidparry.factory.domain.readiness.SourceFile;

/**
 * Reads a checkout into the files and marker texts {@link ArchitectureLayout} plans from. Build
 * output and dependency directories are skipped. A marker is a build file or a readme, capped so
 * a generated file cannot fill the index. The commit is {@code git rev-parse HEAD}, or
 * {@code none} when the checkout is not a repository.
 */
public final class ArchitectureFiles {

    private static final int MARKER_CHARS = 20_000;

    private static final int TYPE_BYTES = 4_096;

    private ArchitectureFiles() {
    }

    /** The commit, source files and marker texts of {@code checkout}. */
    public static Reading read(Path checkout) {
        String commit = commit(checkout);
        List<SourceFile> files = new ArrayList<>();
        Map<String, String> markers = new LinkedHashMap<>();
        if (!Files.isDirectory(checkout)) {
            return new Reading(commit, List.of(), Map.of());
        }
        try {
            Files.walkFileTree(checkout, new SimpleFileVisitor<>() {
                @Override
                public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attributes) {
                    if (dir.equals(checkout)) {
                        return FileVisitResult.CONTINUE;
                    }
                    String name = dir.getFileName().toString();
                    return ArchitectureLayout.excluded(name) ? FileVisitResult.SKIP_SUBTREE : FileVisitResult.CONTINUE;
                }

                @Override
                public FileVisitResult visitFile(Path path, BasicFileAttributes attributes) {
                    if (!attributes.isRegularFile()) {
                        return FileVisitResult.CONTINUE;
                    }
                    String relative = checkout.relativize(path).toString().replace('\\', '/');
                    if (!ArchitectureLayout.excluded(relative)) {
                        files.add(new SourceFile(relative, hash(path), typeName(path, relative)));
                        if (marker(relative)) {
                            markers.put(relative, markerText(path));
                        }
                    }
                    return FileVisitResult.CONTINUE;
                }
            });
        }
        catch (IOException ex) {
            throw new IllegalStateException("Could not read " + checkout, ex);
        }
        return new Reading(commit, List.copyOf(files), Map.copyOf(markers));
    }

    private static boolean marker(String relative) {
        String name = relative.substring(relative.lastIndexOf('/') + 1);
        return name.equals("pom.xml") || name.equals("build.gradle") || name.equals("build.gradle.kts")
                || name.equals("settings.gradle") || name.equals("settings.gradle.kts") || name.equals("package.json")
                || name.equals("go.mod") || name.equals("README.md") || name.equals("README.rst") || name.equals("README");
    }

    private static String markerText(Path path) {
        try {
            String text = Files.readString(path);
            return text.length() <= MARKER_CHARS ? text : text.substring(0, MARKER_CHARS);
        }
        catch (IOException ex) {
            return "";
        }
    }

    private static String typeName(Path path, String relative) {
        String lower = relative.toLowerCase(Locale.ROOT);
        if (!(lower.endsWith(".java") || lower.endsWith(".kt") || lower.endsWith(".ts") || lower.endsWith(".tsx")
                || lower.endsWith(".go"))) {
            return "";
        }
        try {
            byte[] opened = Files.readAllBytes(path);
            int length = Math.min(opened.length, TYPE_BYTES);
            return ArchitectureLayout.typeName(relative, new String(opened, 0, length, StandardCharsets.UTF_8));
        }
        catch (IOException ex) {
            return "";
        }
    }

    private static String hash(Path path) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            try (InputStream in = Files.newInputStream(path)) {
                byte[] buffer = new byte[8192];
                int read;
                while ((read = in.read(buffer)) >= 0) {
                    digest.update(buffer, 0, read);
                }
            }
            return HexFormat.of().formatHex(digest.digest());
        }
        catch (IOException | NoSuchAlgorithmException ex) {
            throw new IllegalStateException("Could not hash " + path, ex);
        }
    }

    private static String commit(Path checkout) {
        if (Thread.currentThread().isInterrupted()) {
            throw new IllegalStateException("git was interrupted");
        }
        try {
            ProcessBuilder builder = new ProcessBuilder("git", "rev-parse", "HEAD");
            builder.directory(checkout.toFile());
            builder.redirectErrorStream(true);
            Process process = builder.start();
            String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
            process.onExit().join();
            return process.exitValue() == 0 ? output.strip() : "none";
        }
        catch (IOException ex) {
            return "none";
        }
    }

    /** One checkout as the layout sees it. */
    public record Reading(String commit, List<SourceFile> files, Map<String, String> markers) {
    }
}
