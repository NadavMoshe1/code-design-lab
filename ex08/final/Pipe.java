package test;

import java.util.LinkedList;
import java.util.Objects;
import java.util.Queue;
import java.util.concurrent.locks.Condition;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;

public class Pipe<E> implements Stoppable {
    private static final int CAPACITY = 100;

    // A worker may stop its own pipeline from inside a callback.
    private static final class Worker extends Thread {
        Worker(Runnable task) {
            super(task);
        }
    }

    private final Worker worker;
    private final ReentrantLock lock = new ReentrantLock();
    private final Condition workAvailable = lock.newCondition();
    private final Condition notFull = lock.newCondition();
    private final Queue<E> queue = new LinkedList<>();

    private Consumer<E> operation;
    private Stoppable successor;
    private boolean stopped;

    public Pipe() {
        worker = new Worker(this::process);
        worker.start();
    }

    public Pipe<E> filter(Predicate<E> predicate) {
        Objects.requireNonNull(predicate);
        return connect((value, next) -> {
            if (predicate.test(value)) {
                next.enqueue(value);
            }
        });
    }

    public <R> Pipe<R> map(Function<E, R> mapper) {
        Objects.requireNonNull(mapper);
        return connect((value, next) -> next.enqueue(mapper.apply(value)));
    }

    private <R> Pipe<R> connect(BiConsumer<E, Pipe<R>> forward) {
        lock.lock();
        try {
            checkConfigurable();
            Pipe<R> next = new Pipe<>();
            successor = next;
            operation = value -> forward.accept(value, next);
            workAvailable.signal();
            return next;
        } finally {
            lock.unlock();
        }
    }

    public void forEach(Consumer<E> consumer) {
        Objects.requireNonNull(consumer);
        lock.lock();
        try {
            checkConfigurable();
            operation = consumer;
            workAvailable.signal();
        } finally {
            lock.unlock();
        }
    }

    private void checkConfigurable() {
        if (stopped || operation != null) {
            throw new IllegalStateException("Pipe is stopped or already configured");
        }
    }

    public void add(E value) {
        if (!enqueue(value)) {
            throw new IllegalStateException("Pipe is stopped or add was interrupted");
        }
    }

    // A stopped successor rejects forwarding without stopping the sender.
    private boolean enqueue(E value) {
        lock.lock();
        try {
            while (!stopped && queue.size() == CAPACITY) {
                notFull.await();
            }
            if (stopped) {
                return false;
            }
            queue.add(value);
            workAvailable.signal();
            return true;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        } finally {
            lock.unlock();
        }
    }

    private void process() {
        while (true) {
            E value;
            Consumer<E> action;
            lock.lock();
            try {
                while (!stopped && (operation == null || queue.isEmpty())) {
                    workAvailable.awaitUninterruptibly();
                }
                if (stopped) {
                    return;
                }
                // A dequeued value is in-flight and may finish after stop().
                value = queue.remove();
                action = operation;
                notFull.signal();
            } finally {
                lock.unlock();
            }

            // A callback or a full downstream queue must not hold this lock.
            try {
                action.accept(value);
            } catch (RuntimeException | Error failure) {
                // An unchecked callback failure cancels this stage and its
                // successors, leaves upstream stages active, and is rethrown.
                stop();
                throw failure;
            }
        }
    }

    @Override
    public void stop() {
        Stoppable next;
        lock.lock();
        try {
            stopped = true;
            queue.clear();
            notFull.signalAll();
            workAvailable.signalAll();
            next = successor;
        } finally {
            lock.unlock();
        }

        // Cancel the entire suffix before joining any of its workers.
        worker.interrupt();
        if (next != null) {
            next.stop();
        }
        // External callers wait for cooperative callback termination.
        if (!(Thread.currentThread() instanceof Worker)) {
            awaitTermination();
        }
    }

    private void awaitTermination() {
        boolean interrupted = false;
        while (worker.isAlive()) {
            try {
                worker.join();
            } catch (InterruptedException e) {
                interrupted = true;
            }
        }
        if (interrupted) {
            Thread.currentThread().interrupt();
        }
    }
}
