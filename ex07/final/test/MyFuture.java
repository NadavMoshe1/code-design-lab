package test;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;

public class MyFuture<V> {
    private enum State { PENDING, SUCCEEDED, FAILED }

    private State state = State.PENDING;
    private V value;
    private final List<Runnable> pendingActions = new ArrayList<>();

    public void set(V value) {
        complete(State.SUCCEEDED, value);
    }

    public <R> MyFuture<R> thenDo(Function<V, R> function) {
        MyFuture<R> next = new MyFuture<>();

        onCompletion(() -> {
            if (state == State.FAILED) {
                next.fail();
                return;
            }

            R result;
            try {
                result = function.apply(value);
            } catch (RuntimeException e) {
                // A failed transformation leaves no result for the following steps.
                next.fail();
                return;
            }
            next.set(result);
        });

        return next;
    }

    public void finallyDo(Consumer<V> consumer) {
        onCompletion(() -> {
            if (state == State.SUCCEEDED) {
                consumer.accept(value);
            }
        });
    }

    private void onCompletion(Runnable action) {
        if (state == State.PENDING) {
            pendingActions.add(action);
        } else {
            // Only the newly registered action needs to run.
            action.run();
        }
    }

    private void fail() {
        complete(State.FAILED, null);
    }

    private void complete(State outcome, V result) {
        if (state != State.PENDING) {
            return;
        }

        value = result;
        state = outcome;
        try {
            for (Runnable action : pendingActions) {
                action.run();
            }
        } finally {
            pendingActions.clear();
        }
    }
}
