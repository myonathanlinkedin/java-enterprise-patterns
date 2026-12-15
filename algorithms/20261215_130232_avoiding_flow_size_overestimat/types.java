public interface Sketch {
    void add(String item, long count);
    long estimate(String item);
}

// Bloom filter interface
public interface Bloom {
    void add(String item);
    boolean mightContain(String item);
}

// Combined structure interface
public interface CMSWithBloom extends Sketch, Bloom {
}
