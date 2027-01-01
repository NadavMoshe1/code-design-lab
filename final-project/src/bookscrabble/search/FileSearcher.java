package bookscrabble.search;

/** The boolean course API plus enough information to avoid caching an I/O failure. */
public interface FileSearcher extends AutoCloseable {
    enum Result {
        FOUND, ABSENT, FAILED;

        /** Combine the answers of two books. One hit settles it. One failure leaves "absent" unproven. */
        Result combine(Result other) {
            if (this == FOUND || other == FOUND) return FOUND;
            return this == FAILED || other == FAILED ? FAILED : ABSENT;
        }
    }

    Result find(String word, String... fileNames);

    default boolean search(String word, String... fileNames) {
        return find(word, fileNames) == Result.FOUND;
    }

    /** Terminal and idempotent. A successful search does not call stop. */
    void stop();

    @Override default void close() { stop(); }
}
