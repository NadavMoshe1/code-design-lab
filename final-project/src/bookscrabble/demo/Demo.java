package bookscrabble.demo;

import bookscrabble.board.Board;
import bookscrabble.board.Tile;
import bookscrabble.board.Word;
import bookscrabble.cache.CacheManager;
import bookscrabble.cache.LFU;
import bookscrabble.cache.LRU;
import bookscrabble.dictionary.Dictionary;
import bookscrabble.search.IOSearcher;
import bookscrabble.search.ParIOSearcher;
import java.util.Arrays;

public final class Demo {
    private Demo() {}

    public static void main(String[] args) {
        title("1. Flyweight: two draws, one object");
        Tile.Bag bag = new Tile.Bag();
        int initial = bag.size();
        Tile first = bag.getTile('B'), second = bag.getTile('B');
        System.out.println("Bag  " + initial + " -> " + bag.size() + " | first == second  " + (first == second));

        title("2. Board: every formed word must be in a book");
        try (Dictionary dictionary = new Dictionary(Session.BOOKS)) {
            Session session = new Session(dictionary);
            System.out.println("AT  " + dictionary.challenge("AT") + " | HA  " + dictionary.challenge("HA")
                + " | OT  " + dictionary.challenge("OT"));
            for (Word input : Session.EXAMPLE) {
                Tile[][] before = session.board.getTiles();
                Session.Turn turn = session.play(input);
                System.out.println(turn);
                if (turn.points() == 0) {
                    System.out.println("Board unchanged  " + Arrays.deepEquals(before, session.board.getTiles()));
                }
            }
            printBoard(session.board);
        }

        title("3. Search: one file at a time, or in parallel");
        try (var serial = new IOSearcher(); var parallel = new ParIOSearcher(2)) {
            System.out.println("PI in orchard  " + serial.search("PI", Session.BOOKS[0]));
            System.out.println("PI across files (serial)  " + serial.search("pi", Session.BOOKS));
            System.out.println("PI across files (parallel)  " + parallel.search("pi", Session.BOOKS));
            System.out.println("HAR inside harbor  " + parallel.search("HAR", Session.BOOKS));
        }

        title("4. A guess is not a fact: Bloom filter cut to one bit");
        CountingSearcher files = new CountingSearcher(new ParIOSearcher(2));
        try (Dictionary tiny = new Dictionary(1, files, Session.BOOKS)) {
            System.out.println("query(GHOST)  " + tiny.query("GHOST"));
            Board clean = new Board(tiny);
            int score = clean.tryPlaceWord(Word.at("GHOST", 7, 5, false));
            System.out.println("tryPlaceWord(GHOST)  " + score);
            System.out.println("query(GHOST) after verification  " + tiny.query("GHOST"));
            int before = files.calls();
            boolean found = tiny.isWord("HORN") && tiny.isWord("HORN") && tiny.isWord("HORN");
            System.out.println("isWord(HORN) three times  " + found
                + " | file searches  " + (files.calls() - before));
        }

        title("5. Strategy: same requests, different victim");
        CacheManager recent = new CacheManager(2, new LRU());
        CacheManager frequent = new CacheManager(2, new LFU());
        for (String key : "A A B C".split(" ")) {
            recent.add(key);
            frequent.add(key);
        }
        System.out.println("A A B C  | LRU retains A  " + recent.query("A")
            + " | LFU retains A  " + frequent.query("A"));
    }

    private static void title(String text) { System.out.println("\n== " + text + " =="); }

    private static void printBoard(Board board) {
        for (Tile[] row : board.getTiles()) {
            StringBuilder line = new StringBuilder();
            for (Tile tile : row) line.append(tile == null ? '.' : tile.letter).append(' ');
            System.out.println(line.toString().stripTrailing());
        }
    }
}
