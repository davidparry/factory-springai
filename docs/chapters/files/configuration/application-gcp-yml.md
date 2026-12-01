# application-gcp.yml

Spring Boot configuration in `factory-app`. Source: [factory-app/src/main/resources/application-gcp.yml](../../../../factory-app/src/main/resources/application-gcp.yml).

## The file

GCP adapters: Pub/Sub intake and status, Firestore spend, GCS archive, Secret Manager. They call Google's own APIs with Application Default Credentials for factory.gcp.project, which has to be set; E2E points factory.gcp.endpoint at floci-gcp.

Settings:

- `factory`: bound to [CloudProperties](../../config/CloudProperties.md).
- `factory.cloud` = `gcp`
- `factory.spend`

## Training

1. What is `application-gcp.yml` for?
2. Which settings does `application-gcp.yml` set?
3. Which tests run with the `gcp` profile?

### Answers

1. GCP adapters: Pub/Sub intake and status, Firestore spend, GCS archive, Secret Manager.
2. `factory.cloud`, `factory.spend`.
3. [E2EStack](../../../../factory-app/src/integration/java/com/davidparry/factory/e2e/E2EStack.java) name it.
