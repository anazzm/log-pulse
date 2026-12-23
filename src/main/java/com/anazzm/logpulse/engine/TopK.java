package com.anazzm.logpulse.engine;

import com.anazzm.logpulse.structures.BoundedMinHeap;
import java.util.List;
import java.util.Map;

public final class TopK {

    private TopK() {
    }

    public static List<ErrorCount> of(Map<String, Long> counts, int k) {
        BoundedMinHeap<ErrorCount> heap = new BoundedMinHeap<>(Math.min(k, counts.size()), ErrorCount.RANKING);
        counts.forEach((name, count) -> heap.offer(new ErrorCount(name, count)));
        return heap.bestFirst();
    }
}
