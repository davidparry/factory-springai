package com.davidparry.factory.adapter.messages;

import java.util.ArrayList;
import java.util.List;

import com.davidparry.factory.domain.run.RunNotice;
import com.davidparry.factory.domain.run.StatusNotice;

/**
 * The local {@link RunNotice}: each status notice is kept in this process, in the order published,
 * and {@link #published()} returns them all; nothing outside the process hears of them.
 */
public final class InMemoryRunNotice implements RunNotice {

    private final List<StatusNotice> published = new ArrayList<>();

    @Override
    public synchronized void publish(StatusNotice notice) {
        this.published.add(notice);
    }

    public synchronized List<StatusNotice> published() {
        return List.copyOf(this.published);
    }
}
