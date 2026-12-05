package com.davidparry.factory.intake;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Pattern;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.run.IntakeMessage;

/**
 * An Alertmanager webhook, version 4. Each firing alert starts a run of its own, on work
 * {@code alert-<fingerprint>-<startsAt>}, whose requirements are the alert's labels and annotations.
 * An alert that fires again later has a new {@code startsAt}, so it starts a new run, while
 * Alertmanager's repeats and retries of one firing share the work id, which is the delivery's key.
 * Resolved alerts start nothing. An alert names no owner, so its run is the deployment owner's.
 * Every other field of the webhook is read past.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record AlertmanagerPayload(String version, List<Alert> alerts) {

    private static final Pattern FINGERPRINT = Pattern.compile("[0-9A-Za-z]{1,64}");

    private static final DateTimeFormatter STARTED = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'")
            .withZone(ZoneOffset.UTC);

    /**
     * A start for each firing alert, in the webhook's order. A webhook of another version, or a firing
     * alert without a fingerprint of letters and digits or an RFC 3339 {@code startsAt}, is refused
     * with {@code IllegalArgumentException}.
     */
    public List<Delivery> deliveries() {
        if (!"4".equals(this.version)) {
            throw new IllegalArgumentException("An Alertmanager webhook is version 4");
        }
        return (this.alerts == null ? List.<Alert>of() : this.alerts).stream()
                .filter(alert -> "firing".equals(alert.status()))
                .map(Alert::delivery)
                .toList();
    }

    /**
     * One alert of the webhook.
     *
     * @param status {@code firing} or {@code resolved}
     * @param startsAt when the alert started firing, in RFC 3339
     * @param fingerprint Alertmanager's id for the alert's labels
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Alert(String status, Map<String, String> labels, Map<String, String> annotations,
            String startsAt, String fingerprint) {

        Delivery delivery() {
            if (this.fingerprint == null || !FINGERPRINT.matcher(this.fingerprint).matches()) {
                throw new IllegalArgumentException("A firing alert needs its fingerprint, in letters and digits");
            }
            Instant started = started(this.startsAt);
            WorkId work = new WorkId("alert-" + this.fingerprint + "-" + STARTED.format(started));
            return new Delivery("alert\n" + work.value(),
                    new IntakeMessage(work, IntakeMessage.Kind.START, text(started), List.of()));
        }

        private String text(Instant started) {
            Map<String, String> labels = sorted(this.labels);
            StringBuilder text = new StringBuilder("Alert ")
                    .append(labels.getOrDefault("alertname", "without a name"))
                    .append(" has been firing since ")
                    .append(started)
                    .append('.');
            list(text, "Labels", labels);
            list(text, "Annotations", sorted(this.annotations));
            return text.toString();
        }

        private static Instant started(String startsAt) {
            try {
                return OffsetDateTime.parse(startsAt == null ? "" : startsAt).toInstant();
            }
            catch (DateTimeParseException ex) {
                throw new IllegalArgumentException("A firing alert needs the time it started, startsAt, in RFC 3339",
                        ex);
            }
        }

        private static Map<String, String> sorted(Map<String, String> values) {
            return values == null ? new TreeMap<>() : new TreeMap<>(values);
        }

        private static void list(StringBuilder text, String title, Map<String, String> values) {
            if (values.isEmpty()) {
                return;
            }
            text.append("\n\n").append(title).append(':');
            values.forEach((name, value) -> text.append("\n- ").append(name).append(": ").append(value));
        }
    }
}
