package com.anazzm.logpulse.structures;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.anazzm.logpulse.naive.Naive;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.TreeSet;
import org.junit.jupiter.api.Test;

/** Each structure is compared with a slow but obviously correct version on many random inputs. */
class StructuresTest {

    @Test
    void heapKeepsTheSameItemsAsSorting() {
        Random random = new Random(1);
        for (int round = 0; round < 500; round++) {
            int capacity = random.nextInt(12);
            List<Integer> items = random.ints(random.nextInt(60), -20, 20).boxed().toList();
            BoundedMinHeap<Integer> heap = new BoundedMinHeap<>(capacity, Comparator.naturalOrder());
            items.forEach(heap::offer);

            List<Integer> expected = items.stream().sorted(Comparator.reverseOrder()).limit(capacity).toList();
            assertEquals(expected, heap.bestFirst(), "round " + round);
        }
    }

    @Test
    void segmentTreeMatchesScanningAcrossUpdates() {
        Random random = new Random(2);
        for (int round = 0; round < 300; round++) {
            long[] values = random.longs(1 + random.nextInt(70), 0, 6).toArray();
            SegmentTree tree = new SegmentTree(values);
            assertEquals(values.length, tree.size());
            for (int step = 0; step < 50; step++) {
                int index = random.nextInt(values.length);
                long delta = random.nextInt(5);
                values[index] += delta;
                tree.add(index, delta);

                int from = random.nextInt(values.length + 1);
                int to = from + random.nextInt(values.length - from + 1);
                assertEquals(Naive.sum(values, from, to), tree.sum(from, to));
                assertEquals(Naive.indexOfMax(values, from, to), tree.indexOfMax(from, to));
            }
        }
    }

    @Test
    void segmentTreeHandlesEmptyAndRejectsBadRanges() {
        SegmentTree empty = new SegmentTree(new long[0]);
        assertEquals(0, empty.sum(0, 0));
        assertEquals(-1, empty.indexOfMax(0, 0));

        SegmentTree tree = new SegmentTree(new long[] {1, 2, 3});
        assertThrows(IndexOutOfBoundsException.class, () -> tree.sum(-1, 2));
        assertThrows(IndexOutOfBoundsException.class, () -> tree.sum(0, 4));
        assertThrows(IndexOutOfBoundsException.class, () -> tree.sum(2, 1));
    }

    @Test
    void trieMatchesScanningEveryName() {
        Random random = new Random(3);
        for (int round = 0; round < 300; round++) {
            Trie trie = new Trie();
            TreeSet<String> names = new TreeSet<>();
            for (int i = 0; i < 40; i++) {
                String name = word(random, random.nextInt(6));
                names.add(name);
                trie.insert(name);
            }
            String prefix = word(random, random.nextInt(4));
            int limit = random.nextInt(8);

            assertEquals(Naive.withPrefix(names, prefix, limit), trie.withPrefix(prefix, limit));
        }
    }

    private static String word(Random random, int length) {
        StringBuilder word = new StringBuilder();
        for (int i = 0; i < length; i++) {
            word.append("ABC_".charAt(random.nextInt(4)));
        }
        return word.toString();
    }

    @Test
    void cacheMatchesTheStandardLibraryLru() {
        Random random = new Random(4);
        for (int round = 0; round < 200; round++) {
            int capacity = 1 + random.nextInt(6);
            LruCache<Integer, Integer> cache = new LruCache<>(capacity);
            Map<Integer, Integer> reference = new LinkedHashMap<>(16, 0.75f, true) {
                @Override
                protected boolean removeEldestEntry(Map.Entry<Integer, Integer> eldest) {
                    return size() > capacity;
                }
            };
            List<String> history = new ArrayList<>();
            for (int step = 0; step < 300; step++) {
                int key = random.nextInt(10);
                if (random.nextBoolean()) {
                    cache.put(key, step);
                    reference.put(key, step);
                    history.add("put " + key);
                } else {
                    history.add("get " + key);
                    assertEquals(reference.get(key), cache.get(key), () -> String.join(", ", history));
                }
                assertEquals(reference.size(), cache.size());
            }
        }
    }

    @Test
    void rejectsImpossibleSizes() {
        assertThrows(IllegalArgumentException.class, () -> new LruCache<String, String>(0));
        assertThrows(IllegalArgumentException.class, () -> new BoundedMinHeap<Integer>(-1, Comparator.naturalOrder()));
        assertNull(new LruCache<String, String>(1).get("missing"));
    }
}
