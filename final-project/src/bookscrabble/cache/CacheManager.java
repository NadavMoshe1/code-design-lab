package bookscrabble.cache;

import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

public final class CacheManager {
    private final int capacity;
    private final CacheReplacementPolicy policy;
    private final Set<String> entries = new HashSet<>();

    public CacheManager(int capacity, CacheReplacementPolicy policy) {
        if (capacity < 0) throw new IllegalArgumentException("Negative capacity");
        this.capacity = capacity;
        this.policy = Objects.requireNonNull(policy);
    }

    /** Membership only. Use add to record a request, including a hit. */
    public boolean query(String word) { return entries.contains(word); }
    public int size() { return entries.size(); }

    public void add(String word) {
        Objects.requireNonNull(word);
        if (capacity == 0) return;
        policy.add(word);
        entries.add(word);
        if (entries.size() > capacity && !entries.remove(policy.remove())) {
            throw new IllegalStateException("Replacement policy returned an unknown key");
        }
    }
}
