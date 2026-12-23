package com.anazzm.logpulse.bench;

import com.anazzm.logpulse.engine.ErrorCount;
import com.anazzm.logpulse.engine.TopK;
import com.anazzm.logpulse.naive.Naive;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import org.openjdk.jmh.annotations.Benchmark;
import org.openjdk.jmh.annotations.Param;
import org.openjdk.jmh.annotations.Scope;
import org.openjdk.jmh.annotations.Setup;
import org.openjdk.jmh.annotations.State;

@State(Scope.Benchmark)
public class TopKBenchmark extends Base {

    @Param({"20", "10000", "1000000"})
    public int distinct;

    private final Map<String, Long> counts = new HashMap<>();

    @Setup
    public void fill() {
        Random random = new Random(1);
        for (int i = 0; i < distinct; i++) {
            counts.put("ERROR_" + i, (long) random.nextInt(1_000_000));
        }
    }

    @Benchmark
    public List<ErrorCount> boundedHeap() {
        return TopK.of(counts, 10);
    }

    @Benchmark
    public List<ErrorCount> sortEverything() {
        return Naive.top(counts, 10);
    }
}
