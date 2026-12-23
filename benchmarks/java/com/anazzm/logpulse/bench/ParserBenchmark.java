package com.anazzm.logpulse.bench;

import com.anazzm.logpulse.parser.LogEvent;
import com.anazzm.logpulse.parser.LogParser;
import org.openjdk.jmh.annotations.Benchmark;
import org.openjdk.jmh.annotations.Scope;
import org.openjdk.jmh.annotations.State;

@State(Scope.Benchmark)
public class ParserBenchmark extends Base {

    private String line = "2026-12-23T19:18:02.000Z WARN  [6f0c2a11-7b1e-4f55-9f43-0d5f7b2a9c10] "
            + "GlobalExceptionHandler : error code=INSUFFICIENT_FUNDS status=422";

    @Benchmark
    public LogEvent parseOneLine() {
        return LogParser.parse(line);
    }
}
