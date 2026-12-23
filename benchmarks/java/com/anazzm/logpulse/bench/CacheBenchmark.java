package com.anazzm.logpulse.bench;

import com.anazzm.logpulse.engine.ErrorCount;
import com.anazzm.logpulse.engine.LogIndex;
import com.anazzm.logpulse.engine.QueryEngine;
import com.anazzm.logpulse.engine.TopK;
import java.util.List;
import org.openjdk.jmh.annotations.Benchmark;
import org.openjdk.jmh.annotations.Scope;
import org.openjdk.jmh.annotations.Setup;
import org.openjdk.jmh.annotations.State;

/** The same top 10 question asked again and again over 100,000 distinct errors. */
@State(Scope.Benchmark)
public class CacheBenchmark extends Base {

    private LogIndex index;
    private QueryEngine engine;

    @Setup
    public void fill() {
        LogIndex.Builder builder = new LogIndex.Builder();
        for (int i = 0; i < 100_000; i++) {
            builder.add("2026-12-23T00:00:00.000Z WARN  [id] Handler : error code=E" + i);
        }
        index = builder.build();
        engine = new QueryEngine(index);
    }

    @Benchmark
    public List<ErrorCount> cached() {
        return engine.top(10);
    }

    @Benchmark
    public List<ErrorCount> recomputed() {
        return TopK.of(index.counts(), 10);
    }
}
