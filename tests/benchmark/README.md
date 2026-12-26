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
| heavy | 10 | Three simultaneous requests every eight frames |
| extreme | 10 | All nine requests every frame for 128 frames |
| contention | 1 | Three requests every 16 frames while music uses all voices |
| priority | 10 | Fill all voices, steal with higher priorities, then request a lower-priority effect |
| loop1, loop10 | 1, 10 | Start PaddleHit one frame before the loop, then Launch, BrickScore and BallLost on restart |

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
PAL frame. In the initial run, tune 10 peaked at 2,243 cycles with no
requests, 3,395 on the loop burst and 3,773 under extreme load. The title
theme loop burst reached 5,081 cycles (25.85%). Measure the complete IRQ
in your own game before reserving a raster window.

The runner also assembles the SIDScore files directly under `tests/`
and checks gate timing, legato, pitch, pulse and waveform sequences,
sync and ring flags, effect-only tunes, filter changes and voice restoration.
