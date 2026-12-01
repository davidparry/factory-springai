package com.davidparry.factory.adapter.obsidian;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.RandomAccessFile;
import java.nio.channels.FileChannel;
import java.nio.file.Files;
import java.util.Set;

import com.tngtech.archunit.base.DescribedPredicate;
import com.tngtech.archunit.core.domain.JavaMethodCall;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.junit.ArchTests;
import com.tngtech.archunit.lang.ArchRule;

import com.davidparry.factory.contract.ModuleArchitecture;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

@AnalyzeClasses(packages = "com.davidparry.factory", importOptions = ModuleArchitecture.ThisModuleOnly.class)
class ObsidianArchitectureTest {

    private static final Set<String> CHANGES = Set.of("copy", "createDirectories", "createDirectory", "createFile",
            "createLink", "createSymbolicLink", "createTempDirectory", "createTempFile", "delete", "deleteIfExists",
            "move", "newBufferedWriter", "newByteChannel", "newOutputStream", "setAttribute", "setLastModifiedTime",
            "setOwner", "setPosixFilePermissions", "write", "writeString");

    @ArchTest
    static final ArchTests module = ArchTests.in(ModuleArchitecture.class);

    @ArchTest
    static final ArchRule onlyTheVaultChangesTheVault = noClasses().that().doNotBelongToAnyOf(ObsidianVault.class)
        .should().callMethodWhere(changeTheDisk())
        .orShould().dependOnClassesThat().belongToAnyOf(FileChannel.class, FileOutputStream.class, FileWriter.class,
                RandomAccessFile.class)
        .because("a note is written to a temporary file and moved into place under the vault's lock, and any other "
                + "way to the disk would skip both");

    @ArchTest
    static final ArchRule onlyTheNotesCodecUsesYaml = noClasses().that().doNotBelongToAnyOf(ObsidianNotes.class)
        .should().dependOnClassesThat().resideInAnyPackage("tools.jackson.dataformat.yaml..", "org.yaml.snakeyaml..",
                "org.snakeyaml..")
        .because("the note format, and its lenient reading of hand-edited values, stays in one class");

    @ArchTest
    static final ArchRule theNotesCodecTouchesNeitherDiskNorLogs = touchesNeitherDiskNorLogs(ObsidianNotes.class);

    /** The given class and the classes nested in it reach neither the file system nor a logger. */
    static ArchRule touchesNeitherDiskNorLogs(Class<?> codec) {
        return noClasses().that().belongToAnyOf(codec)
            .should().dependOnClassesThat().resideInAnyPackage("java.nio.file..", "java.nio.channels..")
            .orShould().dependOnClassesThat().belongToAnyOf(File.class, FileInputStream.class, FileOutputStream.class,
                    FileReader.class, FileWriter.class, RandomAccessFile.class)
            .orShould().dependOnClassesThat().resideInAPackage("org.slf4j..")
            .because("the codec turns note text into propositions and back, and proposition text stays out of logs");
    }

    private static DescribedPredicate<JavaMethodCall> changeTheDisk() {
        return DescribedPredicate.describe("a Files method that creates, writes, moves or deletes",
                call -> call.getTargetOwner().isEquivalentTo(Files.class) && CHANGES.contains(call.getName()));
    }
}
