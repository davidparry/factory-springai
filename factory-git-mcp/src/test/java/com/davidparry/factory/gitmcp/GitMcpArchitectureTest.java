package com.davidparry.factory.gitmcp;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.lang.classfile.ClassFile;
import java.lang.classfile.constantpool.PoolEntry;
import java.lang.classfile.constantpool.StringEntry;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import com.tngtech.archunit.base.DescribedPredicate;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaMethodCall;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;
import org.junit.jupiter.api.Test;

import com.davidparry.factory.gitmcp.fixture.StartsGitItself;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * Git runs only through {@link ProcessCommands}, which bounds each process's time and output, and
 * always as a list of arguments: no class names a shell or hands a command line to
 * {@link Runtime#exec}, so an argument cannot become a second command.
 */
@AnalyzeClasses(packages = "com.davidparry.factory.gitmcp", importOptions = ImportOption.DoNotIncludeTests.class)
class GitMcpArchitectureTest {

    private static final Set<String> SHELLS = Set.of("sh", "bash", "zsh", "dash", "csh", "ksh", "fish", "/bin/sh",
            "/bin/bash", "cmd", "cmd.exe", "powershell", "pwsh");

    @ArchTest
    static final ArchRule onlyProcessCommandsStartsAProcess = noClasses()
        .that().doNotBelongToAnyOf(ProcessCommands.class)
        .should().dependOnClassesThat().belongToAnyOf(ProcessBuilder.class, Process.class)
        .because("ProcessCommands bounds each process's time and output, so git started anywhere else would run "
                + "without either");

    @ArchTest
    static final ArchRule noCommandLineIsExecuted = noClasses()
        .should().callMethodWhere(DescribedPredicate.describe("Runtime.exec",
                (JavaMethodCall call) -> call.getTargetOwner().isEquivalentTo(Runtime.class)
                        && call.getName().equals("exec")))
        .because("a command is a list of arguments, never one line for Runtime.exec to split");

    @ArchTest
    static final ArchRule noClassNamesAShell = noClasses().should(nameAShell())
        .because("git runs as itself, so no argument is read by a shell");

    @Test
    void aClassThatStartsGitItselfBreaksEveryRule() {
        var fixture = new ClassFileImporter().importClasses(StartsGitItself.class);

        assertThat(onlyProcessCommandsStartsAProcess.evaluate(fixture).getFailureReport().getDetails())
            .anySatisfy(detail -> assertThat(detail).contains(ProcessBuilder.class.getName() + ".start()"));
        assertThat(noCommandLineIsExecuted.evaluate(fixture).getFailureReport().getDetails())
            .anySatisfy(detail -> assertThat(detail).contains(Runtime.class.getName() + ".exec("));
        assertThat(noClassNamesAShell.evaluate(fixture).getFailureReport().getDetails())
            .containsExactly(StartsGitItself.class.getName() + " names the shell sh");
    }

    static ArchCondition<JavaClass> nameAShell() {
        return new ArchCondition<>("name a shell") {

            @Override
            public void check(JavaClass item, ConditionEvents events) {
                for (String constant : strings(item)) {
                    if (SHELLS.contains(constant)) {
                        events.add(SimpleConditionEvent.satisfied(item, item.getName() + " names the shell " + constant));
                    }
                }
            }
        };
    }

    /** The string constants {@code item}'s class file holds. */
    private static List<String> strings(JavaClass item) {
        String resource = item.getName().replace('.', '/') + ".class";
        try (InputStream in = GitMcpArchitectureTest.class.getClassLoader().getResourceAsStream(resource)) {
            List<String> strings = new ArrayList<>();
            for (PoolEntry entry : ClassFile.of().parse(in.readAllBytes()).constantPool()) {
                if (entry instanceof StringEntry string) {
                    strings.add(string.stringValue());
                }
            }
            return strings;
        }
        catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
    }
}
