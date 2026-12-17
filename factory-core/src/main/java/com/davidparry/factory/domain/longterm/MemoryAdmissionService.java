package com.davidparry.factory.domain.longterm;

import java.time.Instant;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;

import com.davidparry.factory.domain.memory.ContextId;
import com.davidparry.factory.domain.memory.ContextLocks;

/**
 * The one way knowledge is written to long-term memory: each proposal is judged by the
 * {@link AdmissionPolicy}, and what it decides is saved, while the proposal's context is locked, so
 * no two writers judge a context from the same reading. {@link #holding} keeps the lock across many
 * admissions and whatever must see all of them, such as consolidation. The locks are not reentrant:
 * work done while holding a context does not call this service for it again.
 */
public final class MemoryAdmissionService {

    private final PropositionRepository repository;

    private final AdmissionPolicy policy;

    private final ContextLocks locks;

    public MemoryAdmissionService(PropositionRepository repository, AdmissionPolicy policy, ContextLocks locks) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.policy = Objects.requireNonNull(policy, "policy");
        this.locks = Objects.requireNonNull(locks, "locks");
    }

    /** Admits one proposal under its context's lock. */
    public Admission admit(Proposition proposal, Instant now) {
        Objects.requireNonNull(proposal, "proposal");
        AtomicReference<Admission> admitted = new AtomicReference<>();
        holding(proposal.context(), admitter -> admitted.set(admitter.admit(proposal, now)));
        return admitted.get();
    }

    /**
     * Runs {@code work} while {@code context} is locked. The {@link Admitter} it is given admits
     * proposals for that context only.
     */
    public void holding(ContextId context, Consumer<Admitter> work) {
        Objects.requireNonNull(context, "context");
        Objects.requireNonNull(work, "work");
        this.locks.withLock(context, () -> work.accept((proposal, now) -> decide(context, proposal, now)));
    }

    /**
     * Withdraws a proposition: from {@code now} it is REVOKED and no longer holds.
     *
     * @return the revoked proposition, or empty when {@code id} is not stored
     */
    public Optional<Proposition> revoke(UUID id, Instant now) {
        Objects.requireNonNull(now, "now");
        Optional<Proposition> found = this.repository.findById(Objects.requireNonNull(id, "id"));
        if (found.isEmpty()) {
            return Optional.empty();
        }
        AtomicReference<Proposition> revoked = new AtomicReference<>();
        this.locks.withLock(found.get().context(), () -> this.repository.findById(id)
                .map(held -> this.repository.save(held.retired(PropositionStatus.REVOKED, now)))
                .ifPresent(revoked::set));
        return Optional.ofNullable(revoked.get());
    }

    private Admission decide(ContextId context, Proposition proposal, Instant now) {
        Objects.requireNonNull(proposal, "proposal");
        Objects.requireNonNull(now, "now");
        if (!context.equals(proposal.context())) {
            throw new IllegalArgumentException("A proposal for context '%s' cannot be admitted while '%s' is held"
                    .formatted(proposal.context().value(), context.value()));
        }
        AdmissionPolicy.Decision decision = this.policy.decide(proposal, new Held(context, now), now);
        decision.writes().forEach(this.repository::save);
        return decision.admission();
    }

    /** Admits proposals for the context whose lock is held. */
    @FunctionalInterface
    public interface Admitter {

        Admission admit(Proposition proposal, Instant now);
    }

    /** One proposal's reading of its context: each subject and type is read once, when first asked for. */
    private final class Held implements AdmissionPolicy.Holdings {

        private final ContextId context;

        private final Instant now;

        private final Map<String, List<Proposition>> subjects = new HashMap<>();

        private final Map<KnowledgeType, List<Proposition>> types = new EnumMap<>(KnowledgeType.class);

        private Held(ContextId context, Instant now) {
            this.context = context;
            this.now = now;
        }

        @Override
        public List<Proposition> onSubject(String subject) {
            return this.subjects.computeIfAbsent(subject,
                    key -> MemoryAdmissionService.this.repository.findBySubject(this.context, key));
        }

        @Override
        public List<Proposition> active(KnowledgeType type) {
            return this.types.computeIfAbsent(type, key -> MemoryAdmissionService.this.repository.query(
                    PropositionQuery.forContext(this.context)
                            .withTypes(EnumSet.of(key))
                            .withStatuses(EnumSet.of(PropositionStatus.ACTIVE))
                            .withLimit(Integer.MAX_VALUE),
                    this.now));
        }
    }
}
