# log-pulse

[![CI](https://github.com/anazzm/log-pulse/actions/workflows/ci.yml/badge.svg)](https://github.com/anazzm/log-pulse/actions/workflows/ci.yml)

A command-line tool that reads application logs and answers: which errors happen most, how many happened between two
times, when was the busiest minute, and when did the error rate suddenly jump.

It is built to show data structures doing real work. Each one is written by hand, checked against a simple version on
random input, and benchmarked with JMH. It reads the log format of
[pay-ledger](https://github.com/anazzm/pay-ledger). Java 17, no runtime dependencies.

## Example

A generated day of one million lines (124 MB) with a ten-minute outage planted at 16:48, analysed with a 64 MB heap:

```text
Lines read       1001062
Events parsed    1000000
Warnings+errors  54061 (12 distinct)
Time range       2026-12-23T00:00:00Z to 2026-12-24T00:00:00Z
Busiest minute   2026-12-23T16:55:00Z with 450

Top errors
     15757  INSUFFICIENT_FUNDS
      6309  VALIDATION_FAILED
      5027  UNAUTHENTICATED
      4303  INVALID_CREDENTIALS
      4133  TRY_AGAIN

Spikes
  2026-12-23T16:44:00Z to 2026-12-23T17:00:00Z: 2163 in 5 minutes, normally 271.0

Loaded in 1.19 s (842731 lines/s)
```

## How it works

```mermaid
flowchart LR
    F[log file] -->|one line at a time| P[LogParser]
    P --> B[LogIndex.Builder<br/>counts per error and per minute]
    B --> T[Trie<br/>error names]
    B --> S[SegmentTree<br/>problems per minute]
    B --> Q[QueryEngine]
    T --> Q
    S --> Q
    Q --> C[LruCache]
    Q --> CLI[command line and shell]
```

Lines are dropped after counting, so memory grows with the number of distinct errors and minutes, not with file size.

| Question | Simple version | Used here | Code |
|---|---|---|---|
| Top K errors | Sort all U: O(U log U) | Min-heap of size K: O(U log K) | `BoundedMinHeap` |
| Problems between two times | Add up B minutes: O(B) | Segment tree: O(log B) | `SegmentTree` |
| Names with a prefix | Check all U names | Walk the trie: prefix length + matches | `Trie` |
| Spikes | Recount every window: O(B × window) | Running totals: O(B) | `SpikeDetector` |
| Repeated question | Compute again | Hash map + linked list: O(1) | `LruCache` |

*U = distinct errors, B = minutes covered by the log. Reading the file is O(number of lines) in every case.*

## Benchmarks

JMH 1.37, average time per operation, on a Ryzen 7 7735HS laptop with 16 GB RAM, Windows 11 and Java 17, December 2026.
Full output with error margins and allocation is in [benchmarks/results/jmh.txt](benchmarks/results/jmh.txt).

| Operation | Size | Simple | Optimized | Difference |
|---|---|---|---|---|
| Top 10 errors | 20 distinct | 0.40 µs | 0.64 µs | **simple is faster** |
| Top 10 errors | 10,000 distinct | 1.21 ms | 0.17 ms | 7× |
| Top 10 errors | 1,000,000 distinct | 445 ms | 26.7 ms | 17× |
| Sum a time range | 1,440 minutes (a day) | 0.100 µs | 0.014 µs | 7× |
| Sum a time range | 525,600 minutes (a year) | 40.2 µs | 0.033 µs | about 1,200× |
| Prefix search | 100,000 names | 540 µs | 0.27 µs | about 2,000× |
| Spike scan | a year of minutes | 8.18 ms | 1.70 ms | 4.8× |
| Same top 10 again | 100,000 distinct | 1.15 ms | 0.012 µs (cached) | answer is reused |

Parsing one line takes 0.68 µs and allocates about 2 KB.

What the numbers say:

- **The heap loses on small input.** pay-ledger has about 20 error codes, where simply sorting is fine. The heap pays
  off from thousands of distinct values.
- **A range query over one day is fast either way.** The tree matters for long ranges or many queries.
- **The trie costs memory** that a plain list would not, and it is worth it only if searches are frequent.

## Run it

You need JDK 17. The Maven wrapper downloads Maven. In PowerShell:

```powershell
.\mvnw.cmd -q package
java -jar target\log-pulse.jar generate target\day.log
java -jar target\log-pulse.jar report target\day.log
java -jar target\log-pulse.jar shell target\day.log
```

| Command | Does |
|---|---|
| `report <file>` | Summary, top errors, busiest minute, spikes |
| `top <file> [k]` | Most frequent errors |
| `search <file> <prefix>` | Errors whose name starts with the prefix |
| `range <file> <from> <to>` | Problems between two ISO times |
| `spikes <file>` | Sudden jumps in the error rate |
| `shell <file>` | Load once and ask repeatedly; repeated answers come from the cache |
| `generate <file> [lines] [seed]` | Synthetic log with a planted outage |

## Tests

```powershell
.\mvnw.cmd verify
```

34 tests with 99.6% line coverage; the build fails below 90%. The heap, segment tree, trie, cache and spike detector
are each compared with a simple version over hundreds of random inputs. To check that those comparisons catch real
mistakes, a bug was planted in the heap, the segment tree and the spike window in turn, and each time a test failed.

## Benchmarks yourself

Close other programs first. A full run takes about two minutes.

```powershell
.\mvnw.cmd -q -Pbench package "-DskipTests"
java -jar target\log-pulse-benchmarks.jar -prof gc
```

## Limits

Reads one file in one thread, understands one log format, and does not follow a file that is still being written.
Times are counted to the minute. The benchmarks use synthetic data.
