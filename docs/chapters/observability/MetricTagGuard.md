# MetricTagGuard

Package `com.davidparry.factory.observability`. Source: [factory-core/src/main/java/com/davidparry/factory/observability/MetricTagGuard.java](../../../factory-core/src/main/java/com/davidparry/factory/observability/MetricTagGuard.java).

## The type

Keeps unbounded tag keys off application meters.

Public surface:

- `static List<String> disallowedTagKeys(String meterName, Iterable<Tag> tags)`: The tag keys outside `AppMeters.ALLOWED_TAG_KEYS`, or none when the meter's name does not start with `AppMeters.PREFIX`.
- `static void requireLowCardinality(String meterName, Iterable<Tag> tags)`: Throws `IllegalArgumentException` naming every disallowed key and the allowed ones.
- `static MeterFilter denyHighCardinality()`: A registry filter that drops a meter with a disallowed key instead of throwing.

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Micrometer.** MeterRegistry, Counter, Timer, MeterFilter, and ObservationRegistry. AppMeters names the factory's own meters and the only tag keys they may carry, MetricTagGuard keeps unbounded tags off them, and the Prometheus registry publishes them beside Embabel's embabel.* meters. The model services are built with the application's ObservationRegistry, so each chat call is also timed under Spring AI's own name. `MetricTagGuard.disallowedTagKeys` uses `Tag`.

## Training

1. What is `MetricTagGuard` responsible for?
2. Which methods does `MetricTagGuard` expose?
3. What does the test `acceptsTheDocumentedGuardrailTagKeys` cover?

### Answers

1. Keeps unbounded tag keys off application meters.
2. `disallowedTagKeys`, `requireLowCardinality`, `denyHighCardinality`.
3. `acceptsTheDocumentedGuardrailTagKeys` in [factory-core/src/test/java/com/davidparry/factory/observability/MetricTagGuardTest.java](../../../factory-core/src/test/java/com/davidparry/factory/observability/MetricTagGuardTest.java): Allow-listed keys pass on any application meter: `rule`, `step` and `tool` here, although `guardrailTags` gives a real violation `model` and `outcome` rather than `tool`. Other tests in that file: `rejectsASessionIdLabel`, `rejectsPromptTextAsALabel`, `reportsEveryOffendingKeyNotJustTheFirst`, `leavesMetersOutsideTheApplicationPrefixAlone`, `theRegistryFilterDropsTheMeterRatherThanFailingTheRequest`.
