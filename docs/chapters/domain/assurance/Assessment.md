# Assessment

Package `com.davidparry.factory.domain.assurance`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/assurance/Assessment.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/assurance/Assessment.java).

## The type

A judge's scored reading of one output. The judge gives the scores, the confidence, the deficiencies and how to remedy them; the factory sets the threshold and decides acceptance, so no reply can accept itself.

Public surface:

- `Assessment(List<Score> scores, int threshold, double confidence, List<String> deficiencies, List<String> remediation)`
- `int DEFAULT_THRESHOLD = 70`: The threshold a review is held to when its pack names none.
- `int SPREAD = 20`: No single criterion may fall further than this below the threshold.
- `double MIN_CONFIDENCE = 0.5`: Below this confidence an assessment does not accept.
- `Assessment heldTo(int required)`: The same reading held to `required`.
- `int overall()`: The mean of the scores; 0 with none.
- `boolean accepted()`: Whether the scores, each criterion and the confidence all clear their floors.
- `void requireConsistent(boolean approved)`: Refuses an approval these scores do not support.
- `String advice()`: What to fix, as one line for the next attempt.

Nested record `Assessment.Score`: One criterion's score and the evidence it rests on.

- `Score(String criterion, int score, String evidence)`

## Training

1. What is `Assessment` responsible for?
2. Which methods does `Assessment` expose?
3. Which project types use `Assessment`?

### Answers

1. A judge's scored reading of one output.
2. `heldTo`, `overall`, `accepted`, `requireConsistent`, `advice`.
3. [AgentConfig](../../config/AgentConfig.md), [ArchitectureReview](../testing/ArchitectureReview.md), [Assessed](Assessed.md), [AssuranceConfig](../../config/AssuranceConfig.md), [DeliveryReview](../delivery/DeliveryReview.md), [DesignReview](../design/DesignReview.md), [JudgeGate](../../adapter/assurance/JudgeGate.md), [Judged](Judged.md) and 1 more.
