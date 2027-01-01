# ApplicationLocator

Package `com.davidparry.factory.domain.run`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/run/ApplicationLocator.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/run/ApplicationLocator.java).

## The type

Where a run's technical design reads the application. A local directory is read in place. A public https URL is cloned without a token. Anything else is not opened. Fixed at the first start, the way the run's contexts are. Blank when the start named none.

Public surface:

- `ApplicationLocator(String value)`
- `static ApplicationLocator none()`: A start that named no application.
- `static ApplicationLocator parse(String text)`: `text` as a locator: a public https URL, or the text itself when it is not a URL.
- `boolean missing()`
- `boolean publicRemote()`: A public https URL with no user or password in it.
- `boolean restricted()`: A remote that would need a credential, or a scheme this step does not clone.

## Training

1. What is `ApplicationLocator` responsible for?
2. Which methods does `ApplicationLocator` expose?
3. Which project types use `ApplicationLocator`?

### Answers

1. Where a run's technical design reads the application.
2. `none`, `parse`, `missing`, `publicRemote`, `restricted`.
3. [AdminController](../../admin/AdminController.md), [ApplicationSources](../../adapter/readiness/ApplicationSources.md), [EpisodeRecorder](../episodic/EpisodeRecorder.md), [Lessons](../../adapter/assurance/Lessons.md), [RunBoard](RunBoard.md) and [RunPass](../../adapter/graph/RunPass.md).
