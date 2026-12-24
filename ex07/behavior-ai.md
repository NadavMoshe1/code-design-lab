# behavior ai


## What the exercise specifies

- Registering a chain before `set` has no visible effect yet. In the example, `sum[0]` stays at `0` and nothing is printed.
- Calling `set` starts the chain. Each `thenDo` receives the previous step's result in order and may return a value of a different type.
- `finallyDo` ends the chain. It consumes the last result and returns no value.

In the example, `"42"` becomes the integer `42`, which doubles to `84`. The third step adds `84` to `sum[0]` and passes the updated sum to `finallyDo`. The output is `result1: 84`. If the sum started at `5`, the same chain would print `result1: 89`.

## What the exercise leaves open

| Case | Open question |
| --- | --- |
| Repeated `set` | If a second value arrives, does the chain run again, ignore it, or report an error? |
| Late registration | If a step is added after `set`, does it receive the value already supplied? |
| No `finallyDo` | Does a `thenDo` that changes `sum[0]` still run when the chain has no final action? |
| Multiple chains | If two chains start from the same future, do both receive the original value? If so, is their order guaranteed? |
| Failed step | If parsing `"abc"` fails, does the caller of `set` see the error? Do any later steps run, including `finallyDo`? |
| Null values | Can `set` receive `null`? If a step returns `null`, does the next step receive it? |
| Completion time | Can the caller rely on the sum being updated and the output printed by the time `set` returns? |
