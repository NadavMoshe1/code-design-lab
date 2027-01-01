package bookscrabble.cache;

import java.util.LinkedHashSet;

public final class LRU implements CacheReplacementPolicy {
    private final LinkedHashSet<String> order = new LinkedHashSet<>();

    @Override public void add(String word) {
        order.remove(word);
        order.add(word);
    }

    @Override public String remove() {
        if (order.isEmpty()) return null;
        String oldest = order.iterator().next();
        order.remove(oldest);
        return oldest;
    }
}
