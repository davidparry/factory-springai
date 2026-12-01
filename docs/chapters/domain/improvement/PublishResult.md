# PublishResult

Package `com.davidparry.factory.domain.improvement`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/improvement/PublishResult.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/improvement/PublishResult.java).

## The type

What happened when a judgment was offered to GitHub. `url` is set when a pull request was opened or an open one was linked. `note` is set when it was not, and says why.

Public surface:

- `PublishResult(String url, String note)`
- `static PublishResult opened(String url)`: A pull request was opened or already existed.
- `static PublishResult skipped(String note)`: No pull request was opened.

## Training

1. What is `PublishResult` responsible for?
2. Which methods does `PublishResult` expose?
3. What does the test `aResultNamesThePullRequestOrSaysWhyThereIsNone` cover?

### Answers

1. What happened when a judgment was offered to GitHub.
2. `opened`, `skipped`.
3. `aResultNamesThePullRequestOrSaysWhyThereIsNone` in [factory-core/src/test/java/com/davidparry/factory/domain/improvement/PublishResultTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/improvement/PublishResultTest.java) is the first test of `PublishResult`. It exercises the behavior named by that method: a result names the pull request or says why there is none. Other tests in that file: `aResultWithNeitherIsRefused`.
