package bookscrabble.board;

import java.util.Arrays;
import java.util.Objects;
import java.util.Random;

/** Shared letter values. Inventory belongs to a bag, never to an individual tile. */
public final class Tile {
    public final char letter;
    public final int score;

    private Tile(char letter, int score) {
        this.letter = letter;
        this.score = score;
    }

    /** A reference for a word or preview. Only a bag draw consumes inventory. */
    public static Tile of(char letter) {
        int i = index(letter);
        if (i < 0) throw new IllegalArgumentException("Expected A-Z, got " + letter);
        return Bag.LETTERS[i];
    }

    private static int index(char c) {
        if (c >= 'a' && c <= 'z') return c - 'a';
        if (c >= 'A' && c <= 'Z') return c - 'A';
        return -1;
    }

    @Override public boolean equals(Object other) {
        return other instanceof Tile t && t.letter == letter && t.score == score;
    }

    @Override public int hashCode() { return 31 * letter + score; }
    @Override public String toString() { return Character.toString(letter); }

    public static final class Bag {
        private static final int[] INITIAL = {
            9,2,2,4,12,2,3,2,9,1,1,4,2,6,8,2,1,6,4,6,4,2,2,1,2,1
        };
        private static final Tile[] LETTERS = createLetters();

        private static Tile[] createLetters() {
            int[] scores = {1,3,3,2,1,4,2,4,1,8,5,1,3,1,1,3,10,1,1,1,1,4,4,8,4,10};
            Tile[] letters = new Tile[26];
            for (int i = 0; i < letters.length; i++) {
                letters[i] = new Tile((char) ('A' + i), scores[i]);
            }
            return letters;
        }

        private final int[] quantities = INITIAL.clone();
        private final Random random;
        private int remaining = Arrays.stream(INITIAL).sum();

        public Bag() { this(new Random()); }
        public Bag(Random random) { this.random = Objects.requireNonNull(random); }

        public int size() { return remaining; }
        public int[] getQuantities() { return quantities.clone(); }

        public Tile getTile(char letter) {
            int i = index(letter);
            if (i < 0 || quantities[i] == 0) return null;
            quantities[i]--;
            remaining--;
            return LETTERS[i];
        }

        public Tile getRand() {
            if (remaining == 0) return null;
            // Each physical tile owns one ticket, including repeated letters.
            int ticket = random.nextInt(remaining);
            for (int i = 0; i < quantities.length; i++) {
                if (ticket < quantities[i]) return getTile(LETTERS[i].letter);
                ticket -= quantities[i];
            }
            throw new IllegalStateException("Inventory total mismatch");
        }

        public void put(Tile tile) {
            if (tile == null) return;
            int i = tile.letter - 'A';
            if (quantities[i] < INITIAL[i]) {
                quantities[i]++;
                remaining++;
            }
        }
    }
}
