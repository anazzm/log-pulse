package com.anazzm.logpulse.engine;

import com.anazzm.logpulse.parser.ErrorNames;
import com.anazzm.logpulse.parser.LogEvent;
import com.anazzm.logpulse.parser.LogParser;
import com.anazzm.logpulse.structures.SegmentTree;
import com.anazzm.logpulse.structures.Trie;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/**
 * Everything the queries need, built in one pass. Lines are read one at a time and then dropped, so memory grows with
 * the number of distinct errors and minutes, not with the size of the file.
 */
public final class LogIndex {

    public static final long BUCKET_MILLIS = 60_000;
    /** About nine years of minutes. A wider span almost certainly means a corrupt timestamp. */
    private static final long MAX_BUCKETS = 5_000_000;

    private final long lines;
    private final long events;
    private final long problems;
    private final long firstBucket;
    private final long[] series;
    private final Map<String, Long> counts;
    private final Trie names = new Trie();
    private final SegmentTree tree;

    private LogIndex(Builder builder) {
        lines = builder.lines;
        events = builder.events;
        problems = builder.problems;
        counts = Collections.unmodifiableMap(builder.counts);
        counts.keySet().forEach(names::insert);
        if (events == 0) {
            firstBucket = 0;
            series = new long[0];
        } else {
            long span = builder.lastBucket - builder.firstBucket + 1;
            if (span > MAX_BUCKETS) {
                throw new IllegalStateException("The log spans " + span + " minutes. Check for a wrong timestamp.");
            }
            firstBucket = builder.firstBucket;
            series = new long[(int) span];
            builder.buckets.forEach((bucket, count) -> series[(int) (bucket - builder.firstBucket)] = count);
        }
        tree = new SegmentTree(series);
    }

    public static LogIndex read(Path file) throws IOException {
        Builder builder = new Builder();
        // InputStreamReader replaces bad bytes, where Files.newBufferedReader would stop the whole run.
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(Files.newInputStream(file), StandardCharsets.UTF_8))) {
            for (String line = reader.readLine(); line != null; line = reader.readLine()) {
                builder.add(line);
            }
        }
        return builder.build();
    }

    public long lines() {
        return lines;
    }

    public long events() {
        return events;
    }

    public long problems() {
        return problems;
    }

    /** Minutes since 1970 of the first series entry. */
    public long firstBucket() {
        return firstBucket;
    }

    public int bucketCount() {
        return series.length;
    }

    public long[] series() {
        return series.clone();
    }

    public Map<String, Long> counts() {
        return counts;
    }

    Trie names() {
        return names;
    }

    SegmentTree tree() {
        return tree;
    }

    public static final class Builder {

        private final Map<String, Long> counts = new HashMap<>();
        private final Map<Long, Long> buckets = new HashMap<>();
        private long lines;
        private long events;
        private long problems;
        private long firstBucket = Long.MAX_VALUE;
        private long lastBucket = Long.MIN_VALUE;

        public Builder add(String line) {
            lines++;
            LogEvent event = LogParser.parse(line);
            if (event == null) {
                return this;
            }
            events++;
            long bucket = Math.floorDiv(event.epochMillis(), BUCKET_MILLIS);
            firstBucket = Math.min(firstBucket, bucket);
            lastBucket = Math.max(lastBucket, bucket);
            String name = ErrorNames.of(event);
            if (name != null) {
                problems++;
                counts.merge(name, 1L, Long::sum);
                buckets.merge(bucket, 1L, Long::sum);
            }
            return this;
        }

        public LogIndex build() {
            return new LogIndex(this);
        }
    }
}
