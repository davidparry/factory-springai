package com.davidparry.factory.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * The queue, topic and bucket names the run's messages and archive use on any backend other than
 * {@code local}: every messages module reads {@code factory.messages.queue} and
 * {@code factory.messages.topic}, and {@link CloudConfig} archives into
 * {@code factory.archive.bucket}. Which backend serves each is chosen by {@code BackendSelection},
 * not here. {@code factory.secrets.name} binds here too, but no production code reads it.
 */
@ConfigurationProperties("factory")
public class CloudProperties {

    private final Messages messages = new Messages();

    private final Archive archive = new Archive();

    private final Secrets secrets = new Secrets();

    public Messages getMessages() {
        return this.messages;
    }

    public Archive getArchive() {
        return this.archive;
    }

    public Secrets getSecrets() {
        return this.secrets;
    }

    public static class Messages {

        private String queue = "factory-runs";

        private String topic = "factory-run-status";

        public String getQueue() {
            return this.queue;
        }

        public void setQueue(String queue) {
            this.queue = queue;
        }

        public String getTopic() {
            return this.topic;
        }

        public void setTopic(String topic) {
            this.topic = topic;
        }
    }

    public static class Archive {

        private String bucket = "factory-runs";

        public String getBucket() {
            return this.bucket;
        }

        public void setBucket(String bucket) {
            this.bucket = bucket;
        }
    }

    public static class Secrets {

        private String name = "factory-model-key";

        public String getName() {
            return this.name;
        }

        public void setName(String name) {
            this.name = name;
        }
    }
}
