package com.davidparry.factory.domain.improvement;

/**
 * What one row of a pass's replay is: a model turn, a tool body, a screen decision, the context
 * that was cut, the pack that was in force, the pass's metrics, or a judgment.
 */
public enum TurnKind {

    MODEL, TOOL, SCREEN, CONTEXT, PACK, METRICS, JUDGMENT
}
