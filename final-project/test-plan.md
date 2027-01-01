# Test plan

Run `.\run.bat test` on Windows or `sh run.sh test` on Linux or macOS from `final-project/`. The Java 21 run passed all 44 tests. The runner stops at the first failure and prints the test ID.

## Cases and expected results

| Tests | What to check |
|---|---|
| [T01–T04](tests/bookscrabble/board/BoardTests.java) | Draw two Bs from one bag and one B from another. All three references must match, with 96 and 97 tiles left respectively. Check letter counts, scores and draw weights. |
| [B01–B03, B10, B12](tests/bookscrabble/board/BoardTests.java) | Reject a missed center, conflicts, diagonal contact, out-of-bounds input and repeated moves. Contact counts from all four sides, but not with the move's own tiles. Invalid geometry should never call the dictionary. |
| [B04–B05](tests/bookscrabble/board/BoardTests.java) | Replay the [five moves](requirements-review.md#acceptance-example) for 88 points. Withhold FARMS while allowing PASTE. Expect zero and an unchanged board. Allow FARMS and retry for 25. |
| [B06–B09, B11](tests/bookscrabble/board/BoardTests.java) | Check both ends of a word, equal spellings in different columns, multiple bonuses and a single tile joining two runs. Compare all 225 bonus squares with the handout. |
| [C01–C06](tests/bookscrabble/cache/CacheTests.java) | With capacity two and `A A B C`, LRU evicts A and LFU evicts B. Check ties, repeated keys, probes that must not count as a use, and zero capacity. |
| [F01–F05, F09, F12](tests/bookscrabble/dictionary/DictionaryTests.java) | Check known filter bits, words that collide in only one hash, false positives and missing crossings. Compare a 256-bit filter with the default width. |
| [F06–F08](tests/bookscrabble/dictionary/DictionaryTests.java) | Restoring a missing book must allow a later successful search. A closed dictionary answers false, also for words it remembers. |
| [F10–F11](tests/bookscrabble/dictionary/DictionaryTests.java) | Fill the caches of a real dictionary to 400 and 100 words. Count file searches and filter answers to see which word was evicted. |
| [S01–S05](tests/bookscrabble/search/SearchTests.java) | Compare exact words, substrings and words split across buffers. In S02, hold the first reader until the second wins. The slow reader must receive an interrupt and the pool must handle another call. |
| [S06–S07](tests/bookscrabble/search/SearchTests.java) | Pair a readable book with a missing one, in both orders. Both searchers must agree. Check that `we'll`, `café` and `3rd` add no words. |
| [E01–E03](tests/bookscrabble/demo/IntegrationTests.java) | Run the same moves with both searchers. Compare every score and grid. Count file searches to verify that a found word is not searched again. |

## Why check GHOST twice?

The console demo uses a one-bit Bloom filter for this example. Once a book has been indexed, every word looks possible. The first query for `GHOST` therefore returns `true`. The word is missing from both books.

Two temporary copies of the code were used to check whether the tests catch different mistakes. Each copy changed one line in [Dictionary.java](src/bookscrabble/dictionary/Dictionary.java).

| Version | Points for GHOST | Next query | First failing test |
|---|---:|---|---|
| Submitted code | 0 | `false` | None |
| Skip `challenge` in `isWord` | 18 | `true` | F04 |
| Do not store the answer in `challenge` | 0 | `true` | F03 |

The last version rejects the move correctly but still calls the word possible. Checking the score alone would miss that bug.

## Can the tests fail?

An AI review planted one-line bugs in copies of the first version. Two had no practical effect. Of the other 30, 11 passed all 36 tests. Among them were a vertical word that touched nothing, LRU and LFU swapped in the dictionary, and a missing bonus square.

B11, B12, F10, F11, F12 and two new checks in F01 cover those cases. S06 and S07 cover behavior that changed after the review, and F09 backs the filter width. In a second round, the tests caught all 46 planted bugs.

## Desktop check

Click **Next example** six times. Expect 14, 14, 23, 48, 66 and 88 points. Reset the board, play HORN across at (7,5) and check for 14 points. This check is separate from the 44 automated tests. A script clicked through the same steps in a real window on Windows 11 and got these scores. Closing the window ended the process. The demo video is narrated over screenshots of the running game, the console and the code.
