package nowrongdoor.resilience;

import java.util.concurrent.ConcurrentHashMap;

public class ExpiringCache<K, V> {
    public static class CacheEntry<V> {
        private final V value;
        private final long creationTimestamp;
        private final long ttlMillis;

        public CacheEntry(V value, long ttlMillis) {
            this.value = value;
            this.creationTimestamp = System.currentTimeMillis();
            this.ttlMillis = ttlMillis;
        }

        public boolean isExpired() {
            return System.currentTimeMillis() - creationTimestamp > ttlMillis;
        }

        public V getValue() {
            return value;
        }

        public long getCreationTimestamp() {
            return creationTimestamp;
        }

        public long getAgeMillis() {
            return System.currentTimeMillis() - creationTimestamp;
        }
    }

    private final ConcurrentHashMap<K, CacheEntry<V>> map = new ConcurrentHashMap<>();
    private final long defaultTtlMillis;

    public ExpiringCache(long defaultTtlMillis) {
        this.defaultTtlMillis = defaultTtlMillis;
    }

    public void put(K key, V value) {
        put(key, value, defaultTtlMillis);
    }

    public void put(K key, V value, long ttlMillis) {
        if (key != null && value != null) {
            map.put(key, new CacheEntry<>(value, ttlMillis));
        }
    }

    public V get(K key) {
        CacheEntry<V> entry = map.get(key);
        if (entry == null) {
            return null;
        }
        if (entry.isExpired()) {
            map.remove(key, entry);
            return null;
        }
        return entry.getValue();
    }

    public CacheEntry<V> getEntry(K key) {
        CacheEntry<V> entry = map.get(key);
        if (entry == null) {
            return null;
        }
        if (entry.isExpired()) {
            map.remove(key, entry);
            return null;
        }
        return entry;
    }

    public boolean contains(K key) {
        return get(key) != null;
    }

    public void invalidate(K key) {
        map.remove(key);
    }

    public void clear() {
        map.clear();
    }

    public int size() {
        return map.size();
    }
}
