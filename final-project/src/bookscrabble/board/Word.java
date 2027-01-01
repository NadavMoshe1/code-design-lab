package bookscrabble.board;

import java.util.Arrays;
import java.util.Objects;

/** A span on the board. A null in the input means reuse the tile at that square. */
public final class Word {
    private final Tile[] tiles;
    private final int row;
    private final int col;
    private final boolean vertical;

    public Word(Tile[] tiles, int row, int col, boolean vertical) {
        this.tiles = Objects.requireNonNull(tiles).clone();
        this.row = row;
        this.col = col;
        this.vertical = vertical;
    }

    public static Word at(String pattern, int row, int col, boolean vertical) {
        Tile[] tiles = new Tile[pattern.length()];
        for (int i = 0; i < tiles.length; i++) {
            char c = pattern.charAt(i);
            if (c != '_') tiles[i] = Tile.of(c);
        }
        return new Word(tiles, row, col, vertical);
    }

    public Tile[] getTiles() { return tiles.clone(); }
    public int getRow() { return row; }
    public int getCol() { return col; }
    public boolean isVertical() { return vertical; }
    public int length() { return tiles.length; }

    Tile tileAt(int i) { return tiles[i]; }
    int rowAt(int i) { return row + (vertical ? i : 0); }
    int colAt(int i) { return col + (vertical ? 0 : i); }

    public String text() {
        StringBuilder s = new StringBuilder(tiles.length);
        for (Tile tile : tiles) s.append(tile == null ? '_' : tile.letter);
        return s.toString();
    }

    @Override public boolean equals(Object other) {
        return other instanceof Word w && row == w.row && col == w.col
            && vertical == w.vertical && Arrays.equals(tiles, w.tiles);
    }

    @Override public int hashCode() {
        return 31 * Objects.hash(row, col, vertical) + Arrays.hashCode(tiles);
    }

    @Override public String toString() {
        return text() + " (" + row + "," + col + ") " + (vertical ? "down" : "across");
    }
}
