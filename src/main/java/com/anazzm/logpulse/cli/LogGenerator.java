package com.anazzm.logpulse.cli;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.Random;

/**
 * Writes a day of made-up logs in pay-ledger's format. The same seed always gives the same file. About 5% of lines
 * are problems, except for ten minutes starting at 70% of the day, when an outage makes most of them TRY_AGAIN.
 */
public final class LogGenerator {

    static final Instant START = Instant.parse("2026-12-23T00:00:00Z");
    private static final long DAY_MILLIS = 86_400_000;
    static final long SPIKE_FROM = DAY_MILLIS * 7 / 10;
    static final long SPIKE_MILLIS = 600_000;

    private static final DateTimeFormatter TIMESTAMP =
            DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'").withZone(ZoneOffset.UTC);

    /** Listed from most to least common. */
    private static final String[] CODES = {"INSUFFICIENT_FUNDS", "VALIDATION_FAILED", "UNAUTHENTICATED",
            "INVALID_CREDENTIALS", "RECIPIENT_NOT_FOUND", "WALLET_FROZEN", "EMAIL_ALREADY_REGISTERED",
            "ACCESS_DENIED", "REFRESH_TOKEN_INVALID", "SELF_TRANSFER"};

    private LogGenerator() {
    }

    public static void write(Path file, long lines, long seed) throws IOException {
        if (lines < 1) {
            throw new IllegalArgumentException("lines must be at least 1");
        }
        Random random = new Random(seed);
        try (BufferedWriter out = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
            for (long i = 0; i < lines; i++) {
                long offset = (long) ((double) i * DAY_MILLIS / lines);
                String prefix = TIMESTAMP.format(START.plusMillis(offset));
                String id = "req-" + Long.toHexString(random.nextLong());
                boolean outage = offset >= SPIKE_FROM && offset < SPIKE_FROM + SPIKE_MILLIS;
                if (outage && random.nextInt(10) < 6) {
                    out.write(prefix + " WARN  [" + id + "] GlobalExceptionHandler : error code=TRY_AGAIN status=503");
                } else if (random.nextInt(100) >= 5) {
                    out.write(prefix + " INFO  [" + id + "] Access : request method=GET path=/api/v1/wallets/me"
                            + " status=200 durationMs=" + (2 + random.nextInt(40)));
                } else if (random.nextInt(100) == 0) {
                    out.write(prefix + " ERROR [" + id + "] GlobalExceptionHandler : error code=INTERNAL_ERROR"
                            + " exception=IllegalStateException\njava.lang.IllegalStateException: synthetic\n"
                            + "\tat com.anazzm.payledger.Example.run(Example.java:1)");
                } else {
                    // Squaring a random number skews the choice towards the start of the list.
                    double skew = random.nextDouble();
                    String code = CODES[(int) (skew * skew * CODES.length)];
                    out.write(prefix + " WARN  [" + id + "] GlobalExceptionHandler : error code=" + code
                            + " status=400");
                }
                out.write('\n');
            }
        }
    }
}
