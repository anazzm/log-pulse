package com.anazzm.logpulse.engine;

import com.anazzm.logpulse.structures.LruCache;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

/** Answers questions about an index. Top-K and spike queries are cached, since they cost the most. */
public final class QueryEngine {

    public record Peak(Instant minute, long count) {
    }

    private record TopKey(int k) {
    }

    private final LogIndex index;
    private final LruCache<Object, Object> cache;
    private long cacheHits;

    public QueryEngine(LogIndex index) {
        this(index, 128);
    }

    public QueryEngine(LogIndex index, int cacheSize) {
        this.index = index;
        this.cache = new LruCache<>(cacheSize);
    }

    public List<ErrorCount> top(int k) {
        return cached(new TopKey(k), () -> List.copyOf(TopK.of(index.counts(), k)));
    }

    /** Problems in the minutes from {@code from} (included) to {@code to} (excluded). */
    public long count(Instant from, Instant to) {
        int[] range = buckets(from, to);
        return index.tree().sum(range[0], range[1]);
    }

    /** The busiest minute in the range, or empty if the range holds no problems. */
    public Optional<Peak> peak(Instant from, Instant to) {
        int[] range = buckets(from, to);
        int best = index.tree().indexOfMax(range[0], range[1]);
        if (best < 0) {
            return Optional.empty();
        }
        long count = index.tree().sum(best, best + 1);
        return count == 0 ? Optional.empty() : Optional.of(new Peak(minuteOf(best), count));
    }

    public List<ErrorCount> search(String prefix, int limit) {
        return index.names().withPrefix(prefix, limit).stream()
                .map(name -> new ErrorCount(name, index.counts().get(name)))
                .toList();
    }

    public List<Spike> spikes(SpikeSettings settings) {
        return cached(settings, () -> List.copyOf(SpikeDetector.detect(index.series(), settings)));
    }

    public Instant minuteOf(int bucket) {
        return Instant.ofEpochMilli((index.firstBucket() + bucket) * LogIndex.BUCKET_MILLIS);
    }

    public long cacheHits() {
        return cacheHits;
    }

    /** Turns two instants into a half-open range of series positions, clipped to the log. */
    private int[] buckets(Instant from, Instant to) {
        if (to.isBefore(from)) {
            throw new IllegalArgumentException("'from' must not be after 'to'");
        }
        long first = Math.floorDiv(from.toEpochMilli(), LogIndex.BUCKET_MILLIS) - index.firstBucket();
        long end = -Math.floorDiv(-to.toEpochMilli(), LogIndex.BUCKET_MILLIS) - index.firstBucket();
        int low = (int) Math.max(0, Math.min(first, index.bucketCount()));
        int high = (int) Math.max(low, Math.min(end, index.bucketCount()));
        return new int[] {low, high};
    }

    @SuppressWarnings("unchecked")
    private <T> T cached(Object key, Supplier<T> compute) {
        Object value = cache.get(key);
        if (value != null) {
            cacheHits++;
            return (T) value;
        }
        T result = compute.get();
        cache.put(key, result);
        return result;
    }
}
