package com.davidparry.factory.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * {@code factory.governance}: the person accountable for this deployment, and whether the
 * {@link com.davidparry.factory.domain.run.KillSwitch} starts engaged.
 *
 * @param owner the deployment owner a start uses when it names none
 * @param killSwitch whether passes stop until the switch is released
 */
@ConfigurationProperties("factory.governance")
public record GovernanceProperties(String owner, Boolean killSwitch) {

    public GovernanceProperties {
        owner = owner == null ? "" : owner.trim();
        killSwitch = Boolean.TRUE.equals(killSwitch);
    }

    /** Whether the process starts with the kill switch engaged. */
    public boolean killSwitchEngaged() {
        return this.killSwitch;
    }
}
