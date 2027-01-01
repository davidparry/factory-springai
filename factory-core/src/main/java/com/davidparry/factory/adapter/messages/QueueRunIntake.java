package com.davidparry.factory.adapter.messages;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.davidparry.factory.domain.run.IntakeMessage;
import com.davidparry.factory.domain.run.RunIntake;

/**
 * The {@link RunIntake} over a {@link MessageQueue}, used when the messages backend is not
 * {@code local}. Each message is sent as its {@link IntakeCodec} JSON and nothing from the prompt
 * is added; a poll decodes the bodies in the order the queue hands them out. An unreadable body
 * is logged and skipped: the queue has already handed out the batch.
 */
public final class QueueRunIntake implements RunIntake {

    private static final Logger log = LoggerFactory.getLogger(QueueRunIntake.class);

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
        List<IntakeMessage> messages = new ArrayList<>();
        for (String body : this.queue.receive(max)) {
            try {
                IntakeMessage message = this.codec.decode(body);
                if (message == null) {
                    log.warn("Skipping an empty intake message");
                }
                else {
                    messages.add(message);
                }
            }
            catch (IllegalStateException malformed) {
                log.warn("Skipping an unreadable intake message");
            }
        }
        return List.copyOf(messages);
    }
}
