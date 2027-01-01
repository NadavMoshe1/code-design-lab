package bookscrabble.cache;

/** Each instance belongs to one CacheManager. */
public interface CacheReplacementPolicy {
    void add(String word);
    String remove();
}
