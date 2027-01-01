package bookscrabble.cache;

import java.util.LinkedHashMap;
import java.util.Map;

/** Insertion order breaks ties. A hit raises the count without reordering the key. */
public final class LFU implements CacheReplacementPolicy {
    private final Map<String, Long> counts = new LinkedHashMap<>();

    @Override public void add(String word) {
        counts.merge(word, 1L, Long::sum);
    }

    @Override public String remove() {
        String victim = null;
        long least = Long.MAX_VALUE;
        for (var entry : counts.entrySet()) {
            if (victim == null || entry.getValue() < least) {
                victim = entry.getKey();
                least = entry.getValue();
            }
        }
        if (victim != null) counts.remove(victim);
        return victim;
    }
}
