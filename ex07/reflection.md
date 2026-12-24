# Reflection

## What I expected

I expected a late `finallyDo` to receive the result immediately. I was concerned that adding it might also run the earlier steps again.

## What actually happened

Both versions passed all 12 checks. In one test, I registered a doubling step, called `set(5)` and then attached `finallyDo` to the doubled result. It received `10`, and a counter confirmed that the doubling step ran only once.

## Most important difference

The AI version used two flags, `completed` and `failed`. A failed step is also complete, so I had to check both flags to know whether a consumer could use the result.

## What I learned

With the sum starting at zero, both the doubled number and the updated sum were `84`. Starting at `5` made the difference visible. The output was `result1: 89`, confirming that the last action received the updated sum.

## What I changed

I replaced the two flags with a single state per future, `PENDING`, `SUCCEEDED` or `FAILED`. Now the consumer runs only when the state is `SUCCEEDED`. The public API stayed the same.

## What I would do next time

I would decide how to report errors. For `"abc"`, I had specified that the chain should stop without changing the sum or printing a result. I left open whether the caller should see the error, and both versions silently caught it.

## Exercise-specific insight

The original example calls `set` once, after the whole chain is ready. It never says what happens if an action is added later or if `set` is called twice.

Before asking the AI to write code, I decided that the first `set` runs all registered steps before returning, even without `finallyDo`. A late action runs immediately using the result of its stage. Earlier steps never run again, and further calls to `set` are ignored. Otherwise, simply adding a print action could add the same number to the sum twice.
