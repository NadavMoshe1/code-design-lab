
## Components and ownership

Each `Pipe<E>` represents one stage. It owns a thread-safe FIFO queue with room for 100 values of type `E`, one worker thread, and the operation that worker applies to each value. It also tracks whether it has stopped and holds a reference to its successor, if one exists.

The caller builds the chain before adding data and keeps the first pipe as the entry point. Each operation configures the **current** pipe. The pipe returned by `filter` or `map` is the **next** stage, ready to receive its own operation.

## Chaining and generic type flow

| Operation on `Pipe<E>` | What the current worker does | What the caller receives |
| --- | --- | --- |
| `filter` | Tests each value and forwards it unchanged when the predicate is true. | A new `Pipe<E>` |
| `map` | Applies a function from `E` to `R` and forwards the result. | A new `Pipe<R>` |
| `forEach` | Passes each value to the consumer. The chain ends here. | `void` |

The forwarding operation knows the exact input type of the next pipe. For shutdown, the current stage only needs the successor's `Stoppable` interface. This lets `stop` cross a type change without casting any values.

## Threads and data flow

`add` places a value in the receiving pipe's queue. If the queue is full, the caller waits for space. The same rule applies when an upstream worker forwards a value, so a slow consumer can slow down earlier stages.

Each worker waits without polling when its queue is empty. It processes one value at a time in FIFO order. Different stages can work on different values concurrently. The number of workers equals the number of pipes, regardless of how many values arrive.

### MainTrain1 pipeline with sample input

| Stage | Input in order | Result |
| --- | --- | --- |
| 1. `Pipe<String>` — filter by length under 4 | `"cat"`, `"tree"`, `"hi"` | Forwards `"cat"` and `"hi"`. |
| 2. `Pipe<String>` — map to length | `"cat"`, `"hi"` | Forwards `3` and `2`. |
| 3. `Pipe<Integer>` — add to `sum[0]` | `3`, `2` | The sum goes from 0 to 3 to 5. |

This chain needs exactly three workers. Only the third worker updates the sum. Because `add` only queues a value, a test must wait for the consumer to process both lengths before checking the sum.

## Stop propagation

Every pipe implements `Stoppable`. Calling `stop` requests immediate cancellation of that stage and every stage after it. Each stage marks itself stopped, wakes its worker and any producers waiting on its queue, and passes the request to its successor. Propagation ends at the last stage and never travels upstream.

A worker must be able to exit even when it is waiting for input or blocked while forwarding to a full queue. All affected stages receive the stop request before the caller waits for workers to exit. Pending values may be discarded. A callback already running may need to return before its worker can exit.

Stopping the first pipe in the example shuts down all three workers. Calling `stop` again is harmless.
