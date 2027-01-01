# Book Scrabble specification

## T · Tiles, inventory and input

A tile consists of an uppercase English letter and its fixed score. There are no blanks. The following table gives the complete initial inventory.

| Letters | Score per tile | Number of copies per letter, in order |
|---|---:|---|
| A E I L N O R S T U | 1 | 9, 12, 9, 4, 6, 8, 6, 4, 6, 4 |
| D G | 2 | 4, 3 |
| B C M P | 3 | 2, 2, 2, 2 |
| F H V W Y | 4 | 2, 2, 2, 2, 2 |
| K | 5 | 1 |
| J X | 8 | 1, 1 |
| Q Z | 10 | 1, 1 |

- A new `Tile.Bag` holds 98 tiles. `getTile(c)` accepts either English case and consumes one copy. It returns null for an invalid or exhausted letter.
- `getRand()` samples uniformly over the remaining physical copies and returns null on an empty bag. `put(tile)` adds at most one copy, ignores null and never exceeds the initial count. `size()` is the current total.
- `Tile.of` returns a reference without changing inventory. All bags share immutable objects. Bags have independent counts. The board accepts proposed tiles independently of any rack.
- `Word` contains a copied tile array, a zero-based start row and column, and a vertical flag. Equality includes the contents, start and direction. Its getters, board snapshots and bag counts never expose mutable state.
- `Word.at("FA_M", 5, 7, true)` parses an English pattern. An underscore is a null input slot. It must reuse a tile already on the board. An unsupported symbol raises `IllegalArgumentException`.

## B1–B4 · One placement

1. A proposal must have a nonempty span inside rows and columns 0–14. Across increases the column. Down increases the row. The opening covers (7,7). Each later move overlaps or touches the previous board along an edge.
2. Every occupied input square must use a placeholder or the same letter. Every empty square must receive a tile. At least one tile must be new. A repeated move, mismatch or diagonal-only contact fails.
3. Find the full uninterrupted run along the input direction, including any adjacent prefix and suffix. At each newly occupied square, find the full perpendicular run. Count a run once per position and direction. Ignore one-letter fragments if a longer run exists. A one-letter opening is allowed if the letter is a word in the books.
4. Check each resulting spelling through the dictionary. The board accepts a positive hint only after exact verification. Stop on the first rejected spelling or failed lookup. The board remains unchanged, though dictionary caches may have learned an answer.
5. Sum the scores of all new runs, then install the new grid once. The return value of `tryPlaceWord` is this total, or zero for a rejection. No legal move scores zero.

### Preview and scoring

| Method | Result before committing a move |
|---|---|
| `boardLegal(w)` | Geometry and overlap only. No dictionary I/O. |
| `getWords(w)` | Resolved main run first, then cross-words in input order. Empty for illegal geometry. |
| `dictionaryLegal(w)` | Validate this one spelling, resolving placeholders. This alone cannot approve a move. |
| `getScore(w)` | Score this one span. Returns zero if it is outside the grid or has an unresolved placeholder. |
| `getTiles()` | Independent copy of the two-dimensional array. Empty cells are null. |

For each new run, multiply each tile by its letter bonus, sum the values and multiply by the product of the word bonuses. The 15 rows in [Scoring.java](src/bookscrabble/board/Scoring.java) follow page 2 of the handout. DL and TL mean double and triple letter. DW and TW mean double and triple word. The star doubles only the opening. Ordinary bonuses remain active when an older tile belongs to a newly formed word. There is no bonus for using seven tiles.

Example from turn four, with the reused E on a triple letter, gives `BE = 3 + 3 × 1 = 6`. The move earns `MOB 8 + NOT 4 + BE 6 = 18`.

## C · Cache behavior

Each `CacheManager` owns one fresh replacement policy. Keys are case-sensitive strings at this level. The dictionary normalizes them before use.

- `query` only reports membership. `add` records one access, including a repeat. The dictionary calls it on hits. Duplicates never increase the number of entries.
- After insertion, evict one key if the capacity is exceeded. LRU evicts the least recently recorded key. LFU evicts the smallest count, breaking ties by earliest insertion. The arriving key participates.
- A zero capacity disables storage. Negative capacity is invalid.

## F1–F3 · Dictionary and Bloom filter

A dictionary owns a fixed list of UTF-8 text files. A book token is a maximal run of letters and digits, and an apostrophe between two of them belongs to it. Everything else is a delimiter, including hyphens and quotation marks. Only a token made entirely of A–Z is a word. Case is normalized to uppercase.

So `we'll`, `café` and `3rd` add nothing, not even LL, CAF or RD. The price is that a word found only as a possessive, such as `farmer's`, is missed.

A query may have surrounding whitespace but must contain exactly one English word. Null, blank and multi-word input return false. Changes to the corpus require a new dictionary.

The default filter has 1,048,576 bits instead of the 256 in the handout. Test F09 shows why. Each named digest maps UTF-8 bytes to one index using the magnitude of the signed low 32 bits modulo the width. The default functions are MD5 and SHA-1 as in the handout. An empty algorithm list, unknown name or nonpositive width is invalid. The diagnostic string starts at index zero and ends at the highest set bit, or is empty when no bit is set.

| Operation | Contract |
|---|---|
| `query(word)` | Probe positive LRU (400), then negative LFU (100), then the filter. A filter miss is stored as a negative. A filter hit is only a hint and is not stored. No disk reads. |
| `challenge(word)` | Bypass both caches and the filter. Search the books exactly. Store a completed answer in the matching cache. Failed or cancelled scans return false and leave the caches unchanged. |
| `isWord(word)` | Accept a word from the positive cache without a search. Otherwise stop at a negative query and verify a hint with a challenge. This is the rule used by the production board. |
| `close()` | Shut down the owned searcher. Repeating close is safe. Subsequent lookups return false. |

A clear filter bit rules out a word in the indexed corpus. Set bits can collide. A one-bit test filter deliberately makes every nonempty input a possible hit once a word is indexed. A disproved word stays in the negative cache until it is evicted. After that the filter may suggest it again, so a hint alone never scores.

An empty file list is an empty dictionary. An unreadable book during indexing fails construction with an unchecked I/O error and closes the searcher. A partial index would make negative answers unreliable.

## S1–S3 · File search and lifecycle

Both implementations accept `search(String word, String... fileNames)`. Only a complete token matches. The serial reader visits files in order. The parallel implementation delegates each file to the serial reader and observes results in completion order. The first observed hit completes the lookup.

The richer `find` operation gives one of three results. `search` returns true only for FOUND.

| Books | Result |
|---|---|
| One of them contains the word | FOUND, even if another book cannot be read |
| None of the readable books has it, and at least one book cannot be read | FAILED, because the word may be in that book |
| All were read and none has it, or the list is empty | ABSENT |

Invalid input, interruption and a terminal stop give FAILED at once. A normal hit cancels only the other tasks in that request. Calling `stop` or `close` stops the whole searcher. Readers check for cancellation between input buffers. Cancellation cannot promise a time bound for an operating system call already blocked on storage.

A board, a bag and a standalone cache have a single owner. The dictionary synchronizes shared cache updates separately from file reads. The graphical client serializes user actions and runs searches off the Swing event thread.
