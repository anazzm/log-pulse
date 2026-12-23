package com.anazzm.logpulse.bench;

import com.anazzm.logpulse.engine.Spike;
import com.anazzm.logpulse.engine.SpikeDetector;
import com.anazzm.logpulse.engine.SpikeSettings;
import com.anazzm.logpulse.naive.Naive;
import java.util.List;
import java.util.Random;
import org.openjdk.jmh.annotations.Benchmark;
import org.openjdk.jmh.annotations.Scope;
import org.openjdk.jmh.annotations.Setup;
import org.openjdk.jmh.annotations.State;

/** Scans a year of minutes with a 5 minute window and a 60 minute history. */
@State(Scope.Benchmark)
public class SpikeBenchmark extends Base {

    private long[] series;

    @Setup
    public void fill() {
        series = new Random(3).longs(525_600, 0, 10).toArray();
    }

    @Benchmark
    public List<Spike> slidingWindow() {
        return SpikeDetector.detect(series, SpikeSettings.DEFAULT);
    }

    @Benchmark
    public List<Spike> recountEveryWindow() {
        return Naive.spikes(series, SpikeSettings.DEFAULT);
    }
}
