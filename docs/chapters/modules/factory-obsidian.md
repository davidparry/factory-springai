# factory-obsidian

Maven module `com.davidparry:factory-obsidian`, packaged as a jar. Source: [backends/factory-obsidian/pom.xml](../../../backends/factory-obsidian/pom.xml).

## The module

Long-term memory as Markdown notes in an Obsidian-compatible vault folder.

Only the JDK's file APIs and Jackson's YAML module: the factory writes the vault itself, so neither the Obsidian app nor any plugin runs. Notes are Markdown with YAML properties, which Obsidian, or any Markdown editor, opens as they are.

Parent: [factory-backends](factory-backends.md).

It inherits [factory-core](factory-core.md) and [factory-test-contracts](factory-test-contracts.md) (test) from [factory-backends](factory-backends.md).

Libraries: `tools.jackson.dataformat:jackson-dataformat-yaml`.

Packages:

- [`com.davidparry.factory.adapter.obsidian`](../adapter/obsidian/ObsidianBackendProperties.md), in Adapter: Obsidian: 7 types

Registers:

- [`META-INF/services/com.davidparry.factory.backend.FactoryModule`](../../../backends/factory-obsidian/src/main/resources/META-INF/services/com.davidparry.factory.backend.FactoryModule): [ObsidianModule](../adapter/obsidian/ObsidianModule.md), a `FactoryModule` service.
- [`META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports`](../../../backends/factory-obsidian/src/main/resources/META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports): [ObsidianMemoryAutoConfiguration](../adapter/obsidian/ObsidianMemoryAutoConfiguration.md), an auto-configuration.

Test sources: 13 files under `src/test/java` and 4 under `src/integration/java`.

## Training

1. What does the `factory-obsidian` module hold?
2. Which project modules does `factory-obsidian` use?
3. How does `factory-obsidian` register its classes?

### Answers

1. Long-term memory as Markdown notes in an Obsidian-compatible vault folder.
2. `factory-core` and `factory-test-contracts` (test), inherited from `factory-backends`.
3. `META-INF/services/com.davidparry.factory.backend.FactoryModule` names `ObsidianModule`; `META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports` names `ObsidianMemoryAutoConfiguration`.
