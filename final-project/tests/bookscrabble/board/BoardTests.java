package bookscrabble.board;

import static bookscrabble.Checks.*;
import static bookscrabble.board.Word.at;
import java.util.*;

public final class BoardTests {
    private BoardTests() {}

    public static void run() throws Exception {
        test("T01  98 physical draws, all quantities and point values", BoardTests::inventory);
        test("T02  Flyweights span bags but inventory is local", () -> {
            Tile.Bag a = new Tile.Bag(), b = new Tile.Bag();
            Tile one = a.getTile('B'), two = a.getTile('b');
            check(one == two && one == b.getTile('B'), "B must be shared");
            equal(null, a.getTile('B'));
            equal(null, a.getTile('!'));
            equal(96, a.size());
            equal(97, b.size());
            a.put(one);
            a.put(two);
            a.put(one);
            a.put(null);
            equal(98, a.size());
            equal(Tile.of('Q'), a.getTile('Q'));
            equal(null, a.getTile('Q'));
            a.getQuantities()[0] = 0;
            equal(9, a.getQuantities()[0]);
        });
        test("T03  Word equality, coordinates and defensive copying", () -> {
            Tile[] parts = {Tile.of('A'), null};
            Word w = new Word(parts, 1, 2, true);
            parts[0] = null;
            w.getTiles()[0] = null;
            Word same = at("a_", 1, 2, true);
            equal(w, same);
            equal(w.hashCode(), same.hashCode());
            equal("A_", w.text());
            check(!w.equals(at("A_", 1, 2, false)), "orientation matters");
            check(!w.equals(at("A_", 2, 1, true)), "location matters");
            rejects(IllegalArgumentException.class, () -> at("A!", 0, 0, false));
        });
        test("T04  Random draw weights follow remaining quantities", () -> {
            int[] seen = new int[26];
            for (int ticket = 0; ticket < 98; ticket++) {
                int choice = ticket;
                Tile.Bag bag = new Tile.Bag(new Random(0) {
                    @Override public int nextInt(int bound) {
                        equal(98, bound);
                        return choice;
                    }
                });
                seen[bag.getRand().letter - 'A']++;
            }
            equal(new Tile.Bag().getQuantities(), seen);
        });
        test("B01  Star, vertical opening, boundary and integer extremes", () -> {
            Board b = new Board("CAT"::equals);
            reject(b, null);
            reject(b, at("", 7, 7, true));
            reject(b, at("CAT", 7, 8, false));
            reject(b, at("C_T", 7, 6, false));
            reject(b, at("CAT", -1, 7, true));
            reject(b, at("CAT", Integer.MAX_VALUE, 7, true));
            reject(b, at("A".repeat(16), 7, 0, false));
            equal(10, b.tryPlaceWord(at("CAT", 5, 7, true)));
            equal(Tile.of('T'), b.getTiles()[7][7]);
            reject(b, at("CAT", 7, 13, false));
            reject(b, at("CAT", 13, 7, true));
        });
        test("B02  Reject detached, diagonal, conflict, empty slot and no-op", () -> {
            Board b = new Board(s -> true);
            equal(14, b.tryPlaceWord(at("HORN", 7, 5, false)));
            for (Word w : List.of(at("AX", 0, 0, false), at("AX", 8, 9, false),
                    at("FARM", 5, 6, true), at("_X", 6, 7, false),
                    at("HORN", 7, 5, false), at("____", 7, 5, false))) {
                check(!b.boardLegal(w), "unexpected legal move " + w);
                reject(b, w);
            }
        });
        test("B03  Explicit overlap, placeholder, preview and snapshots", () -> {
            Board b = new Board(Set.of("HORN", "FARM")::contains);
            b.tryPlaceWord(at("HORN", 7, 5, false));
            Tile[][] before = b.getTiles();
            Tile[][] copy = b.getTiles();
            copy[7][7] = null;
            copy[0] = null;
            Word explicit = at("FARM", 5, 7, true), pattern = at("FA_M", 5, 7, true);
            equal(List.of(explicit), b.getWords(pattern));
            equal(b.getWords(explicit), b.getWords(pattern));
            equal(9, b.getScore(pattern));
            check(b.dictionaryLegal(pattern), "resolve placeholder");
            b.getWords(pattern).clear();
            equal(before, b.getTiles());
            equal(9, b.tryPlaceWord(explicit));
            equal("FA_M", pattern.text());
        });
        test("B04  Handout replay, including all cross-word scores", BoardTests::handout);
        test("B05  Missing cross-word rolls back every tile", () -> {
            Set<String> lexicon = new HashSet<>(Set.of("HORN", "FARM", "PASTE"));
            Board b = new Board(lexicon::contains);
            b.tryPlaceWord(at("HORN", 7, 5, false));
            b.tryPlaceWord(at("FA_M", 5, 7, true));
            Word paste = at("PASTE", 9, 5, false);
            check(b.boardLegal(paste) && b.dictionaryLegal(paste), "PASTE alone is valid");
            reject(b, paste);
            lexicon.add("FARMS");
            equal(25, b.tryPlaceWord(paste));
        });
        test("B06  Extend both ends and check only maximal spelling", () -> {
            Board b = new Board(Set.of("A", "CAT", "CATS")::contains);
            equal(2, b.tryPlaceWord(at("A", 7, 7, false)));
            equal(5, b.tryPlaceWord(at("C_T", 7, 6, false)));
            Word s = at("S", 7, 9, true);
            equal(List.of(at("CATS", 7, 6, false)), b.getWords(s));
            equal(6, b.tryPlaceWord(s));
        });
        test("B07  Same spelling in two columns counts twice", () -> {
            Board b = new Board(Set.of("AA", "TT", "AT")::contains);
            b.tryPlaceWord(at("AA", 7, 7, false));
            Word move = at("TT", 8, 7, false);
            equal(List.of(move, at("AT", 7, 7, true), at("AT", 7, 8, true)), b.getWords(move));
            equal(8, b.tryPlaceWord(move));
        });
        test("B08  Letter first, stacked word bonuses and all four edges", () -> {
            Board b = new Board(s -> true);
            equal(9 * 9, b.getScore(at("AAAAAAAA", 0, 0, false)));
            equal(9 * 9, b.getScore(at("AAAAAAAA", 7, 14, true)));
            equal(9 * 9, b.getScore(at("AAAAAAAA", 14, 7, false)));
            equal(9 * 9, b.getScore(at("AAAAAAAA", 0, 0, true)));
            equal(16 * 6, b.tryPlaceWord(at("AAAAAAAAAAAAAA", 7, 0, false)));
            equal(0, b.getScore(at("_", 2, 2, true)));
        });
        test("B09  Bridge two separated letters with a single tile", () -> {
            Board b = new Board(s -> true);
            b.tryPlaceWord(at("CAT", 7, 6, false));
            b.tryPlaceWord(at("_A", 7, 6, true));
            b.tryPlaceWord(at("_P", 7, 8, true));
            Word bridge = at("M", 8, 7, false);
            equal(List.of(at("AMP", 8, 6, false), at("AM", 7, 7, true)), b.getWords(bridge));
            equal(2 + 3 + 6 + 1 + 3, b.tryPlaceWord(bridge));
        });
        test("B10  Invalid geometry never calls the dictionary", () -> {
            Board b = new Board(s -> { throw new AssertionError("unnecessary lookup"); });
            reject(b, at("DOG", 0, 0, false));
        });
        test("B11  Bonus map matches the handout on all 225 squares", BoardTests::bonusMap);
        test("B12  Contact counts from all four sides, but not with the move itself", () -> {
            for (int[] cell : new int[][] {{6, 7}, {8, 7}, {7, 6}, {7, 8}}) {
                Board b = new Board(s -> true);
                b.tryPlaceWord(at("A", 7, 7, false));
                check(b.boardLegal(at("T", cell[0], cell[1], false)), "touching tile rejected");
                check(!b.boardLegal(at("TO", 2, 3, false)), "detached word across");
                check(!b.boardLegal(at("TO", 2, 3, true)), "detached word down");
            }
        });
    }

    /** One quarter of the picture on p. 2, in its own A1 notation. The other three mirror it. */
    private static void bonusMap() {
        Map<String, String> quarter = new HashMap<>();
        for (String line : List.of("TW A1 H1 A8", "DW B2 C3 D4 E5", "TL F2 B6 F6",
                "DL D1 G3 A4 H4 C7 G7 D8", "* H8")) {
            String[] parts = line.split(" ");
            for (int i = 1; i < parts.length; i++) quarter.put(parts[i], parts[0]);
        }
        for (int row = 0; row < 15; row++) {
            for (int col = 0; col < 15; col++) {
                char letter = (char) ('A' + Math.min(col, 14 - col));
                int number = Math.min(row, 14 - row) + 1;
                equal(quarter.getOrDefault("" + letter + number, ""), Board.bonusAt(row, col));
            }
        }
    }

    private static void inventory() {
        int[] expected = {9,2,2,4,12,2,3,2,9,1,1,4,2,6,8,2,1,6,4,6,4,2,2,1,2,1};
        int[] seen = new int[26];
        Tile.Bag bag = new Tile.Bag(new Random(1729));
        equal(expected, bag.getQuantities());
        for (int n = 98; n > 0; n--) {
            equal(n, bag.size());
            Tile tile = bag.getRand();
            seen[tile.letter - 'A']++;
            int points = switch (tile.letter) {
                case 'D', 'G' -> 2;
                case 'B', 'C', 'M', 'P' -> 3;
                case 'F', 'H', 'V', 'W', 'Y' -> 4;
                case 'K' -> 5;
                case 'J', 'X' -> 8;
                case 'Q', 'Z' -> 10;
                default -> 1;
            };
            equal(points, tile.score);
        }
        equal(expected, seen);
        equal(0, bag.size());
        equal(null, bag.getRand());
    }

    private static void reject(Board b, Word word) {
        Tile[][] before = b.getTiles();
        equal(0, b.tryPlaceWord(word));
        equal(before, b.getTiles());
    }

    private static void handout() {
        String[][] names = {{"HORN"}, {"FARM"}, {"PASTE","FARMS"}, {"MOB","NOT","BE"}, {"BIT","PI","AT"}};
        int[][] scores = {{14}, {9}, {15,10}, {8,4,6}, {10,10,2}};
        Word[] moves = {at("HORN", 7, 5, false), at("FA_M", 5, 7, true),
            at("PASTE", 9, 5, false), at("_OB", 8, 7, false), at("BIT", 10, 4, false)};
        Board b = new Board(s -> true);
        int total = 0;
        for (int i = 0; i < moves.length; i++) {
            List<Word> words = b.getWords(moves[i]);
            equal(names[i], words.stream().map(Word::text).toArray(String[]::new));
            equal(scores[i], words.stream().mapToInt(b::getScore).toArray());
            int result = b.tryPlaceWord(moves[i]);
            equal(Arrays.stream(scores[i]).sum(), result);
            total += result;
        }
        equal(88, total);
    }
}
