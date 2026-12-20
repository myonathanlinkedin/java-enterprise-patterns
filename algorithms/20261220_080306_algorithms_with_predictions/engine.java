import java.util.*;

public final class PageReplacementEngine {
    public static int optimalPageFaults(int[] references, int capacity) {
        if (references == null || references.length == 0) {
            return 0;
        }
        if (capacity <= 0) {
            return references.length;
        }

        // Build future indices map
        Map<Integer, Deque<Integer>> futureIndices = new HashMap<>();
        for (int i = references.length - 1; i >= 0; i--) {
            int page = references[i];
            futureIndices.computeIfAbsent(page, k -> new LinkedList<>()).addFirst(i);
        }

        Set<Integer> cache = new HashSet<>(capacity);
        int misses = 0;

        for (int i = 0; i < references.length; i++) {
            int page = references[i];
            Deque<Integer> queue = futureIndices.get(page);
            // Remove current index
            if (queue != null && !queue.isEmpty() && queue.peekFirst() == i) {
                queue.pollFirst();
            }

            if (cache.contains(page)) {
                continue; // hit
            }

            // miss
            misses++;
            if (cache.size() < capacity) {
                cache.add(page);
            } else {
                // Evict page with farthest next use
                int pageToEvict = -1;
                int farthestNext = -1;
                for (int cachedPage : cache) {
                    Deque<Integer> q = futureIndices.get(cachedPage);
                    int nextIdx = (q == null || q.isEmpty()) ? Integer.MAX_VALUE : q.peekFirst();
                    if (nextIdx > farthestNext) {
                        farthestNext = nextIdx;
                        pageToEvict = cachedPage;
                    }
                }
                cache.remove(pageToEvict);
                cache.add(page);
            }
        }
        return misses;
    }
}
