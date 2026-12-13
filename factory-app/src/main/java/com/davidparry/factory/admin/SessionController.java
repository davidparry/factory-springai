package com.davidparry.factory.admin;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.davidparry.factory.domain.memory.BoardView;
import com.davidparry.factory.domain.memory.MemoryCodec;
import com.davidparry.factory.domain.memory.MemoryEntry;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.MemoryStore;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.readiness.ReadinessVerdict;
import com.davidparry.factory.domain.run.IntakeMessage;
import com.davidparry.factory.domain.run.IntakePump;
import com.davidparry.factory.domain.run.RiskTier;
import com.davidparry.factory.domain.run.RunBoard;
import com.davidparry.factory.domain.run.RunGovernance;
import com.davidparry.factory.domain.run.RunState;
import com.davidparry.factory.domain.run.SessionIndex;
import com.davidparry.factory.domain.run.SessionIndex.SessionRef;

/**
 * The requirements conversation on this server. A session is the work the agent is iterating, and a
 * poster may name it with a client id or with that work id. The server session id is unique and
 * returns that one conversation. A client id returns every conversation bound to it, which is more
 * than one when the name was reused. A new posting needs the server session id when the client id
 * matches more than one. The thread is read from the board. A start and an answer still run one
 * pass through the intake.
 */
@RestController
@RequestMapping("/api/admin/sessions")
@CrossOrigin(origins = { "http://localhost:5173", "http://127.0.0.1:5173" })
public class SessionController {

    private final IntakePump intake;

    private final MemoryStore boards;

    private final MemoryCodec codec;

    private final SessionIndex sessions;

    public SessionController(IntakePump intake, MemoryStore boards, MemoryCodec codec) {
        this.intake = intake;
        this.boards = boards;
        this.codec = codec;
        this.sessions = new SessionIndex(boards);
    }

    /** Every requirements session, oldest first. */
    @GetMapping
    public List<SessionSummary> list() {
        return this.sessions.list().stream().map(this::summary).toList();
    }

    /**
     * Every session {@code id} names, each with its interactions. A server session id returns that
     * one session. A client id returns every session bound to it.
     */
    @GetMapping("/{id}")
    public List<SessionView> session(@PathVariable String id) {
        List<SessionRef> matches = this.sessions.matching(id);
        if (matches.isEmpty()) {
            throw new AdminController.NotFound("No session " + id);
        }
        return matches.stream().map(this::view).toList();
    }

    /**
     * Starts {@code request}'s requirements. The server mints the work id when the body names none.
     * A client id may name more than one work. A work already bound to another client id is refused
     * before the pass runs.
     */
    @PostMapping
    public SessionView start(@RequestBody StartRequest request) {
        String clientId = clientId(request.clientId());
        WorkId work = workId(request.serverSessionId());
        IntakeMessage message = new IntakeMessage(work, IntakeMessage.Kind.START, request.text(), request.contexts(),
                request.owner(), tier(request.riskTier()), request.application());
        this.intake.check(message);
        if (clientId != null) {
            this.sessions.bind(clientId, work);
        }
        this.intake.accept(message);
        return view(this.sessions.find(work.value()).orElseThrow());
    }

    /**
     * Appends a posting and runs one pass. {@code id} is the server session id, or a client id that
     * names exactly one session. A client id that names more than one is refused: the server session
     * id is unique and is what continues one of them.
     */
    @PostMapping("/{id}/interactions")
    public SessionView interact(@PathVariable String id, @RequestBody InteractionRequest request) {
        SessionRef ref = one(id);
        this.intake.accept(new IntakeMessage(new WorkId(ref.serverSessionId()), IntakeMessage.Kind.ANSWER,
                request.text(), List.of()));
        return view(this.sessions.find(ref.serverSessionId()).orElseThrow());
    }

    private SessionRef one(String id) {
        List<SessionRef> matches = this.sessions.matching(id);
        if (matches.isEmpty()) {
            throw new AdminController.NotFound("No session " + id);
        }
        if (matches.size() > 1) {
            throw new IllegalArgumentException("Client id " + id
                    + " matches more than one session. Use the server session id, which is unique.");
        }
        return matches.get(0);
    }

    private SessionSummary summary(SessionRef ref) {
        SessionView full = view(ref);
        return new SessionSummary(full.clientId(), full.serverSessionId(), full.status(), full.reason());
    }

    private SessionView view(SessionRef ref) {
        WorkId work = new WorkId(ref.serverSessionId());
        RunBoard board = new RunBoard(this.boards, this.codec, work);
        Optional<RunState> state = board.state();
        Optional<RunGovernance> governance = board.governance();
        String owner = governance.map(RunGovernance::owner).filter(name -> !name.isBlank()).orElse(null);
        String tier = governance.map(item -> item.tier().code()).orElse(null);
        String status = state.map(item -> item.status().code()).orElse(null);
        String reason = state.map(RunState::reason).orElse(null);
        return new SessionView(ref.clientId(), ref.serverSessionId(), status, reason, owner, tier,
                interactions(board.view()));
    }

    private List<Interaction> interactions(BoardView board) {
        String verdictType = this.codec.typeOf(ReadinessVerdict.class);
        List<MemoryEntry> entries = new ArrayList<>();
        entries.addAll(board.written(MemoryId.REQUIREMENTS));
        entries.addAll(board.written(MemoryId.PRIOR_QA));
        entries.addAll(board.written(MemoryId.DECISIONS).stream()
                .filter(entry -> entry.type().equals(verdictType)).toList());
        entries.sort(Comparator.comparingLong(MemoryEntry::sequence));
        List<Interaction> interactions = new ArrayList<>();
        for (MemoryEntry entry : entries) {
            if (entry.slice().equals(MemoryId.REQUIREMENTS)) {
                interactions.add(new Interaction(entry.sequence(), "posting", "requirements", entry.payload(),
                        List.of()));
            }
            else if (entry.slice().equals(MemoryId.PRIOR_QA)) {
                interactions.add(new Interaction(entry.sequence(), "posting", "answer", entry.payload(), List.of()));
            }
            else {
                ReadinessVerdict verdict = this.codec.decode(entry, ReadinessVerdict.class);
                String call = verdict.status() == null ? "" : verdict.status().name();
                String rationale = verdict.rationale() == null ? "" : verdict.rationale();
                String text = (call + "\n" + rationale).strip();
                interactions.add(new Interaction(entry.sequence(), "agent", "verdict", text, verdict.missing()));
            }
        }
        return interactions;
    }

    private static WorkId workId(String raw) {
        if (raw == null || raw.isBlank()) {
            return new WorkId(UUID.randomUUID().toString());
        }
        return new WorkId(raw);
    }

    private static String clientId(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        return raw.strip();
    }

    private static RiskTier tier(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        return RiskTier.parse(raw).orElseThrow(() -> new IllegalArgumentException(
                "A risk tier is low, medium or high"));
    }

    /**
     * A start. The client id, the server session id and the application locator may be omitted.
     * The locator is a local directory or a public https URL.
     */
    public record StartRequest(String clientId, String serverSessionId, String text, List<String> contexts,
            String owner, String riskTier, String application) {

        /** A start that names no application. */
        public StartRequest(String clientId, String serverSessionId, String text, List<String> contexts, String owner,
                String riskTier) {
            this(clientId, serverSessionId, text, contexts, owner, riskTier, null);
        }
    }

    /** The posting that continues a session. */
    public record InteractionRequest(String text) {
    }

    /** One session, without its conversation. */
    public record SessionSummary(String clientId, String serverSessionId, String status, String reason) {
    }

    /** One session and the postings and readiness replies on its board, oldest first. */
    public record SessionView(String clientId, String serverSessionId, String status, String reason, String owner,
            String riskTier, List<Interaction> interactions) {
    }

    /**
     * One turn. A posting is requirements or an answer. An agent turn is a readiness verdict: its
     * text is the call and the rationale, and {@code questions} are the missing items it asks.
     */
    public record Interaction(long sequence, String side, String kind, String text, List<String> questions) {
    }
}
