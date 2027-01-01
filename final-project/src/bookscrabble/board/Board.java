package bookscrabble.board;

import bookscrabble.dictionary.Dictionary;
import java.util.ArrayList;
import java.util.Objects;
import java.util.function.Predicate;

/** One game board, driven by one player at a time. */
public final class Board {
    public static final int SIZE = 15;
    static final int CENTER = SIZE / 2;
    private final Predicate<String> accepts;
    private Tile[][] tiles = new Tile[SIZE][SIZE];

    public Board(Dictionary dictionary) { this(dictionary::isWord); }

    /** Allows a tiny, deterministic lexicon in board-only tests. */
    public Board(Predicate<String> accepts) {
        this.accepts = Objects.requireNonNull(accepts);
    }

    public static String bonusAt(int row, int col) { return Scoring.label(row, col); }

    public Tile[][] getTiles() { return Placement.copy(tiles); }

    public boolean boardLegal(Word input) { return Placement.plan(tiles, input) != null; }

    public ArrayList<Word> getWords(Word input) {
        Placement move = Placement.plan(tiles, input);
        return move == null ? new ArrayList<>() : WordFinder.formedBy(move);
    }

    /** Check a single spelling. tryPlaceWord checks every maximal run. */
    public boolean dictionaryLegal(Word word) {
        Word resolved = resolve(word);
        return resolved != null && accepts.test(resolved.text());
    }

    public boolean dictionaryLegal(Word word, Dictionary dictionary) {
        Word resolved = resolve(word);
        return resolved != null && dictionary.isWord(resolved.text());
    }

    /** Score one word against the current board, before committing the move. */
    public int getScore(Word word) {
        Word resolved = resolve(word);
        return resolved == null ? 0 : Scoring.score(resolved, tiles[CENTER][CENTER] == null);
    }

    private Word resolve(Word word) {
        if (!Placement.fits(word)) return null;
        Tile[] letters = word.getTiles();
        for (int i = 0; i < letters.length; i++) {
            if (letters[i] == null) letters[i] = tiles[word.rowAt(i)][word.colAt(i)];
            if (letters[i] == null) return null;
        }
        return new Word(letters, word.getRow(), word.getCol(), word.isVertical());
    }

    public int tryPlaceWord(Word input) {
        Placement move = Placement.plan(tiles, input);
        if (move == null) return 0;
        int total = 0;
        for (Word formed : WordFinder.formedBy(move)) {
            if (!dictionaryLegal(formed)) return 0;
            total += getScore(formed);
        }
        tiles = move.grid();
        return total;
    }
}
