package com.davidparry.factory.adapter.gcp;

import java.util.Set;

import com.davidparry.factory.backend.BackendComponent;
import com.davidparry.factory.backend.FactoryModule;

/**
 * The gcp module: messages on Pub/Sub, the archive on Cloud Storage and secrets on Secret Manager as
 * {@code gcp}, and spend on Firestore as {@code firestore}.
 */
public final class GcpModule implements FactoryModule {

    @Override
    public String name() {
        return "gcp";
    }

    @Override
    public Set<String> backends(BackendComponent component) {
        return switch (component) {
            case MESSAGES, ARCHIVE, SECRETS -> Set.of("gcp");
            case SPEND -> Set.of("firestore");
            default -> Set.of();
        };
    }
}
