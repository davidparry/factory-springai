package com.davidparry.factory.admin;

import java.time.Instant;
import java.util.List;

import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.davidparry.factory.adapter.pass.HumanDesk;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.run.HumanDecision;
import com.davidparry.factory.domain.run.HumanDelivery;
import com.davidparry.factory.domain.run.HumanRequest;

/**
 * The requests a run asked people, for the admin work page: where each stands, its decision, and
 * how each notice about it went. A new link for an open request makes its older links stop
 * working, is sent to the request's inboxes again, and is shown here once, for a lost notice or for
 * trying the page locally.
 */
@RestController
@RequestMapping("/api/admin/works/{work}/human-requests")
@CrossOrigin(origins = { "http://localhost:5173", "http://127.0.0.1:5173" })
public class HumanRequestController {

    private final HumanDesk desk;

    public HumanRequestController(HumanDesk desk) {
        this.desk = desk;
    }

    /** Every request on {@code work}, oldest first. */
    @GetMapping
    public List<RequestView> requests(@PathVariable String work) {
        return this.desk.requests(new WorkId(work)).stream().map(HumanRequestController::view).toList();
    }

    /** A new link for the open request {@code id}; no link when the request is no longer open. */
    @PostMapping("/{id}/link")
    public LinkView link(@PathVariable String work, @PathVariable String id) {
        HumanDesk.Reissued reissued = this.desk.reissue(new WorkId(work), id)
                .orElseThrow(() -> new AdminController.NotFound("No request " + id + " on work " + work));
        return new LinkView(reissued.request().id(), reissued.status().code(), reissued.link());
    }

    private static RequestView view(HumanDesk.Overview overview) {
        HumanRequest request = overview.request();
        HumanDecision decision = overview.decision().orElse(null);
        return new RequestView(request.id(), overview.status().code(), request.kind(), request.agent(),
                request.step(), request.rule(), request.position(), request.reason(), request.tries(),
                request.title(), request.outcomes(), request.inboxes(), at(request.openedAtMillis()),
                at(request.expiresAtMillis()), decision == null ? null : decision.outcome(),
                decision == null ? null : at(decision.decidedAtMillis()),
                overview.deliveries().stream().map(HumanRequestController::view).toList());
    }

    private static DeliveryView view(HumanDelivery delivery) {
        return new DeliveryView(delivery.inbox(), delivery.type(), delivery.event(), delivery.outcome(),
                delivery.attempts(), delivery.error(), at(delivery.atMillis()));
    }

    private static String at(long millis) {
        return Instant.ofEpochMilli(millis).toString();
    }

    /** One request, without its page or the person's answer. */
    public record RequestView(String id, String status, String kind, String agent, String step, String rule,
            int position, String reason, int tries, String title, List<String> outcomes, List<String> inboxes,
            String openedAt, String expiresAt, String outcome, String decidedAt, List<DeliveryView> deliveries) {
    }

    /** How one notice went. */
    public record DeliveryView(String inbox, String type, String event, String outcome, int attempts, String error,
            String at) {
    }

    /**
     * @param link the new link, shown once; {@code null} when the request is not open
     */
    public record LinkView(String id, String status, String link) {
    }
}
