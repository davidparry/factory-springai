package com.davidparry.factory.adapter.modeljars;

import java.util.Arrays;
import java.util.Optional;

import com.integrallis.models.runtime.chat.ChatTemplate;

/**
 * A chat template's forms with and without the thinking block. ModelJars opens a model on the template
 * of one of the qualifications it ships for it; when that template has both forms, {@code think} picks
 * between them.
 */
final class ChatTemplates {

    /** What a template's id ends with in its form that closes an empty thinking block before the reply. */
    static final String NO_THINK = "-no-think";

    private ChatTemplates() {
    }

    /**
     * The qualified template when {@code think} is unset, otherwise its form with or without the
     * thinking block; empty when the template cannot switch.
     */
    static Optional<ChatTemplate> forThink(ChatTemplate qualified, Boolean think) {
        if (think == null) {
            return Optional.of(qualified);
        }
        if (!switchable(qualified)) {
            return Optional.empty();
        }
        return byId(think ? base(qualified) : base(qualified) + NO_THINK);
    }

    /** Whether the template has a form with the thinking block and one without, so {@code think} can switch. */
    static boolean switchable(ChatTemplate template) {
        return byId(base(template)).isPresent() && byId(base(template) + NO_THINK).isPresent();
    }

    /** Whether a reply in the template may open with a thinking block, which the answer then follows. */
    static boolean mayThink(ChatTemplate template) {
        return !template.id().endsWith(NO_THINK);
    }

    private static String base(ChatTemplate template) {
        String id = template.id();
        return id.endsWith(NO_THINK) ? id.substring(0, id.length() - NO_THINK.length()) : id;
    }

    private static Optional<ChatTemplate> byId(String id) {
        return Arrays.stream(ChatTemplate.values()).filter(template -> template.id().equals(id)).findFirst();
    }
}
