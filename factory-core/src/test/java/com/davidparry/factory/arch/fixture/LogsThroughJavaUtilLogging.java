package com.davidparry.factory.arch.fixture;

import java.util.logging.Logger;

/** A class that logs past SLF4J, so its lines skip the content masking. */
public final class LogsThroughJavaUtilLogging {

    public void note(String text) {
        Logger.getLogger("fixture").info(text);
    }
}
