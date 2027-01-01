# Architecture

The console and the Swing app use the same [Session](src/bookscrabble/demo/Session.java) to play moves and track the score. The board handles one move at a time.

## From problem to proof

| Problem | Design | Code | Tests |
|---|---|---|---|
| The bag has 98 tiles but only 26 different ones | Flyweight | [Tile](src/bookscrabble/board/Tile.java) | T01, T02 |
| One missing cross-word must cancel the whole move | Check a copy, replace the board last | [Board](src/bookscrabble/board/Board.java) | B05, F05, E01 |
| Two caches need two eviction rules | Strategy | [CacheManager](src/bookscrabble/cache/CacheManager.java) | C01, F10, F11 |
| A fast answer can be wrong | Verify a guess once, store only facts | [Dictionary](src/bookscrabble/dictionary/Dictionary.java) | F03, F04, E03 |
| Books can be read one by one or together | Shared interface and composition | [FileSearcher](src/bookscrabble/search/FileSearcher.java) | S01, S02, S06, E02 |

Dependencies point one way. The demo package uses all the others, and nothing depends on it.

```mermaid
flowchart LR
    demo --> board --> dictionary
    dictionary --> cache
    dictionary --> search
```

## When does the board change?

```mermaid
flowchart TD
    A["Board.tryPlaceWord"] --> B["Placement.plan"]
    B -->|Illegal| R["Return zero"]
    B -->|Legal| C["WordFinder.formedBy"]
    C --> D["Check the next word"]
    D -->|Rejected| R
    D -->|Accepted| E["Add its score"]
    E -->|More words| D
    E -->|All accepted| F["Replace the grid and return the score"]
```

[Placement](src/bookscrabble/board/Placement.java) checks the proposed letters against the current grid and builds a copy. [WordFinder](src/bookscrabble/board/WordFinder.java) reads that copy, extends the main word at both ends and checks crossings at the new tiles. [Scoring](src/bookscrabble/board/Scoring.java) uses the board's opening state to decide whether the star still counts.

For example, `AT` fits under `HORN` and is in the books. The crossing `HA` fails. [Board](src/bookscrabble/board/Board.java) discards the copy, so it never has to undo a partially played move. Copying the 15 rows costs 225 references. The tiles themselves are shared.

## Why share tiles?

The two B tiles have the same letter and score. With **Flyweight**, the two draws return the same immutable [Tile](src/bookscrabble/board/Tile.java) object. Each bag keeps its own remaining counts. Drawing both Bs uses two of the 98 available tiles. Only 26 distinct letter objects are needed.

## Checking a word

The board takes a word predicate. In a board test, a small set of words can supply it. In the game, [Dictionary.isWord](src/bookscrabble/dictionary/Dictionary.java) makes the decision.

1. A word in the positive cache was already found in a book, so it is accepted without a search.
2. For any other word, `query` checks the negative cache and the Bloom filter. A negative answer ends the lookup.
3. A positive answer from the filter is only a hint, so `challenge` reads the books. A completed search stores its answer in the matching cache.
4. If no readable book has the word and another book failed, the board rejects the move. Both caches stay as they were, so a temporary error cannot mark a real word as absent.

The caches hold facts only. If they also held the filter's guesses, the board could not tell a guess from a verified word and would have to search again on every move. The first version worked that way. With four books of 3 MB, checking a known word took about 33 ms. It now takes about 0.01 ms.

### Choosing an eviction policy

[CacheManager](src/bookscrabble/cache/CacheManager.java) stores the keys and enforces capacity. Its **Strategy** decides which key to evict. With two slots and the accesses `A A B C`, changing just the policy changes the result.

| Policy | Evicted | Reason |
|---|---|---|
| [LRU](src/bookscrabble/cache/LRU.java) | A | The last access to A was earlier than the last access to B. |
| [LFU](src/bookscrabble/cache/LFU.java) | B | A was used twice. B and C tie at one use, and B arrived first. |

The dictionary uses LRU for positive answers and LFU for negative ones. LRU updates take expected constant time. LFU scans the counts on eviction, which keeps the implementation simple for a 100-entry cache.

## Searching several books

[IOSearcher](src/bookscrabble/search/IOSearcher.java) and [ParIOSearcher](src/bookscrabble/search/ParIOSearcher.java) implement [FileSearcher](src/bookscrabble/search/FileSearcher.java). The parallel version uses **composition**. Each job calls the sequential searcher on one file. [BookText](src/bookscrabble/search/BookText.java) supplies the same word boundaries for indexing and searching.

Both searchers merge the answers of the books with `Result.combine`. One hit settles the lookup. An unreadable book matters only if no other book has the word. With the rule in one place, the two implementations agree even when a file is missing. Test S06 checks this.

The parallel search reads results in completion order. If the second book contains `PI`, a slow first book need not delay the answer. The search cancels its remaining jobs when it returns. The pool has at most eight threads and stays open for the next lookup until the dictionary closes it. [Test S02](tests/bookscrabble/search/SearchTests.java) makes the first reader wait so this behavior is observable.
