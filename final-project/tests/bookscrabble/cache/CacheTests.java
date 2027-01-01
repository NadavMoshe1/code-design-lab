package bookscrabble.cache;

import static bookscrabble.Checks.*;

public final class CacheTests {
    private CacheTests() {}

    public static void run() throws Exception {
        test("C01  Strategy changes eviction for the same trace", () -> {
            CacheManager lru = new CacheManager(2, new LRU());
            CacheManager lfu = new CacheManager(2, new LFU());
            for (String key : "A A B C".split(" ")) {
                lru.add(key);
                lfu.add(key);
            }
            check(!lru.query("A") && lru.query("B"), "LRU must drop A");
            check(lfu.query("A") && !lfu.query("B"), "LFU must drop B");
            check(lru.query("C") && lfu.query("C"), "C must remain");
        });
        test("C02  Handout LRU and LFU examples", () -> {
            LRU lru = new LRU();
            for (String s : "A B C A".split(" ")) lru.add(s);
            equal("B", lru.remove());
            equal("C", lru.remove());
            equal("A", lru.remove());
            equal(null, lru.remove());
            LFU lfu = new LFU();
            for (String s : "A B B A B C".split(" ")) lfu.add(s);
            equal("C", lfu.remove());
            equal("A", lfu.remove());
            equal("B", lfu.remove());
            equal(null, lfu.remove());
        });
        test("C03  LFU ties follow first insertion even after access", () -> {
            LFU lfu = new LFU();
            for (String s : "A B B A".split(" ")) lfu.add(s);
            equal("A", lfu.remove());
        });
        test("C04  An arriving key can lose under LFU", () -> {
            CacheManager c = new CacheManager(2, new LFU());
            for (String s : "A B A B C".split(" ")) c.add(s);
            check(!c.query("C"), "C has the lowest frequency");
            equal(2, c.size());
        });
        test("C05  A probe is not a use, and the policy never outgrows the cache", () -> {
            for (var policy : new CacheReplacementPolicy[] {new LRU(), new LFU()}) {
                CacheManager c = new CacheManager(2, policy);
                c.add("A"); c.add("B");
                check(c.query("A"), "expected hit");
                c.add("C");
                check(!c.query("A"), "the probe changed the order");
                for (int i = 0; i < 2000; i++) c.add("key" + i);
                equal(2, c.size());
                policy.remove(); policy.remove();
                equal(null, policy.remove());
            }
        });
        test("C06  Disabled and invalid capacities", () -> {
            CacheManager none = new CacheManager(0, new LRU());
            none.add("A");
            equal(0, none.size());
            rejects(IllegalArgumentException.class, () -> new CacheManager(-1, new LFU()));
        });
    }
}
