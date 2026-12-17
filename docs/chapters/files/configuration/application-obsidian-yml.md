# application-obsidian.yml

Spring Boot configuration in `factory-app`. Source: [factory-app/src/main/resources/application-obsidian.yml](../../../../factory-app/src/main/resources/application-obsidian.yml).

## The file

Long-term memory and episodes as Markdown notes in an Obsidian vault: one note per proposition, in a folder per context inside factory.obsidian.folder, and one per episode, in a folder per agent under \_episodes. The factory writes the files itself, so the Obsidian app is optional; open the vault with "Open folder as vault" to browse what the factory has learned. Keep the vault on a local disk of one host. Add the profile to the others, for example --spring.profiles.active=local,jdbc,redis,obsidian, and set FACTORY\_OBSIDIAN\_VAULT to move the vault. docs/running-configurations.md shows how to run each combination.

Settings:

- `factory`: bound to [CloudProperties](../../config/CloudProperties.md).
- `factory.memory`: bound to [MemoryProperties](../../config/MemoryProperties.md).
- `factory.obsidian`: bound to [ObsidianBackendProperties](../../adapter/obsidian/ObsidianBackendProperties.md).

## Training

1. What is `application-obsidian.yml` for?
2. Which settings does `application-obsidian.yml` set?
3. Which tests run with the `obsidian` profile?

### Answers

1. Long-term memory and episodes as Markdown notes in an Obsidian vault: one note per proposition, in a folder per context inside factory.obsidian.folder, and one per episode, in a folder per agent under \_episodes.
2. `factory.memory`, `factory.obsidian`.
3. [BackendBootIT](../suites/BackendBootIT.md) and [E2EStack](../../../../factory-app/src/integration/java/com/davidparry/factory/e2e/E2EStack.java) name it.
