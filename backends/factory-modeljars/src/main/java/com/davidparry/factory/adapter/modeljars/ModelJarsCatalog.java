package com.davidparry.factory.adapter.modeljars;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Stream;

import com.integrallis.models.runtime.chat.ChatTemplate;
import org.modeljars.ModelJar;
import org.modeljars.ModelJarDescriptor;
import org.modeljars.ModelJarRegistry;
import org.modeljars.ModelRagQualification;
import org.modeljars.ModelRagQualificationRegistry;
import org.modeljars.ModelToolQualification;
import org.modeljars.ModelToolQualificationRegistry;
import org.modeljars.QualifiedChatTemplates;

/**
 * The ModelJars markers on the classpath, looked up only by a marker's full coordinate, never by an
 * alias or another version. A marker names its model by a Maven coordinate, pins the SHA-256 of its
 * weights and records the chat templates ModelJars qualified it with, which tell whether {@code think}
 * can switch; reading one loads no weights.
 */
final class ModelJarsCatalog {

    private final ModelJarRegistry markers;

    private final Function<ModelJarDescriptor, List<String>> qualifiedTemplates;

    /** {@code qualifiedTemplates} gives the template ids of the qualifications ModelJars runs a model on. */
    ModelJarsCatalog(ModelJarRegistry markers, Function<ModelJarDescriptor, List<String>> qualifiedTemplates) {
        this.markers = Objects.requireNonNull(markers, "markers");
        this.qualifiedTemplates = Objects.requireNonNull(qualifiedTemplates, "qualifiedTemplates");
    }

    /** The markers on the classpath, with the production-usable qualifications ModelJars ships for them. */
    static ModelJarsCatalog fromClasspath() {
        ModelRagQualificationRegistry rag = ModelRagQualificationRegistry.fromClasspath();
        ModelToolQualificationRegistry tools = ModelToolQualificationRegistry.fromClasspath();
        return new ModelJarsCatalog(ModelJarRegistry.fromClasspath(), marker -> Stream.concat(
                rag.qualificationsFor(marker).stream().filter(ModelRagQualification::productionUsable)
                    .map(ModelRagQualification::promptTemplate),
                tools.qualificationsFor(marker).stream().filter(ModelToolQualification::productionUsable)
                    .map(ModelToolQualification::promptTemplate))
            .toList());
    }

    /** The marker whose coordinate is exactly {@code coordinate}; empty for an alias, another version or no marker. */
    Optional<ModelJarDescriptor> marker(String coordinate) {
        return this.markers.resolve(ModelJar.of(coordinate))
            .filter(marker -> marker.markerCoordinate().toString().equals(coordinate));
    }

    /** Whether each template the model was qualified with has a form with and one without the thinking block. */
    boolean switchesThinking(ModelJarDescriptor marker) {
        List<ChatTemplate> templates = this.qualifiedTemplates.apply(marker).stream()
            .map(QualifiedChatTemplates::resolve)
            .toList();
        return !templates.isEmpty() && templates.stream().allMatch(ChatTemplates::switchable);
    }
}
