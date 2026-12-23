package com.anazzm.logpulse.engine;

/**
 * A window of {@code window} buckets is a spike when it holds at least {@code minCount} problems and more than
 * {@code factor} times the average of the {@code history} buckets before it.
 */
public record SpikeSettings(int window, int history, double factor, long minCount) {

    public static final SpikeSettings DEFAULT = new SpikeSettings(5, 60, 3.0, 20);

    public SpikeSettings {
        if (window < 1 || history < 1 || factor <= 0 || minCount < 1) {
            throw new IllegalArgumentException("window, history, factor and minCount must all be positive");
        }
    }
}
