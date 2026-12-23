package com.anazzm.logpulse.structures;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * Keeps the best {@code capacity} items seen so far. The worst of them sits at the root, so a new item only has to
 * beat the root to get in. Offering U items costs O(U log K) time and O(K) space.
 */
public final class BoundedMinHeap<T> {

    private final int capacity;
    private final Comparator<? super T> ranking;
    private final List<T> heap = new ArrayList<>();

    /** @param ranking a comparator under which a better item compares as greater */
    public BoundedMinHeap(int capacity, Comparator<? super T> ranking) {
        if (capacity < 0) {
            throw new IllegalArgumentException("capacity must not be negative");
        }
        this.capacity = capacity;
        this.ranking = ranking;
    }

    public void offer(T item) {
        if (heap.size() < capacity) {
            heap.add(item);
            siftUp(heap.size() - 1);
        } else if (capacity > 0 && ranking.compare(item, heap.get(0)) > 0) {
            heap.set(0, item);
            siftDown(0);
        }
    }

    public List<T> bestFirst() {
        List<T> result = new ArrayList<>(heap);
        result.sort(ranking.reversed());
        return result;
    }

    private void siftUp(int child) {
        while (child > 0) {
            int parent = (child - 1) / 2;
            if (ranking.compare(heap.get(child), heap.get(parent)) >= 0) {
                return;
            }
            Collections.swap(heap, child, parent);
            child = parent;
        }
    }

    private void siftDown(int parent) {
        int size = heap.size();
        while (true) {
            int smallest = parent;
            int left = 2 * parent + 1;
            int right = left + 1;
            if (left < size && ranking.compare(heap.get(left), heap.get(smallest)) < 0) {
                smallest = left;
            }
            if (right < size && ranking.compare(heap.get(right), heap.get(smallest)) < 0) {
                smallest = right;
            }
            if (smallest == parent) {
                return;
            }
            Collections.swap(heap, parent, smallest);
            parent = smallest;
        }
    }
}
