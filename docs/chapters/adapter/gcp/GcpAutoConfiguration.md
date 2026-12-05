# GcpAutoConfiguration

Package `com.davidparry.factory.adapter.gcp`. Source: [backends/factory-gcp/src/main/java/com/davidparry/factory/adapter/gcp/GcpAutoConfiguration.java](../../../../backends/factory-gcp/src/main/java/com/davidparry/factory/adapter/gcp/GcpAutoConfiguration.java).

## The type

Pub/Sub for messages, Cloud Storage for the archive and Secret Manager for secrets when their backend is `gcp`, and Firestore for spend when its backend is `firestore`. Core wraps each in the run intake, notice, archive or secret source the domain uses, or in the token ledger every instance shares. Pub/Sub, Cloud Storage and Secret Manager each get their own `GcpHttp`: Google's host for that API, or the one emulator endpoint. Application Default Credentials are looked up only for a service that calls Google, so an emulator never needs them.

Annotations: `@AutoConfiguration`, `@ConditionalOnBackend({ "gcp", "firestore" })`, `@EnableConfigurationProperties(GcpProperties.class)`.

Public surface:

- `GcpAutoConfiguration()`

Beans:

- `Credentials gcpCredentials()` when `@ConditionalOnMissingBean`: Looked up only when a bean calls Google itself, so an emulator never needs them.
- `GcpHttp gcpPubSub(GcpProperties gcp, ObjectProvider<Credentials> credentials)` when `@ConditionalOnBackend(component = BackendComponent.MESSAGES, value = "gcp")`
- `GcpHttp gcpStorage(GcpProperties gcp, ObjectProvider<Credentials> credentials)` when `@ConditionalOnBackend(component = BackendComponent.ARCHIVE, value = "gcp")`
- `GcpHttp gcpSecretManager(GcpProperties gcp, ObjectProvider<Credentials> credentials)` when `@ConditionalOnBackend(component = BackendComponent.SECRETS, value = "gcp")`
- `PubSubMessageQueue gcpIntakeQueue(GcpHttp pubSub, GcpProperties gcp, CloudProperties properties)` when `@ConditionalOnBackend(component = BackendComponent.MESSAGES, value = "gcp")`
- `PubSubMessageTopic gcpStatusTopic(GcpHttp pubSub, GcpProperties gcp, CloudProperties properties)` when `@ConditionalOnBackend(component = BackendComponent.MESSAGES, value = "gcp")`
- `GcsObjectStore gcpObjects(GcpHttp storage, GcpProperties gcp)` when `@ConditionalOnBackend(component = BackendComponent.ARCHIVE, value = "gcp")`
- `GcpSecretReader gcpSecrets(GcpHttp secretManager, GcpProperties gcp)` when `@ConditionalOnBackend(component = BackendComponent.SECRETS, value = "gcp")`
- `FirestoreSpendStore firestoreSpendStore(GcpProperties gcp, ObjectProvider<Credentials> credentials)` when `@ConditionalOnBackend(component = BackendComponent.SPEND, value = "firestore")`

Registered as an auto-configuration in [META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports](../../../../backends/factory-gcp/src/main/resources/META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports).

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Google Auth Library `Credentials`.** Google credentials, which GcpAutoConfiguration looks up only for a service that calls Google. GcpHttp asks them for each call's request metadata, which carries the bearer token, and the Firestore client takes them in its options. With an emulator endpoint none are looked up. GcpAutoConfiguration uses `Credentials` in this file.
- **Google Auth Library `GoogleCredentials`.** `getApplicationDefault()` reads `GOOGLE_APPLICATION_CREDENTIALS`, the gcloud login, or the metadata server on Google Cloud, scoped to `cloud-platform`. GcpAutoConfiguration uses `GoogleCredentials` in this file.
- **Spring Framework.** Beans and their wiring, lifecycle callbacks such as SmartLifecycle, the environment, resources, conversion, transactions, and the RestClient that Spring AI's Ollama client sends its calls through. The factory uses these to wire adapters and to read HTTP failures. The domain does not import them. GcpAutoConfiguration uses `ObjectProvider` in this file.
- **Spring Boot.** Starts the process, serves HTTP and the actuator endpoints, binds application.yml onto @ConfigurationProperties classes, and auto-configures beans under conditions, among them the factory's own @ConditionalOnBackend. The admin API's token filter is a servlet filter. GcpAutoConfiguration uses `AutoConfiguration` in this file.
- **JDK `java.net.http`.** The JDK's own HTTP client. GcpHttp sends every GCP REST call through one, on Google or on an emulator, with a 10-second connect timeout and a 30-second request timeout, so the Pub/Sub, Cloud Storage and Secret Manager adapters need no Google REST SDK. ProviderFailureClassifier reads its HttpTimeoutException as a timeout. GcpAutoConfiguration does not import the JDK client. It uses GcpHttp, which holds the HttpClient.

## Training

1. What is `GcpAutoConfiguration` responsible for?
2. Which beans does `GcpAutoConfiguration` define?
3. What does the test `withoutAnEndpointEachServiceCallsGoogle` cover?

### Answers

1. Pub/Sub for messages, Cloud Storage for the archive and Secret Manager for secrets when their backend is `gcp`, and Firestore for spend when its backend is `firestore`.
2. `gcpCredentials`, `gcpPubSub`, `gcpStorage`, `gcpSecretManager`, `gcpIntakeQueue`, `gcpStatusTopic`, `gcpObjects`, `gcpSecrets`, `firestoreSpendStore`.
3. `withoutAnEndpointEachServiceCallsGoogle` in [backends/factory-gcp/src/integration/java/com/davidparry/factory/adapter/gcp/GcpAutoConfigurationIT.java](../../../../backends/factory-gcp/src/integration/java/com/davidparry/factory/adapter/gcp/GcpAutoConfigurationIT.java): Without an endpoint each service calls Google's own host. The secret reader, the archive and the spend store call nothing until they are used, so the context starts offline on a fixed token. Other tests in that file: `gcpAndFirestorePutEachComponentOnItsGcpPort`, `eachComponentChoosesGcpOnItsOwn`, `otherBackendsLeaveTheModuleOut`, `anEmulatorNeverLooksUpGoogleCredentials`, `withoutAProjectStartupFails`. Tests in [backends/factory-gcp/src/test/java/com/davidparry/factory/adapter/gcp/GcpAutoConfigurationTest.java](../../../../backends/factory-gcp/src/test/java/com/davidparry/factory/adapter/gcp/GcpAutoConfigurationTest.java): `credentialsFoundAreScopedToGoogleCloud`, `theCredentialsBeanIsWhatTheApplicationDefaultLookupFindsScoped`, `noCredentialsSaysWhatToSet`.
