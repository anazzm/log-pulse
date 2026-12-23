package com.anazzm.logpulse.engine;

import java.util.Comparator;

public record ErrorCount(String name, long count) {

    /** A better entry compares as greater: higher count first, then alphabetical order. */
    public static final Comparator<ErrorCount> RANKING = Comparator.comparingLong(ErrorCount::count)
            .thenComparing(ErrorCount::name, Comparator.reverseOrder());
}
