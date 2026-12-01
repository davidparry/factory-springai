package com.davidparry.factory.adapter.messages;

import java.util.Objects;

import com.davidparry.factory.domain.run.RunNotice;
import com.davidparry.factory.domain.run.StatusNotice;

/**
 * The {@link RunNotice} used when the messages backend is not {@code local}: each status notice is
 * published to one {@link MessageTopic} as its {@link NoticeCodec} JSON.
 */
public final class TopicRunNotice implements RunNotice {

    private final MessageTopic topic;

    private final NoticeCodec codec;

    public TopicRunNotice(MessageTopic topic, NoticeCodec codec) {
        this.topic = Objects.requireNonNull(topic, "topic");
        this.codec = Objects.requireNonNull(codec, "codec");
    }

    @Override
    public void publish(StatusNotice notice) {
        this.topic.publish(this.codec.encode(notice));
    }
}
