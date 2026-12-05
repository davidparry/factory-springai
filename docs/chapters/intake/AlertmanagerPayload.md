# AlertmanagerPayload

Package `com.davidparry.factory.intake`. Source: [factory-app/src/main/java/com/davidparry/factory/intake/AlertmanagerPayload.java](../../../factory-app/src/main/java/com/davidparry/factory/intake/AlertmanagerPayload.java).

## The type

An Alertmanager webhook, version 4. Each firing alert starts a run of its own, on work `alert-<fingerprint>-<startsAt>`, whose requirements are the alert's labels and annotations. An alert that fires again later has a new `startsAt`, so it starts a new run, while Alertmanager's repeats and retries of one firing share the work id, which is the delivery's key. Resolved alerts start nothing. An alert names no owner, so its run is the deployment owner's. Every other field of the webhook is read past.

Annotations: `@JsonIgnoreProperties(ignoreUnknown = true)`.

Public surface:

- `AlertmanagerPayload(String version, List<Alert> alerts)`
- `List<Delivery> deliveries()`: A start for each firing alert, in the webhook's order.

Nested record `AlertmanagerPayload.Alert`: One alert of the webhook.

- `Alert(String status, Map<String, String> labels, Map<String, String> annotations, String startsAt, String fingerprint)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Jackson.** Jackson 3's JsonMapper reads and writes the factory's JSON: board payloads, intake messages, status notices and board events, the Redis store's documents, the JDBC store's proposition sources, and model replies. Its YAMLMapper writes and reads the properties at the top of each Obsidian note. Records bind through their canonical constructors; a body that is checked or edited in place, such as a reply against its schema or an Ollama request, is read as a tree. Its annotations, such as @JsonInclude on a status notice and @JsonIgnoreProperties on an intake event, keep the com.fasterxml.jackson.annotation package Jackson 3 shares with Jackson 2. AlertmanagerPayload uses `JsonIgnoreProperties` in this file.

## Training

1. What is `AlertmanagerPayload` responsible for?
2. Which methods does `AlertmanagerPayload` expose?
3. What does the test `eachFiringAlertStartsARunOnItsFingerprintAndFiringTimeWithItsLabelsAndAnnotations` cover?

### Answers

1. An Alertmanager webhook, version 4.
2. `deliveries`.
3. `eachFiringAlertStartsARunOnItsFingerprintAndFiringTimeWithItsLabelsAndAnnotations` in [factory-app/src/test/java/com/davidparry/factory/intake/AlertmanagerPayloadTest.java](../../../factory-app/src/test/java/com/davidparry/factory/intake/AlertmanagerPayloadTest.java) is the first test of `AlertmanagerPayload`. It exercises the behavior named by that method: each firing alert starts a run on its fingerprint and firing time with its labels and annotations. Other tests in that file: `anAlertThatFiresAgainLaterIsANewWorkAndAnUnnamedOneSaysSo`, `aWebhookWithoutAlertsStartsNothing`, `aWebhookTheIntakeCannotReadIsRefusedWithItsReason`.
