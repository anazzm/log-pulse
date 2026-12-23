package com.anazzm.logpulse.parser;

import java.time.Instant;
import java.time.format.DateTimeParseException;

/**
 * Parses pay-ledger's log lines, for example:
 * {@code 2026-12-23T19:17:45.460Z INFO  [abc-123] Access : request method=GET status=200}
 *
 * <p>Uses plain string searches and no regular expression, so each line is scanned about once.
 */
public final class LogParser {

    private LogParser() {
    }

    /** Returns null for anything that is not an event, such as a stack trace line. */
    public static LogEvent parse(String line) {
        // Cheap shape check first: throwing an exception for every stack trace line would be slow.
        if (line.length() < 26 || line.charAt(4) != '-' || line.charAt(10) != 'T') {
            return null;
        }
        int timeEnd = line.indexOf(' ');
        if (timeEnd < 0) {
            return null;
        }
        int open = line.indexOf('[', timeEnd);
        if (open < 0) {
            return null;
        }
        int close = line.indexOf("] ", open);
        if (close < 0) {
            return null;
        }
        int separator = line.indexOf(" : ", close + 2);
        if (separator < 0) {
            return null;
        }
        Level level = level(line.substring(timeEnd + 1, open).trim());
        if (level == null) {
            return null;
        }
        long millis;
        try {
            millis = Instant.parse(line.substring(0, timeEnd)).toEpochMilli();
        } catch (DateTimeParseException e) {
            return null;
        }
        return new LogEvent(millis, level, line.substring(open + 1, close), line.substring(close + 2, separator),
                line.substring(separator + 3));
    }

    private static Level level(String text) {
        return switch (text) {
            case "TRACE" -> Level.TRACE;
            case "DEBUG" -> Level.DEBUG;
            case "INFO" -> Level.INFO;
            case "WARN" -> Level.WARN;
            case "ERROR" -> Level.ERROR;
            default -> null;
        };
    }
}
