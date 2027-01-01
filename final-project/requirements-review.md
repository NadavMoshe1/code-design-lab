# Requirements review

The updated brief sets the design constraints. The original Hebrew handout, pages 1–11, supplies the rules and examples. The two milestones run together here.

| ID | Source and open question | Decision and reason |
|---|---|---|
| T | pp. 1, 4–5. Does a bag contain 98 Java objects? Can a caller change the counts? | There are 98 draws and 26 immutable letter values. Each bag owns its counts. Return copies of mutable arrays, including board rows. |
| B1 | pp. 3, 5–6. FARM shows both a shared R and a missing tile. Is adjacency enough? | Accept a matching letter or a null slot over an existing tile. Also allow side contact, as in PASTE. Reject diagonal contact, empty placeholders, conflicts and moves that add nothing. |
| B2 | pp. 5–6. Is the supplied span always the word to check? | Expand both ends to a maximal run. Inspect perpendicular runs only at new positions. A single tile completing a longer word does not introduce an extra one-letter word. |
| B3 | pp. 2–4. Can a bonus apply again? | The example settles this. FARM scores 9, so the star is spent. BE scores 6 and PI scores 10, so the older E and P still get their ordinary triple-letter bonuses in new runs. Using each bonus once would give 16 for both of the last two moves. |
| B4 | p. 6 says to temporarily return true. p. 11 connects the dictionary. What if just one cross-word fails? | The integrated board checks all formed words before publishing any tile. One rejection cancels the entire move. No always-true production dictionary. |
| C | pp. 7–8. Does a membership probe change priority? Can the arriving entry be evicted? | Keep the public probe pure. The dictionary records each hit through add. Insert before eviction as specified. LFU breaks ties by first insertion, so a new, rare entry may immediately lose. |
| F1 | p. 10 stores every filter answer in a cache. What if a positive answer is wrong? | A filter hit is a guess, so it is returned but not stored. The caches hold facts only. A word enters one after a clear filter bit rules it out, or after a completed search. No cached answer ever has to be taken back. |
| F2 | pp. 7, 10. A player may challenge a word for a bonus or a penalty. What if nobody does? | A false positive would score. The board therefore verifies each new word itself. `query` and `challenge` stay public for a game that adds the bonus and the penalty. |
| F3 | p. 10 asks for 256 bits. Is that enough? | Not for books. After 30,000 distinct words all 256 bits are set and every word looks possible. The default has 1,048,576 bits (128 KiB) and wrongly accepts about 0.3% of the missing words. |
| S1 | pp. 10–11. Does CAT match catalog? Does "we'll" contain LL? | No to both. Indexing and search share one tokenizer. A token with an apostrophe, a digit or an accented letter inside is not an English word, and its parts are not words either. |
| S2 | p. 10 returns true on the first hit and false on any exception. What if one book has the word and another cannot be read? | The hit wins in both searchers. A failure matters only if no other book has the word, and it is never cached. Otherwise the answer would depend on file order or thread timing. |
| S3 | p. 10 asks for a cached pool with a thread for each file, shut down in `finalize`. Does that still fit? | The pool type is now a free choice. A fixed pool of 2–8 threads, depending on the processor count, cannot start hundreds of threads for a long book list. The price is that a ninth book may wait for a free thread. The search reads results in completion order and cancels the losing tasks. An explicit `close` replaces `finalize`, which has been deprecated since Java 9. |
| G | pp. 1, 3, 11 and updated scope. What is being submitted? | A runnable core and a repeatable demonstration. Turn order, seven-tile racks, challenge penalties, accounts and networking belong to a full game. The board validates placements independently of a player's rack. |

## Acceptance example

The start positions below are zero-based. The underscore means an occupied square.

| Step | Input | New words and individual scores | Move | Running total |
|---|---|---|---:|---:|
| 1 | HORN (7,5) across | HORN 14 | 14 | 14 |
| 2 | FA_M (5,7) down | FARM 9 | 9 | 23 |
| 3 | PASTE (9,5) across | PASTE 15, FARMS 10 | 25 | 48 |
| 4 | _OB (8,7) across | MOB 8, NOT 4, BE 6 | 18 | 66 |
| 5 | BIT (10,4) across | BIT 10, PI 10, AT 2 | 22 | 88 |

The total combines both players' moves for the demo.
