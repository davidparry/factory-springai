package com.davidparry.factory.specmcp.catalog;

/**
 * A refusal or a failure, worded for whoever called the tool: what is wrong and which tool or edit
 * fixes it. A tool replies with the message as its error.
 */
public final class SpecException extends RuntimeException {

    public SpecException(String message) {
        super(message);
    }
}
