package com.davidparry.factory.domain.agent;

import java.util.List;

/** How a system prompt is put together, the same for a pack and for the spec composed from it. */
final class SystemPrompts {

    private SystemPrompts() {
    }

    /**
     * {@code prompt}, then each skill under its {@code ## Skill: <title>} heading, in order, then
     * {@code profile}, the profile's instructions for the agent, when there are any.
     */
    static String compose(String prompt, List<Skill> skills, String profile) {
        StringBuilder composed = new StringBuilder(prompt);
        for (Skill skill : skills) {
            composed.append("\n\n## Skill: ").append(skill.title()).append('\n').append(skill.body());
        }
        if (!profile.isEmpty()) {
            composed.append("\n\n").append(profile);
        }
        return composed.toString();
    }
}
