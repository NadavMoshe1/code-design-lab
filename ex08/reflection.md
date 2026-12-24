# Reflection

## What I expected

I expected the architecture to guide the Developer toward a generic and thread-safe pipeline.

## What actually happened

The Developer followed the architecture, and the Reviewer found no major defects. All reported tests passed.

## Most important difference

Handling blocked threads during shutdown was more complex than implementing the pipeline operations.

## What I learned

I learned that defining concurrency and shutdown behavior before implementation helps prevent problems.

## What I changed

I clarified queue synchronization and shutdown in the architecture, and documented callback exceptions and in-flight items after the review.

## What I would do next time

I would define exception handling earlier and use synchronized tests instead of relying on Thread.sleep().

## Exercise-specific insight

The handoff was clear enough for the Developer to implement the intended design. Before implementation, I clarified that stop discards pending items, releases blocked producers and rejects new additions. Callback exception handling was still missing. The pipeline example was useful, and no major information was unnecessary.
