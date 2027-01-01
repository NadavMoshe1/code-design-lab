package bookscrabble.dictionary;

import bookscrabble.cache.CacheManager;
import bookscrabble.cache.LFU;
import bookscrabble.cache.LRU;
import bookscrabble.search.BookText;
import bookscrabble.search.FileSearcher;
import bookscrabble.search.ParIOSearcher;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Objects;

/** One fixed set of UTF-8 books. query is fast, challenge reads the books, isWord gates play. */
public final class Dictionary implements AutoCloseable {
    /** The handout suggests 256, which a real book fills completely. See test F09. */
    static final int FILTER_BITS = 1 << 20;

    private final String[] books;
    private final BloomFilter filter;
    // Both caches hold facts only. A positive filter answer is a guess and is never stored.
    private final CacheManager positive = new CacheManager(400, new LRU());
    private final CacheManager negative = new CacheManager(100, new LFU());
    private final FileSearcher searcher;
    private volatile boolean closed;

    public Dictionary(String... books) {
        this(FILTER_BITS, new ParIOSearcher(), books);
    }

    /** Takes ownership of the searcher, including if indexing fails. */
    public Dictionary(int bits, FileSearcher searcher, String... books) {
        this.searcher = Objects.requireNonNull(searcher);
        try {
            this.books = books.clone();
            this.filter = new BloomFilter(bits, "MD5", "SHA-1");
            for (String file : this.books) {
                BookText.scan(file, token -> {
                    filter.add(token);
                    return false;
                }, () -> false);
            }
        } catch (IOException e) {
            searcher.close();
            throw new UncheckedIOException("Cannot index the selected books", e);
        } catch (RuntimeException e) {
            searcher.close();
            throw e;
        }
    }

    /** False is certain. True may still be a filter collision, unless the word was verified before. */
    public synchronized boolean query(String word) {
        String key = BookText.normalize(word);
        if (closed || key == null) return false;
        if (recall(positive, key)) return true;
        if (recall(negative, key)) return false;
        if (filter.contains(key)) return true;
        negative.add(key);
        return false;
    }

    /** Always reads the books. A completed answer is a fact, so it is remembered. */
    public boolean challenge(String word) {
        String key = BookText.normalize(word);
        if (closed || key == null) return false;
        // Never hold the cache lock while waiting for workers. close can stop an active scan.
        FileSearcher.Result result = searcher.find(key, books);
        synchronized (this) {
            if (closed || result == FileSearcher.Result.FAILED) return false;
            boolean found = result == FileSearcher.Result.FOUND;
            (found ? positive : negative).add(key);
            return found;
        }
    }

    /** The rule for scoring. A hint is never enough, but a verified word is not searched again. */
    public boolean isWord(String word) {
        return isVerified(word) || (query(word) && challenge(word));
    }

    private synchronized boolean isVerified(String word) {
        String key = BookText.normalize(word);
        return !closed && key != null && recall(positive, key);
    }

    /** A cache hit is also a use, so the replacement policy has to hear about it. */
    private static boolean recall(CacheManager cache, String key) {
        if (!cache.query(key)) return false;
        cache.add(key);
        return true;
    }

    @Override public synchronized void close() {
        if (!closed) {
            closed = true;
            searcher.close();
        }
    }
}
