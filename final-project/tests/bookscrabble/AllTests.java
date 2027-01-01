package bookscrabble;

import bookscrabble.board.BoardTests;
import bookscrabble.cache.CacheTests;
import bookscrabble.dictionary.DictionaryTests;
import bookscrabble.demo.IntegrationTests;
import bookscrabble.search.SearchTests;
import java.nio.file.Files;
import java.nio.file.Path;

public final class AllTests {
    private AllTests() {}

    public static void main(String[] args) throws Exception {
        BoardTests.run();
        CacheTests.run();
        Path folder = Files.createTempDirectory("book-scrabble-");
        Path first = folder.resolve("a story.txt"), second = folder.resolve("other.txt");
        try {
            Files.writeString(first, "HoRn, farm! catalog. PI-at. PASTE.");
            Files.writeString(second, " ".repeat(4093) + "orchard — NIGHT");
            SearchTests.run(first, second);
            DictionaryTests.run(first, second);
        } finally {
            Files.deleteIfExists(first);
            Files.deleteIfExists(second);
            Files.deleteIfExists(folder);
        }
        IntegrationTests.run();
        System.out.println("All " + Checks.count() + " tests passed.");
    }
}
