package com.davidparry.factory.domain.agent;

/**
 * The one line a semantic retry adds to the task, so the model knows what to change. Other classes
 * of failure get no note: the model did nothing wrong.
 */
final class RetryNotes {

    static final int DETAIL_LIMIT = 200;

    private RetryNotes() {
    }

    static String forFailure(StepFailure failure) {
        if (!(failure instanceof StepFailure.Semantic semantic)) {
            return null;
        }
        String note = switch (ReasonCode.of(semantic.reason()).orElse(null)) {
            case OUTPUT_TRUNCATED ->
                "Your previous answer was cut off at the output limit; give the same answer more briefly.";
            case SCHEMA_INVALID -> "Your previous answer was rejected (" + clip(semantic.detail())
                    + "); follow the JSON schema exactly.";
            case UNPARSEABLE, EMPTY_OUTPUT ->
                "Your previous answer could not be read; reply with the required JSON and nothing else.";
            case TOOL_LIMIT -> "Your previous attempt used too many tool calls; answer with what you already have.";
            case TOOL_MINIMUM -> "Your previous attempt skipped required tools (" + clip(semantic.detail())
                    + "); call them before you answer.";
            case UNKNOWN_TOOL -> clip(semantic.detail()) + "; use an offered tool or return the requested JSON.";
            case TRACEABILITY -> "Your previous answer did not match the component draft (" + clip(semantic.detail())
                    + "); answer again with the ids the draft cites.";
            case null, default ->
                "Your previous answer could not be used (" + semantic.reason() + "); answer again in full.";
        };
        return note.replaceAll("\\s+", " ").strip();
    }

    private static String clip(String detail) {
        String flat = detail.replaceAll("\\s+", " ").strip();
        return flat.length() <= DETAIL_LIMIT ? flat : flat.substring(0, DETAIL_LIMIT - 1) + "…";
    }
}
