package com.anazzm.logpulse.parser;

/** Gives each warning or error a short name, so that equal problems can be counted together. */
public final class ErrorNames {

    private static final String CODE_PREFIX = "error code=";

    private ErrorNames() {
    }

    /**
     * {@code error code=INSUFFICIENT_FUNDS status=422} becomes {@code INSUFFICIENT_FUNDS}. Anything else becomes the
     * logger plus the first word, such as {@code RefreshTokenService:auth.refresh_token_reuse}.
     * Returns null for events that are not problems.
     */
    public static String of(LogEvent event) {
        if (!event.level().isProblem()) {
            return null;
        }
        String message = event.message();
        if (message.startsWith(CODE_PREFIX)) {
            return word(message, CODE_PREFIX.length());
        }
        return event.logger() + ":" + word(message, 0);
    }

    private static String word(String text, int from) {
        int end = text.indexOf(' ', from);
        return text.substring(from, end < 0 ? text.length() : end);
    }
}
