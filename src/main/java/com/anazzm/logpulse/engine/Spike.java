package com.anazzm.logpulse.engine;

/**
 * A run of buckets, {@code startBucket} to {@code endBucket} inclusive, whose counts were far above normal.
 * {@code peak} is the largest window total in the run and {@code expected} the normal total at that moment.
 */
public record Spike(int startBucket, int endBucket, long peak, double expected) {
}
