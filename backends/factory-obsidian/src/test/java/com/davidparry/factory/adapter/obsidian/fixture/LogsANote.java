package com.davidparry.factory.adapter.obsidian.fixture;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** A codec that logs the note it reads, which would put proposition text in the logs. */
public final class LogsANote {

    private static final Logger log = LoggerFactory.getLogger(LogsANote.class);

    public String read(String note) {
        log.debug("Read note {}", note);
        return note;
    }
}
