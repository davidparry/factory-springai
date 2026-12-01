package com.davidparry.factory.adapter.llm;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Objects;

import com.davidparry.factory.domain.agent.AgentId;

/**
 * The {@link TokenLedger} kept in this process, used when {@code factory.spend.backend} is
 * {@code memory}, the default. It keeps every spend of the last month, per model and per agent on
 * each model, so the rolling minute, day and month can be summed exactly. A spend of no tokens and
 * no cost is not kept. Spends are expected in time order, as one clock records them.
 */
public final class InMemoryTokenLedger implements TokenLedger {

    static final Duration KEPT = SpendWindow.MONTH.length();

    private record Entry(Instant at, long tokens, long costMicros) {
    }

    private record AgentOnModel(AgentId agent, String model) {
    }

    private final Map<String, Deque<Entry>> byModel = new HashMap<>();

    private final Map<AgentOnModel, Deque<Entry>> byAgent = new HashMap<>();

    @Override
    public synchronized void record(AgentId agent, String model, long tokens, long costMicros, Instant at) {
        Objects.requireNonNull(agent, "agent");
        if (tokens <= 0 && costMicros <= 0) {
            return;
        }
        Entry spend = new Entry(at, Math.max(0, tokens), Math.max(0, costMicros));
        keep(this.byModel.computeIfAbsent(model, key -> new ArrayDeque<>()), spend);
        keep(this.byAgent.computeIfAbsent(new AgentOnModel(agent, model), key -> new ArrayDeque<>()), spend);
    }

    @Override
    public synchronized Spend spentSince(String model, Instant since) {
        return sum(this.byModel.get(model), since);
    }

    @Override
    public synchronized Spend spentSince(AgentId agent, String model, Instant since) {
        return sum(this.byAgent.get(new AgentOnModel(agent, model)), since);
    }

    /** How many spends of {@code model} are kept, for every agent together. */
    public synchronized int kept(String model) {
        return count(this.byModel.get(model));
    }

    /** How many spends of {@code agent} on {@code model} are kept. */
    public synchronized int kept(AgentId agent, String model) {
        return count(this.byAgent.get(new AgentOnModel(agent, model)));
    }

    private static int count(Deque<Entry> spends) {
        return spends == null ? 0 : spends.size();
    }

    private static void keep(Deque<Entry> spends, Entry spend) {
        spends.addLast(spend);
        Instant horizon = spend.at().minus(KEPT);
        while (!spends.isEmpty() && spends.peekFirst().at().isBefore(horizon)) {
            spends.removeFirst();
        }
    }

    private static Spend sum(Deque<Entry> spends, Instant since) {
        if (spends == null) {
            return new Spend(0, 0);
        }
        long tokens = 0;
        long costMicros = 0;
        for (Iterator<Entry> newestFirst = spends.descendingIterator(); newestFirst.hasNext();) {
            Entry spend = newestFirst.next();
            if (spend.at().isBefore(since)) {
                break;
            }
            tokens += spend.tokens();
            costMicros += spend.costMicros();
        }
        return new Spend(tokens, costMicros);
    }
}
