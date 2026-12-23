package com.anazzm.logpulse.cli;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class CliTest {

    @TempDir
    static Path folder;
    private static String log;

    private record Result(int code, String out, String err) {
    }

    private static Result run(String input, String... args) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ByteArrayOutputStream err = new ByteArrayOutputStream();
        InputStream in = new ByteArrayInputStream(input.getBytes(StandardCharsets.UTF_8));
        int code = new Cli(new PrintStream(out, true, StandardCharsets.UTF_8),
                new PrintStream(err, true, StandardCharsets.UTF_8)).run(args, in);
        return new Result(code, out.toString(StandardCharsets.UTF_8), err.toString(StandardCharsets.UTF_8));
    }

    @BeforeAll
    static void generate() {
        log = folder.resolve("day.log").toString();
        assertEquals(0, run("", "generate", log, "50000", "7").code());
    }

    @Test
    void sameSeedSameFile() throws IOException {
        Path again = folder.resolve("again.log");
        run("", "generate", again.toString(), "50000", "7");

        assertEquals(-1, Files.mismatch(Path.of(log), again));
    }

    @Test
    void reportFindsThePlantedOutage() {
        Result result = run("", "report", log);

        assertEquals(0, result.code());
        assertTrue(result.out().contains("Top errors"), result.out());
        assertTrue(result.out().contains("INSUFFICIENT_FUNDS"), result.out());
        assertTrue(run("", "search", log, "TRY").out().contains("TRY_AGAIN"));
        // The outage starts at 70% of a day, which is 16:48.
        assertTrue(result.out().contains("2026-12-23T16:4"), result.out());
    }

    @Test
    void answersSingleQuestions() {
        assertTrue(run("", "top", log, "1").out().contains("INSUFFICIENT_FUNDS"));
        assertTrue(run("", "top", log).out().lines().count() == 5);
        assertTrue(run("", "search", log, "IN").out().contains("INVALID_CREDENTIALS"));
        assertTrue(run("", "search", log, "ZZZ").out().contains("none"));
        assertTrue(run("", "range", log, "2026-12-23T16:48:00Z", "2026-12-23T16:58:00Z").out()
                .contains("Busiest minute"));
        assertTrue(run("", "spikes", log).out().contains("normally"));
    }

    @Test
    void shellAnswersManyQuestionsAndUsesTheCache() {
        Result result = run("top 3\n\ntop 3\nsearch IN\nnonsense\ntop 0\nrange x y\nquit\n", "shell", log);

        assertEquals(0, result.code());
        assertTrue(result.out().contains("Answers served from the cache: 1"), result.out());
        assertTrue(result.out().contains("unknown command 'nonsense'"), result.out());
        assertTrue(result.out().contains("k must be at least 1"), result.out());
    }

    @Test
    void shellStopsAtEndOfInput() {
        assertEquals(0, run("spikes\n", "shell", log).code());
    }

    @Test
    void explainsMistakes() {
        assertEquals(2, run("").code());
        assertEquals(2, run("", "dance", log).code());
        assertEquals(2, run("", "search", log).code());
        assertEquals(2, run("", "range", log, "yesterday", "today").code());
        assertEquals(2, run("", "generate", log + ".x", "0").code());
        Result missing = run("", "report", folder.resolve("nope.log").toString());
        assertEquals(1, missing.code());
        assertTrue(missing.err().contains("File not found"), missing.err());
        assertEquals(1, run("", "report", folder.toString()).code());
    }
}
