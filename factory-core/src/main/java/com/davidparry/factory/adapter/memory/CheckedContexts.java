package com.davidparry.factory.adapter.memory;

import java.util.Objects;

import com.embabel.agent.core.Context;
import com.embabel.agent.spi.ContextRepository;

/**
 * A backend's contexts, whose failures name the context they were reading or writing and keep the
 * driver's error as their cause, but never quote its objects. A refusal the repository means, a
 * version that moved or a context over a size limit, is passed on as it is.
 */
public final class CheckedContexts implements ContextRepository {

    private final ContextRepository contexts;

    public CheckedContexts(ContextRepository contexts) {
        this.contexts = Objects.requireNonNull(contexts, "contexts");
    }

    @Override
    public Context create() {
        return CheckedSnapshots.call("A new memory context could not be written", this.contexts::create);
    }

    @Override
    public Context createWithId(String id) {
        return CheckedSnapshots.call(failure(id, "written"), () -> this.contexts.createWithId(id));
    }

    @Override
    public Context save(Context context) {
        Objects.requireNonNull(context, "context");
        return CheckedSnapshots.call(failure(context.getId(), "written"), () -> this.contexts.save(context));
    }

    @Override
    public Context findById(String id) {
        return CheckedSnapshots.call(failure(id, "read"), () -> this.contexts.findById(id));
    }

    @Override
    public void delete(Context context) {
        Objects.requireNonNull(context, "context");
        CheckedSnapshots.call(failure(context.getId(), "deleted"), () -> {
            this.contexts.delete(context);
            return null;
        });
    }

    private static String failure(String id, String what) {
        return "Memory context '%s' could not be %s".formatted(id, what);
    }
}
