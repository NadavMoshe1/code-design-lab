# AI process

## How I used AI

I used ChatGPT (Codex) for Java implementation, tests and documentation. For a fresh review, I opened a separate Claude Code session. It compared the board’s behavior with its own implementation of the handout rules, introduced bugs to see which ones the tests caught and helped apply the fixes.

## Where I intervened

I focused on the board and dictionary, so I left out turns, seven-tile racks and challenge penalties.

I decided to address all five issues raised during the review.

| Finding | Change |
|---|---|
| Ten lookups of `HORN` triggered ten file searches. | The dictionary caches verified results. The same ten lookups now require one search. |
| The two searchers could disagree when one book was missing. | Both accept a match in any readable book, even if another book is unavailable. |
| The word `we'll` made `LL` a valid word. | The reader skips the whole token if it contains an apostrophe, a digit or an accented letter. |
| The original 36 tests missed 11 of 30 planted bugs. | The suite grew to 44 tests and caught all 46 bugs in the second round. |
| The Bloom filter was larger than the handout specified. | The [requirements review](requirements-review.md) and test F09 explain the choice. |

## My decision

I chose to verify each new Bloom filter match against the books before awarding points. This prevents a false positive from changing the score.

[Dictionary.isWord](src/bookscrabble/dictionary/Dictionary.java) reuses a verified answer when available. For a new word, a negative `query` skips the file search. A positive result triggers `challenge` to check the books.

## What I learned

With `GHOST`, I learned why checking the score alone is not enough. Zero points show that the board rejected the word. A second query checks whether the dictionary remembered the correct answer.

I also learned how Strategy lets me switch between LRU and LFU without changing `CacheManager`. Composition helped with search. `ParIOSearcher` coordinates the tasks and reuses the sequential searcher to read each file.
