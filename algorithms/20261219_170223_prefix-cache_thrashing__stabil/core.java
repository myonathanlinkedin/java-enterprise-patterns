import java.util.*;

public class PrefixCache {
    private static class CacheEntry {
        String prefix;
        int hitCount;
        long lastAccess; // request index

        CacheEntry(String prefix, int hitCount, long lastAccess) {
            this.prefix = prefix;
            this.hitCount = hitCount;
            this.lastAccess = lastAccess;
        }
    }

    private final int capacity;
    private final int thrashWindow;          // number of requests within which re‑admission is considered thrashing
    private final int thrashLimitPerPrefix;  // max allowed thrashing events before admission is denied

    private long requestCounter = 0;

    // main cache: prefix -> entry
    private final Map<String, CacheEntry> cache = new HashMap<>();

    // records of recent evictions: prefix -> request index when evicted
    private final Map<String, Long> recentEvictions = new HashMap<>();

    // thrashing counters per prefix
    private final Map<String, Integer> thrashCounters = new HashMap<>();

    public PrefixCache(int capacity, int thrashWindow, int thrashLimitPerPrefix) {
        if (capacity <= 0) throw new IllegalArgumentException("capacity must be > 0");
        if (thrashWindow < 0) throw new IllegalArgumentException("thrashWindow must be >= 0");
        if (thrashLimitPerPrefix < 0) throw new IllegalArgumentException("thrashLimitPerPrefix must be >= 0");
        this.capacity = capacity;
        this.thrashWindow = thrashWindow;
        this.thrashLimitPerPrefix = thrashLimitPerPrefix;
    }

    /**
     * Access a prefix.
     *
     * @param prefix the request prefix (non‑null)
     * @return true if the request was served from cache (hit), false otherwise (miss).
     *         In both cases the cache state is updated according to admission control.
     */
    public boolean access(String prefix) {
        Objects.requireNonNull(prefix, "prefix cannot be null");
        requestCounter++;

        CacheEntry entry = cache.get(prefix);
        if (entry != null) {
            // Cache hit
            entry.hitCount++;
            entry.lastAccess = requestCounter;
            return true;
        }

        // Cache miss – decide whether to admit
        boolean isThrashing = false;
        Long evictedAt = recentEvictions.get(prefix);
        if (evictedAt != null && (requestCounter - evictedAt) <= thrashWindow) {
            isThrashing = true;
            // update thrash counter
            int cnt = thrashCounters.getOrDefault(prefix, 0) + 1;
            thrashCounters.put(prefix, cnt);
            if (cnt > thrashLimitPerPrefix) {
                // Admission denied due to excessive thrashing
                recentEvictions.remove(prefix); // clean up
                return false;
            }
        }

        // Admit the prefix
        if (cache.size() >= capacity) {
            evictLFU(prefix);
        }
        int initialHit = isThrashing ? computeBoostedHitCount() : 1;
        CacheEntry newEntry = new CacheEntry(prefix, initialHit, requestCounter);
        cache.put(prefix, newEntry);
        recentEvictions.remove(prefix); // no longer recent eviction
        return false;
    }

    private int computeBoostedHitCount() {
        // Boosted count is one more than the current maximum hit count in the cache
        int max = 0;
        for (CacheEntry e : cache.values()) {
            if (e.hitCount > max) max = e.hitCount;
        }
        return max + 1;
    }

    private void evictLFU(String incomingPrefix) {
        // Find entry with smallest hitCount; tie‑break by oldest lastAccess
        CacheEntry victim = null;
        for (CacheEntry e : cache.values()) {
            if (victim == null ||
                e.hitCount < victim.hitCount ||
                (e.hitCount == victim.hitCount && e.lastAccess < victim.lastAccess)) {
                victim = e;
            }
        }
        if (victim != null) {
            cache.remove(victim.prefix);
            recentEvictions.put(victim.prefix, requestCounter);
        }
    }

    /** Returns the current hit count for a prefix, or 0 if not present. */
    public int getHitCount(String prefix) {
        CacheEntry e = cache.get(prefix);
        return e == null ? 0 : e.hitCount;
    }

    /** Returns the number of entries currently stored in the cache. */
    public int size() {
        return cache.size();
    }

    /** Returns an immutable snapshot of the cached prefixes. */
    public Set<String> getCachedPrefixes() {
        return Collections.unmodifiableSet(new HashSet<>(cache.keySet()));
    }
}
