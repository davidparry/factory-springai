package com.davidparry.factory.backend;

import java.util.Arrays;
import java.util.List;

import org.springframework.boot.autoconfigure.condition.ConditionMessage;
import org.springframework.boot.autoconfigure.condition.ConditionOutcome;
import org.springframework.boot.autoconfigure.condition.SpringBootCondition;
import org.springframework.context.annotation.ConditionContext;
import org.springframework.core.annotation.MergedAnnotation;
import org.springframework.core.type.AnnotatedTypeMetadata;

/** Evaluates {@link ConditionalOnBackend} against the {@link BackendSelection}. */
final class OnBackendCondition extends SpringBootCondition {

    @Override
    public ConditionOutcome getMatchOutcome(ConditionContext context, AnnotatedTypeMetadata metadata) {
        MergedAnnotation<ConditionalOnBackend> annotation = metadata.getAnnotations().get(ConditionalOnBackend.class);
        List<String> wanted = List.of(annotation.getStringArray("value"));
        BackendComponent[] components = annotation.getEnumArray("component", BackendComponent.class);
        if (components.length == 0 && wanted.stream().anyMatch(name -> name.startsWith("!"))) {
            throw new IllegalStateException("@ConditionalOnBackend" + wanted + " negates a backend without naming "
                    + "a component, so it would match almost any configuration");
        }
        ConditionMessage.Builder message = ConditionMessage.forCondition(ConditionalOnBackend.class, wanted);
        BackendSelection selection = BackendSelection.from(context.getEnvironment());
        List<BackendChoice> choices = components.length == 0 ? selection.choices()
                : Arrays.stream(components).map(selection::choice).toList();
        for (BackendChoice choice : choices) {
            if (wanted.stream().anyMatch(choice::matches)) {
                return ConditionOutcome.match(message.because(describe(choice)));
            }
        }
        return ConditionOutcome.noMatch(message.because(String.join(", ",
                choices.stream().map(OnBackendCondition::describe).toList())));
    }

    private static String describe(BackendChoice choice) {
        return choice.component().id() + " uses " + (choice.backends().isEmpty() ? "none" : choice.backends());
    }
}
