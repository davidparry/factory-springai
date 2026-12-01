package com.davidparry.factory.domain.improvement;

/**
 * One row of a pass's replay, in the order it happened. {@code sequence} starts at 1.
 */
public record ReplayTurn(long sequence, String agent, Integer attempt, String parentAgent, String model, TurnKind kind,
        String payload) {
}
