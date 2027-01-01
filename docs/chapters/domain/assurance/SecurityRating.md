# SecurityRating

Package `com.davidparry.factory.domain.assurance`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/assurance/SecurityRating.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/assurance/SecurityRating.java).

## The type

A security rating from 0 to 100. It starts at 100 and loses each finding's `Severity.weight()`. While a critical finding is open it is at most `CRITICAL_CAP`. Confidence is reported beside the score and does not change it.

Public surface:

- `SecurityRating(int score, String grade, double confidence, boolean blocked)`
- `int CRITICAL_CAP = 39`
- `static SecurityRating of(List<SecurityFinding> findings, double confidence)`

## Training

1. What is `SecurityRating` responsible for?
2. Which methods does `SecurityRating` expose?
3. Which project types use `SecurityRating`?

### Answers

1. A security rating from 0 to 100.
2. `of`.
3. [AssuranceController](../../admin/AssuranceController.md), [SecurityReport](SecurityReport.md) and [SecurityReview](SecurityReview.md).
