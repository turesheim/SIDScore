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

For tunes 1, 4 and 5 the monitor verifies the tune selected and timestamps
the final control writes to `$D404`, `$D40B` and `$D412` for 4,000 frames,
including the loop restart. Each voice's 3,999 consecutive intervals must
be within **±8 cycles** of 19,656 PAL cycles (about ±8.1 microseconds).
Within each frame, voices 1, 2 and 3 must be written in order within
**32 cycles** from first to last. A single outlier, wrong selection or
incomplete trace fails the command. VICE 3.10 measured maximum absolute
interval errors of 2 cycles in all three tunes. Each tune had a maximum span of 28 cycles.

These are emulated CPU timestamps. Host execution speed and audio buffering
are outside the measurement. The local VICE run includes raster interrupts
and VIC-II bus stalls. The workflow runs the separate CPU-only host test
below, which measures write positions within a tick.

## Local SRAP and reSIDfp audio comparison

This optional diagnostic uses standalone reSIDfp. It leaves VICE, the Java
runtime and exported players unchanged. Run from the repository root with
Python 3, JDK 21, a C++17 compiler, pkg-config and libresidfp. The test
prefers the local static build below, then searches pkg-config. For a
comparison using VICE's reSID instead, pass `--vsid` or set `SIDSCORE_VSID`
to the executable path. That route needs no C++ tools or libresidfp.

To reproduce the reference build on macOS, install into the ignored
`externals` directory. The build needs make and shasum.

```sh
(
  set -e
  prefix="$PWD/externals/libresidfp-1.3.1"
  cd "$(mktemp -d)"
  curl -fLO https://github.com/libsidplayfp/libresidfp/releases/download/v1.3.1/libresidfp-1.3.1.tar.gz
  echo "f3d01914d67ce199757804b3427a2cd0a54566151bdd19e8062f9f558301c290  libresidfp-1.3.1.tar.gz" | shasum -a 256 -c -
  tar -xzf libresidfp-1.3.1.tar.gz
  cd libresidfp-1.3.1
  ./configure --prefix="$prefix" --disable-shared --enable-static
  make -j4
  make install
)
```

The script builds [render.cpp](render.cpp) in a temporary directory.
The 6502 simulator traces writes from the exported PSID at instruction
boundaries. It calls init once and play every 19,656 PAL cycles starting
one frame later. This excludes VIC stalls and interrupts. Use the separate
VICE timing test to measure actual frame jitter in the emulator.

```sh
mvn -f net.resheim.sidscore/pom.xml -q compile
python3 tests/benchmark/audio_compare.py
python3 tests/benchmark/audio_compare.py --ricochet --output /tmp/sidscore-audio
```

The first run plays [a calibration score](audio.sidscore) through both
renderers for the 6581 and 8580. Use `--model 8580` to select one model.
The second adds one loop each of Ricochet tunes 1, 4 and 5. Supply a new
output directory to retain the PSID, raw WAVs, VICE log (when applicable) and aligned
`levels.csv` files. Each Ricochet directory also contains `comparison.wav`
with eight seconds of SRAP, half a second of silence and the same passage
through the reference renderer. The clips have matched RMS levels and 10 ms edge fades.
The script uses WAV output directly and leaves the speakers idle.

The comparison removes DC in 10 ms windows and finds a single offset by
maximizing the correlation of the two RMS envelopes. The offset includes
player startup. It is not a measure of note jitter. Correlation describes
how closely volume changes track each other, regardless of absolute gain.
It does not score timbre or perceived quality.

The fixture uses A4 and a reference sawtooth with full sustain. Attack
measures time to 90% of that reference. Decay measures time from the peak
to within 10% above the held level. Release measures time from gate-off
to 10% of the held level. Times have 10 ms resolution. The pulse ratio
compares 25% and 50% duty cycles. Filter and noise levels use the same
full saw reference. The fixture timings and measurement windows must be
updated together.

| PAL calibration, libresidfp 1.3.1 | SRAP | reSIDfp 6581 | reSIDfp 8580 |
| --- | ---: | ---: | ---: |
| A4 (Hz) | 440 | 439.4 | 440 |
| Attack / decay / release (ms) | 90 / 30 / 90 | 90 / 30 / 110 | 90 / 30 / 90 |
| Sustain 8 (%) | 53.4 | 50.5 | 53.5 |
| Pulse ratio (%) | 86.4 | 86.4 | 86.4 |
| Noise (%) | 93.9 | 94.6 | 94.6 |
| Low-pass at `$0400`, resonance 2 (%) | 96.8 | 65.7 | 100.7 |
| Maximum attack interval error (ms) | 10 | 10 | 10 |
| Low-pass at `$07FF`, resonance 0 (%) | 98.5 | 65.0 | 100.4 |
| Following unfiltered saw (%) | 100.1 | 91.0 | 99.6 |

Eight repeated eighth notes test retriggering at 250 ms intervals. An attack
must reach half the reference level for two consecutive 10 ms blocks.
The detector rearms below 40%. The run fails if it misses or adds attacks.
The interval error includes PAL frame rounding and measurement resolution.

The final two notes check filter stability at maximum cutoff and recovery
when the filter is bypassed. Both must reach half the reference RMS level.
This catches a filter instability that previously silenced the rest of the score.

A failed capture, silent reference, missing envelope crossing or A4 outside
440 ±2 Hz fails the run. The other measurements are diagnostic. This test
does not change SRAP, the exported player or the local Maven timing limit.

## Interactive check

```sh
python3 tests/benchmark/run.py --prg /tmp/sidscore-benchmark.prg
x64sc -pal -autostart /tmp/sidscore-benchmark.prg
```

The PRG starts tune 5. The border lights up around the trigger dispatch
and play call. Press Space to toggle a burst of Launch, PaddleHit and
BrickScore every eight frames. A manual trigger takes precedence for that
frame. Keys 1 through 9, B and C trigger individual effects.

| Key | Effect | Key | Effect | Key | Effect |
| --- | --- | --- | --- | --- | --- |
| 1 | Launch | 4 | BrickScore | 7 | LevelStart |
| 2 | PaddleHit | 5 | BallLost | 8 | PaddleGrow |
| 3 | PaddlePower | 6 | PaddleShrink | 9 | ExtraLife |
| B | Magnet | C | ExtraBall | | |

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
| baseline | 5 | Music alone for 1,600 frames |
| normal | 5 | Six launches, hits and scores per 128 frames |
| handoff | 5 | Request a new effect exactly when the previous one expires, including with all three voices busy |
| powerups | 5 | Trigger Magnet and ExtraBall separately, then overlap them |
| heavy | 5 | Three simultaneous requests every eight frames |
| extreme | 5 | All eleven requests every frame for 128 frames |
| contention | 1 | Three requests every 16 frames while music uses all voices |
| priority | 5 | Fill all voices, steal with higher priorities, then request a lower-priority effect |
| loop1, loop5 | 1, 5 | Start PaddleHit one frame before the loop, then Launch, BrickScore and BallLost on restart |
| prepare1, prepare5 | 1, 5 | Repeat the loop burst one frame earlier while the player decodes the restart |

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
PAL frame. In the Ricochet run, tune 5 peaked at 1,525 cycles with no
requests, 2,737 on the preparation burst and 3,787 under extreme load.
The title preparation burst reached 3,517 cycles (17.89%). The runner
checks that the timing of voice 1’s final control write varies by less than
one PAL raster line on quiet ticks in the baseline and title loop tests.
Measure the complete IRQ
in your own game before reserving a raster window.

The runner also assembles the SIDScore files directly under `tests/`
and checks gate timing, legato, pitch, pulse and waveform sequences,
sync and ring flags, effect-only tunes, filter changes and voice restoration.
