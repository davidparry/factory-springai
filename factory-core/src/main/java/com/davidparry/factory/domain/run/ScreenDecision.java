package com.davidparry.factory.domain.run;

/**
 * One decision the prompt screen made about a text, kept so a replay can show the questions, the
 * scores and whether the verdict was reused from the screen's memory.
 *
 * @param cached the verdict was reused and the model was not asked again
 * @param outcome {@code allowed}, or the reason code the screen refused the text for
 * @param questions the questions the model is asked, empty for a phrase match
 * @param text the text that was screened
 * @param scores the model's probabilities, empty when the model was not asked
 */
public record ScreenDecision(boolean cached, String outcome, String questions, String text, String scores) {
}
