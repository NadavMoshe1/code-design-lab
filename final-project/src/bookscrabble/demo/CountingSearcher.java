package bookscrabble.demo;

import bookscrabble.search.FileSearcher;

/** Counts lookups that reach the files. The wrapped searcher does the work. */
final class CountingSearcher implements FileSearcher {
    private final FileSearcher searcher;
    private int calls;

    CountingSearcher(FileSearcher searcher) { this.searcher = searcher; }

    int calls() { return calls; }

    @Override public Result find(String word, String... fileNames) {
        calls++;
        return searcher.find(word, fileNames);
    }

    @Override public void stop() { searcher.stop(); }
}
