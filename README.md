![SIDScore](docs/banner.png)

SIDScore is a Java/ANTLR-based DSL and toolchain for producing music and sound effects for the Commodore 64 SID. It lets you parse and validate scores, define instruments, audition or serve them through SIDScore Realtime Audio Player (SRAP), translate from other sources, read live MIDI input, and export to C64-ready formats including assembly files that can be used in your own projects.

In SIDScore, a **renderer** is used for auditioning during development, while a **driver** is the generated 6502 playback program that runs your exported score in `ASM/PRG/SID` output. SRAP also renders WAV files; the export driver runs on the C64 or in a SID player.

**What this project includes:**

- A SID-aware [Domain Specific Language (DSL)](SIDScore_Language_Specification.md) with instruments, tables/sequences, and reusable imports.
- A score renderer with approximate 6581/8580 model support for auditioning, the _SIDScore Realtime Audio Player_ (SRAP).
- A local SRAP player server for protocol clients that need playback, telemetry, MIDI routing, and score-map data.
- Live MIDI input routing for CLI playback and SRAP protocol serving.
- Export pipeline for `ASM`, `PRG`, and `SID` (KickAssembler used for PRG/SID assembly).
- Source translation tooling and example libraries, including MIDI/sheet-derived pieces and SID conversion examples.

## Quick start

Release preparation and publication are described in [RELEASING.md](RELEASING.md).
Automated builds run only for published GitHub releases.

Use JDK 21 and Maven, and run the commands below from the repository root. On macOS with multiple JDKs installed, select JDK 21 before building and running:

```sh
export JAVA_HOME=$(/usr/libexec/java_home -v 21)
export PATH="$JAVA_HOME/bin:$PATH"
```

Local builds run JUnit, including the [VICE timing test](tests/benchmark/README.md#local-vice-timing-regression).
Install Python 3 and VICE with C64 ROMs. Put `x64sc` on your PATH or set
`SIDSCORE_X64SC` to its executable path. To build without VICE, add
`-DskipViceTiming=true` to skip just that test.

```sh
mvn -f net.resheim.sidscore/pom.xml -q package
```

Run the CLI from repo root (example file):

```sh
java -cp net.resheim.sidscore/bin/classes:net.resheim.sidscore/lib/antlr-runtime-4.13.1.jar \
  net.resheim.sidscore.SIDScoreCLI examples/test.sidscore
```

For a shorter shell command, use the executable `play` script after building:

```sh
./play examples/games/Forbidden_Forest.sidscore
./play examples/games/Forbidden_Forest.sidscore --tune 2
```

By default, song details (title, author, release, tempo, system, and voice statistics), the selected tune, and a numbered list of available subtunes are printed to stdout before playback starts. Imported subtunes are listed by path until resolved for playback or export.

Press Ctrl+C to stop playback. The script forwards all CLI options, locates the compiled classes relative to itself, and keeps tune/output paths relative to your shell's working directory. It uses `JAVA_HOME` when set, otherwise selects JDK 21 on macOS if available or uses `java` from PATH. You can add the repository root to PATH to invoke it as `play` from another directory.

If TAB does not complete paths after `./play` in zsh, an existing completion for another command named `play` may be taking precedence (for example, Prezto's Play! framework completion). Enable file completion in your current shell:

```zsh
compdef _files play ./play
```

To keep this setting, add the same line to `~/.zshrc` after completion initialization (`compinit` or Prezto). It completes file and directory paths, including `.sidscore` files.

Use `--no-play` with `--wav`, `--asm`, `--prg`, or `--sid` to export without realtime audio.

Bundle multiple musical scores into one multi-tune SID (subtunes):

```sh
java -cp net.resheim.sidscore/bin/classes:net.resheim.sidscore/lib/antlr-runtime-4.13.1.jar \
  net.resheim.sidscore.SIDScoreCLI examples/test.sidscore \
  --stitch examples/W.A.Mozart/menuet_k2.sidscore \
  --stitch examples/J.S.Bach/bwv794_demo.sidscore \
  --sid out-bundle.sid --no-play
```

`--stitch` currently targets SID export only (use with `--no-play`) and packs each input as one PSID subtune.

You can also define subtunes directly in the language. For a score saved under `examples/`, add imports such as these; paths are relative to the importing file:

```sidscore
IMPORT "W.A.Mozart/menuet_k2.sidscore" AS 2
IMPORT "J.S.Bach/bwv794_demo.sidscore" AS 3
```

When `IMPORT ... AS ...` is present, SID export automatically builds a multi-tune SID.

You can also define multiple tunes inline in one file:

```sidscore
TEMPO 120
SYSTEM PAL

INSTR lead WAVE=TRI ADSR=0,4,8,2
VOICE 1 lead: C4 E4 G4

TUNE 2 {
  TEMPO 150
  VOICE 1 lead: G4 E4 C4
}
```

Inline `TUNE` blocks share top-level instruments/tables. `IMPORT ... AS ...` and inline `TUNE` declarations also produce a selectable multi-tune player for CLI ASM/PRG export; SID export produces PSID subtunes.
Subtune numbers (from `TUNE`, `IMPORT`, and optional `--stitch`) must be contiguous starting at `1`.

Switch instruments within a voice by typing the exact instrument name or
`INSTR=<name>`. Both forms below use the same case-sensitive lookup.

```sidscore
INSTR lead WAVE=PULSE ADSR=0,4,10,4 PW=$0800
INSTR bass WAVE=SAW ADSR=2,3,8,5
VOICE 1 lead: O4 C4 E4 bass O2 C4 G4 INSTR=lead O4 G4
```

The selection persists until changed and works inside repeats and legato scopes.
Switching to a different instrument retriggers the next sounding note; ties cannot
cross a switch. Playback and exports support this syntax. See
[`examples/instrument-switch.sidscore`](examples/instrument-switch.sidscore).

Reuse a phrase by declaring a tune-local pattern and calling it with `@`:

```sidscore
PATTERN echo { C8 R8 }
PATTERN answer { @echo D4 }
VOICE 1 lead: O4 (@answer)x2 O5 @echo
```

Patterns may call other patterns and use the calling voice's settings.
Changes inside a pattern carry over. Each tune has its own names. Forward
references work, and cycles are errors. See the
[pattern rules](SIDScore_Language_Specification.md#named-patterns).

Change tempo inline at a musical position: `VOICE 1 lead: C4 D4 TEMPO 90 E4 F4`.
The change applies to all voices in that tune, including held notes. Each tune has
its own changes. Use `C4 TEMPO 60 & C4` to change tempo partway through a held note.
The Mutopia MIDI importer preserves tempo changes with these inline markers and
keeps repeated note attacks. Instruments are embedded in each generated score.

### Looping music and previewing Ricochet

Place `LOOP FOREVER` at the top level for tune 1 or inside a `TUNE` block for
that tune alone. Use `LOOP FROM 5` to play the first four bars once and repeat
the rest. With `LOOP FROM 5 TO 12 TIMES 4`, the player performs bars 5–12 four
times in total, then continues into bar 13. The C64 player stores one copy of
the section and rewinds all voices together. See [tune loops](SIDScore_Language_Specification.md#39-tune-loops).

In [Ricochet](examples/games/Ricochet.sidscore), tunes 1 (title), 4 (high
score) and 5 (in-game music) loop until stopped. Tunes 2 (start) and 3 (game over) play once.
The 28-bar title runs for 44.8 seconds, with slow pulse-width sweeps on
held notes. The `glide` lead widens its pulse,
and the `shimmer` answer narrows its pulse. The 40-bar in-game loop runs for 76.8 seconds.
Its softer triangle and pulse parts leave voice 3 available for effects.
Tunes 6–12 preview eleven effects. In the PRG, press **A** for Extra Life,
**B** for Magnet and **C** for Extra Ball. Magnet rises into a short latch
sound. Extra Ball plays two bounces a fifth apart.

For older Ricochet integrations, change the in-game init argument from 10
to 5 and increase effect namespaces 5–9 by one. Existing cue names are unchanged.
Press Ctrl+C to stop playback.

WAV export renders an endless loop once by default. Use `--loops N` with
`--wav` to set the total pass count from 1 to 255. To hear the title theme
return to its opening after the finale, render two passes.

```sh
./play examples/games/Ricochet.sidscore --no-play --wav /tmp/ricochet.wav --loops 2
```

Use `--single-tune` with ASM, PRG or SID export to build just the selected music
cue. Omit it to keep all twelve Ricochet selections, including the effects.

```sh
./play examples/games/Ricochet.sidscore --tune 1 --single-tune --no-play --sid /tmp/Ricochet.sid
```

### Regenerating MIDI examples

Regenerate the Beethoven examples from the local MIDI files:

```sh
python3 tools/import_mutopia_beetson.py --local-midi-dir examples/L.v.Beethoven
```

### Number notation and driver selection

Number notation in `.sidscore`:

- Decimal values are unprefixed (for example `600`).
- Hex values must be `$`-prefixed (for example `$0800`).

List available driver backends:

```sh
java -cp net.resheim.sidscore/bin/classes:net.resheim.sidscore/lib/antlr-runtime-4.13.1.jar \
  net.resheim.sidscore.SIDScoreCLI --list-drivers
```

Select a backend explicitly (defaults to `sidscore`):

```sh
java -cp net.resheim.sidscore/bin/classes:net.resheim.sidscore/lib/antlr-runtime-4.13.1.jar \
  net.resheim.sidscore.SIDScoreCLI examples/test.sidscore --driver sidscore --sid out.sid --no-play
```

## Playback and export support

The built-in multi-tune player supports music and effect timelines in
PRG, standalone ASM and PSID exports. Selecting an effect-only tune starts
its effects. Single-tune standalone exports still compile only music.
For a callable KickAssembler include with effects, use `--module-asm`.

Use `--tune N` to audition or render a particular tune. By default, SID export
retains all tunes and uses `N` as the PSID's starting tune. ASM and PRG exports
include a tune selector for multi-tune scores. Add `--single-tune` to export
only tune `N` in any of these three formats. The default is tune 1.
`--single-tune` and `--stitch` are mutually exclusive.

For game integration, see the [frame budget](#the-20-pal-frame-budget),
[compression formats](#c64-memory-and-pattern-compression) and
[KickAssembler include](#embed-music-and-sound-effects-in-a-c64-program).

### The 20% PAL frame budget

The [playback workflow](.github/workflows/playback.yml) checks that each
Ricochet PSID `play` call fits within **20% of one nominal PAL frame**.
It runs 4,000 frames for each of the twelve selections. The highest cost of
any single call determines whether the check passes.

A PAL frame has 312 raster lines × 63 CPU cycles = **19,656 cycles**.
At 20%, a call may take at most **3,931 whole cycles** (about 62.4 lines).
The profiler uses the clock flag in the PSID header. Its NTSC model uses
263 × 65 = 17,095 cycles, so the same percentage allows 3,419 cycles.

| Ricochet selection | Median cycles | Peak cycles | Peak frame share | First peak at frame |
| --- | ---: | ---: | ---: | ---: |
| 1 · Title | 922.5 | 2,367 | 12.04% | 2,246 |
| 4 · High score | 932 | 2,219 | 11.29% | 108 |
| 5 · In-game music | 872 | 1,572 | 8.00% | 3,850 |

The title theme peaks 1,564 cycles under the limit. The in-game tune
reaches its peak while preparing the loop restart. When profiling
your own score, include loop restarts, simultaneous note attacks and
instrument changes. Short cues keep receiving calls after they finish,
so idle frames can lower the median.

#### Profile your score

After [building SIDScore](#quick-start), run these commands from the
repository root. The second command exits with a failure if any sampled
call exceeds the specified percentage.

```sh
./play examples/games/Ricochet.sidscore --no-play --sid /tmp/Ricochet.sid
python3 tools/player_profile.py /tmp/Ricochet.sid --frames 4000 --max-peak-percent 20
```

Use `--tune 5` on the **profiler** to measure only the in-game music.
On the **exporter**, `--tune 5` sets the starting tune and keeps the other
selections unless you also pass `--single-tune`.

**Budget for your IRQ separately.** The profiler counts emulated CPU cycles
from the PSID play entry through `RTS`. It excludes initialization, the
caller's `JSR`, IRQ handling and VIC-II bus stalls. The raster-line figure
is a cycle equivalent. Badlines and sprite DMA can stretch elapsed time.
If your IRQ has only 40 PAL lines before a display change, its nominal
window is 2,520 cycles. Tune 5's observed peak leaves 948 cycles
for everything else in that window, before stalls.

The profiler plays each selection as exported. It does not inject live
effects over tune 5. Run `python3 tests/benchmark/run.py` for the
[synthetic host benchmark](tests/benchmark/README.md), which includes
trigger dispatch, voice contention and bursts at loop boundaries. The
same burst peaked at 2,737 cycles in-game and 3,517 cycles on the title
when triggered one frame before the loop. The title case leaves only
414 cycles under the 20% limit.

To check a game's actual deadline, measure the whole
IRQ with the display and sprites enabled, including calls to trigger effects
and the frames when music regains a voice. Set the profiler threshold to
suit that deadline. The 20% target applies to the Ricochet regression test.

### C64 memory and pattern compression

#### Repeated events within a voice

The exporter expands source patterns and repeats, resolves timing and
instrument choices, then looks for identical runs of events in each voice.
Writing a named pattern improves readability even when its uses produce
different bytes. For example, transposing a phrase changes its pitches,
so the two versions may need separate storage.

In the raw format, four six-byte events occupy 24 bytes. A later identical
run can point back to the first copy with a five-byte call, saving 19 bytes.
Five such replacements save 95 bytes. The exporter enables this decoder
only when savings across the tune exceed its 90-byte allowance for code
and state. It also compares the cost of raw and compact encodings.

The generated player and its private data must stay together. A raw call
uses zero duration, a target word and an event count (5 bytes). A compact
call uses the otherwise invalid zero-length note opcode `$40`, a count and
a target word (4 bytes). Each call plays 2–255 literal events. Three return
words and three counters occupy 11 bytes including two padding bytes.
A call can reference only literal events. It cannot cross a loop boundary
or instrument command, or invoke another call. The player reads events
in place and resumes after the call. It needs no buffer for an expanded
phrase. A decoder `JSR` temporarily uses two stack bytes.

#### Shared players and event dictionaries

A multi-tune module packages two or more selectable tunes behind one
`init` and `play` interface. When the tunes can share a player, selecting
a tune changes which event streams the player reads. The module stores
the playback code and voice state only once.

The exporter checks the entire set of tunes automatically. To share one
music player, the module must meet all of these conditions.

- At least one tune contains music. Effect-only selections can share the
  module with music.
- All tunes use the same video system (PAL or NTSC) and the same set of
  table names and definitions. Tempos and instrument choices can differ.
- Each tune plays once or loops indefinitely from the beginning. Each
  declared voice in a looping tune must have events before the loop ends.
- For each physical SID voice, the combined event dictionary and instrument
  commands must fit in one-byte indices. A voice can have at most 256
  instrument profiles, including a silent profile for missing parts.

For example, a title theme with `LOOP FOREVER` and a start cue that plays
once can share a player. Changing the theme to `LOOP FROM 5` introduces
a one-time intro. If any tune fails a check, the callable module uses
separate music players for the set. The host still calls the same
`init`, `play` and effect entry points.

Each voice has its own dictionary shared across tunes. A tune's stream
uses one byte to select a row containing duration, frequency, control and
base note. Before pitch sharing, rows take five bytes if all durations in the dictionary fit in
one byte, otherwise six. With no instrument changes, the end marker leaves
room for 255 distinct rows. Instrument switches reserve additional indices.
Repeating an existing event uses another index in the stream without adding
a dictionary row.

The exporter also checks whether the voices can share a pitch table.
Each distinct frequency register pair and note/noise byte gets one index.
This turns three bytes into one per row, at the cost of three bytes per
distinct pitch and a three-byte load instruction per active voice.
The exporter keeps the original layout if the table would exceed 256
entries or if the total would not shrink. Ricochet shares 38 entries
across 449 rows, saving 784 data bytes before decoder costs.

#### Instrument and effect data

Each voice includes only the modulation routines and state needed by its
instruments, including those selected later in the tune. A pulse-width
sweep holds the initial width for the attack frame, then advances once per
frame. The exporter clamps the starting width and includes only the
bounds a sweep can reach. A voice that switches between rising and
falling sweeps keeps both bounds. Instrument changes preserve resonance
using a RAM copy of the write-only SID filter register.

In a shared multi-tune player, pitch sequences and simple waveform
sequences can use one decoder per voice and sequence type. Each step
stores its value and the index of the next step. A loop points back to
its first step. A held pitch reapplies the offset to the current note,
while a held waveform stops updating. Index `$FF` disables the sequence.

The exporter checks each sequence type separately. It uses the full
format when the tables exceed 255 steps in total or a timed step lasts
more than one frame. Waveform tables with gate, sync, ring, reset or note
changes also use the full format.

Instrument changes share identical update and reset routines on the same
voice. Routines common to every instrument on a voice use direct calls.
For voices with instrument changes, the exporter can share initialization
code and look up instrument settings by index. A single tune with instrument
changes can use a different dictionary shared across voices when it is
smaller than the raw pattern stream. It encodes each distinct
event with a one-byte index. End and instrument commands have reserved
indices. If the events would overlap those indices, the exporter keeps
the pattern stream. Voices with matching vibrato rate, depth and ramp
share one table of fractional frequency changes. Each voice tracks its
own delay and phase. The player scales each change to the current note,
including pitch sequence offsets. Empty voices retain the gate-off write
and omit their event decoders. Tunes without music voices also omit the
frequency table.

A table duration includes the frame that loads the step. For example,
`@1` advances on the next video frame. Gate and pitch entries use four
bytes each (duration word, value byte and padding byte).

Music-only modules omit the voice allocator and write directly to the SID.
For modules with effects, the exporter chooses one frame format for the
whole set so the player can advance each effect by a fixed number of bytes.

| Bytes per effect frame | When used | Stored data |
| ---: | --- | --- |
| 14 | Any frame needs global registers or delays its first voice write | Voice registers, filter and volume data, masks and flags |
| 7 | Every frame writes a voice and leaves global registers alone | Frequency, pulse width, control and both ADSR bytes |
| 5 | Same as above, with a constant envelope per effect and enough frames to save space | Frequency, pulse width and control, with ADSR in two indexed tables |

Ricochet's eleven effects span 184 frames. At five bytes per frame, they
use 920 bytes plus two twelve-byte tables
(including index zero), or **944 bytes**. One playback loop processes
active effects in declaration order. Tunes share the startup sequence.
When multiple voice effects support restarting, their entry points share
the code for requesting a voice and resetting playback pointers.

#### Marking a passage during playback

When listening to an exported PRG, press **Space** to record the current
time without pausing. Press **DEL** to clear the list. The newest mark is
at the top left. Read across, then down. In Ricochet, a mark such as
`TUNE 5  00:36.12` means 36.12 seconds into tune 5.

The resident selector keeps marks across tune changes. It shows the last
ten marks, or six when the menu has more than twelve tunes. Single-tune
players show ten times. The separate-image selector redraws the screen
when it loads another player, clearing the marks. Copy or photograph the
list before resetting the computer.

The clock starts at zero on the first played frame. It resets on selection
and at each full-song repeat of an endless loop starting at frame zero.
For other loop types it shows elapsed playback time. It wraps at 100 minutes.
The display rounds to hundredths using the score's PAL or NTSC frame rate.
Input is sampled at video-frame resolution. A marker includes the listener's
reaction time. Check the moment just before it when reviewing a report.
These controls belong to the PRG player. PSID and callable modules omit them.

#### Player placement

Multi-tune PRGs load at `$0801`. The selector starts at `$0810` and
accepts 1–9 and A–Z. The selector uses a single drawing loop for all menu rows.
The resident player switches tunes without copying
or unpacking code. PSID loads the module with a nine-byte adapter at
`$1000` that converts the zero-based init index to a one-based selection.
PSID hosts call play at `$1006`. Both wrappers must fit below `$A000`.

The built-in driver uses a resident module when the tunes can
[share a player](#shared-players-and-event-dictionaries) or when a
multi-tune score includes effects within the module limits below.
Music-only scores that cannot share a bank and external drivers retain
the separate-image path. Its PRG selector relocates packed data above
the largest unpacked player. Use `--single-tune` to export one music part.

The built-in CLI and SRAP single-tune standalone ASM/PRG exports use `SYS 2064`
(start `$0810`, play `$081A`, init `$081D`) so that the player follows
the BASIC stub without large gaps. For a host program, use the relocatable
ASM include and choose its location in your own memory map.

#### Measured playback cost

These measurements cover **single-tune standalone PRGs**. RAM excludes
the two-byte load address. Peak cycles are the highest observed for one
`play` call over 6,500 frames of tune 1 in the repository's 6502 emulator,
excluding the host IRQ and visuals.

| Score | System | Loaded bytes | Peak cycles |
| --- | --- | ---: | ---: |
| Ricochet | PAL | 7,059 | 2,411 |
| Forbidden Forest | NTSC | 5,479 | 1,030 |
| Wizball | PAL | 2,189 | 739 |

Pitch-relative vibrato costs extra CPU when several voices bend at once.
A separate 240-frame PAL test with three voices using `VIBRATO=0,16,64,0`
peaked at 3,495 cycles.
The shared scaler temporarily uses three stack bytes for its call and
saved sign. It reuses the player's existing zero-page scratch space.

The **twelve-selection Ricochet PRG** occupies 10,213 bytes on disk and
10,211 bytes in RAM (`$0801–$2FE3`).
The PSID file occupies 9,378 bytes and loads 9,252 bytes at
`$1000–$3423`. Alignment of indirect jump vectors can change the module
size by one byte depending on placement.

The callable Ricochet module at the PRG's placement uses **9,242 bytes**.
The [CLI size report](#reading-cli-size-reports) breaks that down into
3,555 bytes of player code and state, 4,743 bytes of music data and
944 bytes of effects. The PRG adds 969 bytes for the launcher, selector,
clock, markers and IRQ. A game importing the module supplies its own IRQ and calls
`Score.play` once per frame.

The 3,555 player bytes at this placement include the following sections.

| Section | Bytes |
| --- | ---: |
| Tune selection, music output and associated state | 426 |
| Engine initialization and working state | 59 + 58 |
| Playback, loop handling and event decoding through the first instrument initializer | 961 |
| Instrument routines and remaining voice code before the music bank | 1,104 |
| Note frequencies, effect entry points and global register updates | 315 |
| Effect playback, allocation and request handling | 540 |
| Effect state and lookup tables after the renderer | 92 |

#### Automatic playback fidelity tests

The player prepares pitch, pulse width and waveform before opening the
gate. On instrument changes it closes the previous gate before writing
ADSR. The single-tune music player writes the three final control registers
eight CPU cycles apart, excluding bus stalls. Voices 1 and 2 wait for the
third voice, so their position within the frame varies with decoding cost.

Modules with effects, including the Ricochet PRG and PSID, normally
prepare frame zero in `Score.init`. Each `Score.play` writes the prepared
music and current effects to the SID before decoding the next frame into
RAM. This keeps pattern decoding and loop restarts out of the timing of
the current attack. Call effects before `Score.play` as usual. Instrument
gate-offs occur just before the new settings reach the SID. Scores with
waveform RESET steps still decode on the current frame to preserve the
timing of the SID TEST pulse.

For consecutive notes, SRAP and the exported player normally release the
previous gate one frame before the next attack. A voice coming out of a
rest can then attack on the same frame. If the previous note needs its
last frame to satisfy `GATEMIN`, the gap can use the first frame of the
new note if its minimum allows it. The written tempo still determines
the beat positions, rounded to whole video frames.

The prepared player balances the time spent holding and closing music
gates so the next register writes stay on schedule. On frames without
effects the Ricochet
benchmark checks that each voice goes from pitch to control within three
PAL raster lines and all three final controls land within 32 CPU cycles.

The [local VICE timing test](tests/benchmark/README.md#local-vice-timing-regression)
checks 4,000 frames each of tunes 1, 4 and 5. It allows at most 8 cycles of
deviation from a PAL frame between consecutive control writes on each
voice. The three final control writes must land in order within 32 cycles.
Local Maven builds run it automatically. GitHub Actions runs the CPU-only checks.

A newly triggered effect closes the old gate before loading its envelope.
When an effect ends, the next trigger can reuse its voice immediately.
Only unclaimed voices return to the current music state.

`PlaybackFidelityTest` compares SID settings against SRAP at frame
midpoints and checks for intermediate gate-on writes. It does not model
analog output or measure perceived loudness.

Run `mvn -f net.resheim.sidscore/pom.xml -Dtest=VoiceCompressionTest,PlaybackFidelityTest test`
to compare ordered SID register writes per frame, exercise module effects
and restarts, and verify reconstructed player images against standalone PRGs.

Pull requests run these checks automatically. The Ricochet test also
compares all eleven effect timelines with SRAP while tune 5 plays. It checks
the two music voices, the gate and envelope on the free voice, and the
restoration of music state when each effect ends.

To check a new export against a known-good SIDScore PSID, add
`--reference previous.sid` to the [profiler command](#profile-your-score).
The profiler reports the loaded image size without the header or load
address. With a reference it also reports the change in RAM and each
tune's median and peak play cycles over the same frame count.
Both files must have the same clock and tune count. The first difference
reports the tune, frame, write index and expected and actual SID writes.
This catches brief gate changes even when the final register values agree.
The comparison checks write order and values. Exact cycle positions and
audible differences on a real SID require separate checks.

## Embed music and sound effects in a C64 program

Export with `--module-asm Ricochet.module.asm --no-play`. Place the
include at a free address in your KickAssembler program and call it
from your own code. For example, with Ricochet:

```asm
startMusic:
  lda #5
  jsr Score.init
  rts
playFrame:
  jmp Score.play
launch:
  jmp Score.tune6.effect_Launch
magnet:
  jmp Score.tune11.effect_Magnet
extraBall:
  jmp Score.tune12.effect_ExtraBall

#import "Ricochet.module.asm"
```

Reserve `$fb–$fc` while calling the module and keep calls from interrupting
one another. The include has no BASIC launcher, fixed address or IRQ.

Use a relocatable module to play SIDScore music and trigger sound effects from a program that already manages its own frame IRQ. An effect can temporarily take over a SID voice; when it finishes, the music continues at its current position. Effects from every subtune share the same voice allocation and priority rules.

`SIDScoreModuleExporter.generate(sourcePath, namespace)` returns KickAssembler source. The host chooses the load address, calls `namespace.init` once and `namespace.play` once per video frame. A selects a one-based tune number on init; zero or an invalid number selects tune 1. Initialization starts effects declared in that tune.

After building with JDK 21, generate and assemble the included embedding example:

```sh
mkdir -p /tmp/sidscore-module-demo
java -cp net.resheim.sidscore/bin/classes:net.resheim.sidscore/lib/antlr-runtime-4.13.1.jar \
  examples/kickassembler/ExportModule.java examples/sfx/effects.sidscore \
  /tmp/sidscore-module-demo/score.asm
cp examples/kickassembler/module-host.asm /tmp/sidscore-module-demo/host.asm
java -jar net.resheim.sidscore/lib/KickAss.jar /tmp/sidscore-module-demo/host.asm \
  -o /tmp/sidscore-module-demo/host.prg
```

[ExportModule.java](examples/kickassembler/ExportModule.java) demonstrates the Java API. [module-host.asm](examples/kickassembler/module-host.asm) places the module after the host routines at `$3000`, initializes tune 1 and exposes a frame callback. It is an embedding scaffold: your program calls `start` once, calls `on_frame` from its frame IRQ, and calls `trigger_noise` when needed.

Trigger an effect with `jsr Score.tuneN.effect_Name`, even when that tune is not selected. Effects from tune 1 also have `Score.effect_Name` aliases. `RESTART` restarts an active effect, `IGNORE` leaves it running, and `STEAL` can replace a lower-priority effect on a busy voice. A trigger requiring an occupied voice can be rejected. Global-only filter/volume effects do not reserve a voice.

Reserve zero-page `$fb-$fc` while module routines execute; the frame callback restores their previous values. The module uses SID registers `$d400-$d418` and leaves IRQ installation to the host. Calls can change A/X/Y and arithmetic flags, so preserve the host's registers around an IRQ callback and serialize triggers with playback. Call `play` at the source's PAL or NTSC frame rate.

A module supports up to 254 tunes and 255 effects in total. Each effect can contain 1–4096 frames; long register-trace effects from converted game music may exceed this limit. Shorten or split those effects before module export.

## Live MIDI input

SRAP can use a USB MIDI keyboard or controller, such as an Arturia MicroLab, as a live input source. MIDI is a realtime audition and protocol-serving feature and does not change `ASM/PRG/SID` export.

List available MIDI input devices:

```sh
java -cp net.resheim.sidscore/bin/classes:net.resheim.sidscore/lib/antlr-runtime-4.13.1.jar \
  net.resheim.sidscore.SIDScoreCLI --list-midi-devices
```

Probe incoming MIDI events without starting score playback:

```sh
java -cp net.resheim.sidscore/bin/classes:net.resheim.sidscore/lib/antlr-runtime-4.13.1.jar \
  net.resheim.sidscore.SIDScoreCLI --midi-probe --midi-device MicroLab --seconds 20
```

If a controller exposes multiple input endpoints, probe all of them and press a
few keys:

```sh
java -cp net.resheim.sidscore/bin/classes:net.resheim.sidscore/lib/antlr-runtime-4.13.1.jar \
  net.resheim.sidscore.SIDScoreCLI --midi-probe --all --seconds 20
```

`RX NOTE_ON ch N` confirms Java is receiving the keyboard and tells you which
channel to use in `--midi-map`. If no `RX` lines appear for any endpoint, the
host Java Sound layer is not delivering MIDI callbacks for that device.

Play a score with live MIDI control:

```sh
java -cp net.resheim.sidscore/bin/classes:net.resheim.sidscore/lib/antlr-runtime-4.13.1.jar \
  net.resheim.sidscore.SIDScoreCLI examples/test.sidscore \
  --midi --midi-device MicroLab --midi-map 1:1,2:1,3:1
```

`--midi-map` uses `voice:channel` pairs. The example above maps SID voices 1, 2, and 3 to MIDI channel 1 for three-voice polyphony from a single keyboard channel. Use `1:1,2:2,3:3` to control each SID voice from a separate MIDI channel. Live MIDI uses the mapped voice's instrument definition from the loaded score. If omitted, the default map is `1:1`; MIDI output is not supported. Live MIDI playback cannot be combined with `--no-play` or WAV recording.

## SID model

The optional [audio comparison](tests/benchmark/README.md#local-srap-and-residfp-audio-comparison) checks both chip models against standalone reSIDfp. SRAP now uses the SID envelope counter directly for gain. Lower sustain values sound quieter than in earlier previews. Exported ADSR values stay as written.

The CLI and SRAP default to the 8580 model for rendering and PSID metadata. To target a 6581, select it explicitly.

```sh
java -cp net.resheim.sidscore/bin/classes:net.resheim.sidscore/lib/antlr-runtime-4.13.1.jar \
  net.resheim.sidscore.SIDScoreCLI examples/test.sidscore \
  --sid-model 6581 --wav /tmp/sidscore-6581.wav --no-play
```

SRAP uses an approximate SID synthesizer, so its sound is an audition of the score rather than a guarantee of identical output on physical hardware. `--sid-model` also sets the model metadata for SID files; ASM/PRG output runs on the machine's installed SID chip.

## SRAP Player Server

SIDScore can run as a local SRAP server for external tools. The server accepts score playback commands, source playback commands, instrument overrides, MIDI settings, device scans, and telemetry subscriptions. See [SIDScore_Server_Specification.md](SIDScore_Server_Specification.md) for frame formats and protocol details.

The graphical SIDScore playback, MIDI routing, and live instrument editor UI now live in [Commodore Commander](https://github.com/turesheim/commodore-commander). SIDScore remains the parser, renderer, SRAP server, and export toolchain; use Commodore Commander when you want the integrated IDE controls for auditioning and editing live instrument overrides.

```sh
java -cp net.resheim.sidscore/bin/classes:net.resheim.sidscore/lib/antlr-runtime-4.13.1.jar \
  net.resheim.sidscore.SIDScoreCLI --player-server --port 0
```

Use `--midi`, `--midi-device`, and `--midi-map` with `--player-server` to start with live MIDI input enabled.

## SID Conversion Examples

The four Ricochet soundtracks share nine effect names. The alternate scores
retain effect previews 5–9. Return Angle adds gameplay on 5 and moves
the previews to 6–12. Choose [Return Angle](examples/games/Ricochet.sidscore),
[Night Relay](examples/games/Ricochet-NightRelay.sidscore) for a D minor chase,
[Coil Capers](examples/games/Ricochet-CoilCapers.sidscore) for a bouncing 6/8 groove,
or [Skyline](examples/games/Ricochet-Skyline.sidscore) for a synth-pop theme.

The other game examples under `examples/games/` are generated with `tools/sid2sidscore.py` from matching `.sid` files. Each `.sid` added there must have a generated `.sidscore` next to it.

Regenerate all generated game `.sidscore` files when conversion logic, playback semantics, or SIDScore language behavior changes in a way that can affect output. With a matching local HVSC collection, convert a file using:

```sh
python3 tools/sid2sidscore.py examples/games/Great_Giana_Sisters.sid \
  --hvsc-root ~/Music/C64music -o /tmp/Great_Giana_Sisters.sidscore
```

The converter looks for a matching SID in `~/Music/C64music` by default and reads lengths/comments from its HVSC metadata. Without matching metadata or explicit `--lengths`, it falls back to 60 seconds per subtune (`--seconds` changes the fallback). That can change tune lengths and whether short subtunes become effects. If HVSC is unavailable, supply the original per-tune lengths with `--lengths`; it does not automatically reuse lengths or comments from an existing `.sidscore` file. Inspect the conversion header and validate the output before replacing the checked-in example.

By default the converter keeps simple melodic voices as notation, but emits voices with frame-level SID register automation as `EFFECT` timelines. This preserves automation such as pulse-width/gate hi-hats for SRAP/WAV playback and, within its limits, embedded module export. Use `--compact-notation` only when a smaller, less register-accurate transcription is preferred.

The converter groups exact eight-event bars on its 4/4 notation grid.
It emits ordinary repeats for adjacent copies and uses tune-local named
patterns for reused bars when this shortens the notation. Register-level
effects are unchanged. Use `--no-patterns` to emit flat notation for older
readers. Pattern expansion does not compress the C64 runtime data.

When a melodic trace contains stable fine pitch oscillation around a note, the converter may emit
`VIBRATO=delay,rate,amp,inc` on the generated `INSTR`. Less regular pitch movement stays in notation or
`EFFECT` form to avoid misclassifying slides and arpeggios as vibrato.

## Technical Details

### `sidscore` Driver

- `sidscore` is the built-in export backend. Additional backends can be provided through Java's `ServiceLoader`.
- Shared timing model: SRAP and the assembler exporter use `FrameEventCompiler` to compile musical voice events, keeping their base note/gate timing aligned. Effect playback uses a separate runtime and is subject to the support limits above.
- The generated driver keeps per-voice state and updates SID registers for note frequency, gate/wave control, PWM, pitch, and filter sequences on each play tick.
- Output behavior (`ASM/PRG`): standalone builds include IRQ installation for native C64 execution.
- Output behavior (`SID`): builds skip IRQ installation and rely on player callbacks (`init`/`play`) for PSID compatibility.
- Compatibility target: PSID metadata is emitted for common players (for example VSID/VICE).
- Compatibility target: SID model metadata (6581/8580) is carried through export settings.

#### Reading CLI size reports

The score summary lists encoded bytes per voice, the shared event dictionary
and instrument tables. For assembled PRG and SID images, the runtime player
includes initialization, playback code, instrument routines, player state and
the note-frequency table. Add the score and the reported launcher, IRQ,
display and padding bytes to get the loaded image size. File headers are
excluded. Address ranges include both endpoints.

Resident exports report the assembled module and wrapper separately.
The shared player includes state and the frequency table. Music and effect
data are counted once. The selected tune summary estimates a separate
single-tune export.

For legacy packed PRGs the report lists each payload and its unpacked
size. The runtime total counts one slot for the largest tune plus the
relocated selector and packed data rounded up to whole pages. The load and
runtime ranges overlap. Do not add them together. These figures cover image
storage only. They exclude screen RAM, zero-page scratch, stack usage and
unused gaps between ranges.

## Validation and parser generation

Run the Java tests with the Maven build above and the converter tests with:

```sh
python3 -m unittest discover -s tools -p 'test_*.py'
```

SRAP tests bind local loopback ports. Export tests use the bundled KickAssembler jar, and module runtime tests run the repository's 6502 emulator through `python3`.

Generated ANTLR parser sources are checked in. If you change the `.g4` grammars, regenerate them with ANTLR 4.13.1 available as `antlr4` on PATH:

```sh
cd net.resheim.sidscore
./build-parser.sh
```

## Resources

- [The Sound Interface Device on C64 Wiki](https://www.c64-wiki.com/wiki/SID)
- [MUTOPIA Project – Free Sheet Music for Everyone](https://www.mutopiaproject.org/index.html)
- [How To Read Sheet Music: A Step-by-Step Guide](https://www.musicnotes.com/blog/how-to-read-sheet-music/)
