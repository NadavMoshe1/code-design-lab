# Book Scrabble

[Watch the demo, narrated in Hebrew (3 min 48 s)](demo/Book-Scrabble-Demo.mp4)

A Java implementation of the Book Scrabble board and dictionary. Every word formed by a move has to appear in one of the books. A single missing word cancels the whole move.

## Run

Open a terminal in `final-project/` with JDK 17 or newer on your PATH. The scripts compile into `out/`. No external libraries are needed.

| Run | Windows PowerShell | Linux or macOS |
|---|---|---|
| Desktop app | `.\run.bat gui` | `sh run.sh gui` |
| Console demo | `.\run.bat demo` | `sh run.sh demo` |
| All 44 tests | `.\run.bat test` | `sh run.sh test` |

The console demo prints five numbered parts: shared tiles, the board, file search, a wrong filter answer and cache eviction.

In an IDE, mark `src` and `tests` as source roots and use `final-project` as the working directory. The entry points are `bookscrabble.demo.Desktop`, `bookscrabble.demo.Demo` and `bookscrabble.AllTests`.

## Try the board

With the supplied books, click **Next example** six times. The totals should be **14, 14, 23, 48, 66, 88**.

- On the second click, `AT` is in the books, but placing it under `HORN` also creates `HA` and `OT`. Both are missing, so the board stays at 14.
- On the fourth click, the S in `PASTE` extends `FARM` to `FARMS`. The two words score 15 + 10.

For a manual move, click **Reset board**, select a starting cell and choose **Across** or **Down**. Enter the word and press **Play word**. Rows and columns start at zero. Use `_` to reuse a letter, as in `FA_M` through the R in `HORN`.

## Try the dictionary

Enter `pi` and compare **Query** with **Challenge**. Query gives a quick estimate. Challenge checks the files and finds the word in [Harbor](books/harbor.txt). Try `HAR` as well. The prefix of `HARBOR` does not count as a word.

To use other UTF-8 books, pass their paths after `gui`, for example `.\run.bat gui "C:\Books\one.txt" "C:\Books\two.txt"`. The guided moves assume [Orchard](books/orchard.txt) and [Harbor](books/harbor.txt).

## Video and notes

Download the MP4 if the repository viewer does not play it.

| Time | Topic |
|---|---|
| 0:19 | Board moves and the rejected `AT` |
| 1:32 | Dictionary, Query and Challenge |
| 1:55 | A wrong Bloom filter answer |
| 2:27 | Design decision in `isWord` |
| 3:00 | Strategy, Flyweight and parallel search |
| 3:32 | Tests |

[Requirements review](requirements-review.md) · [Specification](specification.md) · [Architecture](architecture.md) · [Test plan](test-plan.md) · [AI process](ai-process.md)
