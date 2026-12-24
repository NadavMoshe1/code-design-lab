package test;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;

public class MyFuture<V> {
    private V v;
    private boolean completed = false;
    private boolean failed = false;
    private final List<Runnable> actions = new ArrayList<>();

    public void set(V v) {
        complete(v, false);
    }

    public <R> MyFuture<R> thenDo(Function<V, R> function) {
        MyFuture<R> next = new MyFuture<>();

        addAction(() -> {
            if (failed) {
                next.complete(null, true);
                return;
            }

            R result;
            try {
                result = function.apply(v);
            } catch (RuntimeException e) {
                next.complete(null, true);
                return;
            }

            next.set(result);
        });

        return next;
    }

    public void finallyDo(Consumer<V> consumer) {
        addAction(() -> {
            if (!failed) {
                consumer.accept(v);
            }
        });
    }

    private void addAction(Runnable action) {
        if (completed) {
            action.run();
        } else {
            actions.add(action);
        }
    }

    private void complete(V value, boolean failed) {
        if (completed) {
            return;
        }

        this.v = value;
        this.failed = failed;
        completed = true;

        try {
            for (Runnable action : actions) {
                action.run();
            }
        } finally {
            actions.clear();
        }
    }
}
