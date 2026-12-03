package com.davidparry.factory.adapter.pass;

import java.time.Clock;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import com.embabel.agent.core.AgentPlatform;
import com.embabel.agent.core.AgentProcess;
import com.embabel.agent.core.AgentProcessRepository;
import com.embabel.agent.core.AgentProcessStatusCode;

import com.davidparry.factory.adapter.human.HumanLinks;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.run.HumanDecision;
import com.davidparry.factory.domain.run.HumanDelivery;
import com.davidparry.factory.domain.run.HumanLink;
import com.davidparry.factory.domain.run.HumanNotice;
import com.davidparry.factory.domain.run.HumanNotifier;
import com.davidparry.factory.domain.run.HumanRequest;
import com.davidparry.factory.domain.run.HumanRequestStatus;
import com.davidparry.factory.domain.run.LinkTarget;
import com.davidparry.factory.domain.run.RequestTokens;
import com.davidparry.factory.domain.run.StatusNotice;

/**
 * Where a person's answer meets a run: finds the request a link's token opens, records the person's
 * decision once beside the run's {@link PersonRequest}, which resuming the run settles, and issues a
 * request a new link.
 * Opening a request never writes, because mail and chat scanners open links on their own.
 *
 * <p>A decision is recorded under the run's lock and saved with the run's snapshot before it counts,
 * so two answers to one request cannot both be recorded: the second finds the request answered. An
 * answer sent again with the same idempotency key and body gets the stored decision back. Only the
 * token's hash is looked up, and a token that opens nothing is answered exactly as a malformed one.
 */
public final class HumanDesk {

    private final AgentPlatform platform;

    private final AgentProcessRepository processes;

    private final RequestTokens tokens;

    private final HumanLinks links;

    private final HumanRequests requests;

    private final HumanNotifier notifier;

    private final PassListener listener;

    private final RunLocks locks;

    private final Clock clock;

    private final String linkBase;

    public HumanDesk(AgentPlatform platform, AgentProcessRepository processes, RequestTokens tokens, HumanLinks links,
            HumanRequests requests, HumanNotifier notifier, PassListener listener, RunLocks locks, Clock clock,
            String linkBase) {
        this.platform = Objects.requireNonNull(platform, "platform");
        this.processes = Objects.requireNonNull(processes, "processes");
        this.tokens = Objects.requireNonNull(tokens, "tokens");
        this.links = Objects.requireNonNull(links, "links");
        this.requests = Objects.requireNonNull(requests, "requests");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
        this.listener = Objects.requireNonNull(listener, "listener");
        this.locks = Objects.requireNonNull(locks, "locks");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.linkBase = Objects.requireNonNull(linkBase, "linkBase");
    }

    /** The request {@code token} opens, as the run has it now; empty when it opens none. */
    public Optional<Found> find(String token) {
        Optional<String> hash = this.tokens.hash(token);
        if (hash.isEmpty()) {
            return Optional.empty();
        }
        Optional<LinkTarget> target = this.links.target(hash.get());
        if (target.isEmpty()) {
            return Optional.empty();
        }
        AgentProcess process = this.platform.getAgentProcess(target.get().work());
        if (process == null) {
            return Optional.empty();
        }
        Optional<HumanRequest> request = request(process, target.get().request());
        if (request.isEmpty() || !currentLink(process, request.get().id()).equals(hash)) {
            return Optional.empty();
        }
        Optional<HumanDecision> decision = decision(process, request.get().id());
        return Optional.of(new Found(new WorkId(process.getId()), request.get(), status(process, request.get(), decision),
                decision));
    }

    /**
     * Records a person's decision on the request {@code token} opens, if it is still open. The answer
     * has been checked against the request's schema already; its outcome must be one the request
     * offers.
     */
    public Decided decide(String token, Submission submission) {
        Objects.requireNonNull(submission, "submission");
        Optional<Found> lookup = find(token);
        if (lookup.isEmpty()) {
            return new Decided.NotFound();
        }
        return this.locks.locked(lookup.get().work(), () -> record(token, submission));
    }

    private Decided record(String token, Submission submission) {
        Optional<Found> lookup = find(token);
        if (lookup.isEmpty()) {
            return new Decided.NotFound();
        }
        Found found = lookup.get();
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
        AgentProcess process = this.platform.getAgentProcess(found.work().value());
        Optional<PersonRequest> waiting = waitingFor(process, found.request().id());
        if (waiting.isEmpty()) {
            return new Decided.Closed(found);
        }
        HumanDecision decision = new HumanDecision(found.request().id(), found.request().step(),
                submission.outcome(), submission.note(), submission.answer(), this.clock.millis(),
                submission.idempotencyKey(), submission.fingerprint());
        process.addObject(decision);
        try {
            this.processes.update(process);
        }
        catch (RuntimeException moved) {
            process.hide(decision);
            return new Decided.Busy();
        }
        HumanRequest request = found.request();
        this.listener.humanDecided(request.kind(), decision.outcome(),
                Duration.ofMillis(Math.max(0, decision.decidedAtMillis() - request.openedAtMillis())));
        currentLink(process, request.id()).ifPresent(hash -> this.notifier.decided(new HumanNotice(found.work(),
                request.id(), request.kind(), request.agent(), request.step(), request.rule(), request.title(),
                request.expiresAtMillis(), new WorkId(HumanLinks.context(hash)), "", decision.outcome(),
                request.inboxes())));
        return new Decided.Recorded(found, decision);
    }

    /**
     * The runs among {@code waiting} whose open request expired before anyone decided it, for the
     * caller to resume: resuming one settles its request as expired, which escalates it.
     */
    public List<WorkId> expire(List<AgentProcess> waiting) {
        List<WorkId> expired = new ArrayList<>();
        long now = this.clock.millis();
        for (AgentProcess candidate : waiting) {
            AgentProcess process = this.platform.getAgentProcess(candidate.getId());
            Optional<HumanRequest> request = process == null ? Optional.empty() : RunStates.waitingRequest(process);
            if (request.isPresent() && now >= request.get().expiresAtMillis()
                    && decision(process, request.get().id()).isEmpty()
                    && waitingFor(process, request.get().id()).isPresent()) {
                expired.add(new WorkId(process.getId()));
            }
        }
        return expired;
    }

    /**
     * Issues the open request {@code id} on {@code work} a new link, which makes its older links stop
     * working, and sends it to the request's inboxes again. Empty when the run has no such request.
     */
    public Optional<Reissued> reissue(WorkId work, String id) {
        return this.locks.locked(work, () -> {
            AgentProcess process = this.platform.getAgentProcess(work.value());
            Optional<HumanRequest> found = process == null ? Optional.empty() : request(process, id);
            if (found.isEmpty()) {
                return Optional.empty();
            }
            HumanRequest request = found.get();
            HumanRequestStatus status = status(process, request, decision(process, id));
            if (status != HumanRequestStatus.OPEN) {
                return Optional.of(new Reissued(request, status, null));
            }
            RequestTokens.Issued issued = this.tokens.reissue(id);
            this.links.create(issued.hash(), work, id);
            process.addObject(new HumanLink(id, issued.hash(), this.clock.millis()));
            this.processes.update(process);
            String link = link(issued);
            this.notifier.opened(notice(work, request, issued.hash(), link));
            return Optional.of(new Reissued(request, status, link));
        });
    }

    /** Every request the run on {@code work} asked, with where it stands and how its notices went. */
    public List<Overview> requests(WorkId work) {
        AgentProcess process = this.platform.getAgentProcess(work.value());
        if (process == null) {
            return List.of();
        }
        List<Overview> overviews = new ArrayList<>();
        for (HumanRequest request : process.objectsOfType(HumanRequest.class)) {
            Optional<HumanDecision> decision = decision(process, request.id());
            List<HumanDelivery> deliveries = new ArrayList<>();
            process.objectsOfType(HumanLink.class).stream()
                    .filter(link -> link.request().equals(request.id()))
                    .forEach(link -> deliveries.addAll(this.links.deliveries(link.hash())));
            overviews.add(new Overview(request, status(process, request, decision), decision, deliveries));
        }
        return overviews;
    }

    /**
     * Sends the link of the request {@code process} has just started waiting at to the inboxes its
     * rule names, when this node opened it. Returns what the run's status notice says of the request:
     * its link only when the request's inboxes include the status topic.
     */
    public Optional<StatusNotice.Request> waiting(AgentProcess process) {
        Optional<HumanRequest> found = RunStates.waitingRequest(process);
        if (found.isEmpty()) {
            return Optional.empty();
        }
        HumanRequest request = found.get();
        Optional<RequestTokens.Issued> issued = this.requests.unsent(request.id());
        String link = null;
        if (issued.isPresent()) {
            String sent = link(issued.get());
            this.notifier.opened(notice(new WorkId(process.getId()), request, issued.get().hash(), sent));
            link = this.notifier.onStatusTopic(request.inboxes()) ? sent : null;
        }
        return Optional.of(new StatusNotice.Request(request.id(), request.kind(), request.step(),
                request.expiresAtMillis(), link));
    }

    private HumanNotice notice(WorkId work, HumanRequest request, String hash, String link) {
        return new HumanNotice(work, request.id(), request.kind(), request.agent(), request.step(), request.rule(),
                request.title(), request.expiresAtMillis(), new WorkId(HumanLinks.context(hash)), link, "",
                request.inboxes());
    }

    private String link(RequestTokens.Issued issued) {
        return this.linkBase + "#" + issued.token();
    }

    /**
     * Answered once decided; expired once past its expiry; closed when the run has ended or asked a
     * newer request; otherwise open.
     */
    private HumanRequestStatus status(AgentProcess process, HumanRequest request, Optional<HumanDecision> decision) {
        if (decision.isPresent()) {
            return HumanRequestStatus.ANSWERED;
        }
        if (this.clock.millis() >= request.expiresAtMillis()) {
            return HumanRequestStatus.EXPIRED;
        }
        List<HumanRequest> all = process.objectsOfType(HumanRequest.class);
        boolean newest = all.getLast().id().equals(request.id());
        boolean ended = switch (process.getStatus()) {
            case NOT_STARTED, RUNNING, WAITING, PAUSED -> false;
            default -> true;
        };
        return !newest || ended ? HumanRequestStatus.CLOSED : HumanRequestStatus.OPEN;
    }

    private static Optional<HumanRequest> request(AgentProcess process, String id) {
        return process.objectsOfType(HumanRequest.class).stream().filter(request -> request.id().equals(id))
                .findFirst();
    }

    private static Optional<HumanDecision> decision(AgentProcess process, String id) {
        return process.objectsOfType(HumanDecision.class).stream().filter(decision -> decision.request().equals(id))
                .findFirst();
    }

    /** The hash of the newest link issued for request {@code id}. */
    private static Optional<String> currentLink(AgentProcess process, String id) {
        String hash = null;
        for (HumanLink link : process.objectsOfType(HumanLink.class)) {
            if (link.request().equals(id)) {
                hash = link.hash();
            }
        }
        return Optional.ofNullable(hash);
    }

    private static Optional<PersonRequest> waitingFor(AgentProcess process, String request) {
        if (process == null || process.getStatus() != AgentProcessStatusCode.WAITING) {
            return Optional.empty();
        }
        return RunStates.waitingOn(process)
                .filter(PersonRequest.class::isInstance)
                .map(PersonRequest.class::cast)
                .filter(awaitable -> awaitable.getPayload().equals(request));
    }

    /** A request as a link's token found it. */
    public record Found(WorkId work, HumanRequest request, HumanRequestStatus status, Optional<HumanDecision> decision) {

        public Found {
            Objects.requireNonNull(work, "work");
            Objects.requireNonNull(request, "request");
            Objects.requireNonNull(status, "status");
            decision = decision == null ? Optional.empty() : decision;
        }
    }

    /**
     * A person's answer, checked against the request's schema.
     *
     * @param fingerprint the SHA-256 of the body as sent
     * @param note the answer's text fields, for a rerun's prompt and the screen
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

        /** The request expired before the answer came. */
        record Expired(Found found) implements Decided {
        }

        /** The run has ended or moved on. */
        record Closed(Found found) implements Decided {
        }

        /** The answer names what the request does not accept, such as an outcome it does not offer. */
        record Refused(Found found, String field) implements Decided {
        }

        /** The token opens no request. */
        record NotFound() implements Decided {
        }

        /** Another node saved the run first; the answer was not recorded. */
        record Busy() implements Decided {
        }
    }

    /**
     * The result of issuing a new link.
     *
     * @param link the new link, shown once; {@code null} when the request was not open
     */
    public record Reissued(HumanRequest request, HumanRequestStatus status, String link) {
    }

    /** A request with where it stands, its decision, and how each notice about it went. */
    public record Overview(HumanRequest request, HumanRequestStatus status, Optional<HumanDecision> decision,
            List<HumanDelivery> deliveries) {
    }
}
