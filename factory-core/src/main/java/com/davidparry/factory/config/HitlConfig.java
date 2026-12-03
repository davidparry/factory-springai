package com.davidparry.factory.config;

import java.time.Clock;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.random.RandomGenerator;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.SmartLifecycle;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Lazy;
import org.springframework.mail.javamail.JavaMailSender;

import com.embabel.agent.core.AgentPlatform;
import com.embabel.agent.core.AgentProcessRepository;

import com.davidparry.factory.adapter.human.AnswerReader;
import com.davidparry.factory.adapter.human.HumanLinks;
import com.davidparry.factory.adapter.human.Inbox;
import com.davidparry.factory.adapter.human.InboxNotifier;
import com.davidparry.factory.adapter.human.Inboxes;
import com.davidparry.factory.adapter.human.MemoryInbox;
import com.davidparry.factory.adapter.human.NoticeListener;
import com.davidparry.factory.adapter.human.SecureRequestTokens;
import com.davidparry.factory.adapter.memory.SnapshotIndex;
import com.davidparry.factory.adapter.pass.HumanDesk;
import com.davidparry.factory.adapter.pass.HumanRequests;
import com.davidparry.factory.adapter.pass.PassListener;
import com.davidparry.factory.adapter.pass.RunLocks;
import com.davidparry.factory.adapter.pass.WaitSweeper;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.AskRule;
import com.davidparry.factory.domain.agent.HumanRulebook;
import com.davidparry.factory.domain.agent.HumanRules;
import com.davidparry.factory.domain.agent.Sleeper;
import com.davidparry.factory.domain.run.HumanNotifier;
import com.davidparry.factory.domain.run.RequestTokens;
import com.davidparry.factory.domain.run.Runs;
import com.davidparry.factory.domain.run.SecretSource;

/**
 * A person in the loop: the inboxes a request's link is sent to, the desk a person's answer is
 * recorded at, which answers the run's Embabel wait, and the sweep that expires a wait nobody
 * answered. Startup fails when a rule names an inbox {@code factory.hitl.inboxes} does not have, or
 * reaches nobody, or when an inbox's settings are refused.
 */
@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(HitlProperties.class)
public class HitlConfig {

    private static final Logger log = LoggerFactory.getLogger(HitlConfig.class);

    @Bean
    RequestTokens requestTokens() {
        return new SecureRequestTokens();
    }

    @Bean
    MemoryInbox.Deliveries memoryInboxDeliveries() {
        return new MemoryInbox.Deliveries();
    }

    /**
     * Sends notices on virtual threads of its own, not on an {@code Executor} bean, which would turn
     * off Boot's {@code applicationTaskExecutor}. Closing it interrupts the sends still waiting to
     * retry.
     */
    @Bean
    InboxNotifier humanNotifier(HitlProperties properties, HumanRulebook rules, SecretSource secrets,
            ObjectProvider<JavaMailSender> mail, HumanLinks links, Clock clock, Sleeper sleeper,
            MemoryInbox.Deliveries deliveries, ObjectProvider<NoticeListener> listeners) {
        Inboxes.secure("factory.hitl.link-base", properties.linkBase());
        Map<String, Inbox> inboxes = Inboxes.build(properties.inboxes(), secrets, mail.getIfAvailable(),
                Inboxes.client(), clock, deliveries);
        check(properties, rules, inboxes);
        return new InboxNotifier(inboxes, properties.defaultInboxes(), Executors.newVirtualThreadPerTaskExecutor(),
                links, listeners.getIfAvailable(NoticeListener::none), clock, sleeper,
                InboxNotifier.Retries.DEFAULT, RandomGenerator.getDefault());
    }

    /** The platform is resolved on first use: the desk is one of the event listeners the platform is built with. */
    @Bean
    HumanDesk humanDesk(@Lazy AgentPlatform platform, AgentProcessRepository processes, RequestTokens tokens,
            HumanLinks links, HumanRequests requests, HumanNotifier notifier, ObjectProvider<PassListener> listeners,
            RunLocks locks, Clock clock, HitlProperties properties) {
        return new HumanDesk(platform, processes, tokens, links, requests, notifier,
                listeners.getIfAvailable(PassListener::none), locks, clock, properties.linkBase());
    }

    @Bean
    AnswerReader answerReader() {
        return new AnswerReader();
    }

    @Bean
    WaitSweeper waitSweeper(SnapshotIndex index, AgentPlatform platform, HumanDesk desk, Runs runs) {
        return new WaitSweeper(index, platform, desk, runs, Executors.newVirtualThreadPerTaskExecutor());
    }

    /** Runs the sweep every {@code factory.hitl.sweep-every}, on a daemon thread of its own. */
    @Bean
    SmartLifecycle waitSweeps(WaitSweeper sweeper, HitlProperties properties) {
        return new Sweeps(sweeper, properties.sweepEvery());
    }

    /** Every inbox a rule or the defaults name exists, and every rule reaches someone. */
    static void check(HitlProperties properties, HumanRulebook rules, Map<String, Inbox> inboxes) {
        List<String> problems = new ArrayList<>();
        properties.defaultInboxes().stream().filter(name -> !inboxes.containsKey(name))
                .forEach(name -> problems.add("factory.hitl.default-inboxes names " + name
                        + ", which factory.hitl.inboxes does not have"));
        for (Map.Entry<AgentId, HumanRules> pack : rules.all().entrySet()) {
            for (AskRule rule : pack.getValue().ask()) {
                List<String> names = pack.getValue().inboxesFor(rule);
                String where = "Agent pack '" + pack.getKey() + "' human.ask[" + rule.position() + "]";
                if (names.isEmpty() && properties.defaultInboxes().isEmpty()) {
                    problems.add(where + " reaches nobody; give it or its pack a notify list, or set"
                            + " factory.hitl.default-inboxes");
                }
                names.stream().filter(name -> !inboxes.containsKey(name)).forEach(name -> problems.add(where
                        + " names inbox " + name + ", which factory.hitl.inboxes does not have"));
            }
        }
        if (!problems.isEmpty()) {
            throw new IllegalStateException(String.join("; ", problems));
        }
    }

    /** The sweep's schedule, stopped with the context. */
    static final class Sweeps implements SmartLifecycle {

        private final WaitSweeper sweeper;

        private final Duration every;

        private ScheduledExecutorService scheduler;

        Sweeps(WaitSweeper sweeper, Duration every) {
            this.sweeper = sweeper;
            this.every = every;
        }

        @Override
        public synchronized void start() {
            this.scheduler = Executors.newSingleThreadScheduledExecutor(Thread.ofPlatform().daemon().name("hitl-sweep").factory());
            this.scheduler.scheduleWithFixedDelay(this::sweep, this.every.toMillis(), this.every.toMillis(),
                    TimeUnit.MILLISECONDS);
        }

        @Override
        public synchronized void stop() {
            if (this.scheduler != null) {
                this.scheduler.shutdownNow();
                this.scheduler = null;
            }
        }

        @Override
        public synchronized boolean isRunning() {
            return this.scheduler != null;
        }

        void sweep() {
            try {
                int expired = this.sweeper.sweep();
                if (expired > 0) {
                    log.info("Expired {} unanswered requests and resumed their runs", expired);
                }
            }
            catch (RuntimeException ex) {
                log.warn("The sweep of unanswered requests failed: {}", ex.toString());
            }
        }
    }
}
