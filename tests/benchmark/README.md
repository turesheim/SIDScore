# Synthetic PAL playback benchmark

This test host imports the callable module generated from
[Ricochet](../../examples/games/Ricochet.sidscore). No game or VICE installation
is needed for the automated run. From the repository root, use JDK 21,
Maven and Python 3.

```sh
mvn -f net.resheim.sidscore/pom.xml -q compile
python3 tests/benchmark/run.py
```

The [playback workflow](../../.github/workflows/playback.yml) runs the same
command on pull requests. Generated module files, traces and assembled test
programs stay in a temporary directory.

## Local VICE timing regression

Local Maven `test` and `package` runs include `ViceTimingTest`. It exports
Ricochet from the current build and runs the PAL selector with sound disabled.
Install VICE with C64 ROMs and put `x64sc` on PATH, or set `SIDSCORE_X64SC`
to its executable path. A missing emulator or failed check fails the build.
Use `-DskipViceTiming=true` to skip only this check. Maven skips it when
`CI=true` or `GITHUB_ACTIONS=true`.

Run just the timing test with Maven.

```sh
mvn -f net.resheim.sidscore/pom.xml -Dtest=ViceTimingTest test
```

For a different PRG or emulator, run the Python script directly.

```sh
mvn -f net.resheim.sidscore/pom.xml -q compile
python3 tests/benchmark/vice_timing.py
```

Use `--vice /absolute/path/to/x64sc` to choose a VICE installation.
Use `--prg /path/to/Ricochet.prg` to check an existing multi-tune export.
The test identifies the selector and final control stores in the PRG.
If the generated instruction sequence changes, check the trace points.

For tunes 1 and 10 the monitor verifies the tune selected and timestamps
the final control writes to `$D404`, `$D40B` and `$D412` for 2,000 frames,
including the loop restart. Each voice's 1,999 consecutive intervals must
be within **±32 cycles** of 19,656 PAL cycles (about ±32.5 microseconds).
Within each frame, voices 1, 2 and 3 must be written in order within
**32 cycles** from first to last. A single outlier, wrong selection or
incomplete trace fails the command. VICE 3.10 measured maximum absolute
interval errors of 21 cycles for the intro and 14 for the game across
all three voices. Both tunes had a maximum span of 28 cycles.

These are emulated CPU timestamps. Host execution speed and audio buffering
are outside the measurement. The local VICE run includes raster interrupts
and VIC-II bus stalls. The workflow runs the separate CPU-only host test
below, which measures write positions within a tick.

## Interactive check

```sh
python3 tests/benchmark/run.py --prg /tmp/sidscore-benchmark.prg
x64sc -pal -autostart /tmp/sidscore-benchmark.prg
```

The PRG starts tune 10. The border lights up around the trigger dispatch
and play call. Press Space to toggle a burst of Launch, PaddleHit and
BrickScore every eight frames. A manual trigger takes precedence for that
frame. Keys 1 through 9 select effects in this order.

| Key | Effect | Key | Effect | Key | Effect |
| --- | --- | --- | --- | --- | --- |
| 1 | Launch | 4 | BrickScore | 7 | LevelStart |
| 2 | PaddleHit | 5 | BallLost | 8 | PaddleGrow |
| 3 | PaddlePower | 6 | PaddleShrink | 9 | ExtraLife |

## Automated scenarios

[Reference.java](Reference.java) feeds each trigger mask to SRAP's
`LiveEffects` allocator and uses the live effect compiler to predict the
registers on each occupied voice. [run.py](run.py) executes the same
masks through [host.asm](host.asm) in the repository's 6502 emulator.
A second instance plays uninterrupted music. On every tick the test
compares ownership, all 25 SID registers and the control writes on
effect voices. A released voice must immediately match the uninterrupted
player at its current position. Audio quality on a physical chip
requires a separate listening check.

| Scenario | Tune | Trigger schedule |
| --- | ---: | --- |
| baseline | 10 | Music alone for 1,600 frames |
| normal | 10 | Six launches, hits and scores per 128 frames |
| handoff | 10 | Request a new effect exactly when the previous one expires, including with all three voices busy |
| heavy | 10 | Three simultaneous requests every eight frames |
| extreme | 10 | All nine requests every frame for 128 frames |
| contention | 1 | Three requests every 16 frames while music uses all voices |
| priority | 10 | Fill all voices, steal with higher priorities, then request a lower-priority effect |
| loop1, loop10 | 1, 10 | Start PaddleHit one frame before the loop, then Launch, BrickScore and BallLost on restart |
| prepare1, prepare10 | 1, 10 | Repeat the loop burst one frame earlier while the player decodes the restart |

Each scenario adds 32 quiet frames for release. The trace uses zero-based
ticks. SRAP's counts distinguish accepted triggers (including restarts),
priority rejections, preemptions and completions. A rejected request is
expected when no allowed voice is available.

## Reading the report

Minimum, median and peak are CPU cycles from entry to `tick` through
`RTS`, including dispatch, all trigger calls and playback. Lines are peak
cycles divided by 63 and the percentage uses 19,656 cycles per PAL frame.
The stack column reports the deepest stack use in bytes inside the tick.
The test checks balanced returns, limits zero-page writes to `$fb–$fc`
and verifies that both bytes are restored. Initialization, the outer
`JSR`, display, keyboard handling, interrupts and VIC-II stalls are excluded.

The [20% check](../../README.md#the-20-pal-frame-budget) applies to PSID
playback alone. This stress test fails if a tick consumes a full nominal
PAL frame. In the Ricochet run, tune 10 peaked at 1,976 cycles with no
requests, 2,735 on the preparation burst and 3,451 under extreme load.
The title preparation burst reached 3,865 cycles (19.66%). The runner
checks that the timing of voice 1’s final control write varies by less than
one PAL raster line on quiet ticks in the baseline and title loop tests.
Measure the complete IRQ
in your own game before reserving a raster window.

The runner also assembles the SIDScore files directly under `tests/`
and checks gate timing, legato, pitch, pulse and waveform sequences,
sync and ring flags, effect-only tunes, filter changes and voice restoration.
