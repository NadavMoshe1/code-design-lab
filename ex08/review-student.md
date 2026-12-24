# Student Review

## Finding 1 – Test synchronization

**Partially accepted.** We agree that `Thread.sleep()` does not guarantee completion or visibility of the result. However, `MainTrain1.java` was provided with the exercise, so we decided to leave it unchanged. Additional tests should use a `CountDownLatch` instead of relying on sleep.

## Finding 2 – Shutdown and running callbacks

**Accepted.** Java cannot safely force a callback to terminate if it ignores interruption. We kept cooperative cancellation and clarified in the code that a dequeued item is already in-flight and may finish after `stop()` is requested. An external caller still waits for the workers to terminate.

## Finding 3 – Recursive shutdown

**Rejected.** We agree that recursion could cause a stack overflow in an extremely long pipeline, but this is an unlikely case for the exercise. We decided to keep the existing implementation rather than add complexity for this edge case.

## Finding 4 – Callback exceptions

**Accepted.** The exception-handling policy was not explicitly documented. We added a comment explaining that an unchecked callback failure stops the current stage and its successors, leaves upstream stages active, and is rethrown on the worker thread. The behavior itself remains unchanged.

## Final decision

We kept the original implementation because the review did not identify a blocking defect for the intended usage. We clarified the shutdown and exception-handling behavior in `Pipe.java` and left the provided test and interface unchanged.
