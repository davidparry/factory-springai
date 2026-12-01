package com.davidparry.factory.config;

import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.random.RandomGenerator;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.mail.javamail.JavaMailSender;

import com.davidparry.factory.adapter.agent.ClasspathAgentPackLoader;
import com.davidparry.factory.adapter.human.AnswerReader;
import com.davidparry.factory.adapter.human.Inbox;
import com.davidparry.factory.adapter.human.InboxNotifier;
import com.davidparry.factory.adapter.human.Inboxes;
import com.davidparry.factory.adapter.human.MemoryInbox;
import com.davidparry.factory.adapter.human.NoticeListener;
import com.davidparry.factory.adapter.human.SecureRequestTokens;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.AskRule;
import com.davidparry.factory.domain.agent.HumanRulebook;
import com.davidparry.factory.domain.agent.HumanRules;
import com.davidparry.factory.domain.agent.Sleeper;
import com.davidparry.factory.domain.memory.MemoryCodec;
import com.davidparry.factory.domain.memory.MemoryStore;
import com.davidparry.factory.domain.run.HumanDesk;
import com.davidparry.factory.domain.run.HumanGate;
import com.davidparry.factory.domain.run.HumanLinks;
import com.davidparry.factory.domain.run.HumanNotifier;
import com.davidparry.factory.domain.run.RequestTokens;
import com.davidparry.factory.domain.run.RunObserver;
import com.davidparry.factory.domain.run.SecretSource;

/**
 * A person in the loop: the rules each pack's {@code human} block holds, the gate the coordinator
 * stops at, the inboxes a request's link is sent to, and the desk a person's answer is recorded at.
 * Startup fails when a rule names an inbox {@code factory.hitl.inboxes} does not have, or reaches
 * nobody, or when an inbox's settings are refused.
 */
@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(HitlProperties.class)
public class HitlConfig {

    @Bean
    HumanRulebook humanRulebook(ClasspathAgentPackLoader packs) {
        return HumanRulebook.of(packs.load());
    }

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
            ObjectProvider<JavaMailSender> mail, MemoryStore memory, MemoryCodec codec, Clock clock, Sleeper sleeper,
            MemoryInbox.Deliveries deliveries, ObjectProvider<NoticeListener> listeners) {
        Inboxes.secure("factory.hitl.link-base", properties.linkBase());
        Map<String, Inbox> inboxes = Inboxes.build(properties.inboxes(), secrets, mail.getIfAvailable(),
                Inboxes.client(), clock, deliveries);
        check(properties, rules, inboxes);
        return new InboxNotifier(inboxes, properties.defaultInboxes(), Executors.newVirtualThreadPerTaskExecutor(),
                new HumanLinks(memory, codec), listeners.getIfAvailable(NoticeListener::none), clock, sleeper,
                InboxNotifier.Retries.DEFAULT, RandomGenerator.getDefault());
    }

    @Bean
    HumanGate humanGate(HumanRulebook rules, RequestTokens tokens, MemoryStore memory, MemoryCodec codec,
            HumanNotifier notifier, Clock clock, HitlProperties properties) {
        return new HumanGate(rules, tokens, new HumanLinks(memory, codec), notifier, clock, properties.linkBase());
    }

    @Bean
    HumanDesk humanDesk(MemoryStore memory, MemoryCodec codec, RequestTokens tokens, HumanNotifier notifier,
            ObjectProvider<RunObserver> observers, Clock clock, HitlProperties properties) {
        return new HumanDesk(memory, codec, tokens, notifier, RunObserver.all(observers.orderedStream().toList()),
                clock, properties.linkBase());
    }

    @Bean
    AnswerReader answerReader() {
        return new AnswerReader();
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
}
