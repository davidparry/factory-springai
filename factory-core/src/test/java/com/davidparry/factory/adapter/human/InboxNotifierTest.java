package com.davidparry.factory.adapter.human;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.random.RandomGenerator;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.adapter.memory.InMemoryMemoryStore;
import com.davidparry.factory.domain.memory.MemoryCodec;
import com.davidparry.factory.domain.memory.MemoryStore;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.run.HumanDelivery;
import com.davidparry.factory.domain.run.HumanLinks;
import com.davidparry.factory.domain.run.HumanNotice;
import com.davidparry.factory.testsupport.JsonFixtures;
import com.davidparry.factory.testsupport.MutableClock;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class InboxNotifierTest {

    private static final Instant NOW = Instant.parse("2026-11-30T09:00:00Z");

    private static final String HASH = "a".repeat(64);

    private final MutableClock clock = new MutableClock(NOW);

    private final MemoryStore memory = new InMemoryMemoryStore(this.clock);

    private final MemoryCodec codec = JsonFixtures.codec();

    private final HumanLinks links = new HumanLinks(this.memory, this.codec);

    private final List<Duration> sleeps = new ArrayList<>();

    private final List<String> meter = new ArrayList<>();

    private final RandomGenerator lowest = () -> 0L;

    private final InboxNotifier.Retries retries = new InboxNotifier.Retries(Duration.ofSeconds(2),
            Duration.ofMinutes(2), 5, Duration.ofMinutes(15));

    InboxNotifierTest() {
        this.links.create(HASH, new WorkId("REQ-1"), "request-1", "inbox:team");
    }

    @Test
    void aSentNoticeIsRecordedOnTheLinksIndexWorkAndMetered() {
        Scripted slack = new Scripted("team", "slack", Duration.ZERO);

        notifier(Map.of("team", slack), List.of()).opened(notice(List.of("team")));

        assertThat(slack.sent).hasSize(1);
        assertThat(this.links.deliveries(HASH)).singleElement().isEqualTo(new HumanDelivery("team", "slack", "opened",
                "delivered", 1, "", NOW.toEpochMilli()));
        assertThat(this.meter).containsExactly("slack delivered none");
    }

    @Test
    void anAttemptWorthRepeatingBacksOffOrWaitsAsAsked() {
        Scripted slack = new Scripted("team", "slack", Duration.ZERO, new Inbox.Attempt.Retry("http-503", null),
                new Inbox.Attempt.Retry("http-429", Duration.ofSeconds(7)), new Inbox.Attempt.Retry("io", null));

        notifier(Map.of("team", slack), List.of()).opened(notice(List.of("team")));

        assertThat(this.sleeps).containsExactly(Duration.ofSeconds(1), Duration.ofSeconds(7), Duration.ofSeconds(4));
        assertThat(slack.sent).hasSize(4).allMatch("delivery-id"::equals);
        assertThat(this.links.deliveries(HASH).getFirst().attempts()).isEqualTo(4);
    }

    @Test
    void aRefusalIsNotTriedAgainAndAThrowingInboxIsTriedAgain() {
        Scripted refused = new Scripted("refused", "teams", Duration.ZERO, new Inbox.Attempt.Permanent("http-404"));
        Scripted throwing = new Scripted("throwing", "webhook", Duration.ZERO).throwsFirst();

        notifier(Map.of("refused", refused, "throwing", throwing), List.of())
                .opened(notice(List.of("refused", "throwing")));

        assertThat(refused.sent).hasSize(1);
        assertThat(throwing.sent).hasSize(2);
        assertThat(this.links.deliveries(HASH)).extracting(HumanDelivery::inbox, HumanDelivery::outcome,
                HumanDelivery::error).containsExactly(org.assertj.core.groups.Tuple.tuple("refused", "failed",
                        "http-404"), org.assertj.core.groups.Tuple.tuple("throwing", "delivered", ""));
        assertThat(this.meter).containsExactly("teams failed http-404", "webhook delivered none");
    }

    @Test
    void retriesStopAtTheAttemptCapOrBeforeTheRequestExpires() {
        Scripted capped = new Scripted("capped", "slack", Duration.ZERO, retries(9));
        Scripted expiring = new Scripted("expiring", "slack", Duration.ZERO, retries(9));

        notifier(Map.of("capped", capped), List.of()).opened(notice(List.of("capped")));
        notifier(Map.of("expiring", expiring), List.of()).opened(new HumanNotice(new WorkId("REQ-1"), "request-1",
                "review", "design.components", "design.components#1", "always", "Review",
                this.clock.instant().plusSeconds(3).toEpochMilli(), HumanLinks.work(HASH),
                "https://hitl.example.test/r#t", "", List.of("expiring")));

        assertThat(capped.sent).hasSize(5);
        assertThat(expiring.sent).hasSize(2);
        assertThat(this.links.deliveries(HASH)).extracting(HumanDelivery::attempts, HumanDelivery::error)
                .containsExactly(org.assertj.core.groups.Tuple.tuple(5, "http-503"),
                        org.assertj.core.groups.Tuple.tuple(2, "http-503"));
    }

    @Test
    void anInterruptedWaitEndsTheDelivery() {
        Scripted slack = new Scripted("team", "slack", Duration.ZERO, new Inbox.Attempt.Retry("http-503", null));
        InboxNotifier notifier = new InboxNotifier(Map.of("team", slack), List.of(), Runnable::run, this.links,
                this::meter, this.clock, pause -> {
                    throw new IllegalStateException("interrupted");
                }, this.retries, this.lowest);

        notifier.opened(notice(List.of("team")));

        assertThat(this.links.deliveries(HASH).getFirst().error()).isEqualTo("interrupted");
    }

    @Test
    void eachInboxIsPacedToItsServicesRate() {
        Scripted teams = new Scripted("team", "teams", Duration.ofSeconds(12));
        InboxNotifier notifier = notifier(Map.of("team", teams), List.of());

        notifier.opened(notice(List.of("team")));
        notifier.opened(notice(List.of("team")));
        this.clock.advance(Duration.ofMinutes(1));
        notifier.opened(notice(List.of("team")));

        assertThat(teams.sent).hasSize(3);
        assertThat(this.sleeps).containsExactly(Duration.ofSeconds(12));
    }

    @Test
    void aNoticeGoesToTheDefaultsWhenItNamesNoneAndOnlyToInboxesThatHearIt() {
        Scripted team = new Scripted("team", "slack", Duration.ZERO);
        Scripted audit = new Scripted("audit", "webhook", Duration.ZERO);
        audit.events = Set.of("opened", "decided");
        InboxNotifier notifier = notifier(Map.of("team", team, "audit", audit), List.of("team", "audit", "gone"));

        notifier.opened(notice(List.of()));
        notifier.decided(new HumanNotice(new WorkId("REQ-1"), "request-1", "review", "design.components",
                "design.components#1", "always", "Review", NOW.plusSeconds(60).toEpochMilli(), HumanLinks.work(HASH),
                "", "approve", List.of()));

        assertThat(team.sent).hasSize(1);
        assertThat(audit.sent).hasSize(2);
        assertThat(this.links.deliveries(HASH)).extracting(HumanDelivery::event).containsExactly("opened", "opened",
                "decided");
    }

    @Test
    void aSendTheExecutorTurnsAwayIsRecordedAsFailed() {
        Scripted slack = new Scripted("team", "slack", Duration.ZERO);
        InboxNotifier notifier = new InboxNotifier(Map.of("team", slack), List.of(), command -> {
            throw new RejectedExecutionException("closed");
        }, this.links, this::meter, this.clock, this.sleeps::add, this.retries, this.lowest);

        notifier.opened(notice(List.of("team")));

        assertThat(slack.sent).isEmpty();
        assertThat(this.links.deliveries(HASH)).singleElement().satisfies(delivery -> {
            assertThat(delivery.outcome()).isEqualTo("failed");
            assertThat(delivery.attempts()).isZero();
            assertThat(delivery.error()).isEqualTo("rejected");
        });
    }

    @Test
    void aResultThatCannotBeRecordedIsStillMetered() {
        Scripted slack = new Scripted("team", "slack", Duration.ZERO);
        HumanNotice unindexed = new HumanNotice(new WorkId("REQ-1"), "request-1", "review", "design.components",
                "design.components#1", "always", "Review", NOW.plusSeconds(60).toEpochMilli(),
                new WorkId("not-a-link-work"), "https://hitl.example.test/r#t", "", List.of("team"));
        HumanLinks broken = new HumanLinks(new InMemoryMemoryStore(this.clock) {
            @Override
            public long head(WorkId work) {
                throw new IllegalStateException("store down");
            }
        }, this.codec);

        new InboxNotifier(Map.of("team", slack), List.of(), Runnable::run, broken, this::meter, this.clock,
                this.sleeps::add, this.retries, this.lowest).opened(unindexed);

        assertThat(this.meter).containsExactly("slack delivered none");
    }

    @Test
    void theStatusTopicIsFoundAmongTheNamedOrDefaultInboxes() {
        Map<String, Inbox> inboxes = Map.of("topic", new StatusTopicInbox("topic"), "team",
                new Scripted("team", "slack", Duration.ZERO));

        assertThat(notifier(inboxes, List.of("topic")).onStatusTopic(List.of())).isTrue();
        assertThat(notifier(inboxes, List.of("topic")).onStatusTopic(List.of("team"))).isFalse();
        assertThat(notifier(inboxes, List.of()).onStatusTopic(List.of("team", "topic"))).isTrue();
        assertThat(new StatusTopicInbox("topic").send(notice(List.of()), "d")).isInstanceOf(Inbox.Attempt.Sent.class);
        assertThat(new StatusTopicInbox("topic").hears("decided")).isFalse();
        assertThat(new StatusTopicInbox("topic").type()).isEqualTo("status-topic");
        assertThat(new StatusTopicInbox("topic").name()).isEqualTo("topic");
    }

    @Test
    void eachInboxANoticeReachesIsARecipientOfItsOwnLinkAndAnUnknownNameIsNone() {
        Map<String, Inbox> inboxes = Map.of("topic", new StatusTopicInbox("topic"), "team",
                new Scripted("team", "slack", Duration.ZERO));

        assertThat(notifier(inboxes, List.of("team", "gone", "topic")).recipients(List.of()))
                .containsExactly("team", "topic");
        assertThat(notifier(inboxes, List.of("team")).recipients(List.of("topic", "topic", "gone")))
                .containsExactly("topic");
        assertThat(notifier(inboxes, List.of()).recipients(List.of())).isEmpty();
    }

    @Test
    void closingStopsTheNotifiersOwnExecutorOnly() throws Exception {
        ExecutorService own = Executors.newVirtualThreadPerTaskExecutor();
        new InboxNotifier(Map.of(), List.of(), own, this.links, this::meter, this.clock, this.sleeps::add,
                this.retries, this.lowest).close();
        notifier(Map.of(), List.of()).close();

        assertThat(own.isShutdown()).isTrue();
    }

    @Test
    void theBackoffDoublesUpToTheLongestWaitWithJitter() {
        RandomGenerator highest = new RandomGenerator() {
            @Override
            public long nextLong() {
                return 0;
            }

            @Override
            public long nextLong(long bound) {
                return bound - 1;
            }
        };

        assertThat(this.retries.backoff(1, this.lowest)).isEqualTo(Duration.ofSeconds(1));
        assertThat(this.retries.backoff(1, highest)).isEqualTo(Duration.ofSeconds(2));
        assertThat(this.retries.backoff(3, this.lowest)).isEqualTo(Duration.ofSeconds(4));
        assertThat(this.retries.backoff(40, highest)).isEqualTo(Duration.ofMinutes(2));
        assertThat(InboxNotifier.Retries.DEFAULT.attempts()).isEqualTo(12);
        assertThatIllegalArgumentException().isThrownBy(() -> new InboxNotifier.Retries(Duration.ZERO, Duration.ZERO,
                0, Duration.ZERO)).withMessage("A notice is attempted at least once");
    }

    @Test
    void aMemoryInboxKeepsEveryNoticeAndTheNewestLinkPerWork() {
        MemoryInbox.Deliveries deliveries = new MemoryInbox.Deliveries();
        MemoryInbox memoryInbox = new MemoryInbox("local", Set.of("opened", "decided"), deliveries);

        memoryInbox.send(notice(List.of()), "d1");
        memoryInbox.send(new HumanNotice(new WorkId("REQ-1"), "request-1", "review", "design.components",
                "design.components#1", "always", "Review", NOW.plusSeconds(60).toEpochMilli(), HumanLinks.work(HASH),
                "", "approve", List.of()), "d2");

        assertThat(memoryInbox.type()).isEqualTo("memory");
        assertThat(memoryInbox.name()).isEqualTo("local");
        assertThat(memoryInbox.interval()).isEqualTo(java.time.Duration.ZERO);
        assertThat(memoryInbox.hears("decided")).isTrue();
        assertThat(deliveries.all()).hasSize(2).allMatch(delivered -> delivered.inbox().equals("local"));
        assertThat(deliveries.link(new WorkId("REQ-1"))).contains("https://hitl.example.test/r#token-1");
        assertThat(deliveries.link(new WorkId("REQ-2"))).isEmpty();
        deliveries.clear();
        assertThat(deliveries.all()).isEmpty();
    }

    private InboxNotifier notifier(Map<String, Inbox> inboxes, List<String> defaults) {
        return new InboxNotifier(inboxes, defaults, Runnable::run, this.links, this::meter, this.clock, pause -> {
            this.sleeps.add(pause);
            this.clock.advance(pause);
        }, this.retries, this.lowest);
    }

    private void meter(String type, String outcome, String error) {
        this.meter.add(type + " " + outcome + " " + error);
    }

    private static Inbox.Attempt[] retries(int count) {
        Inbox.Attempt[] attempts = new Inbox.Attempt[count];
        java.util.Arrays.fill(attempts, new Inbox.Attempt.Retry("http-503", null));
        return attempts;
    }

    private static HumanNotice notice(List<String> inboxes) {
        return new HumanNotice(new WorkId("REQ-1"), "request-1", "review", "design.components", "design.components#1",
                "always", "Review", NOW.plus(Duration.ofHours(72)).toEpochMilli(), HumanLinks.work(HASH),
                "https://hitl.example.test/r#token-1", "", inboxes);
    }

    /** Answers each send from a script, and sent once the script runs out. */
    private static final class Scripted implements Inbox {

        private final String name;

        private final String type;

        private final Duration interval;

        private final Deque<Inbox.Attempt> script = new ArrayDeque<>();

        private final List<String> sent = new ArrayList<>();

        private int throwsLeft;

        private Set<String> events = Set.of("opened");

        Scripted(String name, String type, Duration interval, Inbox.Attempt... attempts) {
            this.name = name;
            this.type = type;
            this.interval = interval;
            this.script.addAll(List.of(attempts));
        }

        Scripted throwsFirst() {
            this.throwsLeft = 1;
            return this;
        }

        @Override
        public String name() {
            return this.name;
        }

        @Override
        public String type() {
            return this.type;
        }

        @Override
        public boolean hears(String event) {
            return this.events.contains(event);
        }

        @Override
        public Duration interval() {
            return this.interval;
        }

        @Override
        public Attempt send(HumanNotice notice, String delivery) {
            this.sent.add(delivery.length() == 36 ? "delivery-id" : delivery);
            if (this.throwsLeft > 0) {
                this.throwsLeft--;
                throw new IllegalStateException("inbox broke");
            }
            return this.script.isEmpty() ? new Attempt.Sent() : this.script.poll();
        }
    }
}
