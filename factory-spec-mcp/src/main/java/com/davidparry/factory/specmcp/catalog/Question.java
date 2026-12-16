package com.davidparry.factory.specmcp.catalog;

/**
 * A clarification an ask's decomposition could not settle on its own. An unanswered blocking question
 * keeps the ask from being ready.
 */
public final class Question {

    public long number;

    public String text = "";

    public boolean blocking;

    public String answer;

    /** A copy that shares nothing with this one. */
    public Question copy() {
        Question copy = new Question();
        copy.number = this.number;
        copy.text = this.text;
        copy.blocking = this.blocking;
        copy.answer = this.answer;
        return copy;
    }
}
