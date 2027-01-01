package com.davidparry.factory.domain.run;

import java.time.Clock;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Supplier;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.davidparry.factory.domain.memory.MemoryCodec;
import com.davidparry.factory.domain.memory.MemoryConflictException;
import com.davidparry.factory.domain.memory.MemoryStore;
import com.davidparry.factory.domain.memory.WorkId;

/**
 * Where a person's answer meets the board: finds the request a link's token opens, records the
 * person's decision once, and issues a request new links. Opening a request never writes, because
 * mail and chat scanners open links on their own.
 *
 * <p>A decision is appended at the head read before the request was checked, so two answers to one
 * request cannot both be recorded: the second finds the board moved, reads it again and sees the
 * first. An answer sent again with the same idempotency key and body gets the stored decision back.
 * Only the token's hash is looked up, and a token that opens nothing is answered exactly as a
 * malformed one. A decision records who it came through: the holder of the link, or the person the
 * admin page's token names.
 */
public final class HumanDesk {

    private static final Logger LOG = LoggerFactory.getLogger(HumanDesk.class);

    private final MemoryStore memory;

    private final MemoryCodec codec;

    private final RequestTokens tokens;

    private final HumanLinks links;

    private final ApprovalResumeJobs resumes;

    private final HumanNotifier notifier;

    private final RunObserver observer;

    private final Clock clock;

    private final String linkBase;

    public HumanDesk(MemoryStore memory, MemoryCodec codec, RequestTokens tokens, HumanNotifier notifier,
            RunObserver observer, Clock clock, String linkBase) {
        this.memory = Objects.requireNonNull(memory, "memory");
        this.codec = Objects.requireNonNull(codec, "codec");
        this.tokens = Objects.requireNonNull(tokens, "tokens");
        this.links = new HumanLinks(memory, codec);
        this.resumes = new ApprovalResumeJobs(memory, codec);
        this.notifier = Objects.requireNonNull(notifier, "notifier");
        this.observer = Objects.requireNonNull(observer, "observer");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.linkBase = Objects.requireNonNull(linkBase, "linkBase");
    }

    /** The request {@code token} opens, as the board has it now; empty when it opens none. */
    public Optional<Found> find(String token) {
        Optional<String> hash = this.tokens.hash(token);
        if (hash.isEmpty()) {
            return Optional.empty();
        }
        Optional<LinkTarget> target = this.links.target(hash.get());
        if (target.isEmpty()) {
            return Optional.empty();
        }
        WorkId work = new WorkId(target.get().work());
        long head = this.memory.head(work);
        RunBoard board = new RunBoard(this.memory, this.codec, work);
        Optional<HumanRequest> request = board.humanRequest(target.get().request());
        Optional<HumanLink> link = request.flatMap(found -> board.currentLinks(found.id()).stream()
                .filter(current -> current.hash().equals(hash.get())).findFirst());
        if (link.isEmpty()) {
            return Optional.empty();
        }
        Optional<HumanDecision> decision = board.decision(request.get().id());
        return Optional.of(new Found(work, request.get(), status(board, request.get(), decision), decision, head,
                link.get().holder()));
    }

    /**
     * Records a person's decision on the request {@code token} opens, if it is still open, as by the
     * link's holder. The answer has been checked against the request's schema already; its outcome
     * must be one the request offers.
     */
    public Decided decide(String token, Submission submission) {
        Objects.requireNonNull(submission, "submission");
        return settle(submission, () -> find(token), Found::holder);
    }

    /**
     * Records the same decision as {@link #decide}, for the request {@code requestId} on {@code work},
     * as by {@code person}. The admin workflow uses this so a person can answer where the run is
     * waiting, without issuing a new link. The note is what the step reads when it runs again.
     *
     * @param person the name the admin token the answer came with stands for
     */
    public Decided answer(WorkId work, String requestId, Submission submission, String person) {
        Objects.requireNonNull(work, "work");
        Objects.requireNonNull(requestId, "requestId");
        Objects.requireNonNull(submission, "submission");
        String by = HumanLink.person(named(person));
        return settle(submission, () -> open(work, requestId), found -> by);
    }

    private Optional<Found> open(WorkId work, String requestId) {
        long head = this.memory.head(work);
        RunBoard board = new RunBoard(this.memory, this.codec, work);
        Optional<HumanRequest> request = board.humanRequest(requestId);
        if (request.isEmpty()) {
            return Optional.empty();
        }
        Optional<HumanDecision> decision = board.decision(request.get().id());
        return Optional.of(new Found(work, request.get(), status(board, request.get(), decision), decision, head,
                ""));
    }

    private static String named(String person) {
        if (person == null || person.isBlank()) {
            throw new IllegalArgumentException("A person needs a name");
        }
        return person.strip();
    }

    private Decided settle(Submission submission, Supplier<Optional<Found>> locate, Function<Found, String> by) {
        for (int tries = 0; tries < RunBoard.APPEND_TRIES; tries++) {
            Optional<Found> opened = locate.get();
            if (opened.isEmpty()) {
                return new Decided.NotFound();
            }
            Found found = opened.get();
            if (found.decision().isPresent()) {
                HumanDecision earlier = found.decision().get();
                if (!earlier.idempotencyKey().equals(submission.idempotencyKey())) {
                    return new Decided.Answered(found);
                }
                return earlier.fingerprint().equals(submission.fingerprint()) ? new Decided.Replayed(found, earlier)
                        : new Decided.KeyReused(found);
            }
            if (found.status() == HumanRequestStatus.EXPIRED) {
                return new Decided.Expired(found);
            }
            if (found.status() == HumanRequestStatus.CLOSED) {
                return new Decided.Closed(found);
            }
            if (!found.request().outcomes().contains(submission.outcome())) {
                return new Decided.Refused(found, "outcome");
            }
            HumanDecision decision = new HumanDecision(found.request().id(), found.request().step(),
                    submission.outcome(), submission.note(), submission.answer(), this.clock.millis(),
                    submission.idempotencyKey(), submission.fingerprint(), by.apply(found));
            try {
                this.resumes.record(found.work(), found.head(), decision);
            }
            catch (MemoryConflictException moved) {
                continue;
            }
            report(found, decision);
            return new Decided.Recorded(found, decision);
        }
        return new Decided.Busy();
    }

    private void report(Found found, HumanDecision decision) {
        HumanRequest request = found.request();
        try {
            this.observer.humanDecided(request.kind(), decision.outcome(),
                    Duration.ofMillis(Math.max(0, decision.decidedAtMillis() - request.openedAtMillis())));
            for (HumanLink link : new RunBoard(this.memory, this.codec, found.work()).currentLinks(request.id())) {
                if (link.holder().isEmpty() || !link.inboxName().isEmpty()) {
                    this.notifier.decided(new HumanNotice(found.work(), request.id(), request.kind(), request.agent(),
                            request.step(), request.rule(), request.title(), request.expiresAtMillis(),
                            HumanLinks.work(link.hash()), "", decision.outcome(),
                            HumanGate.inboxes(request, link.inboxName())));
                }
            }
        }
        catch (RuntimeException ex) {
            LOG.warn("Could not report recorded decision: work={}, request={}", found.work(), request.id(), ex);
        }
    }

    /**
     * Issues the open request {@code id} on {@code work} new links, which makes its older links stop
     * working: one sent again to each of the request's inboxes, and one shown to {@code person}, which
     * a decision through records as theirs. Empty when the run has no such request.
     *
     * @param person the name the admin token that asked stands for
     */
    public Optional<Reissued> reissue(WorkId work, String id, String person) {
        String holder = HumanLink.person(named(person));
        RunBoard board = new RunBoard(this.memory, this.codec, work);
        Optional<HumanRequest> found = board.humanRequest(id);
        if (found.isEmpty()) {
            return Optional.empty();
        }
        HumanRequest request = found.get();
        HumanRequestStatus status = status(board, request, board.decision(id));
        if (status != HumanRequestStatus.OPEN) {
            return Optional.of(new Reissued(request, status, null));
        }
        int issue = board.nextIssue(id);
        long now = this.clock.millis();
        List<HumanLink> issued = new ArrayList<>();
        List<HumanNotice> notices = new ArrayList<>();
        for (String inbox : HumanGate.named(this.notifier.recipients(request.inboxes()))) {
            RequestTokens.Issued link = issue(work, id, HumanLink.issuedTo(inbox), issue, now, issued);
            notices.add(new HumanNotice(work, id, request.kind(), request.agent(), request.step(), request.rule(),
                    request.title(), request.expiresAtMillis(), HumanLinks.work(link.hash()),
                    this.linkBase + "#" + link.token(), "", HumanGate.inboxes(request, inbox)));
        }
        RequestTokens.Issued shown = issue(work, id, holder, issue, now, issued);
        board.record(issued);
        notices.forEach(this.notifier::opened);
        return Optional.of(new Reissued(request, status, this.linkBase + "#" + shown.token()));
    }

    private RequestTokens.Issued issue(WorkId work, String id, String holder, int issue, long now,
            List<HumanLink> issued) {
        RequestTokens.Issued link = this.tokens.reissue(id);
        this.links.create(link.hash(), work, id, holder);
        issued.add(new HumanLink(id, link.hash(), now, holder, issue));
        return link;
    }

    /** Every request the run on {@code work} asked, with where it stands and how its notices went. */
    public List<Overview> requests(WorkId work) {
        RunBoard board = new RunBoard(this.memory, this.codec, work);
        List<Overview> overviews = new ArrayList<>();
        for (HumanRequest request : board.humanRequests()) {
            Optional<HumanDecision> decision = board.decision(request.id());
            List<HumanDelivery> deliveries = new ArrayList<>();
            board.links(request.id()).forEach(hash -> deliveries.addAll(this.links.deliveries(hash)));
            overviews.add(new Overview(request, status(board, request, decision), decision, deliveries));
        }
        return overviews;
    }

    /**
     * Answered once decided; expired once past its expiry; closed when the run is final, has not
     * started, or asked a newer request; otherwise open.
     */
    private HumanRequestStatus status(RunBoard board, HumanRequest request, Optional<HumanDecision> decision) {
        if (decision.isPresent()) {
            return HumanRequestStatus.ANSWERED;
        }
        if (this.clock.millis() >= request.expiresAtMillis()) {
            return HumanRequestStatus.EXPIRED;
        }
        List<HumanRequest> requests = board.humanRequests();
        boolean newest = requests.getLast().id().equals(request.id());
        Optional<RunState> state = board.state();
        if (!newest || state.isEmpty() || state.get().status().isFinal()) {
            return HumanRequestStatus.CLOSED;
        }
        return HumanRequestStatus.OPEN;
    }

    /**
     * A request as a link's token found it.
     *
     * @param head the board's head when it was read, which a decision is appended at
     * @param holder who the link that found it was issued to; empty when the admin page found it, or
     *        the link was issued to no inbox of its own
     */
    public record Found(WorkId work, HumanRequest request, HumanRequestStatus status, Optional<HumanDecision> decision,
            long head, String holder) {

        public Found {
            Objects.requireNonNull(work, "work");
            Objects.requireNonNull(request, "request");
            Objects.requireNonNull(status, "status");
            decision = decision == null ? Optional.empty() : decision;
            holder = holder == null ? "" : holder;
        }
    }

    /**
     * A person's answer, checked against the request's schema.
     *
     * @param fingerprint the SHA-256 of the body as sent
     * @param note the answer's text fields, for a rerun's retry note
     * @param answer the answer as JSON
     */
    public record Submission(String idempotencyKey, String fingerprint, String outcome, String note, String answer) {

        public Submission {
            Objects.requireNonNull(idempotencyKey, "idempotencyKey");
            Objects.requireNonNull(fingerprint, "fingerprint");
            Objects.requireNonNull(outcome, "outcome");
        }
    }

    /** What became of an answer. */
    public sealed interface Decided {

        /** The decision was recorded. */
        record Recorded(Found found, HumanDecision decision) implements Decided {
        }

        /** The same answer was sent again with the same key; this is the decision it recorded. */
        record Replayed(Found found, HumanDecision decision) implements Decided {
        }

        /** Someone else answered first. */
        record Answered(Found found) implements Decided {
        }

        /** The key was used before, for a different answer. */
        record KeyReused(Found found) implements Decided {
        }

        record Expired(Found found) implements Decided {
        }

        /** The run is final or has moved on. */
        record Closed(Found found) implements Decided {
        }

        /** The answer names what the request does not accept, such as an outcome it does not offer. */
        record Refused(Found found, String field) implements Decided {
        }

        /** The token opens no request. */
        record NotFound() implements Decided {
        }

        /** The board kept moving while the answer was recorded; another submission is still in flight. */
        record Busy() implements Decided {
        }
    }

    /**
     * The result of issuing new links.
     *
     * @param link the new link issued to the person who asked, shown once; {@code null} when the
     *        request was not open
     */
    public record Reissued(HumanRequest request, HumanRequestStatus status, String link) {
    }

    /** A request with where it stands, its decision, and how each notice about it went. */
    public record Overview(HumanRequest request, HumanRequestStatus status, Optional<HumanDecision> decision,
            List<HumanDelivery> deliveries) {
    }
}
