package com.davidparry.factory.domain.memory;

/**
 * How much a read matters when memory does not all fit the prompt. Required entries go in first
 * and are never cut; if they cannot fit, the step fails instead. Preferred entries go in next, then
 * optional ones.
 */
public enum ReadPriority {

    REQUIRED,

    PREFERRED,

    OPTIONAL
}
