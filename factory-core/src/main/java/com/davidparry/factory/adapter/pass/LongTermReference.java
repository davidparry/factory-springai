package com.davidparry.factory.adapter.pass;

/**
 * What a pack's {@code long-term} block asks of long-term memory: the topic the prompt names it by,
 * the least confidence and importance a proposition needs to be read, how many of the most
 * important go in the prompt up front, and whether the model may search memory for more.
 *
 * @param topic what the memory holds, as the prompt describes it
 * @param minConfidence the least effective confidence a proposition is read with, in [0, 1]
 * @param minImportance the least importance a proposition is read with, in [0, 1]; {@code null} for any
 * @param eager how many propositions go in the prompt up front, most important first
 * @param searchTool whether the model gets DICE's memory tool to search with
 */
public record LongTermReference(String topic, Double minConfidence, Double minImportance, Integer eager,
        Boolean searchTool) {

    public LongTermReference {
        if (topic == null || topic.isBlank()) {
            throw new IllegalArgumentException("A long-term block needs a topic");
        }
        topic = topic.strip();
        minConfidence = minConfidence == null ? 0.5 : minConfidence;
        if (minConfidence < 0 || minConfidence > 1) {
            throw new IllegalArgumentException("min-confidence is in [0, 1], not " + minConfidence);
        }
        if (minImportance != null && (minImportance < 0 || minImportance > 1)) {
            throw new IllegalArgumentException("min-importance is in [0, 1], not " + minImportance);
        }
        eager = eager == null ? 5 : eager;
        if (eager < 0) {
            throw new IllegalArgumentException("eager is a count, not " + eager);
        }
        searchTool = searchTool != null && searchTool;
    }
}
