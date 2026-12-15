import java.util.*;

public class CountMinSketch implements Sketch {
    private final int depth;
    private final int width;
    private final long[][] table;
    private final long[] hashSeeds;

    public CountMinSketch(int depth, int width) {
        if (depth <= 0 || width <= 0) {
            throw new IllegalArgumentException("Depth and width must be positive");
        }
        this.depth = depth;
        this.width = width;
        this.table = new long[depth][width];
        this.hashSeeds = generateSeeds(depth);
    }

    private long[] generateSeeds(int n) {
        long[] seeds = new long[n];
        Random rnd = new Random(0xC0FFEE); // deterministic seed
        for (int i = 0; i < n; i++) {
            seeds[i] = rnd.nextLong() | 1L; // ensure odd for better mixing
        }
        return seeds;
    }

    private int hash(String item, long seed) {
        int h = item.hashCode();
        long mixed = ((long) h ^ seed) * 0x9e3779b97f4a7c15L;
        mixed ^= (mixed >>> 33);
        return (int) (mixed & (width - 1));
    }

    @Override
    public void add(String item, long count) {
        if (item == null) {
            throw new IllegalArgumentException("Item cannot be null");
        }
        if (count < 0) {
            throw new IllegalArgumentException("Count cannot be negative");
        }
        for (int i = 0; i < depth; i++) {
            int col = hash(item, hashSeeds[i]);
            table[i][col] += count;
        }
    }

    @Override
    public long estimate(String item) {
        if (item == null) {
            throw new IllegalArgumentException("Item cannot be null");
        }
        long min = Long.MAX_VALUE;
        for (int i = 0; i < depth; i++) {
            int col = hash(item, hashSeeds[i]);
            long val = table[i][col];
            if (val < min) {
                min = val;
            }
        }
        return min;
    }
}

public class BloomFilter implements Bloom {
    private final BitSet bits;
    private final int numHashFunctions;
    private final long[] hashSeeds;
    private final int size; // number of bits

    public BloomFilter(int size, int numHashFunctions) {
        if (size <= 0 || numHashFunctions <= 0) {
            throw new IllegalArgumentException("Size and number of hash functions must be positive");
        }
        this.size = size;
        this.bits = new BitSet(size);
        this.numHashFunctions = numHashFunctions;
        this.hashSeeds = generateSeeds(numHashFunctions);
    }

    private long[] generateSeeds(int n) {
        long[] seeds = new long[n];
        Random rnd = new Random(0xBEEF); // deterministic seed
        for (int i = 0; i < n; i++) {
            seeds[i] = rnd.nextLong() | 1L;
        }
        return seeds;
    }

    private int hash(String item, long seed) {
        int h = item.hashCode();
        long mixed = ((long) h ^ seed) * 0x9e3779b97f4a7c15L;
        mixed ^= (mixed >>> 33);
        return (int) (mixed & (size - 1));
    }

    @Override
    public void add(String item) {
        if (item == null) {
            throw new IllegalArgumentException("Item cannot be null");
        }
        for (int i = 0; i < numHashFunctions; i++) {
            int pos = hash(item, hashSeeds[i]);
            bits.set(pos);
        }
    }

    @Override
    public boolean mightContain(String item) {
        if (item == null) {
            throw new IllegalArgumentException("Item cannot be null");
        }
        for (int i = 0; i < numHashFunctions; i++) {
            int pos = hash(item, hashSeeds[i]);
            if (!bits.get(pos)) {
                return false;
            }
        }
        return true;
    }
}

// Combined structure: Count-Min Sketch guarded by a Bloom filter
public class CMSBloom implements CMSWithBloom {
    private final CountMinSketch cms;
    private final BloomFilter bloom;

    public CMSBloom(int depth, int width, int bloomSize, int bloomHashFunctions) {
        // Ensure width is a power of two for fast modulo via bitmask
        if (Integer.bitCount(width) != 1) {
            throw new IllegalArgumentException("Width must be a power of two");
        }
        this.cms = new CountMinSketch(depth, width);
        this.bloom = new BloomFilter(bloomSize, bloomHashFunctions);
    }

    @Override
    public void add(String item, long count) {
        // Insert into Bloom filter if not already present
        if (!bloom.mightContain(item)) {
            bloom.add(item);
        }
        cms.add(item, count);
    }

    @Override
    public long estimate(String item) {
        // If Bloom says definitely not present, return zero.
        if (!bloom.mightContain(item)) {
            return 0L;
        }
        return cms.estimate(item);
    }

    @Override
    public void add(String item) {
        // Convenience: add with count = 1
        add(item, 1L);
    }

    @Override
    public boolean mightContain(String item) {
        return bloom.mightContain(item);
    }
}
