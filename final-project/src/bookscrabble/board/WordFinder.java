package bookscrabble.board;

import java.util.ArrayList;

final class WordFinder {
    private WordFinder() {}

    static ArrayList<Word> formedBy(Placement move) {
        Word input = move.input();
        ArrayList<Word> words = new ArrayList<>();
        Word main = run(move.grid(), input.getRow(), input.getCol(), input.isVertical());
        if (main.length() > 1) words.add(main);
        for (int i : move.added()) {
            Word cross = run(move.grid(), input.rowAt(i), input.colAt(i), !input.isVertical());
            if (cross.length() > 1) words.add(cross);
        }
        if (words.isEmpty()) words.add(main); // One-letter opening.
        return words;
    }

    private static Word run(Tile[][] grid, int r, int c, boolean vertical) {
        int dr = vertical ? 1 : 0, dc = vertical ? 0 : 1;
        while (Placement.occupied(grid, r - dr, c - dc)) {
            r -= dr;
            c -= dc;
        }
        int length = 1;
        while (Placement.occupied(grid, r + length * dr, c + length * dc)) length++;
        Tile[] tiles = new Tile[length];
        for (int i = 0; i < length; i++) tiles[i] = grid[r + i * dr][c + i * dc];
        return new Word(tiles, r, c, vertical);
    }
}
