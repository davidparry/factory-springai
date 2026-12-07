package com.davidparry.factory.domain.run;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import com.davidparry.factory.domain.memory.MemoryConflictException;
import com.davidparry.factory.domain.memory.MemoryEntry;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.MemoryStore;
import com.davidparry.factory.domain.memory.NewEntry;
import com.davidparry.factory.domain.memory.Producer;
import com.davidparry.factory.domain.memory.WorkId;

/**
 * The requirements sessions on this server. {@link MemoryStore} cannot list works, so the directory
 * is a board of its own, {@link #WORK}: one {@link MemoryId#SESSIONS} entry per work, the work id
 * and the poster's client id when one was bound. A server session id names one session. A client
 * id names every session bound to it, so a reused name returns more than one. Each write passes
 * the head it read and is tried again on a {@link MemoryConflictException}.
 */
public final class SessionIndex {

    /** The work the directory is kept on. It is not a run. */
    public static final WorkId WORK = new WorkId("factory-sessions");

    static final Producer PRODUCER = Producer.source("session-index");

    static final int TRIES = 5;

    private final MemoryStore memory;

    public SessionIndex(MemoryStore memory) {
        this.memory = Objects.requireNonNull(memory, "memory");
    }

    /** Whether {@code work} is the directory rather than a run. */
    public static boolean reserved(WorkId work) {
        return WORK.equals(Objects.requireNonNull(work, "work"));
    }

    /** Every session, oldest first. A session with no client id has a null one. */
    public List<SessionRef> list() {
        return rows().stream().map(Row::ref).toList();
    }

    /**
     * The one session {@code id} names. A server session id names its session. A client id names its
     * session only when exactly one session is bound to it. When more than one session shares that
     * client id, this is empty and {@link #matching(String)} returns every one.
     */
    public Optional<SessionRef> find(String id) {
        List<SessionRef> matches = matching(id);
        return matches.size() == 1 ? Optional.of(matches.get(0)) : Optional.empty();
    }

    /**
     * Every session {@code id} names. A server session id is unique, so it names that one session
     * even when another session uses the same string as its client id. A client id names every
     * session bound to it.
     */
    public List<SessionRef> matching(String id) {
        Objects.requireNonNull(id, "id");
        List<SessionRef> sessions = list();
        List<SessionRef> byServer = new ArrayList<>();
        List<SessionRef> byClient = new ArrayList<>();
        for (SessionRef session : sessions) {
            if (session.serverSessionId().equals(id)) {
                byServer.add(session);
            }
            else if (id.equals(session.clientId())) {
                byClient.add(session);
            }
        }
        return byServer.isEmpty() ? List.copyOf(byClient) : List.copyOf(byServer);
    }

    /** Records {@code work} with no client id. A work already recorded is left as it is. */
    public void record(WorkId work) {
        refuseReserved(work);
        write(work, null);
    }

    /**
     * Binds {@code clientId} to {@code work}, recording the work when it was not. The same pair
     * again changes nothing. The same client id may name more than one work. A work already bound
     * to another client id, or an id that is the other kind of id on a different session, is
     * refused and nothing is written.
     */
    public void bind(String clientId, WorkId work) {
        refuseReserved(work);
        if (clientId == null || clientId.isBlank()) {
            throw new IllegalArgumentException("A client id is required");
        }
        write(work, clientId.strip());
    }

    private static void refuseReserved(WorkId work) {
        Objects.requireNonNull(work, "work");
        if (reserved(work)) {
            throw new IllegalArgumentException("The work id factory-sessions is reserved");
        }
    }

    private void write(WorkId work, String client) {
        MemoryConflictException last = null;
        for (int tries = 0; tries < TRIES; tries++) {
            long head = this.memory.head(WORK);
            List<Row> rows = rows();
            Row byWork = null;
            for (Row row : rows) {
                SessionRef ref = row.ref();
                if (ref.serverSessionId().equals(work.value())) {
                    byWork = row;
                }
                if (client != null && !ref.serverSessionId().equals(work.value())
                        && ref.serverSessionId().equals(client)) {
                    throw new IllegalArgumentException("Client id " + client + " is already a server session id");
                }
                if (ref.clientId() != null && ref.clientId().equals(work.value())
                        && !ref.serverSessionId().equals(work.value())) {
                    throw new IllegalArgumentException(
                            "Server session id " + work.value() + " is already a client id");
                }
            }
            if (byWork != null && client != null && byWork.ref().clientId() != null
                    && !byWork.ref().clientId().equals(client)) {
                throw new IllegalArgumentException(
                        "Session " + work.value() + " is bound to client id " + byWork.ref().clientId());
            }
            try {
                if (byWork == null) {
                    this.memory.append(WORK, head, PRODUCER, List.of(entry(work.value(), client)));
                }
                else if (client == null || client.equals(byWork.ref().clientId())) {
                    return;
                }
                else {
                    this.memory.hide(WORK, head, byWork.sequence());
                    this.memory.append(WORK, this.memory.head(WORK), PRODUCER, List.of(entry(work.value(), client)));
                }
                return;
            }
            catch (MemoryConflictException conflict) {
                last = conflict;
            }
        }
        throw last;
    }

    private List<Row> rows() {
        List<Row> rows = new ArrayList<>();
        for (MemoryEntry entry : this.memory.visible(WORK, MemoryId.SESSIONS)) {
            rows.add(new Row(entry.sequence(), parse(entry.payload())));
        }
        return rows;
    }

    /** The payload of one directory entry, so a test can write the same bytes the index does. */
    static NewEntry entry(String work, String clientId) {
        String client = clientId == null ? "" : clientId;
        return new NewEntry(MemoryId.SESSIONS, "String", work.length() + " " + client.length() + " " + work + client);
    }

    private static SessionRef parse(String payload) {
        int workMark = payload.indexOf(' ');
        int clientMark = payload.indexOf(' ', workMark + 1);
        int workLength = Integer.parseInt(payload.substring(0, workMark));
        int clientLength = Integer.parseInt(payload.substring(workMark + 1, clientMark));
        int body = clientMark + 1;
        String work = payload.substring(body, body + workLength);
        String client = payload.substring(body + workLength, body + workLength + clientLength);
        return new SessionRef(work, client.isEmpty() ? null : client);
    }

    private record Row(long sequence, SessionRef ref) {
    }

    /** One requirements session. {@code clientId} is null until a poster binds one. */
    public record SessionRef(String serverSessionId, String clientId) {
    }
}
