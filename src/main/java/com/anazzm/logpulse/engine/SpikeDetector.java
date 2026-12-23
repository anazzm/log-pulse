package com.anazzm.logpulse.engine;

import java.util.ArrayList;
import java.util.List;

/**
 * Sliding-window spike detection. Two running totals move along the series, one for the current window and one for
 * the history before it, so the whole scan is O(B) for B buckets whatever the window size.
 */
public final class SpikeDetector {

    private SpikeDetector() {
    }

    public static List<Spike> detect(long[] series, SpikeSettings settings) {
        int window = settings.window();
        int history = settings.history();
        List<Spike> spikes = new ArrayList<>();
        long windowSum = 0;
        long historySum = 0;
        for (int end = 0; end < series.length; end++) {
            windowSum += series[end];
            int leaving = end - window;
            if (leaving >= 0) {
                windowSum -= series[leaving];
                historySum += series[leaving];
                if (leaving - history >= 0) {
                    historySum -= series[leaving - history];
                }
            }
            // Without a full history there is nothing to compare against.
            if (end - window - history + 1 < 0) {
                continue;
            }
            double expected = (double) historySum * window / history;
            if (windowSum >= settings.minCount() && windowSum > settings.factor() * expected) {
                merge(spikes, end - window + 1, end, windowSum, expected);
            }
        }
        return spikes;
    }

    /** Overlapping or touching windows are reported as one spike. */
    public static void merge(List<Spike> spikes, int start, int end, long count, double expected) {
        if (!spikes.isEmpty()) {
            Spike last = spikes.get(spikes.size() - 1);
            if (start <= last.endBucket() + 1) {
                boolean higher = count > last.peak();
                spikes.set(spikes.size() - 1, new Spike(last.startBucket(), end,
                        higher ? count : last.peak(), higher ? expected : last.expected()));
                return;
            }
        }
        spikes.add(new Spike(start, end, count, expected));
    }
}
