package com.anazzm.logpulse.engine;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.anazzm.logpulse.naive.Naive;
import java.io.IOException;
import java.net.URISyntaxException;
import java.nio.file.Path;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class EngineTest {

    private static LogIndex sample;

    @BeforeAll
    static void readSample() throws IOException, URISyntaxException {
        sample = LogIndex.read(Path.of(EngineTest.class.getResource("/pay-ledger-sample.log").toURI()));
    }

    private static Instant at(String time) {
        return Instant.parse("2026-12-23T" + time + "Z");
    }

    @Test
    void indexesLinesInPayLedgersFormat() {
        assertEquals(8, sample.lines());
        assertEquals(6, sample.events());
        assertEquals(4, sample.problems());
        assertEquals(1L, sample.counts().get("INSUFFICIENT_FUNDS"));
        // Minutes 19:17, 19:18 and 19:19.
        assertArrayEquals(new long[] {1, 1, 2}, sample.series());
    }

    @Test
    void countsAndPeaksByMinute() {
        QueryEngine engine = new QueryEngine(sample);

        assertEquals(4, engine.count(at("00:00:00"), at("23:59:00")));
        assertEquals(1, engine.count(at("19:18:00"), at("19:19:00")));
        // A time inside a minute takes in the whole minute.
        assertEquals(2, engine.count(at("19:19:30"), at("19:19:31")));
        assertEquals(0, engine.count(at("20:00:00"), at("21:00:00")));
        assertEquals(new QueryEngine.Peak(at("19:19:00"), 2),
                engine.peak(at("19:00:00"), at("20:00:00")).orElseThrow());
        assertTrue(engine.peak(at("20:00:00"), at("21:00:00")).isEmpty());
        assertThrows(IllegalArgumentException.class, () -> engine.count(at("20:00:00"), at("19:00:00")));
    }

    @Test
    void searchesByPrefixAndCachesRepeatedQuestions() {
        QueryEngine engine = new QueryEngine(sample);

        assertEquals(List.of(new ErrorCount("INSUFFICIENT_FUNDS", 1), new ErrorCount("INTERNAL_ERROR", 1)),
                engine.search("IN", 10));
        assertEquals(engine.top(2), engine.top(2));
        engine.spikes(SpikeSettings.DEFAULT);
        engine.spikes(SpikeSettings.DEFAULT);
        assertEquals(2, engine.cacheHits());
    }

    @Test
    void topKMatchesSortingIncludingTies() {
        Random random = new Random(5);
        for (int round = 0; round < 500; round++) {
            Map<String, Long> counts = new HashMap<>();
            for (int i = random.nextInt(50); i > 0; i--) {
                counts.put("E" + random.nextInt(80), (long) random.nextInt(5));
            }
            int k = 1 + random.nextInt(10);

            assertEquals(Naive.top(counts, k), TopK.of(counts, k));
        }
    }

    @Test
    void slidingWindowMatchesRecounting() {
        Random random = new Random(6);
        for (int round = 0; round < 2000; round++) {
            long[] series = random.longs(random.nextInt(80), 0, 4).toArray();
            if (series.length > 10 && random.nextBoolean()) {
                series[random.nextInt(series.length)] += 50;
            }
            SpikeSettings settings = new SpikeSettings(1 + random.nextInt(5), 1 + random.nextInt(12),
                    1 + random.nextDouble() * 3, 1 + random.nextInt(10));

            assertEquals(Naive.spikes(series, settings), SpikeDetector.detect(series, settings), "round " + round);
        }
    }

    @Test
    void findsOneSpikeAtTheRightPlace() {
        long[] series = new long[200];
        java.util.Arrays.fill(series, 2);
        series[150] = 80;
        series[151] = 90;

        List<Spike> spikes = SpikeDetector.detect(series, SpikeSettings.DEFAULT);

        assertEquals(1, spikes.size());
        assertTrue(spikes.get(0).startBucket() <= 150 && spikes.get(0).endBucket() >= 151);
        assertEquals(176, spikes.get(0).peak());
    }

    @Test
    void rejectsSettingsThatMakeNoSense() {
        assertThrows(IllegalArgumentException.class, () -> new SpikeSettings(0, 60, 3, 20));
        assertThrows(IllegalArgumentException.class, () -> new SpikeSettings(5, 0, 3, 20));
        assertThrows(IllegalArgumentException.class, () -> new SpikeSettings(5, 60, 0, 20));
        assertThrows(IllegalArgumentException.class, () -> new SpikeSettings(5, 60, 3, 0));
    }

    @Test
    void anEmptyLogAnswersEveryQuestion() {
        QueryEngine engine = new QueryEngine(new LogIndex.Builder().add("not a log line").build());

        assertEquals(List.of(), engine.top(5));
        assertEquals(0, engine.count(Instant.EPOCH, Instant.now()));
        assertTrue(engine.peak(Instant.EPOCH, Instant.now()).isEmpty());
        assertEquals(List.of(), engine.spikes(SpikeSettings.DEFAULT));
    }

    @Test
    void refusesAnImpossibleTimeSpan() {
        LogIndex.Builder builder = new LogIndex.Builder()
                .add("1970-01-01T00:00:00.000Z INFO  [a] A : b")
                .add("2026-12-23T00:00:00.000Z INFO  [a] A : b");

        assertThrows(IllegalStateException.class, builder::build);
    }
}
