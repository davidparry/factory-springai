package com.davidparry.factory.specmcp.project;

import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.assertj.core.api.Assertions.assertThat;

class ProjectTreeTest {

    @TempDir
    Path dir;

    @Test
    void pathsJoinRelativeToTheRoot() {
        assertThat(ProjectTree.join(".", "pom.xml")).isEqualTo("pom.xml");
        assertThat(ProjectTree.join("core", "pom.xml")).isEqualTo("core/pom.xml");
        assertThat(ProjectTree.join("core", ".")).isEqualTo("core");
        assertThat(ProjectTree.matches("*.csproj", "Shop.csproj")).isTrue();
        assertThat(ProjectTree.matches("*.csproj", "Shop.csproj.user")).isFalse();
        assertThat(ProjectTree.matches("pom.xml", "pomXxml")).isFalse();
        assertThat(ProjectTree.matches("packages/*", "packages/web")).isTrue();
    }

    @Test
    void directoriesAreWalkedBreadthFirstOutsideBuildOutputHiddenDirectoriesAndLinks() {
        Disk disk = new Disk(this.dir).dir("b/inner").dir("a").dir("target/classes").dir("node_modules/x")
            .dir(".git/refs").dir("build").link("linked", "a").file("a/file.txt", "x");
        assertThat(disk.tree().directories()).containsExactly(".", "a", "b", "b/inner");
        assertThat(disk.tree().root()).isEqualTo(disk.root);
    }

    @Test
    void theWalkStopsAtTheDepthAndCountLimits() {
        Disk disk = new Disk(this.dir).dir("a/b/c/d").dir("e").dir("f");
        assertThat(disk.tree(new ProjectTree.Limits(2, 100, 100, 100)).directories())
            .containsExactly(".", "a", "e", "f", "a/b");
        assertThat(disk.tree(new ProjectTree.Limits(4, 3, 100, 100)).directories()).containsExactly(".", "a", "e");
    }

    @Test
    void filesAreTheRegularFilesOfOneDirectory() {
        Disk disk = new Disk(this.dir).file("pom.xml", "<project/>").file("b.txt", "b").dir("src")
            .link("link.xml", "pom.xml");
        assertThat(disk.tree().files(".")).containsExactly("b.txt", "pom.xml");
        assertThat(disk.tree().files("missing")).isEmpty();
        assertThat(disk.tree().isFile("pom.xml")).isTrue();
        assertThat(disk.tree().isFile("src")).isFalse();
        assertThat(disk.tree().isDirectory("src")).isTrue();
        assertThat(disk.tree().isDirectory("../outside")).isFalse();
    }

    @Test
    void aFileIsReadOnlyWhenItIsInsideSmallEnoughAndText() {
        Disk disk = new Disk(this.dir).file("small.txt", "hi").file("big.txt", "0123456789").file("locked.txt", "x")
            .mode("locked.txt", "---------");
        try {
            ProjectTree tree = disk.tree(new ProjectTree.Limits(4, 100, 100, 5));
            assertThat(tree.read("small.txt")).contains("hi");
            assertThat(tree.read("big.txt")).isEmpty();
            assertThat(tree.read("missing.txt")).isEmpty();
            assertThat(tree.read("../outside.txt")).isEmpty();
            assertThat(tree.read("locked.txt")).isEmpty();
        }
        finally {
            disk.mode("locked.txt", "rw-------");
        }
    }

    @Test
    void sourcesAreFoundByExtensionUpToTheLimitWithoutFollowingLinks() {
        Disk disk = new Disk(this.dir).file("src/b/B.java", "b").file("src/a/A.java", "a").file("src/a/notes.md", "n")
            .file("src/target/Gen.java", "g").link("src/a/Linked.java", "src/b/B.java").dir("src/.hidden.java");
        assertThat(disk.tree().sources("src", List.of(".java"))).containsExactly("src/a/A.java", "src/b/B.java");
        assertThat(disk.tree(new ProjectTree.Limits(4, 100, 1, 100)).sources("src", List.of(".java")))
            .containsExactly("src/a/A.java");
        assertThat(disk.tree().sources("missing", List.of(".java"))).isEmpty();
    }

    @Test
    void aDirectoryThatCannotBeListedHoldsNothing() {
        Disk disk = new Disk(this.dir).file("locked/A.java", "a").mode("locked", "---------");
        try {
            assertThat(disk.tree().sources("locked", List.of(".java"))).isEmpty();
            assertThat(disk.tree().files("locked")).isEmpty();
        }
        finally {
            disk.mode("locked", "rwx------");
        }
    }
}
