package com.davidparry.factory.adapter.messages;

import java.util.List;
import java.util.Objects;

import com.davidparry.factory.domain.run.IntakeMessage;
import com.davidparry.factory.domain.run.RunIntake;

/**
 * The {@link RunIntake} over a {@link MessageQueue}, used when the messages backend is not
 * {@code local}. Each message is sent as its {@link IntakeCodec} JSON and nothing from the prompt
 * is added; a poll decodes the bodies in the order the queue hands them out.
 */
public final class QueueRunIntake implements RunIntake {

    private final MessageQueue queue;

    private final IntakeCodec codec;

    public QueueRunIntake(MessageQueue queue, IntakeCodec codec) {
        this.queue = Objects.requireNonNull(queue, "queue");
        this.codec = Objects.requireNonNull(codec, "codec");
    }

    @Override
    public void send(IntakeMessage message) {
        this.queue.send(this.codec.encode(message));
    }

    @Override
    public List<IntakeMessage> poll(int max) {
        return this.queue.receive(max).stream().map(this.codec::decode).toList();
    }
}
