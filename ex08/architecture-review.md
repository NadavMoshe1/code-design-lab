# Architecture Review

## What I agree with

- **One worker per Pipe — Accept.** This matches the exercise and ensures that the example with `filter`, `map` and `forEach` uses exactly three additional threads.
- **Bounded FIFO queue — Accept.** A thread-safe queue with a capacity of 100 preserves order and provides backpressure when a stage is slower than the previous one.
- **Generic chaining — Accept.** `filter` returns a `Pipe<E>`, `map` returns a `Pipe<R>`, and `forEach` is terminal. Using `Stoppable` for the successor avoids unnecessary casts during shutdown.
- **Blocking instead of polling — Accept.** Workers should sleep while waiting for data, rather than repeatedly checking whether their queue is empty.

## What needs improvement

- **Worker initialization — Partially accept.** The proposal does not explain what happens before a stage has an operation. The worker should wait until both an operation is configured and a value is available. The operation must be safely published to the worker.
- **Queue implementation — Partially accept.** A bounded blocking queue is a good idea, but a normal blocking `put` alone does not guarantee that external producers will wake up when `stop` is called. The final design should explicitly coordinate queue access with the stopped state.
- **Stop propagation — Partially accept.** Stopping downstream stages before waiting for workers is correct. However, the proposal should explain how blocked workers and producers are released. It should also ensure that no locks are held while joining workers, and that a worker cannot wait for itself to terminate.
- **Testing the result — Partially accept.** The example correctly produces a sum of 5, but `add` does not guarantee that processing has finished. A test needs a synchronization mechanism to observe the final sum reliably. Calling `stop` is not a way to drain pending values.

## Decisions before implementation

The exercise specifies immediate shutdown, but does not fully define what happens to queued data or to calls to `add` during or after shutdown. I decided that pending data can be discarded, blocked producers must be released, and adding to a stopped pipe should fail rather than block forever. An already running user callback may finish if it cannot be interrupted.

## Conclusion

I would keep the original architecture. The main changes are to make initialization, queue synchronization and shutdown behavior explicit. These changes do not require additional worker threads or changes to the generic pipeline structure.
