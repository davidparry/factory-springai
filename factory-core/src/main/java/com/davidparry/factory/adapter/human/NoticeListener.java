package com.davidparry.factory.adapter.human;

/** Hears how each notice about a request went, for the notice meter. */
@FunctionalInterface
public interface NoticeListener {

    /**
     * @param type the inbox type, such as {@code slack}
     * @param outcome {@code delivered} or {@code failed}
     * @param error the last attempt's error code, such as {@code http-429}, or {@code none}
     */
    void notice(String type, String outcome, String error);

    static NoticeListener none() {
        return (type, outcome, error) -> {
        };
    }
}
