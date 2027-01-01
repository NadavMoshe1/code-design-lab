package bookscrabble.demo;

import static bookscrabble.Checks.*;
import bookscrabble.board.Board;
import bookscrabble.board.Tile;
import bookscrabble.board.Word;
import bookscrabble.dictionary.Dictionary;
import bookscrabble.search.IOSearcher;
import bookscrabble.search.ParIOSearcher;

public final class IntegrationTests {
    private IntegrationTests() {}

    public static void run() throws Exception {
        test("E01  Real demo corpus, rejected AT and final score", () -> {
            try (Dictionary books = new Dictionary(Session.BOOKS)) {
                Session game = new Session(books);
                int[] expected = {14, 0, 9, 25, 18, 22};
                equal(expected.length, Session.EXAMPLE.size());
                check(books.isWord("AT") && !books.isWord("HA") && !books.isWord("OT"), "AT setup");
                for (int i = 0; i < expected.length; i++) {
                    Tile[][] original = game.board.getTiles();
                    Session.Turn turn = game.play(Session.EXAMPLE.get(i));
                    equal(expected[i], turn.points());
                    if (expected[i] == 0) equal(original, game.board.getTiles());
                }
                equal(88, game.total());
            }
        });
        test("E02  Replacing the search strategy preserves every move", () -> {
            try (var a = new Dictionary(1, new IOSearcher(), Session.BOOKS);
                 var b = new Dictionary(1, new ParIOSearcher(2), Session.BOOKS)) {
                Board serial = new Board(a), parallel = new Board(b);
                for (Word w : Session.EXAMPLE) {
                    equal(serial.tryPlaceWord(w), parallel.tryPlaceWord(w));
                    equal(serial.getTiles(), parallel.getTiles());
                }
            }
        });
        test("E03  Only a new positive hint reads the files", () -> {
            CountingSearcher reader = new CountingSearcher(new IOSearcher());
            try (Dictionary books = new Dictionary(1 << 20, reader, Session.BOOKS)) {
                check(!books.isWord("UNLISTED"), "expected a Bloom miss");
                equal(0, reader.calls());
                check(books.query("HORN"), "indexed word");
                equal(0, reader.calls());
                check(books.isWord("HORN") && books.isWord("horn"), "valid word");
                equal(1, reader.calls());
                check(books.challenge("HORN"), "an explicit challenge");
                equal(2, reader.calls());
            }
        });
    }
}
