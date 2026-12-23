package com.anazzm.logpulse.bench;

import com.anazzm.logpulse.naive.Naive;
import com.anazzm.logpulse.structures.Trie;
import java.util.ArrayList;
import java.util.List;
import org.openjdk.jmh.annotations.Benchmark;
import org.openjdk.jmh.annotations.Scope;
import org.openjdk.jmh.annotations.Setup;
import org.openjdk.jmh.annotations.State;

/** Finds the 11 names that start with a prefix among 100,000. */
@State(Scope.Benchmark)
public class PrefixBenchmark extends Base {

    private final List<String> names = new ArrayList<>();
    private final Trie trie = new Trie();
    private String prefix = "ERROR_4242";

    @Setup
    public void fill() {
        for (int i = 0; i < 100_000; i++) {
            String name = "ERROR_" + i;
            names.add(name);
            trie.insert(name);
        }
    }

    @Benchmark
    public List<String> trie() {
        return trie.withPrefix(prefix, 50);
    }

    @Benchmark
    public List<String> scanEveryName() {
        return Naive.withPrefix(names, prefix, 50);
    }
}
