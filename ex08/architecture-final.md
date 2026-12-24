# Final Architecture

## Components and ownership

Each `Pipe<E>` implements `Stoppable` and represents a single stage in the pipeline. It owns:

- A FIFO queue of up to 100 elements of type `E`.
- One worker thread, started when the pipe is created.
- One processing operation, configured once by `filter`, `map` or `forEach`.
- An optional successor, stored as `Stoppable` for shutdown propagation.
- A stopped flag and synchronization mechanisms for queue access and operation configuration.

The caller builds the pipeline before adding data. Each intermediate operation configures the current pipe and creates the next one. No additional management threads are needed.

## Generic chaining

| Method | Current stage behavior | Return type |
| --- | --- | --- |
| `filter(Predicate<E>)` | Forwards values that satisfy the predicate. | `Pipe<E>` |
| `map(Function<E, R>)` | Transforms each value and forwards the result. | `Pipe<R>` |
| `forEach(Consumer<E>)` | Consumes each value without forwarding. | `void` |
| `add(E)` | Inserts a value into the bounded queue. | `void` |
| `stop()` | Stops this stage and all following stages. | `void` |

The forwarding operation captures a correctly typed successor, while the `Stoppable` reference is used only for shutdown. This allows the pipeline to change types without unsafe casts.

## Thread synchronization and data flow

A bounded FIFO buffer protected by a `ReentrantLock` and conditions is used. The same lock protects the stopped flag, the configured operation and the successor reference.

The worker waits until an operation is configured and the queue contains data, or until the pipe is stopped. It removes one value, signals producers that space is available, releases the lock and executes the operation. User callbacks and forwarding are performed outside the lock.

The `add` method waits on a condition while the queue is full and the pipe is active. After waking, it checks the conditions again before inserting. Adding a value signals the worker. Configuration also signals the worker so it can begin processing. An external `add` on a stopped pipe, including one released by shutdown, throws an `IllegalStateException`. Internal forwarding to a stopped successor discards the value and does not stop an upstream stage.

This design avoids busy waiting, safely publishes the operation and preserves FIFO processing in each stage. Backpressure is propagated naturally when the next queue is full.

## Shutdown

Calling `stop` marks the current pipe and every downstream pipe as stopped, clears their pending queues and signals all waiting producers and workers. Each affected worker is also interrupted to release it if it is blocked while forwarding a value. All affected stages receive the cancellation request before any worker is joined.

An external caller then joins the affected workers without holding any queue lock. If `stop` is called from a pipeline worker, it requests cancellation without joining, to avoid self-join or circular waiting. Repeated calls are safe. Shutdown never propagates upstream.

Shutdown cancels pending work rather than draining the pipeline. A callback that is already executing may finish before its worker exits; Java cannot safely force an arbitrary callback to terminate.

## MainTrain1 example

```java
Pipe<String> ps = new Pipe<String>();
int[] sum = {0};
ps.filter(s -> s.length() < 4)
  .map(s -> s.length())
  .forEach(x -> sum[0] += x);
```

For the inputs `"cat"`, `"tree"` and `"hi"`, the first stage forwards `"cat"` and `"hi"`, the second stage produces `3` and `2`, and the third stage updates the sum to 5. Exactly three workers are created, one for each pipe.

## Verification plan

- Check that the number of additional workers equals the number of pipes.
- Check filtering, mapping, FIFO order and generic type changes with different pipelines.
- Use synchronization in tests to verify completed asynchronous results.
- Verify that a full queue blocks producers and that processing releases them.
- Verify that stopping empty or full queues releases waiting threads and terminates the affected workers.
- Verify that stopping a middle stage does not stop earlier stages, and that repeated calls to `stop` are safe.

The shutdown behavior for pending values and rejected additions is an explicit design decision because the exercise does not define these cases in detail.
