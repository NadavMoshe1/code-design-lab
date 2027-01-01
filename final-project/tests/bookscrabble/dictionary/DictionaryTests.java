package bookscrabble.dictionary;

import static bookscrabble.Checks.*;
import bookscrabble.board.Board;
import bookscrabble.board.Tile;
import bookscrabble.board.Word;
import bookscrabble.search.FileSearcher;
import bookscrabble.search.IOSearcher;
import bookscrabble.search.ParIOSearcher;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;

public final class DictionaryTests {
    private DictionaryTests() {}

    public static void run(Path first, Path second) throws Exception {
        String a = first.toString(), b = second.toString();
        test("F01  Bloom positions and no false negatives", () -> {
            BloomFilter f = new BloomFilter(256, "MD5", "SHA1");
            equal("", f.toString());
            check(!f.contains("hello"), "empty filter");
            f.add("hello");
            equal("0".repeat(146) + "1" + "0".repeat(32) + "1", f.toString());
            check(!f.contains("dragon"), "MD5 collides with hello, SHA-1 does not");
            check(!f.contains("turkey"), "SHA-1 collides with hello, MD5 does not");
            String once = f.toString();
            f.add("hello");
            equal(once, f.toString());
            for (int i = 0; i < 500; i++) f.add("key" + i);
            for (int i = 0; i < 500; i++) check(f.contains("key" + i), "false negative");
        });
        test("F02  Invalid Bloom configuration fails early", () -> {
            rejects(IllegalArgumentException.class, () -> new BloomFilter(0, "MD5"));
            rejects(IllegalArgumentException.class, () -> new BloomFilter(20));
            rejects(IllegalArgumentException.class, () -> new BloomFilter(20, "invalid-digest"));
        });
        test("F03  Deterministic false positive, corrected by a challenge", () -> {
            try (Dictionary d = new Dictionary(1, new ParIOSearcher(2), a, b)) {
                check(d.query("ghost") && d.query("GHOST"), "one bit must collide");
                check(!d.challenge("Ghost"), "absent from both files");
                check(!d.query("ghost"), "the correction was forgotten");
                check(d.isWord("Orchard") && d.query("orchard"), "real token was lost");
            }
        });
        test("F04  Board refuses a false positive", () -> {
            try (Dictionary d = new Dictionary(1, new IOSearcher(), a)) {
                Board board = new Board(d);
                Tile[][] empty = board.getTiles();
                check(d.query("ghost"), "collision setup");
                equal(0, board.tryPlaceWord(Word.at("GHOST", 7, 5, false)));
                check(Arrays.deepEquals(empty, board.getTiles()), "board was mutated");
                check(!d.query("ghost"), "expected the corrected answer");
                equal(14, board.tryPlaceWord(Word.at("HORN", 7, 5, false)));
            }
        });
        test("F05  Missing cross-word rejected by the real dictionary", () -> {
            try (Dictionary d = new Dictionary(1, new ParIOSearcher(2), a, b)) {
                Board board = new Board(d);
                equal(14, board.tryPlaceWord(Word.at("HORN", 7, 5, false)));
                equal(9, board.tryPlaceWord(Word.at("FA_M", 5, 7, true)));
                Tile[][] before = board.getTiles();
                check(d.isWord("paste"), "main word should be present");
                equal(0, board.tryPlaceWord(Word.at("PASTE", 9, 5, false)));
                equal(before, board.getTiles());
                check(!d.query("farms"), "missing cross-word should be remembered");
            }
        });
        test("F06  A transient I/O failure is not a negative cache entry", () -> {
            Path temporary = first.resolveSibling("moving.txt");
            Files.writeString(temporary, "ocean");
            try (Dictionary d = new Dictionary(temporary.toString())) {
                check(d.query("ocean"), "indexed token");
                Files.delete(temporary);
                check(!d.challenge("ocean"), "missing file should fail");
                Files.writeString(temporary, "ocean");
                check(d.isWord("ocean"), "failed scan poisoned the cache");
            } finally {
                Files.deleteIfExists(temporary);
            }
        });
        test("F07  Constructor failure closes its worker, close is idempotent", () -> {
            IOSearcher reader = new IOSearcher();
            rejects(UncheckedIOException.class, () -> new Dictionary(64, reader, a + ".missing"));
            check(!reader.search("horn", a), "reader was left open");
            Dictionary d = new Dictionary(a, b);
            check(d.query(" horn ") && d.challenge("night"), "expected two hits");
            check(!d.query(null) && !d.query("a b") && !d.query(""), "invalid tokens");
            d.close(); d.close();
            check(!d.query("horn") && !d.challenge("night") && !d.isWord("night"), "closed dictionary");
        });
        test("F08  Empty corpus and defensive copy of file names", () -> {
            try (Dictionary d = new Dictionary()) {
                check(!d.query("horn") && !d.challenge("horn"), "empty books");
            }
            String[] files = {a, b};
            try (Dictionary d = new Dictionary(files)) {
                files[0] = "missing";
                check(d.challenge("horn"), "book list was aliased");
            }
        });
        test("F09  256 bits fill up on a real vocabulary, the default width does not", () -> {
            BloomFilter narrow = new BloomFilter(256, "MD5", "SHA1");
            BloomFilter wide = new BloomFilter(Dictionary.FILTER_BITS, "MD5", "SHA1");
            for (int i = 0; i < 30_000; i++) {
                narrow.add("in" + i);
                wide.add("in" + i);
            }
            int narrowHits = 0, wideHits = 0;
            for (int i = 0; i < 10_000; i++) {
                if (narrow.contains("out" + i)) narrowHits++;
                if (wide.contains("out" + i)) wideHits++;
            }
            equal(10_000, narrowHits);
            check(wideHits < 100, "above 1% false positives: " + wideHits);
        });
        test("F10  A found word is searched once, then kept by LRU among 400", () -> {
            FixedSearcher files = new FixedSearcher(FileSearcher.Result.FOUND);
            try (Dictionary d = new Dictionary(1, files, a)) {
                for (int i = 0; i < 3; i++) d.isWord(word(0));
                equal(1, files.calls);
                for (int i = 1; i < 400; i++) d.isWord(word(i));
                d.isWord(word(1));
                equal(400, files.calls);
                d.isWord(word(400)); // Evicts 0. It was used most, but longest ago.
                d.isWord(word(401)); // Evicts 2, because the hit above renewed 1.
                d.isWord(word(1));
                equal(402, files.calls);
                d.isWord(word(0));
                equal(403, files.calls);
            }
        });
        test("F11  A missing word is kept by LFU among 100", () -> {
            try (Dictionary d = new Dictionary(1, new FixedSearcher(FileSearcher.Result.ABSENT), a)) {
                d.challenge(word(0));
                d.query(word(0));
                d.query(word(0));
                for (int i = 1; i < 100; i++) d.challenge(word(i));
                d.query(word(1));
                d.challenge(word(100)); // Evicts 2, the oldest of the words used once.
                check(!d.query(word(0)), "the most used word must stay, however old");
                check(!d.query(word(1)), "a hit must count as a use");
                check(d.query(word(2)), "expected the one-bit filter to answer again");
            }
        });
        test("F12  dictionaryLegal asks the dictionary it is given", () -> {
            try (Dictionary d = new Dictionary(1, new IOSearcher(), a)) {
                Board board = new Board(s -> true);
                check(board.dictionaryLegal(Word.at("HORN", 7, 5, false), d), "HORN is in the book");
                check(!board.dictionaryLegal(Word.at("GHOST", 7, 5, false), d), "GHOST is not");
                check(!board.dictionaryLegal(Word.at("FA_M", 5, 7, true), d), "no R to reuse yet");
                board.tryPlaceWord(Word.at("HORN", 7, 5, false));
                check(board.dictionaryLegal(Word.at("FA_M", 5, 7, true), d), "FARM through the R");
            }
        });
    }

    /** A different A-Z word for every number below 676. */
    private static String word(int i) { return "" + (char) ('A' + i / 26) + (char) ('A' + i % 26); }

    private static final class FixedSearcher implements FileSearcher {
        final Result answer;
        int calls;

        FixedSearcher(Result answer) { this.answer = answer; }

        @Override public Result find(String word, String... fileNames) {
            calls++;
            return answer;
        }

        @Override public void stop() {}
    }
}
