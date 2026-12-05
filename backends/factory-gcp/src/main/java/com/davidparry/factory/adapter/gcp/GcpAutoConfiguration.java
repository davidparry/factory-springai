package com.davidparry.factory.adapter.gcp;

import java.io.IOException;
import java.net.URI;

import com.google.auth.Credentials;
import com.google.auth.oauth2.GoogleCredentials;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Lazy;

import com.davidparry.factory.backend.BackendComponent;
import com.davidparry.factory.backend.ConditionalOnBackend;
import com.davidparry.factory.config.CloudProperties;

/**
 * Pub/Sub for messages, Cloud Storage for the archive and Secret Manager for secrets when their
 * backend is {@code gcp}, and Firestore for spend when its backend is {@code firestore}. Core wraps
 * each in the run intake, notice, archive or secret source the domain uses, or in the token ledger
 * every instance shares. Pub/Sub, Cloud Storage and Secret Manager each get their own
 * {@link GcpHttp}: Google's host for that API, or the one emulator endpoint. Application Default
 * Credentials are looked up only for a service that calls Google, so an emulator never needs them.
 */
@AutoConfiguration
@ConditionalOnBackend({ "gcp", "firestore" })
@EnableConfigurationProperties(GcpProperties.class)
public class GcpAutoConfiguration {

    static final String CLOUD_PLATFORM = "https://www.googleapis.com/auth/cloud-platform";

    private final CredentialsLookup applicationDefault;

    public GcpAutoConfiguration() {
        this(GoogleCredentials::getApplicationDefault);
    }

    GcpAutoConfiguration(CredentialsLookup applicationDefault) {
        this.applicationDefault = applicationDefault;
    }

    /** Looked up only when a bean calls Google itself, so an emulator never needs them. */
    @Bean
    @Lazy
    @ConditionalOnMissingBean
    Credentials gcpCredentials() {
        return scoped(this.applicationDefault);
    }

    /** What {@code lookup} finds, scoped to Google Cloud; finding none says what to set. */
    static Credentials scoped(CredentialsLookup lookup) {
        try {
            return lookup.find().createScoped(CLOUD_PLATFORM);
        }
        catch (IOException ex) {
            throw new IllegalStateException("The GCP adapters found no Application Default Credentials. Set "
                    + "GOOGLE_APPLICATION_CREDENTIALS, run on Google Cloud, or set factory.gcp.endpoint for an emulator",
                    ex);
        }
    }

    @Bean
    @ConditionalOnBackend(component = BackendComponent.MESSAGES, value = "gcp")
    GcpHttp gcpPubSub(GcpProperties gcp, ObjectProvider<Credentials> credentials) {
        return http(gcp, GcpHttp.PUBSUB, credentials);
    }

    @Bean
    @ConditionalOnBackend(component = BackendComponent.ARCHIVE, value = "gcp")
    GcpHttp gcpStorage(GcpProperties gcp, ObjectProvider<Credentials> credentials) {
        return http(gcp, GcpHttp.STORAGE, credentials);
    }

    @Bean
    @ConditionalOnBackend(component = BackendComponent.SECRETS, value = "gcp")
    GcpHttp gcpSecretManager(GcpProperties gcp, ObjectProvider<Credentials> credentials) {
        return http(gcp, GcpHttp.SECRET_MANAGER, credentials);
    }

    @Bean
    @ConditionalOnBackend(component = BackendComponent.MESSAGES, value = "gcp")
    PubSubMessageQueue gcpIntakeQueue(@Qualifier("gcpPubSub") GcpHttp pubSub, GcpProperties gcp,
            CloudProperties properties) {
        return new PubSubMessageQueue(pubSub, gcp.requiredProject(), properties.getMessages().getQueue());
    }

    @Bean
    @ConditionalOnBackend(component = BackendComponent.MESSAGES, value = "gcp")
    PubSubMessageTopic gcpStatusTopic(@Qualifier("gcpPubSub") GcpHttp pubSub, GcpProperties gcp,
            CloudProperties properties) {
        return new PubSubMessageTopic(pubSub, gcp.requiredProject(), properties.getMessages().getTopic());
    }

    @Bean
    @ConditionalOnBackend(component = BackendComponent.ARCHIVE, value = "gcp")
    GcsObjectStore gcpObjects(@Qualifier("gcpStorage") GcpHttp storage, GcpProperties gcp) {
        return new GcsObjectStore(storage, gcp.requiredProject());
    }

    @Bean
    @ConditionalOnBackend(component = BackendComponent.SECRETS, value = "gcp")
    GcpSecretReader gcpSecrets(@Qualifier("gcpSecretManager") GcpHttp secretManager, GcpProperties gcp) {
        return new GcpSecretReader(secretManager, gcp.requiredProject());
    }

    @Bean(destroyMethod = "close")
    @ConditionalOnBackend(component = BackendComponent.SPEND, value = "firestore")
    FirestoreSpendStore firestoreSpendStore(GcpProperties gcp, ObjectProvider<Credentials> credentials) {
        return gcp.emulated() ? FirestoreSpendStore.emulator(gcp.getEndpoint(), gcp.requiredProject())
                : FirestoreSpendStore.google(gcp.requiredProject(), credentials.getObject());
    }

    private static GcpHttp http(GcpProperties gcp, URI google, ObjectProvider<Credentials> credentials) {
        return gcp.emulated() ? GcpHttp.emulator(gcp.getEndpoint()) : GcpHttp.google(google, credentials.getObject());
    }

    @FunctionalInterface
    interface CredentialsLookup {

        GoogleCredentials find() throws IOException;
    }
}
