package com.anazzm.logpulse.naive;

import com.anazzm.logpulse.engine.ErrorCount;
import com.anazzm.logpulse.engine.Spike;
import com.anazzm.logpulse.engine.SpikeDetector;
import com.anazzm.logpulse.engine.SpikeSettings;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * The straightforward version of every query. They are kept for two reasons: the tests compare the optimized code
 * against them on random input, and the benchmarks measure what the optimization buys.
 */
public final class Naive {

    private Naive() {
    }

    /** Sorts every distinct error: O(U log U). */
    public static List<ErrorCount> top(Map<String, Long> counts, int k) {
        List<ErrorCount> all = new ArrayList<>(counts.size());
        counts.forEach((name, count) -> all.add(new ErrorCount(name, count)));
        all.sort(ErrorCount.RANKING.reversed());
        return all.subList(0, Math.min(k, all.size()));
    }

    /** Adds up the range one bucket at a time: O(B). */
    public static long sum(long[] series, int from, int to) {
        long total = 0;
        for (int i = from; i < to; i++) {
            total += series[i];
        }
        return total;
    }

    /** First index of the largest value in the range, or -1 if the range is empty: O(B). */
    public static int indexOfMax(long[] series, int from, int to) {
        int best = -1;
        for (int i = from; i < to; i++) {
            if (best < 0 || series[i] > series[best]) {
                best = i;
            }
        }
        return best;
    }

    /** Checks every name: O(U) before sorting the matches. */
    public static List<String> withPrefix(Iterable<String> names, String prefix, int limit) {
        List<String> found = new ArrayList<>();
        for (String name : names) {
            if (name.startsWith(prefix)) {
                found.add(name);
            }
        }
        found.sort(null);
        return found.subList(0, Math.min(limit, found.size()));
    }

    /** Recounts the window and its history at every position: O(B * (window + history)). */
    public static List<Spike> spikes(long[] series, SpikeSettings settings) {
        List<Spike> spikes = new ArrayList<>();
        int window = settings.window();
        int history = settings.history();
        for (int end = window + history - 1; end < series.length; end++) {
            int start = end - window + 1;
            long count = sum(series, start, end + 1);
            double expected = (double) sum(series, start - history, start) * window / history;
            if (count >= settings.minCount() && count > settings.factor() * expected) {
                SpikeDetector.merge(spikes, start, end, count, expected);
            }
        }
        return spikes;
    }
}
