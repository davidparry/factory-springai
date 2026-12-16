package com.davidparry.factory.adapter.human;

import java.time.Clock;
import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.Executor;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.RejectedExecutionException;
import java.util.random.RandomGenerator;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.davidparry.factory.domain.agent.Sleeper;
import com.davidparry.factory.domain.run.HumanDelivery;
import com.davidparry.factory.domain.run.HumanLinks;
import com.davidparry.factory.domain.run.HumanNotice;
import com.davidparry.factory.domain.run.HumanNotifier;

/**
 * Sends each notice to the inboxes its request names, or to {@code factory.hitl.default-inboxes}
 * when it names none, off the pass's thread, so sending never slows or fails a run. An inbox hears
 * only the events it is configured for, {@code opened} unless it says otherwise.
 *
 * <p>Each inbox is paced to its service's rate. An attempt worth repeating is retried with
 * exponential backoff and jitter, or after the {@code Retry-After} the service sent, until it is
 * sent, refused for good, or fifteen minutes have passed or the request has expired. Each result is
 * appended to the link's index work, not the run's board, so a slow send never conflicts with a
 * running pass. Logs name the inbox, never its address or the link.
 */
public final class InboxNotifier implements HumanNotifier, AutoCloseable {

    private static final Logger LOG = LoggerFactory.getLogger(InboxNotifier.class);

    private final Map<String, Inbox> inboxes;

    private final List<String> defaults;

    private final Executor executor;

    private final HumanLinks links;

    private final NoticeListener listener;

    private final Clock clock;

    private final Sleeper sleeper;

    private final Retries retries;

    private final RandomGenerator random;

    private final Map<String, Long> nextSend = new HashMap<>();

    public InboxNotifier(Map<String, Inbox> inboxes, List<String> defaults, Executor executor, HumanLinks links,
            NoticeListener listener, Clock clock, Sleeper sleeper, Retries retries, RandomGenerator random) {
        this.inboxes = Map.copyOf(inboxes);
        this.defaults = List.copyOf(defaults);
        this.executor = Objects.requireNonNull(executor, "executor");
        this.links = Objects.requireNonNull(links, "links");
        this.listener = Objects.requireNonNull(listener, "listener");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.sleeper = Objects.requireNonNull(sleeper, "sleeper");
        this.retries = Objects.requireNonNull(retries, "retries");
        this.random = Objects.requireNonNull(random, "random");
    }

    @Override
    public void opened(HumanNotice notice) {
        LOG.info("Human request opened: work={}, request={}, kind={}, rule={}, agent={}, step={}", notice.work(),
                notice.request(), notice.kind(), notice.rule(), notice.agent(), notice.step());
        deliver(notice);
    }

    @Override
    public void decided(HumanNotice notice) {
        LOG.info("Human decision recorded: work={}, request={}, kind={}, rule={}, outcome={}", notice.work(),
                notice.request(), notice.kind(), notice.rule(), notice.outcome());
        deliver(notice);
    }

    @Override
    public boolean onStatusTopic(List<String> names) {
        return resolve(names).stream().anyMatch(inbox -> inbox instanceof StatusTopicInbox);
    }

    @Override
    public List<String> recipients(List<String> names) {
        return resolve(names).stream().map(Inbox::name).distinct().toList();
    }

    /** Interrupts the sends still waiting to retry, when the executor is this notifier's own. */
    @Override
    public void close() {
        if (this.executor instanceof ExecutorService own) {
            own.shutdownNow();
        }
    }

    /** The inboxes {@code names} picks, or the defaults when it is empty. */
    List<Inbox> resolve(List<String> names) {
        return (names.isEmpty() ? this.defaults : names).stream().map(this.inboxes::get).filter(Objects::nonNull)
                .toList();
    }

    private void deliver(HumanNotice notice) {
        for (Inbox inbox : resolve(notice.inboxes())) {
            if (!inbox.hears(notice.event())) {
                continue;
            }
            String delivery = UUID.randomUUID().toString();
            try {
                this.executor.execute(() -> send(inbox, notice, delivery));
            }
            catch (RejectedExecutionException ex) {
                record(inbox, notice, "failed", 0, "rejected");
            }
        }
    }

    private void send(Inbox inbox, HumanNotice notice, String delivery) {
        long stop = Math.min(this.clock.millis() + this.retries.giveUp().toMillis(), notice.expiresAtMillis());
        int attempts = 0;
        while (true) {
            pace(inbox);
            attempts++;
            Inbox.Attempt attempt;
            try {
                attempt = inbox.send(notice, delivery);
            }
            catch (RuntimeException ex) {
                attempt = new Inbox.Attempt.Retry("error", null);
            }
            switch (attempt) {
                case Inbox.Attempt.Sent sent -> {
                    record(inbox, notice, "delivered", attempts, "");
                    return;
                }
                case Inbox.Attempt.Permanent refused -> {
                    record(inbox, notice, "failed", attempts, refused.error());
                    return;
                }
                case Inbox.Attempt.Retry retry -> {
                    Duration wait = retry.after() != null ? retry.after() : this.retries.backoff(attempts, this.random);
                    if (attempts >= this.retries.attempts() || this.clock.millis() + wait.toMillis() >= stop) {
                        record(inbox, notice, "failed", attempts, retry.error());
                        return;
                    }
                    try {
                        this.sleeper.sleep(wait);
                    }
                    catch (RuntimeException interrupted) {
                        record(inbox, notice, "failed", attempts, "interrupted");
                        return;
                    }
                }
            }
        }
    }

    /** Waits for the inbox's next free slot, and takes it. */
    private void pace(Inbox inbox) {
        long interval = inbox.interval().toMillis();
        if (interval <= 0) {
            return;
        }
        long wait;
        synchronized (this.nextSend) {
            long now = this.clock.millis();
            long at = Math.max(now, this.nextSend.getOrDefault(inbox.name(), 0L));
            this.nextSend.put(inbox.name(), at + interval);
            wait = at - now;
        }
        if (wait > 0) {
            this.sleeper.sleep(Duration.ofMillis(wait));
        }
    }

    private void record(Inbox inbox, HumanNotice notice, String outcome, int attempts, String error) {
        try {
            this.links.delivered(notice.linkWork(), new HumanDelivery(inbox.name(), inbox.type(), notice.event(),
                    outcome, attempts, error, this.clock.millis()));
        }
        catch (RuntimeException ex) {
            LOG.warn("Human notice result not recorded: work={}, request={}, inbox={}", notice.work(),
                    notice.request(), inbox.name());
        }
        this.listener.notice(inbox.type(), outcome, error.isEmpty() ? "none" : error);
        if ("delivered".equals(outcome)) {
            LOG.info("Human notice delivered: work={}, request={}, inbox={}, event={}, attempts={}", notice.work(),
                    notice.request(), inbox.name(), notice.event(), attempts);
        }
        else {
            LOG.warn("Human notice failed: work={}, request={}, inbox={}, event={}, attempts={}, error={}",
                    notice.work(), notice.request(), inbox.name(), notice.event(), attempts, error);
        }
    }

    /**
     * How a notice is retried: the first wait, doubled each time up to {@code longest}, each with
     * jitter, for at most {@code attempts} attempts and {@code giveUp} in all.
     */
    public record Retries(Duration first, Duration longest, int attempts, Duration giveUp) {

        public static final Retries DEFAULT = new Retries(Duration.ofSeconds(2), Duration.ofMinutes(2), 12,
                Duration.ofMinutes(15));

        public Retries {
            Objects.requireNonNull(first, "first");
            Objects.requireNonNull(longest, "longest");
            Objects.requireNonNull(giveUp, "giveUp");
            if (attempts < 1) {
                throw new IllegalArgumentException("A notice is attempted at least once");
            }
        }

        /** The wait after attempt {@code attempt}: half to all of the doubled wait. */
        Duration backoff(int attempt, RandomGenerator random) {
            long doubled = this.first.toMillis() << Math.min(attempt - 1, 20);
            long capped = Math.min(Math.max(doubled, 0), this.longest.toMillis());
            return Duration.ofMillis(capped / 2 + random.nextLong(capped / 2 + 1));
        }
    }
}
