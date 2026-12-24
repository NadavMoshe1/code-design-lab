# behavior final
## What the example tells me

Before `set`, nothing runs or prints. Once a value arrives, each `thenDo` passes its result to the next action in order. The type can change along the way. `finallyDo` consumes the last value and ends the chain without returning a result. If it is the only action, it receives the original value.

With `set("42")`, the sum starts at zero, becomes `84` and the program prints `result1: 84` once. This example alone cannot tell me whether the last action received the doubled number or the updated sum. Starting at `5` makes the difference clear. The addition returns the updated sum, so I expect `result1: 89`.

## Decisions and reasons

- **No final action.** I expect `thenDo` to run even without `finallyDo` because `set` starts the chain. Removing the print action should still leave the sum at `84`.
- **Late actions.** After `set(5)`, the input is already available, so a newly added doubling action runs immediately and produces `10`. If I register the doubling action before `set(5)` and attach `finallyDo` to its result afterward, only the new action runs at that point. It receives `10` immediately. Replaying earlier steps could add to the sum twice.
- **Repeated calls.** I treat each future as one result. After `set(5)`, I ignore `set(8)`. This keeps the value consistent for early and late actions and avoids repeating side effects.
- **Completion time.** I assume the chain finishes before `set` returns. The exercise gives no separate way to wait, so this lets me check the sum immediately.
- **Failed conversion.** With `"abc"`, parsing produces no number to double. The chain stops, the sum stays at zero and nothing is printed. I leave exception reporting unspecified because the exercise only describes how successful results move through the chain.

## Scope

I would leave two cases out of the required tests. The exercise describes a single chain, so I would assume nothing about how multiple chains interact. It also gives no rule for accepting or rejecting `null` as an input or an intermediate result.
