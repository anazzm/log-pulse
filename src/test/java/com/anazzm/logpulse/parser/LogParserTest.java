package com.anazzm.logpulse.parser;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class LogParserTest {

    @Test
    void readsEveryField() {
        LogEvent event = LogParser.parse(
                "2026-12-23T19:18:02.000Z WARN  [abc-123] GlobalExceptionHandler : error code=WALLET_FROZEN status=409");

        assertEquals(Instant.parse("2026-12-23T19:18:02Z").toEpochMilli(), event.epochMillis());
        assertEquals(Level.WARN, event.level());
        assertEquals("abc-123", event.requestId());
        assertEquals("GlobalExceptionHandler", event.logger());
        assertEquals("WALLET_FROZEN", ErrorNames.of(event));
    }

    @Test
    void namesOtherProblemsByLoggerAndFirstWord() {
        LogEvent event = LogParser.parse(
                "2026-12-23T19:19:10.500Z WARN  [none] RefreshTokenService : auth.refresh_token_reuse userId=7");

        assertEquals("RefreshTokenService:auth.refresh_token_reuse", ErrorNames.of(event));
    }

    @Test
    void informationIsNotAProblem() {
        assertNull(ErrorNames.of(LogParser.parse("2026-12-23T19:19:10.500Z INFO  [none] Access : request")));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "",
            "\tat com.anazzm.payledger.Example.run(Example.java:1)",
            "java.lang.NullPointerException: boom",
            "2026-12-23T19:19:10.500Z",
            "2026-12-23T19:19:10.500Z WARN no brackets here : message",
            "2026-12-23T19:19:10.500Z WARN  [open Access : message",
            "2026-12-23T19:19:10.500Z WARN  [id] Access without separator",
            "2026-12-23T19:19:10.500Z LOUD  [id] Access : message",
            "2026-99-99T99:99:99.999Z WARN  [id] Access : message"})
    void skipsWhatIsNotAnEvent(String line) {
        assertNull(LogParser.parse(line));
    }

    @Test
    void readsEveryLevel() {
        for (Level level : Level.values()) {
            assertEquals(level, LogParser.parse("2026-12-23T19:19:10.500Z " + level + " [id] A : b").level());
        }
    }
}
