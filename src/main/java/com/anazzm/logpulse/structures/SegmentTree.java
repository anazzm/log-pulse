package com.anazzm.logpulse.structures;

/**
 * Iterative segment tree over a fixed number of counters. Range sum, range maximum and point update are all
 * O(log n). Ranges are half open: {@code from} is included and {@code to} is not.
 */
public final class SegmentTree {

    private final int size;
    private final long[] sums;
    /** For each node, the index of the largest value below it. Ties go to the lowest index. */
    private final int[] maxIndex;

    public SegmentTree(long[] values) {
        size = values.length;
        sums = new long[2 * size];
        maxIndex = new int[2 * size];
        for (int i = 0; i < size; i++) {
            sums[size + i] = values[i];
            maxIndex[size + i] = i;
        }
        for (int node = size - 1; node > 0; node--) {
            pull(node);
        }
    }

    public int size() {
        return size;
    }

    public void add(int index, long delta) {
        int node = size + index;
        sums[node] += delta;
        for (node /= 2; node > 0; node /= 2) {
            pull(node);
        }
    }

    public long sum(int from, int to) {
        checkRange(from, to);
        long total = 0;
        for (int l = from + size, r = to + size; l < r; l /= 2, r /= 2) {
            if ((l & 1) == 1) {
                total += sums[l++];
            }
            if ((r & 1) == 1) {
                total += sums[--r];
            }
        }
        return total;
    }

    /** Index of the largest value in the range, or -1 if the range is empty. */
    public int indexOfMax(int from, int to) {
        checkRange(from, to);
        int best = -1;
        for (int l = from + size, r = to + size; l < r; l /= 2, r /= 2) {
            if ((l & 1) == 1) {
                best = better(best, maxIndex[l++]);
            }
            if ((r & 1) == 1) {
                best = better(best, maxIndex[--r]);
            }
        }
        return best;
    }

    private void pull(int node) {
        sums[node] = sums[2 * node] + sums[2 * node + 1];
        maxIndex[node] = better(maxIndex[2 * node], maxIndex[2 * node + 1]);
    }

    private int better(int a, int b) {
        if (a < 0) {
            return b;
        }
        long left = sums[size + a];
        long right = sums[size + b];
        if (left != right) {
            return left > right ? a : b;
        }
        return Math.min(a, b);
    }

    private void checkRange(int from, int to) {
        if (from < 0 || to > size || from > to) {
            throw new IndexOutOfBoundsException("range " + from + ".." + to + " of " + size);
        }
    }
}
