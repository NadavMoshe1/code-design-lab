# behavior human

1. If I add actions but never call `set`, nothing runs and nothing is printed.
2. If I build the chain first and then call `set`, the actions run in order. Each `thenDo` passes its result to the next action.
3. In the example, `"42"` becomes the number `42` and then `84`. Since `sum[0]` starts at zero, it becomes `84`. The last action prints `result1: 84` once.
4. If I use only `finallyDo`, it gets the original value passed to `set`. It ends the chain and returns no value.

## My assumptions for other cases

5. If I call `set(5)` first and then add an action that doubles the value, it runs right away and gives `10`.
6. If I add the doubling action, call `set(5)`, and only then add `finallyDo` to the same chain, it gets `10` right away. The doubling action does not run again.
7. If I call `set(5)` and then `set(8)` on the same future, the first value stays and the actions do not run again.
8. If I pass `"abc"` to the example, the conversion to a number fails. The sum stays at zero and no result is printed.
