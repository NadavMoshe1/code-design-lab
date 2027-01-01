package bookscrabble.demo;

import bookscrabble.board.Board;
import bookscrabble.board.Word;
import bookscrabble.dictionary.Dictionary;
import java.util.List;
import java.util.stream.Collectors;

/** The console and desktop views use the same inputs and the same board. */
final class Session {
    static final String[] BOOKS = {"books/orchard.txt", "books/harbor.txt"};
    static final List<Word> EXAMPLE = List.of(
        Word.at("HORN", 7, 5, false),
        Word.at("AT", 8, 5, false),  // attempted side words HA and OT are absent
        Word.at("FA_M", 5, 7, true),
        Word.at("PASTE", 9, 5, false),
        Word.at("_OB", 8, 7, false),
        Word.at("BIT", 10, 4, false)
    );

    final Board board;
    private int total;

    Session(Dictionary dictionary) {
        board = new Board(dictionary);
    }

    int total() { return total; }

    record Turn(Word input, String detail, int points, int total) {
        @Override public String toString() {
            return input + " | " + detail + " | +" + points + " | total " + total;
        }
    }

    Turn play(Word input) {
        List<Word> words = board.getWords(input);
        // Calculate the breakdown while the star still has its pre-move value.
        String detail = words.stream()
            .map(w -> w.text() + " " + board.getScore(w))
            .collect(Collectors.joining(" + "));
        int points = board.tryPlaceWord(input);
        if (words.isEmpty()) detail = "Rejected by board rules";
        else if (points == 0) detail = "Rejected | " +
            words.stream().map(Word::text).collect(Collectors.joining(", "));
        total += points;
        return new Turn(input, detail, points, total);
    }
}
