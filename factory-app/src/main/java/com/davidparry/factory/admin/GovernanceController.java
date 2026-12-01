package com.davidparry.factory.admin;

import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.davidparry.factory.domain.run.KillSwitch;

/**
 * The kill switch for this process. A restart returns it to {@code factory.governance.kill-switch}.
 */
@RestController
@RequestMapping("/api/admin/governance/kill-switch")
@CrossOrigin(origins = { "http://localhost:5173", "http://127.0.0.1:5173" })
public class GovernanceController {

    private final KillSwitch killSwitch;

    public GovernanceController(KillSwitch killSwitch) {
        this.killSwitch = killSwitch;
    }

    /** Whether passes in this process stop before their next step. */
    @GetMapping
    public KillView killSwitch() {
        return new KillView(this.killSwitch.engaged());
    }

    /** Engages or releases the switch until this process stops. */
    @PostMapping
    public KillView killSwitch(@RequestBody KillView request) {
        if (request == null) {
            throw new IllegalArgumentException("Say whether the kill switch is engaged");
        }
        if (request.engaged()) {
            this.killSwitch.engage();
        }
        else {
            this.killSwitch.release();
        }
        return new KillView(this.killSwitch.engaged());
    }

    /** Whether the kill switch is engaged. */
    public record KillView(boolean engaged) {
    }
}
