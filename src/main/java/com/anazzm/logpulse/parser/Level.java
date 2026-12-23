package com.anazzm.logpulse.parser;

public enum Level {
    TRACE, DEBUG, INFO, WARN, ERROR;

    public boolean isProblem() {
        return this == WARN || this == ERROR;
    }
}
