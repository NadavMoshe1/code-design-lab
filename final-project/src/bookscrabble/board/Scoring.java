package bookscrabble.board;

/** Handout p. 2. Lowercase d/t multiply letters. Uppercase D/T multiply words. */
final class Scoring {
    private Scoring() {}

    private static final String[] MAP = {
        "T..d...T...d..T",
        ".D...t...t...D.",
        "..D...d.d...D..",
        "d..D...d...D..d",
        "....D.....D....",
        ".t...t...t...t.",
        "..d...d.d...d..",
        "T..d...*...d..T",
        "..d...d.d...d..",
        ".t...t...t...t.",
        "....D.....D....",
        "d..D...d...D..d",
        "..D...d.d...D..",
        ".D...t...t...D.",
        "T..d...T...d..T"
    };

    static String label(int row, int col) {
        return switch (MAP[row].charAt(col)) {
            case 'd' -> "DL";
            case 't' -> "TL";
            case 'D' -> "DW";
            case 'T' -> "TW";
            case '*' -> "*";
            default -> "";
        };
    }

    static int score(Word word, boolean opening) {
        int sum = 0, multiplier = 1;
        for (int i = 0; i < word.length(); i++) {
            char bonus = MAP[word.rowAt(i)].charAt(word.colAt(i));
            int points = word.tileAt(i).score;
            switch (bonus) {
                case 'd' -> points *= 2;
                case 't' -> points *= 3;
                case 'D' -> multiplier *= 2;
                case 'T' -> multiplier *= 3;
                case '*' -> { if (opening) multiplier *= 2; }
                default -> { }
            }
            sum += points;
        }
        return sum * multiplier;
    }
}
