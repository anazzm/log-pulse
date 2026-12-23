package com.anazzm.logpulse.cli;

import com.anazzm.logpulse.engine.ErrorCount;
import com.anazzm.logpulse.engine.LogIndex;
import com.anazzm.logpulse.engine.QueryEngine;
import com.anazzm.logpulse.engine.Spike;
import com.anazzm.logpulse.engine.SpikeSettings;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/** Command-line front end. Streams are passed in so that tests can drive it. */
public final class Cli {

    static final String USAGE = """
            log-pulse: analyse pay-ledger logs

              report   <file>                 summary, top errors, busiest minute and spikes
              top      <file> [k]             most frequent errors (default 5)
              search   <file> <prefix>        errors whose name starts with the prefix
              range    <file> <from> <to>     problems between two times, e.g. 2026-12-24T10:00:00Z
              spikes   <file>                 periods far above the normal error rate
              shell    <file>                 load once, then ask many questions
              generate <file> [lines] [seed]  write a synthetic log with one spike (default 100000, 42)
            """;

    private final PrintStream out;
    private final PrintStream err;

    public Cli(PrintStream out, PrintStream err) {
        this.out = out;
        this.err = err;
    }

    /** Returns the exit code: 0 success, 1 failure, 2 wrong usage. */
    public int run(String[] args, InputStream in) {
        if (args.length < 2) {
            err.print(USAGE);
            return 2;
        }
        String command = args[0];
        Path file = Path.of(args[1]);
        String[] rest = Arrays.copyOfRange(args, 2, args.length);
        try {
            if (command.equals("generate")) {
                long lines = rest.length > 0 ? Long.parseLong(rest[0]) : 100_000;
                long seed = rest.length > 1 ? Long.parseLong(rest[1]) : 42;
                LogGenerator.write(file, lines, seed);
                out.println("Wrote " + lines + " lines to " + file);
                return 0;
            }
            if (!List.of("report", "top", "search", "range", "spikes", "shell").contains(command)) {
                err.print(USAGE);
                return 2;
            }
            long start = System.nanoTime();
            LogIndex index = LogIndex.read(file);
            long loadNanos = System.nanoTime() - start;
            QueryEngine engine = new QueryEngine(index);
            switch (command) {
                case "report" -> report(index, engine, loadNanos);
                case "shell" -> shell(engine, in);
                default -> query(engine, command, rest);
            }
            return 0;
        } catch (NoSuchFileException e) {
            err.println("File not found: " + e.getFile());
            return 1;
        } catch (IOException | IllegalStateException e) {
            err.println("Failed: " + e.getMessage());
            return 1;
        } catch (IllegalArgumentException | DateTimeParseException e) {
            err.println("Wrong value: " + e.getMessage());
            return 2;
        }
    }

    private void query(QueryEngine engine, String command, String[] args) {
        switch (command) {
            case "top" -> counts(engine.top(args.length > 0 ? positive(args[0]) : 5));
            case "search" -> {
                require(args, 1, "search needs a prefix");
                counts(engine.search(args[0], 50));
            }
            case "range" -> {
                require(args, 2, "range needs a start and an end time");
                Instant from = Instant.parse(args[0]);
                Instant to = Instant.parse(args[1]);
                out.println("Problems: " + engine.count(from, to));
                engine.peak(from, to).ifPresent(peak ->
                        out.println("Busiest minute: " + peak.minute() + " with " + peak.count()));
            }
            case "spikes" -> spikes(engine);
            default -> throw new IllegalArgumentException("unknown command '" + command + "'");
        }
    }

    private void report(LogIndex index, QueryEngine engine, long loadNanos) {
        out.println("Lines read       " + index.lines());
        out.println("Events parsed    " + index.events());
        out.println("Warnings+errors  " + index.problems() + " (" + index.counts().size() + " distinct)");
        if (index.bucketCount() > 0) {
            Instant first = engine.minuteOf(0);
            Instant end = engine.minuteOf(index.bucketCount());
            out.println("Time range       " + first + " to " + end);
            engine.peak(first, end).ifPresent(peak ->
                    out.println("Busiest minute   " + peak.minute() + " with " + peak.count()));
        }
        out.println();
        out.println("Top errors");
        counts(engine.top(5));
        out.println();
        spikes(engine);
        out.println();
        double seconds = loadNanos / 1e9;
        out.printf(Locale.ROOT, "Loaded in %.2f s (%.0f lines/s)%n", seconds, index.lines() / seconds);
    }

    private void counts(List<ErrorCount> counts) {
        if (counts.isEmpty()) {
            out.println("  none");
        }
        counts.forEach(entry -> out.printf(Locale.ROOT, "  %8d  %s%n", entry.count(), entry.name()));
    }

    private void spikes(QueryEngine engine) {
        List<Spike> spikes = engine.spikes(SpikeSettings.DEFAULT);
        out.println("Spikes");
        if (spikes.isEmpty()) {
            out.println("  none");
        }
        spikes.forEach(spike -> out.printf(Locale.ROOT, "  %s to %s: %d in %d minutes, normally %.1f%n",
                engine.minuteOf(spike.startBucket()), engine.minuteOf(spike.endBucket() + 1), spike.peak(),
                SpikeSettings.DEFAULT.window(), spike.expected()));
    }

    private void shell(QueryEngine engine, InputStream in) throws IOException {
        BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
        out.println("Commands: top [k], search <prefix>, range <from> <to>, spikes, quit");
        while (true) {
            out.print("log-pulse> ");
            out.flush();
            String line = reader.readLine();
            if (line == null || line.trim().equals("quit")) {
                out.println();
                out.println("Answers served from the cache: " + engine.cacheHits());
                return;
            }
            String[] words = line.trim().split("\\s+");
            if (words[0].isEmpty()) {
                continue;
            }
            try {
                query(engine, words[0], Arrays.copyOfRange(words, 1, words.length));
            } catch (IllegalArgumentException | DateTimeParseException e) {
                out.println("Wrong value: " + e.getMessage());
            }
        }
    }

    private static int positive(String text) {
        int value = Integer.parseInt(text);
        if (value < 1) {
            throw new IllegalArgumentException("k must be at least 1");
        }
        return value;
    }

    private static void require(String[] args, int count, String message) {
        if (args.length < count) {
            throw new IllegalArgumentException(message);
        }
    }
}
