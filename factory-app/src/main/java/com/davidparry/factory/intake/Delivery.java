package com.davidparry.factory.intake;

import com.davidparry.factory.domain.run.IntakeMessage;

/**
 * One start or answer the intake takes, with the key that tells a repeat of it from a new one.
 *
 * @param key what every copy of this delivery has in common, and no other delivery has
 * @param message what is left on the run intake
 */
public record Delivery(String key, IntakeMessage message) {
}
