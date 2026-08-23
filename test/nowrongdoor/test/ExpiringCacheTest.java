package nowrongdoor.test;

import nowrongdoor.resilience.ExpiringCache;

public class ExpiringCacheTest {
    public static void run() {
        System.out.println("[TEST] Running ExpiringCacheTest...");

        ExpiringCache<String, String> cache = new ExpiringCache<>(100); // 100ms TTL

        cache.put("key1", "value1");
        if (!"value1".equals(cache.get("key1"))) {
            throw new AssertionError("Cache should return stored value");
        }

        // Wait for TTL expiration
        try {
            Thread.sleep(150);
        } catch (InterruptedException ignored) {}

        if (cache.get("key1") != null) {
            throw new AssertionError("Cache entry should have expired");
        }

        // Explicit TTL override
        cache.put("key2", "value2", 1000); // 1000ms TTL
        if (!"value2".equals(cache.get("key2"))) {
            throw new AssertionError("Cache should return value with custom TTL");
        }

        cache.invalidate("key2");
        if (cache.get("key2") != null) {
            throw new AssertionError("Cache entry should be removed after invalidate");
        }

        System.out.println("  ✓ ExpiringCacheTest passed all assertions.");
    }
}
