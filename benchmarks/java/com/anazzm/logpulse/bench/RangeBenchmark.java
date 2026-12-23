package com.anazzm.logpulse.bench;

import com.anazzm.logpulse.naive.Naive;
import com.anazzm.logpulse.structures.SegmentTree;
import java.util.Random;
import org.openjdk.jmh.annotations.Benchmark;
import org.openjdk.jmh.annotations.Param;
import org.openjdk.jmh.annotations.Scope;
import org.openjdk.jmh.annotations.Setup;
import org.openjdk.jmh.annotations.State;

/** Sums random time ranges. 1,440 buckets is a day of minutes; 525,600 is a year. */
@State(Scope.Thread)
public class RangeBenchmark extends Base {

    private static final int RANGES = 1024;

    @Param({"1440", "525600"})
    public int buckets;

    private long[] series;
    private SegmentTree tree;
    private final int[] from = new int[RANGES];
    private final int[] to = new int[RANGES];
    private int next;

    @Setup
    public void fill() {
        Random random = new Random(2);
        series = random.longs(buckets, 0, 100).toArray();
        tree = new SegmentTree(series);
        for (int i = 0; i < RANGES; i++) {
            int a = random.nextInt(buckets + 1);
            int b = random.nextInt(buckets + 1);
            from[i] = Math.min(a, b);
            to[i] = Math.max(a, b);
        }
    }

    @Benchmark
    public long segmentTree() {
        int i = next++ & (RANGES - 1);
        return tree.sum(from[i], to[i]);
    }

    @Benchmark
    public long scan() {
        int i = next++ & (RANGES - 1);
        return Naive.sum(series, from[i], to[i]);
    }
}
