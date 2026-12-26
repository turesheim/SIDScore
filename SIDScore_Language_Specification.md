# SIDScore Language Specification

Version: **0.10.0 (draft)**

## 1. Scope and Goals

This language is a **SID-specific, high-level score format** for Commodore 64
music. It is designed to:

- Be readable like traditional sheet music
- Map **directly and predictably** to SID hardware constraints
- Be easy to **translate from MML**
- Compile or interpret into a **simple SID player** (3 voices, IRQ-driven)

This specification defines **syntax and musical semantics**, not the player
implementation.

## 2. File Structure

A source file should have the `*.sidscore` suffix and will consist of a sequence of
**statements**, in arbitrary order unless otherwise noted.

Statement types:

- Metadata statements
- Subtune import statements
- Inline tune blocks
- Wavetable table definitions (optional extension)
- Instrument definitions
- Effect definitions
- Timing state statements
- Tune loop declarations
- Voice blocks

Lines starting with `;` are comments and MUST be ignored.

Whitespace (spaces, tabs, newlines) is insignificant except where noted.

### 2.1 Numeric Notation

- Unprefixed integers are **decimal** (base 10).
- Hexadecimal values MUST be prefixed with `$` (for example `$0800`, `$0A00`).
- Bare hex-style values without `$` are invalid.

## 3. Metadata Statements

### 3.1 TITLE

```
TITLE "string"
```

- MAY appear at most once
- Informational only (used for SID metadata)
- String MUST be quoted

### 3.2 AUTHOR

```
AUTHOR "string"
```

- MAY appear at most once
- Informational only (used for SID metadata)
- String MUST be quoted

### 3.3 RELEASED

```
RELEASED "string"
```

- MAY appear at most once
- Informational only (used for SID metadata)
- String MUST be quoted

### 3.4 TEMPO

```
TEMPO <integer>
```

- MUST appear exactly once at score level to declare the initial tempo.
  A `TUNE` block MAY declare its own initial tempo before its voices.
- Unit: beats per minute (BPM)
- Valid range: 1–300 (implementation MAY restrict further)
- Inside a `VOICE`, `TEMPO` changes the tempo from the current musical position
  for **all voices of that tune**, including notes already held in other voices.
  It consumes no musical time and does not retrigger a note or reset swing.
- Each tune has its own tempo changes. An inline `TUNE` inherits the top-level
  initial tempo unless it declares its own; it does not inherit another tune's changes.
- Repeats repeat tempo markers at their expanded musical positions. Markers are
  allowed inside `(leg)` scopes, but not inside `T{}` tuplets.
- Multiple markers at the same position MUST agree on BPM; conflicting values are an error.
- Instrument tables and effects retain their frame-based timing.

Example:
```
TEMPO 120
INSTR lead WAVE=PULSE ADSR=0,4,10,4
VOICE 1 lead: C4 D4 TEMPO 90 E4 F4
VOICE 2 lead: O2 C1
```

To change tempo during a held note in the same voice, split the note with a tie:
`C4 TEMPO 60 & C4`. The note stays gated across the change.

### 3.5 TIME

```
TIME <numerator>/<denominator>
```

- OPTIONAL
- Sets the bar length for tune loops. The default is 4/4.
- Note durations are independent of the meter.

### 3.6 SYSTEM (PAL / NTSC)

```
SYSTEM PAL
SYSTEM NTSC
```

- OPTIONAL
- Selects the intended C64 video system for timing and pitch
- Affects the SID master clock used for frequency quantization and playback speed
- If omitted, the default is implementation-defined (RECOMMENDED: PAL)

Example:

```
SYSTEM PAL
```

### 3.7 IMPORT (Subtune Stitching)

```
IMPORT "path/to/other.sidscore" AS <number>
```

- OPTIONAL and repeatable
- Declares that another `.sidscore` file should be included as a PSID subtune.
- `<number>` MUST be decimal in the range `2..255`.
- Subtune `1` is always the current file.
- For SID bundle export, tune numbers MUST be contiguous from `1..N`.
- Paths are resolved relative to the current source file.

### 3.8 TUNE (Inline Subtune)

```
TUNE <number> {
  [TITLE ...]
  [AUTHOR ...]
  [RELEASED ...]
  [TEMPO ...]
  [TIME ...]
  [SYSTEM ...]
  [SWING ...]
  [LOOP ...]
  PATTERN ...
  VOICE ...
  EFFECT ...
  ...
}
```

- OPTIONAL and repeatable
- `<number>` MUST be decimal in the range `2..255`.
- `TUNE` blocks define additional PSID subtunes in the same file.
- `TUNE` blocks share top-level `INSTR`, `TABLE`, and `EFFECT` definitions.
- Metadata/timing fields inside a `TUNE` block override top-level defaults for that tune only.
- A `TUNE` block MUST contain at least one `VOICE` or one inline `EFFECT`.
- Inline `EFFECT` timelines in a `TUNE` start at that tune's frame 0 and play concurrently with `VOICE` timelines.
- `IMPORT` is not allowed inside `TUNE` blocks.

### 3.9 Tune loops

Use at most one declaration per tune. The top-level declaration applies only to tune 1.
Each inline or imported tune specifies its own loop. A tune without a loop plays once.

- `LOOP FOREVER` repeats the entire musical timeline until stopped.
- `LOOP FROM first [TO last] [TIMES count]` plays the introduction once. Bars are
  one-based and inclusive. Omitting `TO` selects the remainder of the music, including
  a partial final bar. An explicit last bar must fit inside the music.
- `TIMES` counts total passes through the selected section, from 1 to 255. Playback
  then continues through any remaining bars once. Omitting `TIMES` repeats indefinitely.
- The meter must yield a whole number of ticks per bar. The player uses the tune's
  tempo map and video system to align all voices at the same frame boundaries.
  Short voices rest until the boundary. On a jump, notes sounding at the destination
  start with a fresh attack and the instrument selected there.
- Loops require at least one musical voice with positive duration. Effects run on
  their own timeline and do not restart when the music jumps.
- WAV rendering defaults to one pass for an endless loop. The CLI option
  `--loops N` overrides the pass count for WAV rendering only. It requires a
  loop declaration and accepts 1–255 total passes.

In this example the first bar plays once. Both voices play the second bar
three times, then finish on the third bar.

```sidscore
TEMPO 120
TIME 4/4
LOOP FROM 2 TO 2 TIMES 3
INSTR lead WAVE=PULSE ADSR=0,4,10,4 PW=$0800
INSTR bass WAVE=TRI ADSR=0,3,9,3
VOICE 1 lead: O4 C1 D4 E4 G4 E4 C1
VOICE 2 bass: O2 C1 G2 G2 C1
```

## 4. Wavetable Format

Wavetables define short, per-frame parameter sequences for an instrument.
They are an optional extension in v0.1; parsers/players MAY ignore them
with a warning.

### 4.1 Syntax

```
TABLE <type> <name> {
  <step>
  ...
}
```

- `<type>` MUST be one of: `wave`, `pw`, `gate`, `pitch`, `filter`
- `<name>` MUST be a valid identifier: `[A-Za-z_][A-Za-z0-9_]*`
- Table names MUST be unique

### 4.2 Steps

```
<value> @N
<value> HOLD
<control> @N
<control> HOLD
LOOP
```

- `N` MUST be an integer >= 1
- `@N` durations are measured in player frames (PAL/NTSC; see Timing Model)
- `HOLD` (or `@HOLD`) holds the value until the note ends
- `LOOP` restarts the table from the first step; if omitted, the final value is
  held until the note ends
- `<control>` is only valid for `TABLE wave` (see Wave Table Controls below)

### 4.3 Values by type

- `wave`: sets the SID waveform bits for the voice on each step.
  Values: `PULSE`, `SAW`, `TRI`, `NOISE` (combinations with `+` allowed).
  **Legacy form:** a step may be just the waveform value (e.g., `SAW @2`).
  **Control form:** a step may include multiple control fields (see below).
- `pw`: sets the SID pulse width on each step (useful for PWM animation).
  Values: decimal `0–4095` or `$`-prefixed hex `$0000`–`$0FFF` (12-bit SID pulse width).
  If the active waveform is not `PULSE`, the value MAY be ignored with a warning.
- `gate`: toggles the gate bit on each step, creating hard retriggers or stutters.
  Values: `ON` or `OFF`.
  `OFF` enters release; `ON` restarts the envelope (implementation-defined).
- `pitch`: applies a semitone offset to the note for each step (vibrato/glide).
  Values: signed integers like `-12`, `-1`, `0`, `+1`, `+7`.
  Offsets are applied to the note's base pitch before SID quantization.
  For `NOISE` events, offsets are ignored (or MAY map to noise frequency).
- `filter`: sets the SID filter cutoff per step.
  Values: integer `0–2047` (decimal, or `$`-prefixed hex).
  Lower values are darker/more muffled, higher values are brighter.

#### 4.3.1 Wave Table Controls (SidTracker-style)

Wave steps may include multiple control fields. Any field omitted means **no change** for that parameter.

```
WAVE=<wave> [NOTE=<abs|rel|OFF>] [GATE=ON|OFF] [RING=ON|OFF] [SYNC=ON|OFF] [RESET]
```

**NOTE mode**

- **Fixed note**: `NOTE=C4` (absolute pitch). Digits are an **octave** in this context.
- **Relative note**: `NOTE=+7` or `NOTE=-5` (semitone offset relative to the current note base).
- **No change**: omit `NOTE` or use `NOTE=OFF`.

**GATE**

- `GATE=ON` keeps or reasserts the envelope (if gate was off).
- `GATE=OFF` forces release.

**RING**

- Enables ring modulation for the voice at that step.
- On real SID, triangle waveform is implicitly required for audible ring-mod output.
- Uses the fixed SID modulator pairing: V1 is modulated by V3, V2 by V1, V3 by V2.

**SYNC**

- Enables hard sync at that step.
- Syncs the oscillator to its fixed SID partner (same pairing as above).

**RESET**

- Forces oscillator reset at that step (phase reset).

### 4.4 Attachment to instruments

Wavetables are attached via optional instrument parameters:
`WAVESEQ=<name>`, `PWSEQ=<name>`, `GATESEQ=<name>`, `PITCHSEQ=<name>`, `FILTERSEQ=<name>`.
Fine vibrato can also be attached directly with `VIBRATO=delay,rate,amp,inc`.

Rules:

- Tables reset at each new NOTE/NOISE event
- While a table is active, it drives the corresponding SID parameter
- Base `WAVE`/`PW` values act as defaults when no table is attached
- `PITCHSEQ` offsets the event's pitch; `0` means no change
- `VIBRATO` applies pitch-relative fine modulation and can run alongside `PITCHSEQ`
- A note end always forces gate OFF (tables do not extend note length)

Example:

```
TABLE wave LeadWave {
  NOISE @1
  SAW   @1
  PULSE HOLD
}
TABLE wave LeadCtrl {
  WAVE=SAW NOTE=C4 GATE=ON @2
  NOTE=+7 RING=ON SYNC=ON @2
  NOTE=OFF GATE=OFF @1
  RESET @1
  LOOP
}
TABLE pw LeadPWM {
  $0600 @2
  $0800 @2
  $0A00 @2
  $0800 @2
  LOOP
}
TABLE pitch LeadVib {
  0   @1
  +1  @1
  0   @1
  -1  @1
  LOOP
}

INSTR lead WAVE=PULSE ADSR=8,2,10,4 WAVESEQ=LeadWave PWSEQ=LeadPWM PITCHSEQ=LeadVib
```

## 5. Instrument Definitions

### 5.1 Syntax

```
INSTR <name> WAVE=<wave> ADSR=a,d,s,r [PW=<int|$hex>]
	[HIPULSE=<int|$hex>] 	[LOWPULSE=<int|$hex>]
	[SYNC=ON|OFF] [RING=ON|OFF]
	[FILTER=OFF|LP|BP|HP|LP+BP|LP+HP|BP+HP|LP+BP+HP] [CUTOFF=<int>] [RES=<int>]
	[GATE=RETRIGGER|LEGATO] [GATEMIN=<int>] [WAVESEQ=<name>][PWSEQ=<name>]
	[GATESEQ=<name>] [PITCHSEQ=<name>] [FILTERSEQ=<name>] [VIBRATO=delay,rate,amp,inc]
```

- `<name>` MUST be a valid identifier: `[A-Za-z_][A-Za-z0-9_]*`
- Instrument names MUST be unique
- `VIBRATO` values are decimal bytes `0..255`: delay in player frames, rate as 8-bit LFO phase step,
  amp as depth, and inc as per-frame depth ramp-in (`0` means full depth immediately).

**Import form (reuse an existing definition):**

```
INSTR <name> "path/to/instrument.sidscore"
```

Rules:

- The quoted string is a path to another SIDScore file.
- Relative paths are resolved from the importing file’s directory.
- The imported file MUST define an instrument with the same `<name>`.
- Only `INSTR` and `TABLE` statements from the imported file are processed; other statements are ignored.
- Duplicate instrument names (across inline or imported definitions) are compile errors.
- Import cycles MUST be detected and treated as compile errors.

Example:

```
INSTR harpsichord "harpsichord.sidscore"
```

### 5.2 Parameters

#### WAVE

Allowed values:
- `PULSE`
- `SAW`
- `TRI`
- `NOISE`

Multiple waveforms MAY be combined using `+` (e.g., `WAVE=SAW+PULSE`).

![SAW: rising sawtooth waveform](docs/saw.svg)
_SAW_

![TRI: triangle waveform](docs/tri.svg)
_TRI_

![PULSE: pulse waveform with the high time marked as PW](docs/pulse.svg)
_PULSE_

![NOISE: illustrative irregular waveform](docs/noise.svg)
_NOISE_


**What combinations sound like (rule of thumb):**

- `SAW+PULSE`: brighter and more "buzzy" than either alone.
- `TRI+PULSE`: hollow with a gentle edge; good for soft leads.
- `TRI+SAW`: smoother than saw but with extra presence.
- `NOISE+PULSE/SAW/TRI`: noisy, percussive, or gritty textures.

Note: On real SID hardware, combined waveforms are **not** simple sums. The
resulting spectrum is non‑linear and chip‑dependent. In this DSL’s reference
runtime, combinations are approximated by mixing the digital waveforms.

Example:

```
INSTR lead WAVE=SAW ADSR=6,4,10,4
```

Example (combined):

```
INSTR lead WAVE=SAW+PULSE ADSR=6,4,10,4 PW=$0800
```

#### ADSR

- Four decimal integers (0–15): Attack, Decay, Sustain, Release
- MUST map directly to SID ADSR nibbles

ADSR timing reference for Attack, Decay, and Release nibble values:

| Value | Attack Rate (time/cycle) | Decay/Release Rate (time/cycle) |
|---|---|---|
| 0 | 2 ms | 6 ms |
| 1 | 8 ms | 24 ms |
| 2 | 16 ms | 48 ms |
| 3 | 24 ms | 72 ms |
| 4 | 38 ms | 114 ms |
| 5 | 56 ms | 168 ms |
| 6 | 68 ms | 204 ms |
| 7 | 80 ms | 240 ms |
| 8 | 100 ms | 300 ms |
| 9 | 250 ms | 750 ms |
| 10 | 500 ms | 1.5 s |
| 11 | 800 ms | 2.4 s |
| 12 | 1 s | 3 s |
| 13 | 3 s | 9 s |
| 14 | 5 s | 15 s |
| 15 | 8 s | 24 s |

ADSR tells us how fast the sound starts, how it falls, how loud it holds, and how it fades when released.

Example:

```
INSTR lead WAVE=TRI ADSR=8,2,10,4
```

#### GATE (default articulation)

- OPTIONAL, default `RETRIGGER`
- Defines how NOTE/NOISE events control the SID GATE bit when not in `(leg)` scope and not tied (`&`).

Values:

- `RETRIGGER`: Each new NOTE asserts a new attack by toggling GATE (OFF→ON) before sounding the note.
- `LEGATO`: Each new NOTE changes pitch without toggling GATE if the voice is already active.

Notes:

- Rests always force GATE OFF.
- Ties (`&`) always force legato between the tied notes, regardless of this setting.
- `(leg)` scope always forces legato across notes until `(end)` or a rest.
- This setting only affects **articulation** (whether the envelope is retriggered). It does **not** change note length.
- If a `GATESEQ` is attached, it can still toggle the GATE bit while the note is active; `GATE` only sets the
  default behavior when the note starts.

#### GATEMIN (minimum gate-on time)

- OPTIONAL, default `0`
- Integer number of player frames that GATE must remain ON once asserted.
- Intended to avoid clicks on very short notes; not part of musical time.
- When `GATEMIN` > 0, very short notes may sound slightly longer, because the gate cannot turn off until the
  minimum time has elapsed.
- `GATEMIN` applies even in `LEGATO` mode when the gate is asserted.

#### PW (Pulse Width)

- OPTIONAL
- Value `0–4095` (decimal) or `$`-prefixed hex (`$000`–`$FFF`) (12-bit)
- Meaningful only for `PULSE`
- Using PW with other waveforms SHOULD emit a warning

What the number represents:

- `PW` sets the pulse waveform duty cycle (how much of each period is high vs low).
- Approximate duty-cycle ratio is `PW / 4096`.
- Lower values are narrow/thin; higher values are wide/hollow.
- Typical reference point: `PW=$0800` is about 50% duty (square-like).
- Example: `PW=$0600` is about 37.5% duty.

Example:

```
INSTR lead WAVE=PULSE ADSR=8,2,10,4 PW=$0800
```

#### HIPULSE / LOWPULSE (SID register bytes)

- OPTIONAL alternatives to `PW`, for direct control of SID pulse-width registers.
- `LOWPULSE` maps to the low byte register (`$D402/$D409/$D410`, per voice) and accepts `0..255` (`$00..$FF`).
- `HIPULSE` maps to the high nibble register (`$D403/$D40A/$D411`, per voice) and accepts `0..15` (`$0..$F`).
- Combined pulse width is `(HIPULSE << 8) | LOWPULSE`.
- If `PW` and `HIPULSE`/`LOWPULSE` are both present, byte fields override their corresponding parts of `PW`.

Example:

```
INSTR lead WAVE=PULSE ADSR=8,2,10,4 HIPULSE=$06 LOWPULSE=$00
```

#### PWM Sweep (PWMIN / PWMAX / PWSWEEP)

- OPTIONAL pulse width modulation parameters
- `PWMIN` / `PWMAX`: bounds `0–4095` (decimal) or `$`-prefixed hex (`$0000–$0FFF`)
- `PWSWEEP`: signed decimal delta applied each player frame
- Values are clamped at the min/max edges (no bounce)
- Ignored if waveform does not include `PULSE` (should warn)

Example:

```
INSTR pad WAVE=PULSE ADSR=6,4,10,4 PW=$0800 PWMIN=$0400 PWMAX=$0C00 PWSWEEP=+8
```

#### FILTER (routing + mode)

- OPTIONAL, default `OFF`
- Sets the SID filter mode for this instrument and routes the voice through the filter.
- Values: `LP`, `BP`, `HP`, or combinations with `+` (e.g., `LP+HP` for notch), or `OFF`.

Notes:
- The SID filter is **global** hardware. If multiple voices use different filter settings, the last update wins.
- The reference runtime applies a single global filter to all routed voices; the exported SID player mirrors this behavior.

Example:

```
INSTR lead WAVE=SAW ADSR=6,4,10,4 FILTER=LP
```

#### CUTOFF

- OPTIONAL, default `0`
- Integer `0–2047` (decimal; `$`-prefixed hex also allowed)
- Only meaningful when `FILTER` is not `OFF`

#### RES

- OPTIONAL, default `0`
- Integer `0–15` (SID resonance nibble)
- Only meaningful when `FILTER` is not `OFF`

#### FILTERSEQ

- OPTIONAL reference to a `TABLE filter` (see Wavetable Format)
- While active, the table overrides the current cutoff value
- Resets at each NOTE/NOISE event, like other `*SEQ` tables

### 5.3 Recommended Instrument Layout (Readable Style)

Whitespace is insignificant, so you can split an `INSTR` statement across multiple lines.
The following layout makes it easier to copy settings from trackers like SidTracker64 by
grouping related parameters.

```
; --- Waveform ---
TABLE wave LeadWave {
  WAVE=SAW   @2
  WAVE=PULSE @2
  WAVE=TRI   HOLD
}

; --- Volume Envelope ---
; ADSR=6,4,10,4

; --- Vibrato (Pitch modulation) ---
TABLE pitch LeadVib {
  0   @3
  +1  @1
  0   @3
  -1  @1
  LOOP
}

; --- Pulse Modulation (PWM) ---
TABLE pw LeadPWM {
  $0600 @2
  $0800 @2
  $0A00 @2
  $0800 @2
  LOOP
}

; --- Filter Modulation ---
TABLE filter LeadCut {
  $0400 @2
  $0600 @2
  $0700 @2
  $0600 @2
  LOOP
}

; --- Instrument ---
INSTR lead
  ; Waveform
  WAVE=SAW+PULSE
  WAVESEQ=LeadWave

  ; Volume Envelope
  ADSR=6,4,10,4

  ; Vibrato
  PITCHSEQ=LeadVib

  ; Pulse Modulation
  PWSEQ=LeadPWM

  ; Filter Modulation
  FILTER=LP
  CUTOFF=600
  RES=8
  FILTERSEQ=LeadCut

  ; Articulation
  GATE=RETRIGGER
  GATEMIN=1
```

Notes:

- **Waveform** settings map to `WAVE`, `WAVESEQ`.
- **Volume Envelope** maps to `ADSR`.
- **Vibrato** maps to `VIBRATO=delay,rate,amp,inc`; use `PITCHSEQ` for coarse semitone offsets.
- **Pulse Modulation** maps to `PW`, `PWMIN`, `PWMAX`, `PWSWEEP`, or `PWSEQ`.
- **Articulation** maps to `GATE`, `GATEMIN`, `GATESEQ`.
- **Filter Modulation** maps to `FILTER`, `CUTOFF`, `RES`, `FILTERSEQ`.

### 5.4 SidTracker64 Copying Guide (Informative)

If you are transcribing a SidTracker64 instrument, this mapping is a practical starting point:

- **Waveform / Wavetable** → `WAVE` + optional `WAVESEQ`
- **Volume Envelope** → `ADSR` (SIDScore has one ADSR per instrument)
- **Vibrato** → `VIBRATO=delay,rate,amp,inc` for fine pitch modulation
- **PWM sweep / PWM table** → `PWSWEEP` or `PWSEQ` (plus `PWMIN`/`PWMAX`)
- **Hard sync / Ring mod** → `SYNC=ON`, `RING=ON`
- **Hard restart** → not available (SIDScore does not expose oscillator reset)
- **Filter (cutoff/mode/resonance)** → `FILTER`, `CUTOFF`, `RES`, `FILTERSEQ`

Tip: Start with the readable layout in §5.3 and fill in each section. Anything not supported should be
commented out until a future version adds it.

#### WAVESEQ / PWSEQ / GATESEQ / PITCHSEQ / FILTERSEQ / VIBRATO

- OPTIONAL references to wavetable names (see Wavetable Format)
- `WAVESEQ` overrides the waveform while active, and may also apply NOTE/GATE/RING/SYNC/RESET controls per step
- `GATESEQ` toggles gate ON/OFF during a note; note end still forces gate OFF
- `PITCHSEQ` applies per-step semitone offsets to the event pitch
- `FILTERSEQ` overrides the cutoff while active (only if `FILTER` is enabled)
- `VIBRATO=delay,rate,amp,inc` applies fine pitch modulation generated from the instrument settings

Notes (current reference runtime):
- `GATESEQ` ON after OFF retriggers the envelope attack
- `GATESEQ` OFF enters release while the note continues


##### Wave type tables - WAVESEQ

- Per‑note wavetable override: On each NOTE (and NOISE) event, the wave table resets to step 0. While the note is active, the table drives the waveform bits in the SID control register.
- Frame‑based timing: Each step duration is in player frames (PAL/NTSC). HOLD (or duration 0) holds the current waveform until the note ends. LOOP repeats from the first step.
- Overrides WAVE: The instrument’s base WAVE= is the default. If WAVESEQ= is attached, it replaces the active waveform bits while the note plays.
- Gate/sync/ring preserved: Only the waveform bits change. Gate, sync, and ring‑mod bits stay as defined by the current event/instrument.

  Example:

```
  TABLE wave LeadWave {
    SAW   @2
    PULSE @2
    TRI   @2
    PULSE @2
    LOOP
  }
  INSTR lead WAVE=PULSE ADSR=8,2,10,4 WAVESEQ=LeadWave
```

So the note plays with SAW for 2 frames, then PULSE for 2, TRI for 2, then back to PULSE for 2, repeating until the note ends.

Notes:

- Combined waveforms like SAW+PULSE are allowed; realtime uses a digital mix approximation, SID output uses the raw bit combination.
- WAVESEQ doesn’t affect pitch or gate timing; it’s purely the waveform bits.

##### Pulse width tables - PWSEQ

PWSEQ drives the pulse width over time while a note is playing.

  - Per‑note reset: The PW table resets to step 0 at the start of each NOTE (and NOISE) event.
  - Frame‑based timing: Step durations are in player frames (PAL/NTSC).
    HOLD (or duration 0) holds the current PW until the note ends.
    LOOP repeats from the first step.
  - Overrides base PW/PWM: While the PW table is active, it replaces the pulse width. The base PW=,
    PWMIN/PWMAX, and PWSWEEP are ignored during table playback.
  - Clamped to 12‑bit: Values are clamped to `0..4095` (`$0000..$0FFF`).

  Example:

```
  TABLE pw PulseWobble {
    $0600 @2
    $0800 @2
    $0A00 @2
    $0800 @2
    LOOP
  }

  INSTR lead WAVE=PULSE ADSR=8,2,10,4 PW=$0800 PWSEQ=PulseWobble
```

This will cycle the pulse width through those values for as long as the note sustains, producing PWM
  movement.

##### Fine vibrato - VIBRATO

`VIBRATO=delay,rate,amp,inc` applies fine pitch modulation to each melodic note.

- `delay`: player frames before vibrato starts.
- `rate`: 8-bit LFO phase step per player frame; higher values produce faster vibrato.
- `amp`: depth, scaled by the runtime to a maximum of roughly two semitones.
- `inc`: depth ramp-in per player frame after the delay; `0` starts at full depth.

During assembly/PRG/SID export, SIDScore generates signed fractional frequency changes.
The player scales them to the current note after applying `PITCHSEQ`, keeping the vibrato
depth consistent across octaves within SID frequency limits. Instruments with the same
rate, amplitude and increment share a table even when their delays differ.

#### SYNC

- OPTIONAL, default `OFF`
- When `ON`, this voice's oscillator is hard‑synced to its modulator voice
- Modulator mapping (SID convention):
  - VOICE 1 syncs to VOICE 3
  - VOICE 2 syncs to VOICE 1
  - VOICE 3 syncs to VOICE 2

Plain-language: each time the modulator voice crosses a phase threshold, this voice restarts its waveform.

Example:

```
INSTR syncLead WAVE=SAW SYNC=ON ADSR=6,2,10,4
```

#### RING

- OPTIONAL, default `OFF`
- When `ON`, this voice's triangle wave is ring‑modulated by the modulator voice
- Modulator mapping is the same as SYNC

Plain-language: the triangle wave is flipped by the other voice's phase, creating a metallic tone.

Example:

```
INSTR ringLead WAVE=TRI RING=ON ADSR=4,3,10,4
```


## 6. Voice Model (SID Mapping)

- There are up to **three voices** (VOICE 1–3)
- Each defined voice maps **1:1** to a SID voice
- Omitted voices are silent
- Effects may target a fixed voice or `VOICE ANY`
- A `VOICE` body and an `EFFECT` targeting the same SID voice share one physical SID register timeline.

```
VOICE <1|2|3> <instrument> :
```

Rules:
- Voice index MUST be 1, 2, or 3
- `<instrument>` MUST reference a defined INSTR
- The header sets the initial instrument. Use `<name>` or `INSTR=<name>` to change it in the voice body.
- `EFFECT` definitions do not define persistent voices; they define short-lived SID parameter timelines

## 7. Voice Body Syntax

A voice body is a **linear sequence of tokens** evaluated left-to-right.

### 7.1 Voice-Local State

#### Instrument Selection

```
<name>
INSTR=<name>
```

- Both forms MUST match a defined `INSTR` by exact, case-sensitive name, including
  imported instruments and declarations later in the file. Unknown names are errors.
- Only identifiers in voice bodies allow this shorthand. Notes, rests, hits and
  other reserved tokens retain their existing meanings.
- Selection is voice-local and consumes no musical time. It applies to the next note, rest, or hit
  and persists until another selection; octave, length, swing, and tempo are preserved.
- Changes are allowed inside repeats and legato scopes. Selection persists after a scope closes,
  and repeats evaluate changes on each iteration. State changes remain forbidden inside tuplets.
- A different instrument loads its complete settings, including ADSR, pulse width/sweep,
  waveform, sync/ring, filter, vibrato, and attached tables. Its next sounding event retriggers,
  even in legato; tables restart with the new note. Selecting the same instrument is a no-op.
- A tie MUST NOT span a change to a different instrument. `X` is legal only when the active
  instrument includes `NOISE`.
- Realtime/WAV playback and ASM/PRG/SID/module exports support the same selections.
- The SID filter remains global: routing follows the active instruments, and the last filter update wins.

Example:

```
INSTR lead WAVE=PULSE ADSR=0,4,10,4 PW=$0800
INSTR bass WAVE=SAW ADSR=2,3,8,5
VOICE 1 lead: O4 L8 C E G bass O2 C G INSTR=lead O4 E C
```

#### Octave

```
O<n>     ; set octave
>        ; octave +1
<        ; octave -1
```

- Valid octave range: implementation-defined (RECOMMENDED 0–7)
- Values outside range MAY be clamped with warning

Plain-language: `O4` means "middle" pitch range; `>` goes higher, `<` goes lower.

Example:

```
O4 C D E  > C  < B A G
```

#### Default Note Length

```
L<n>
```

Allowed values:
- 1, 2, 4, 8, 16, 32, 64

The default length applies until changed.

Example:

```
L8  C D E F  L4  G A
```

### 7.2 Notes and Rests

#### Notes

```
C D E F G A B
```

- Optional accidental: `#` or `b`
- Optional explicit length: `C4`, `D8`
- Optional dotted suffix: `.`

If no length is given, the current `L` applies.

Plain-language: `C` is a note, `C8` is a shorter C, `C8.` is a dotted (longer) C.

Example:
```
C8. R16  D  E4
```

#### Rests

```
R
R4
R8.
```

Semantics identical to notes, but silence.

## 8. Tie and Legato

### 8.1 Tie (`&`)

```
G & G
```

Semantics:
- Joins two consecutive notes into a **single gate**
- Gate is not retriggered
- Durations are summed

**Plain‑language**: it turns two identical notes into one longer note, so the sound does not restart.

Example:

```
G & G
```

Rules (v0.1):
- `&` MUST appear between two notes
- Both notes MUST have identical pitch
- `D & C` is a **compile error**

### 8.2 Legato Scope

```
(leg)
  A B >C D
(end)
```

Semantics:
- Gate is triggered on first note
- Gate remains held across all following notes
- Pitch may change freely
- Rests inside `(leg)` terminate the gate

**Plain‑language**: play a smooth phrase where each new note changes pitch but the sound stays “connected.”

Example:

```
(leg) C D E F (end)
```

Rules:
- Nested `(leg)` scopes are NOT allowed
- `(leg)` MUST be closed by `(end)`

## 9. Tuplets (Trioles)

### 9.1 Syntax

```
T{ E F G }
```

### 9.2 Semantics

- Represents **3 events in the time of 2**
- Based on the **current default length `L`**
- Example:
  - If `L8`, then `T{...}` occupies the time of **two 8th notes**

**Plain‑language**: squeeze three notes into the time where you would normally fit two.

Example:

```
L8  T{ C D E }
```

Rules (v0.1):
- `T{}` MUST contain exactly **three logical note/rest events**
- Ties inside a triol are allowed and count as one event
- Nested `T{}` scopes are NOT allowed
- Swing does NOT apply inside `T{}`

## 10. Swing

### 10.1 Syntax

```
SWING <percent>
SWING OFF
```

- `<percent>` is an integer (recommended range 50–75)
- 50 = straight timing

### 10.2 Semantics

- Swing applies to **pairs of notes at the current rhythmic level**
- Intended primarily for 8th notes (`L8`)
- Affects duration ratio of first/second note in a pair

**Plain‑language**: instead of two evenly spaced notes, the first is longer and the second is shorter (a “long‑short” feel).

Example:

```
SWING 60
L8 C D E F
```

Rules:
- Swing is **voice-local**
- Top-level SWING sets default for all voices
- Swing is ignored inside `T{}`

## 11. Repetition

### 11.1 Syntax

```
( ... )xN
```

- `N` MUST be an integer ≥ 1
- Repetition applies to the enclosed token sequence

Rules:
- Nested repeats are allowed
- Repeat scopes MUST close within the same VOICE
- `x1` is legal and repeats the body once

The resolver expands `( ... )xN` within a single voice before playback. To
repeat a shared section while storing the music once in the C64 player, use
a [tune loop](#39-tune-loops). A bare `LOOP` inside a `TABLE` repeats only
that table's steps.

### Named patterns

```sidscore
PATTERN echo { C8 R8 }
PATTERN answer { @echo D4 }
VOICE 1 lead: O4 (@answer)x2 O5 @echo
```

- A declaration takes the form `PATTERN <id> { <voice items> }`. Its body
  must be nonempty. It consumes no time and has no effect until called.
- A top-level declaration belongs to the default tune only. Each inline
  `TUNE` has a separate namespace shared by its voices. Names are case-sensitive
  and must be unique within their tune. A pattern and an instrument may share
  a name. `@echo` calls a pattern, while bare `echo` selects an instrument.
- References may precede declarations and may appear inside other patterns.
  Undefined references and direct or indirect recursion are errors, even in
  unused declarations. Nesting is limited to 64 calls. Each pattern and each
  voice using patterns is limited to 1,000,000 expanded voice items, counting
  scopes, calls and repeated bodies.
- Expansion is equivalent to writing the body inline. It inherits the current
  voice state and preserves changes on return. Usual rules for ties, tuplets,
  legato, instrument selection and tune-wide tempo changes apply. Use
  `(@echo)x4` to repeat a call four times.
- Expansion takes place before playback and export. It does not reduce the
  size of the generated C64 event stream.

## 12. Noise Voice and Drum Tokens

### 12.1 `X` Token

```
X
X8
X8.
```

Semantics:
- Triggers a noise hit
- Duration follows same rules as notes

Rules:
- `X` is only legal if the instrument waveform includes `NOISE`
- Using `X` while the active instrument does not include `NOISE` is a compile error

Example:

```
INSTR drum WAVE=NOISE ADSR=0,9,3,0
VOICE 3 drum: X8  R8  X8
```

### 12.2 Notes in NOISE Voice

- Notes (`C D E ...`) in a NOISE voice:
  - SHOULD emit a warning
  - Pitch MAY be ignored or mapped to noise frequency (implementation-defined)

## 13. Effect Definitions

Effects define short, frame-based SID parameter timelines intended for sound effects.
They are not musical phrases and do not use voice body note syntax.

An `EFFECT` may be declared at top level or inside a `TUNE` block.

### 13.1 Syntax

Example:

```
EFFECT  {
  VOICE <1|2|3|ANY>
  LENGTH  TICKS
  [PRIORITY ]
  [RETRIGGER RESTART|IGNORE|STEAL]
  <effect-step>
  ...
}
```

- <name> MUST be a valid identifier: `[A-Za-z_][A-Za-z0-9_]*`
- Effect names MUST be unique within the file.
- VOICE declares the preferred SID voice.
- VOICE ANY means the runtime may assign any available SID voice.
  Live playback and callable C64 modules first look for a voice absent from
  the selected tune’s music, then a music voice without an active effect.
  Each search tries voices 3, 2, 1. If every voice has an effect, the usual
  priority and STEAL rules apply. Numbered targets remain fixed.
- LENGTH is measured in player frames/ticks.
- PRIORITY is OPTIONAL, valid range 0–255, default 0.
- RETRIGGER is OPTIONAL, default RESTART.

### 13.2 Effect Steps

Effect steps are evaluated in timeline order.

```
<assignment>
<assignment> @N
<sweep>
AT N {
  <assignment>
  ...
}
FRAME N {
  <assignment>
  ...
}
```

- N MUST be an integer >= 0.
- @N on an assignment means the assignment occurs at tick N.
- AT N groups several assignments at the same tick.
- FRAME N is an alias for AT N.
- Assignments without @N, AT, or FRAME occur at tick 0.
- If multiple assignments write the same parameter at the same tick, the last assignment wins.

Example:

```
EFFECT Blip {
  VOICE ANY
  LENGTH 6 TICKS

  WAVE=TRI
  ADSR=0,0,15,0
  GATE=ON
  PITCH=C6

  PITCH=G6 @2
  GATE=OFF @4
}
```

### 13.3 Assignments

Allowed assignment parameters:

```
WAVE=<wave>
GATE=ON|OFF
SYNC=ON|OFF
RING=ON|OFF
RESET

PITCH=<note>
FREQ=<int|$hex>
PW=<int|$hex>
HIPULSE=<int|$hex>
LOWPULSE=<int|$hex>

ADSR=a,d,s,r
ATTACK=<int>
DECAY=<int>
SUSTAIN=<int>
RELEASE=<int>

FILTER=OFF|LP|BP|HP|LP+BP|LP+HP|BP+HP|LP+BP+HP
FILTERROUTE=<int|$hex>
CUTOFF=<int|$hex>
RES=<int>
VOLUME=<int>
```

Rules:

- WAVE uses the same values as instruments: PULSE, SAW, TRI, NOISE, or combinations with +.
- PITCH and FREQ are mutually exclusive at the same tick for the same voice.
- PITCH uses the same note spelling as normal voice bodies.
- FREQ writes a raw SID frequency value.
- PW, HIPULSE, and LOWPULSE follow the same rules as instrument pulse-width parameters.
- Each effect starts with ADSR values of `0,0,15,0`. ADSR writes all four envelope nibbles.
- ATTACK, DECAY, SUSTAIN, and RELEASE override individual ADSR nibbles.
- FILTER sets the global SID filter mode bits.
- FILTERROUTE writes the raw SID `$D417` low nibble. Bits 0, 1, and 2 route voices 1, 2, and 3 through
  the filter; bit 3 routes the external input. Values are `0..15` or `$0..$F`.
- CUTOFF and RES affect the global SID filter cutoff and resonance.
- VOLUME affects the global SID volume register.
- RESET resets the oscillator once at that tick. The runtime pulses TEST and clears it in the same tick, preserving the waveform and gate.

Example:

```
EFFECT NoiseZap {
  VOICE 3
  LENGTH 8 TICKS

  WAVE=NOISE
  ADSR=0,4,8,2
  GATE=ON
  FREQ=$4000

  FREQ=$3000 @1
  FREQ=$2000 @2
  GATE=OFF @6
}
```

### 13.4 Sweeps

Sweeps interpolate a parameter over time.

```
<parameter> <from> TO <to> @<duration> [LINEAR|EXP|LOG|STEP]
```

Allowed sweep parameters:

- PITCH
- FREQ
- PW
- CUTOFF
- VOLUME

Rules:

- Duration is measured in player frames/ticks.
- If no curve is specified, LINEAR is implied.
- STEP means discrete integer stepping.
- PITCH sweeps are semitone-based unless the implementation supports finer pitch resolution.
- FREQ, PW, CUTOFF, and VOLUME sweeps operate on numeric values.
- Sweep output is clamped to the valid range of the target parameter.

Example:

```
EFFECT Laser {
  VOICE ANY
  LENGTH 24 TICKS
  PRIORITY 80

  WAVE=PULSE
  ADSR=0,2,8,3
  GATE=ON
  PITCH=C7
  PW=$0800

  PITCH C7 TO C3 @24 EXP
  PW $0800 TO $0100 @24 LINEAR

  GATE=OFF @22
}
```

### 13.5 Effect Semantics

- An EFFECT is a timeline of SID parameter changes.
- Effects start at frame/tick 0 of the resolved tune that contains them.
- Effects do not consume musical time and are not ordered before or after `VOICE` bodies.
- Multiple effects in the same resolved tune are scheduled concurrently. If they target different SID voices,
  they can sound at the same time. If more than one effect targets the same SID voice at the same frame,
  normal runtime voice-allocation and retrigger/priority rules decide which effect owns that voice.
- An effect and a `VOICE` body on the same SID voice are not mixed as separate oscillators. They share the
  same physical voice timeline; while the effect owns that voice, its SID parameter timeline is the audible
  state for that voice.
- Effects do not use L, O, notes, rests, ties, legato, tuplets, or swing.
- Effects are compiled independently from VOICE body syntax.
- If an effect ends without GATE=OFF, the compiler SHOULD warn.
- At LENGTH, the effect is considered complete even if the final gate state is ON. When an effect completes,
  its owned SID state is released and reset before the voice returns to the underlying VOICE timeline or to silence.
- Starting or restarting a tune always begins from a silent SID state. Previous gate, waveform, frequency, pulse,
  sync/ring, and filter-route state MUST NOT carry over from an earlier play of the same tune or another tune.

### 13.6 Retrigger Semantics

```
RETRIGGER RESTART
RETRIGGER IGNORE
RETRIGGER STEAL
```
- RESTART: triggering the same effect again restarts it from tick 0.
- IGNORE: triggering is ignored while the same effect is already active.
- STEAL: triggering may replace another active lower-priority effect.

Voice allocation and preemption are runtime concerns, but the source language provides enough information for deterministic implementations.

### 13.7 SID Register-Trace Conversion Limits

`EFFECT` timelines can represent many frame-by-frame SID register traces by writing raw `FREQ`, `PW`, `ADSR`,
`WAVE`, `GATE`, `FILTER`, `FILTERROUTE`, `CUTOFF`, `RES`, and `VOLUME` values. This is sufficient for audible SRAP-style
replay of many converted SID subtunes and sound effects, but it is not a compact music notation.

Known limits for register-accurate conversion:

- Normal `VOICE` notation is insufficient for SID player code that changes frequency, waveform, pulse width,
  filter cutoff, or gate state every video frame.
- Long raw traces may require very large `EFFECT` blocks because effect timelines do not currently have loops,
  repeated segments, or reusable frame tables.
- For register-trace conversions, use `FILTERROUTE` whenever the source SID writes the `$D417` low bits
  independently of filter mode. Normal `VOICE` instrument filtering remains compact notation and still implies
  routing from the instrument voice.
- Export backends MUST explicitly support `EFFECT` timelines. A backend that only exports `VOICE` event data
  will not faithfully export converted effect-only subtunes.

## 14. Timing Model (Compiler / Player Contract)

- Musical durations are expressed in note values
- Compiler MUST convert durations into an internal tick unit
- RECOMMENDED internal resolution: **1/192 whole note**
- Swing and dotted notes MUST be resolved at compile time
- Player MAY operate at fixed frame rate (PAL 50 Hz / NTSC 60 Hz)

## 15. Errors and Diagnostics

### Compile Errors (MUST fail)

- Undefined instrument reference
- Undefined wavetable reference (if wavetables are supported)
- Undefined effect reference
- Duplicate effect name
- Missing instrument import file
- Imported file does not define the requested instrument name
- Import cycles
- Invalid voice index
- Invalid effect voice
- Invalid effect length
- Invalid effect parameter
- Invalid sweep parameter
- Invalid sweep range
- Unbalanced scopes: `(leg)/(end)`, `T{}`, `( )xN`, `{ }`
- Illegal tie usage
- Illegal token for voice type
- Invalid triol structure

### Warnings (SHOULD emit)

- Pulse width on non-PULSE waveform
- Notes in NOISE voice
- Out-of-range octave or parameters
- Effect ends without `GATE=OFF`
- Effect writes global filter or volume while a tune also uses filter or volume automation


## 16. Design Principle

**What you write must be something the SID can actually do.**
No implicit magic, no hidden voices, no invisible retriggers.

## 17. Glossary

### 17.1 Quick Musical Glossary

- **Beat**: the steady “pulse” you tap your foot to.
- **Tempo (BPM)**: how fast the beat is (beats per minute).
- **Note length**: how long a note lasts (e.g., quarter note, eighth note).
- **Octave**: the same note name higher or lower in pitch (C4 is middle C).
- **Dotted note**: adds half of the note's length (e.g., an 8th dot = 8th + 16th).
- **Rest**: silence for a specific length (same lengths as notes).
- **Tie (`&`)**: connect two identical notes so they sound as one longer note.
- **Legato**: notes flow into each other without re‑starting the sound each time.
- **Swing**: pairs of notes are played “long‑short” instead of perfectly even.
- **Tuplet / Triol (`T{ ... }`)**: fit three notes into the time usually used by two.

### 17.2 Quick SID Glossary

- **SID**: the C64 sound chip. It has 3 hardware voices and simple waveforms.
- **Voice**: one independent sound channel on the SID (three total).
- **Waveform**: the basic shape of the sound (PULSE, SAW, TRI, NOISE).
- **Pulse width (PW)**: the shape of a pulse wave; changes its tone.
- **ADSR**: how a sound evolves over time: Attack (rise), Decay (fall), Sustain (hold), Release (fade).
- **Gate**: whether the sound is currently "on" (note sounding) or "off".
- **Noise**: a random-ish waveform used for drums/percussion.
- **Sync**: a voice resets its oscillator when a paired voice crosses a threshold (hard sync).
- **Ring mod**: a voice's triangle wave is flipped by another voice's phase, creating metallic timbres.
- **PAL/NTSC**: video standards with different clocks; this affects pitch and timing on real hardware.
- **Wavetable**: a small per-frame sequence of parameter values used to animate a sound.
- **Effect**: a short timeline of SID parameter changes, typically used for sound effects.
- **Sweep**: a gradual change from one parameter value to another over a fixed number of ticks.
