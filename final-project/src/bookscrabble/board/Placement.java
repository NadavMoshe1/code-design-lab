package bookscrabble.board;

import java.util.ArrayList;
import java.util.List;

/** A private candidate grid. No board state changes while the move is being checked. */
record Placement(Tile[][] grid, Word input, List<Integer> added) {
    static boolean inside(int row, int col) {
        return row >= 0 && col >= 0 && row < Board.SIZE && col < Board.SIZE;
    }

    static boolean fits(Word word) {
        if (word == null || word.length() == 0 || word.length() > Board.SIZE) return false;
        int end = word.length() - 1;
        return inside(word.getRow(), word.getCol()) && inside(word.rowAt(end), word.colAt(end));
    }

    static Tile[][] copy(Tile[][] source) {
        Tile[][] result = new Tile[source.length][];
        for (int i = 0; i < source.length; i++) result[i] = source[i].clone();
        return result;
    }

    static Placement plan(Tile[][] before, Word word) {
        if (!fits(word)) return null;
        boolean opening = before[Board.CENTER][Board.CENTER] == null;
        boolean connected = false;
        List<Integer> added = new ArrayList<>();
        Tile[][] next = copy(before);
        for (int i = 0; i < word.length(); i++) {
            int r = word.rowAt(i), c = word.colAt(i);
            Tile old = before[r][c], tile = word.tileAt(i);
            if (old != null) {
                if (tile != null && !tile.equals(old)) return null;
                connected = true;
            } else {
                if (tile == null) return null;
                next[r][c] = tile;
                added.add(i);
                // Contact must be with the previous board, never with the move itself.
                connected |= occupied(before, r - 1, c) || occupied(before, r + 1, c)
                          || occupied(before, r, c - 1) || occupied(before, r, c + 1);
            }
        }
        if (added.isEmpty()) return null;
        if (opening ? next[Board.CENTER][Board.CENTER] == null : !connected) return null;
        return new Placement(next, word, added);
    }

    static boolean occupied(Tile[][] grid, int r, int c) {
        return inside(r, c) && grid[r][c] != null;
    }
}
