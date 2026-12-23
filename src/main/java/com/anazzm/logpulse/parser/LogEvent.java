package com.anazzm.logpulse.parser;

public record LogEvent(long epochMillis, Level level, String requestId, String logger, String message) {
}
