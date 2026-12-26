# SIDScore Player Server Specification

Version: **0.10.0 (draft)**

## 1. Purpose

The SIDScore Player Server is a server that plays `.sidscore` files through SRAP and streams compact binary playback data to an IDE client, primarily the Commodore Commander.

The server keeps SIDScore parsing, timing, playback, and source mapping in the Java implementation. The IDE renderscontrols, voice visualizers, waveform scopes, and editor highlights.

This specification covers:

- Launch and connection model
- Binary frame protocol
- Playback commands
- Export commands
- Live instrument configuration commands
- Live MIDI configuration commands
- Voice and waveform telemetry
- Score source maps for editor highlighting
- Live highlight state

MIDI is exposed as a realtime input configuration concept. Voice telemetry still reports effective SIDScore note display data and SID frequency register values.

## 2. Process Model

The Commodore Commander backend starts the server as a child process:

```sh
java -jar sidscore-cli.jar --player-server --port 0
```

Live MIDI input can also be enabled as a startup default:

```sh
java -jar sidscore-cli.jar --player-server --midi --midi-device MicroLab --midi-map 1:1,2:1,3:1 --port 0
```

The server binds to `127.0.0.1` only. Port `0` means the operating system chooses a free port.

After the server socket is ready, the process writes one UTF-8 JSON line to stdout:

```json
{"event":"ready","protocol":"srap-server","version":1,"port":51234}
```

Commodore Commander reads this line, opens a TCP connection to `127.0.0.1:<port>`, and then uses the binary protocol described below. Stdout is only for bootstrap and diagnostics. MIDI diagnostic/debug messages, including device selection,
router open/close events, and incoming MIDI NOTE ON/OFF routing, are written to stdout with a `[sidscore-midi]` prefix.

The server is intended to stay running in the background. A client may send multiple `PLAY` or `PLAY_SOURCE` commands over the same connection. Each new play command stops the current score, assigns a new `scoreId`, emits a new `SCORE_MAP`, and starts playback from the beginning.

The server exits when stdin closes, the parent process terminates it, or a fatal startup error occurs.

## 3. Connection Model

The first version uses one full-duplex TCP connection:

- Client to server: playback commands.
- Server to client: playback state, score maps, instrument state, voice state, scope buckets, highlight state, and errors.

Only one client connection is required. A server MAY reject additional clients with an error frame or by closing the connection.

All TCP sockets MUST bind to loopback (`127.0.0.1`). The server MUST NOT bind to `0.0.0.0` unless a future explicit remote mode is added.

## 4. Framing

All binary frames use little-endian byte order.

Every frame has this fixed header:

```text
u32 magic            0x53524150 ASCII "SRAP"
u8  version          protocol version, currently 1
u8  type             frame type
u16 flags            type-specific flags, otherwise 0
u32 sequence         sender-local monotonically increasing sequence number
u64 timestampNanos   sender monotonic time, normally System.nanoTime()
u32 payloadLength    number of bytes after this header
u8[payloadLength] payload
```

Frames with an unknown `version` MUST be rejected. Frames with an unknown
`type` MAY be ignored if the receiver can safely skip `payloadLength` bytes.

Maximum payload size for version 1 is 4 MiB. Larger frames MUST be rejected with
`ERROR` and the connection SHOULD be closed.

## 5. Primitive Types

```text
u8, i8       8-bit unsigned/signed integer
u16, i16     16-bit unsigned/signed integer
u32, i32     32-bit unsigned/signed integer
u64, i64     64-bit unsigned/signed integer
f32          IEEE 754 32-bit float
bool8        u8, 0=false, non-zero=true
str          u16 byteLength followed by UTF-8 bytes
bytes[n]     exactly n uninterpreted bytes
```

Strings are UTF-8 and are not null-terminated.

Line and column positions are 1-based. Columns are UTF-16 code-unit columns so they map directly to Monaco/Theia editor positions.

## 6. Frame Types

```text
0x01 HELLO              client -> server
0x02 HELLO_ACK          server -> client

0x10 PLAY               client -> server
0x11 PAUSE              client -> server
0x12 CONTINUE           client -> server
0x13 STOP               client -> server
0x14 PLAY_SOURCE        client -> server
0x15 SET_INSTRUMENT     client -> server
0x16 RESET_INSTRUMENT   client -> server
0x17 SCAN_MIDI_DEVICES  client -> server
0x18 SET_MIDI_SETTINGS  client -> server
0x19 EXPORT_SOURCE      client -> server
0x1a CONTROL_EFFECT     client -> server

0x20 PLAYBACK_STATE     server -> client
0x21 SCORE_MAP          server -> client
0x22 HIGHLIGHT_STATE    server -> client
0x23 VOICE_STATE        server -> client
0x24 SCOPE_BUCKETS      server -> client
0x25 SCOPE_SAMPLES      server -> client
0x26 INSTRUMENT_STATE   server -> client
0x27 MIDI_DEVICE_LIST   server -> client
0x28 MIDI_STATE         server -> client
0x29 EXPORT_RESULT      server -> client
0x2a EFFECT_CATALOG     server -> client
0x2b EFFECT_STATE       server -> client

0x7f ERROR              both directions
```

## 7. Handshake

The client MUST send `HELLO` first.

### HELLO Payload

```text
str clientName
u16 minVersion
u16 maxVersion
u32 clientCapabilities
```

Version 1 capabilities:

```text
bit 0  wants SCORE_MAP
bit 1  wants HIGHLIGHT_STATE
bit 2  wants VOICE_STATE
bit 3  wants SCOPE_BUCKETS
bit 4  wants SCOPE_SAMPLES
bit 5  wants INSTRUMENT_STATE
bit 6  wants MIDI_DEVICE_LIST
bit 7  wants MIDI_STATE
bit 8  supports EXPORT_RESULT
bit 9  supports live effects
```

### HELLO_ACK Payload

```text
u16 selectedVersion
u32 serverCapabilities
str serverName
```

If no compatible version exists, the server sends `ERROR` and closes the
connection.

## 8. Playback Commands

### PLAY Payload

```text
u32 requestId
str sourceUri
str sourcePath
u8  sidModel          0=default (8580), 1=6581, 2=8580
u8  effectMode        0=normal, 1=live effects, 2=effects only
u8  reserved[2]
u16 tuneNumber        optional, defaults to 1 when omitted
```

`sourceUri` is the IDE-facing URI. `sourcePath` is the local filesystem path the Java process can read.

`tuneNumber` selects which SIDScore tune to play:

- omitted or `1`: play the main score.
- `2..255`: play the matching inline `TUNE N { ... }` block or imported subtune declared with `IMPORT ... AS N`.

The trailing `tuneNumber` field is optional for version 1 compatibility. Older clients that omit the tune number implicitly request tune `1`. If present, it MUST be the final field in the payload.

On successful `PLAY`, the server parses and resolves the score, emits `PLAYBACK_STATE` with state `loading`, resets voice state to silence, emits `SCORE_MAP` if requested, emits `INSTRUMENT_STATE` if requested, resets voice state to silence again for clients that initialize visual state from the map, then starts playback and emits `PLAYBACK_STATE` with state `playing`.

Any currently wired instrument settings are applied to the resolved score before `SCORE_MAP` is built and before playback starts.

If another score is already playing, `PLAY` stops the current score and starts the new one from the beginning.

If `tuneNumber` is outside `1..255`, the server responds with `ERROR` `invalid_frame`. If the requested tune is not declared, the server responds with `ERROR` `invalid_frame`. If an imported subtune file cannot be read, the server responds with `ERROR` `file_not_found`.

### PLAY_SOURCE Payload

```text
u32 requestId
str sourceUri
str sourcePath
u8  sidModel          0=default (8580), 1=6581, 2=8580
u8  effectMode        0=normal, 1=live effects, 2=effects only
u8  reserved[2]
u32 sourceByteLength
bytes[sourceByteLength] sourceUtf8
u16 tuneNumber        optional, defaults to 1 when omitted
```

`PLAY_SOURCE` loads SIDScore source text sent directly over the protocol. It is the preferred command for IDE playback of modified editor buffers because it does not require the file on disk to be saved first.

`sourceUri` is the IDE-facing document URI used in `SCORE_MAP`.

`sourcePath` is optional but strongly recommended. It is used as the local path hint for import resolution and diagnostics. If it is empty, imports resolve relative to the server process working directory and the source map uses a memory URI when `sourceUri` is also empty.

`sourceUtf8` MUST be UTF-8 SIDScore source bytes. The maximum frame payload size still applies, so version 1 source payloads must fit within the 4 MiB frame limit.

`tuneNumber` has the same meaning and validation rules as for `PLAY`. For external imported subtunes, `sourcePath` is used as the base path for resolving relative imports.

On successful `PLAY_SOURCE`, the server follows the same state sequence as `PLAY`: parse/resolve, emit `PLAYBACK_STATE` `loading`, emit `SCORE_MAP` if requested, emit `INSTRUMENT_STATE` if requested, start playback, and emit `PLAYBACK_STATE` `playing`.

If another score is already playing, `PLAY_SOURCE` stops the current score and starts the sent source from the beginning.

### Live effects

Use a nonzero `effectMode` only when both peers advertise bit 9. The byte was
previously reserved. Mode 1 starts the selected tune with its usual inline
effects and respects its loop settings. Mode 2 keeps a silent session running
until stopped and starts no effects automatically. Mode 0 retains legacy playback.

The server sends one `EFFECT_CATALOG` per live score before playback starts.
Effect names are unique in a file. A voice of zero in the catalog means ANY.

```text
u64 scoreId
u32 count
repeat count times:
  u16 sourceTune
  str name
  u8  preferredVoice
  u32 lengthTicks
  u8  priority
  str retriggerMode
```

Send `CONTROL_EFFECT` for the active score. An empty name with action 1 stops
all effects. Invalid names, stale IDs and a full queue return an error carrying
the request ID. The player processes commands in order at the next video frame.
The music timeline continues while an effect owns a voice.

```text
u32 requestId
u64 scoreId
u8  action             0=trigger, 1=stop
str name
```

`EFFECT_STATE` reports changes, including retriggers. An ignored trigger leaves
the previous owner active. Voice zero means no voice was allocated. Discard
all ownership on terminal playback states or a change of score ID.

```text
u64 scoreId
str name
u8  voice
str state              active, ignored, rejected, preempted, completed, stopped
```

### PAUSE Payload

```text
u32 requestId
```

`PAUSE` pauses audio and telemetry progression without discarding player state. The server responds with `PLAYBACK_STATE` state `paused`.

### CONTINUE Payload

```text
u32 requestId
```

`CONTINUE` resumes from `paused`. It does not restart a stopped score.

If no score is paused, the server responds with `ERROR` code `invalid_state`.

### STOP Payload

```text
u32 requestId
```

`STOP` stops score playback, silences score voices, clears active highlight ids, and resets the current score playback position. The loaded score map MAY remain cached, but there is no resumable score audio state after stop.

When MIDI is enabled, `STOP` does not stop live MIDI input. If a score was playing, the server stops the score and starts the MIDI-only monitor so assigned instrument keypresses still produce audio and telemetry. If the MIDI-only monitor is already active, `STOP` leaves it running.

After `STOP`, the server emits:

- `HIGHLIGHT_STATE` with all active event ids set to `-1`
- `PLAYBACK_STATE` state `stopped`

## 9. Export Commands

### EXPORT_SOURCE Payload

```text
u32 requestId
str sourceUri
str sourcePath
u8  sidModel          0=default (8580), 1=6581, 2=8580
u8  exportFormat      1=ASM, 2=PRG, 3=WAV, 4=SID, 5=ASM include
u8  reserved[2]
str outputPath
u32 sourceByteLength
bytes[sourceByteLength] sourceUtf8
u16 tuneNumber        optional, defaults to 1 when omitted
```

`EXPORT_SOURCE` exports SIDScore source text sent directly over SRAP. It is the
preferred IDE export command because it can export the current editor buffer
without requiring a save first. `sourcePath` is used as the base path for
relative imports and diagnostics. `outputPath` is a local filesystem path that
the server process can write.

ASM and PRG export a standalone player with a selector for multi-tune
scores. SID exports all declared tunes as PSID, with the one-based
`tuneNumber` as the starting song. A live instrument override applies to
the selected SID tune. WAV renders the selected tune offline, using the
declared pass count for finite loops or one pass for endless loops.

Format 5 writes a relocatable KickAssembler include for the resolved
score. It exports `Score.init` (A = one-based tune), `Score.play` (once per
frame), and `Score.tuneN.effect_Name`. The host provides placement and
IRQ handling and reserves zero-page `$fb–$fc` during calls. Older servers
may reject format 5 as unsupported.

On success, the server sends `EXPORT_RESULT`. On failure, it sends `ERROR` with
the matching `requestId`.

### EXPORT_RESULT Payload

```text
u32 requestId
u8  exportFormat      1=ASM, 2=PRG, 3=WAV, 4=SID, 5=ASM include
u8  reserved[3]
str outputPath
u64 outputByteLength
```

## 10. Instrument Commands

Instrument commands are per voice and can be sent before any score is loaded. The server stores them as wired overrides for the selected voice. If a score is loaded, wired overrides replace the resolved score instrument for that voice, including any instrument table references from the score.

If playback is active when an instrument command changes the effective instrument, the server MAY stop and restart the loaded score from the beginning with a new `scoreId`. Restarting is allowed because gate settings can change
frame-event timing and therefore require a new `SCORE_MAP`.

### SET_INSTRUMENT Payload

```text
u32 requestId
u8  voiceIndex        1..3
u8  waveMask
u8  attack            0..15
u8  decay             0..15
u8  sustain           0..15
u8  release           0..15
u16 pulseWidth        0..4095
i16 pulseSweep        recommended -128..128
u16 pulseMin          0..4095
u16 pulseMax          0..4095
u8  filterModeMask
u16 filterCutoff      0..2047
u8  filterResonance   0..15
u8  gateMode          0=retrigger, 1=legato
u8  gateMin           0..16
bool8 sync
bool8 ring
str instrumentName
u8  vibratoDelay      optional trailing v0.7 field, player frames
u8  vibratoRate       optional trailing v0.7 field, 8-bit LFO phase step per player frame
u8  vibratoAmp        optional trailing v0.7 field, pitch modulation depth
u8  vibratoInc        optional trailing v0.7 field, depth ramp-in per player frame
```

`SET_INSTRUMENT` stores a complete wired instrument for `voiceIndex`. The server responds with `INSTRUMENT_STATE` when the client advertises that capability.

The vibrato fields are a trailing SIDScore 0.7 extension. If they are absent, the server treats vibrato as off. `vibratoDelay` waits the specified number of player frames before the LFO starts, `vibratoRate` advances an 8-bit phase accumulator once per player frame, `vibratoAmp` sets the target depth, and `vibratoInc` ramps depth toward that target. A zero `vibratoAmp` or `vibratoRate` disables vibrato; a zero `vibratoInc` jumps directly to full depth after the delay.

Wave bits:

```text
bit 0 PULSE
bit 1 SAW
bit 2 TRI
bit 3 NOISE
```

Legal waveform rules:

- `TRI`, `SAW`, and `PULSE` may be combined.
- `NOISE` is exclusive; if set, the server treats the waveform as noise-only.
- A zero waveform mask is normalized to `PULSE`.
- Ring modulation requires `TRI`; if `ring` is true for a non-noise waveform without `TRI`, the server adds `TRI`.
- Ring modulation is disabled for `NOISE`.

`filterModeMask` uses the same bits as SIDScore filter modes: bit 0 low-pass, bit 1 band-pass, bit 2 high-pass. When the mask is zero, cutoff and resonance are ignored.

Wired instruments do not carry score table sequence names. A wired override therefore replaces `WAVESEQ`, `PWSEQ`, `GATESEQ`, `PITCHSEQ`, and `FILTERSEQ` from the score instrument for that voice while the override is active.

### RESET_INSTRUMENT Payload

```text
u32 requestId
u8  voiceIndex        1..3
```

`RESET_INSTRUMENT` clears the wired override for `voiceIndex`. The effective instrument becomes:

1. the instrument resolved from the currently loaded score, if one exists for that voice;
2. otherwise the server default instrument.

The server responds with `INSTRUMENT_STATE` when the client advertises that capability.

### INSTRUMENT_STATE Payload

```text
u32 requestId          0 for unsolicited state
u8  voiceIndex         1..3
u8  source             0=default, 1=score, 2=override
u16 reserved
u8  waveMask
u8  attack
u8  decay
u8  sustain
u8  release
u16 pulseWidth
i16 pulseSweep
u16 pulseMin
u16 pulseMax
u8  filterModeMask
u16 filterCutoff
u8  filterResonance
u8  gateMode           0=retrigger, 1=legato
u8  gateMin
bool8 sync
bool8 ring
str instrumentName
u8  vibratoDelay      optional trailing v0.7 field, player frames
u8  vibratoRate       optional trailing v0.7 field, 8-bit LFO phase step per player frame
u8  vibratoAmp        optional trailing v0.7 field, pitch modulation depth
u8  vibratoInc        optional trailing v0.7 field, depth ramp-in per player frame
```

The server emits `INSTRUMENT_STATE` for all three voices after `HELLO_ACK` when requested, after successful `PLAY`/`PLAY_SOURCE`, and after `SET_INSTRUMENT`/`RESET_INSTRUMENT`. Clients that receive older payloads without the trailing vibrato fields should treat vibrato as off.

## 11. MIDI Commands

MIDI settings are server-wide for the current connection and can be sent before any score is loaded. They do not change `ASM`/`PRG`/`SID` export semantics. When MIDI is enabled, playback opens the configured MIDI input devices and routes live notes into the assigned SID voices. Assigned voices are controlled by MIDI while unassigned voices continue to play the score timeline. Multiple voices may use the same MIDI device and channel for simple polyphony. Different voices may also use different devices.

When MIDI is enabled and no score playback is active, the server starts a MIDI-only SRAP monitor so a keyboard can be played without loading a score. In that mode, assigned voices use the effective instrument settings for each voice: wired instrument override, loaded score instrument, or server default instrument, in that order.

If MIDI settings are changed while playback is active, the server MAY stop and restart the loaded score from the beginning with a new `scoreId`, because the set of realtime-controlled voices changes the rendered telemetry stream.

### SCAN_MIDI_DEVICES Payload

```text
u32 requestId
```

`SCAN_MIDI_DEVICES` asks the server to enumerate currently usable MIDI input devices. The server responds with `MIDI_DEVICE_LIST`.

If exactly one usable MIDI input device is found, the server automatically uses that device as the current selector. If MIDI has no enabled voice assignment yet, the server enables MIDI with the default voice mapping and starts the MIDI-only monitor when no score playback is active. The server then emits `MIDI_STATE`. When the MIDI-only monitor is already active, a scan MAY restart the monitor and reopen the MIDI input so clients can recover from a stale host MIDI capture state without restarting the server.

### MIDI_DEVICE_LIST Payload

```text
u32 requestId
u16 deviceCount
repeated deviceCount times:
  u16 deviceIndex
  str selector          selector to send back, normally the display name
  str displayName
  str name
  str vendor
  str description
  str version
```

`selector` is the value a client can send back in `SET_MIDI_SETTINGS`. Clients should treat `selector` as opaque. Servers prefer a name-based selector where possible so a reconnect or host device-list reorder does not silently retarget a stale index at a different input.

### SET_MIDI_SETTINGS Payload

```text
u32 requestId
bool8 enabled
u8  assignmentCount
u16 reserved
repeated assignmentCount times:
  u8  voiceIndex        1..3
  bool8 voiceEnabled
  u8  channel           1..16 when voiceEnabled, otherwise ignored
  u8  reserved
  str deviceSelector    empty selects the first usable MIDI input
```

`enabled=false` disables live MIDI input. The server still stores the supplied voice assignments so a client can disable and re-enable MIDI without rebuilding its routing state.

`enabled=true` requires at least one `voiceEnabled` assignment. If an assigned device cannot be opened when playback starts, playback enters `error` and the server sends `ERROR` with code `playback_error`.

Servers MAY treat `SET_MIDI_SETTINGS` as a MIDI input refresh even when the settings are unchanged. In that case active SRAP output may be restarted and the MIDI input device reopened to recover from stale native MIDI capture state.

### MIDI_STATE Payload

```text
u32 requestId          0 for unsolicited state
bool8 enabled
u8  assignmentCount
u16 reserved
repeated assignmentCount times:
  u8  voiceIndex        1..3
  bool8 voiceEnabled
  u8  channel
  u8  reserved
  str deviceSelector
  str deviceName        resolved display name, empty if unavailable/off
```

The server emits `MIDI_STATE` after `HELLO_ACK` when requested and after `SET_MIDI_SETTINGS`. It may also be sent when playback starts to confirm the current effective routing.

## 12. Playback State

### PLAYBACK_STATE Payload

```text
u32 requestId          0 for unsolicited state changes
u8  state
u8  reason
u16 reserved
u64 scoreId
u64 frameIndex
u64 elapsedNanos
```

States:

```text
0 idle
1 loading
2 playing
3 paused
4 stopped
5 ended
6 error
```

Reasons:

```text
0 none
1 client_request
2 end_of_score
3 parse_error
4 playback_error
5 connection_closed
```

`scoreId` is generated by the server for each successful `PLAY`.

## 13. Score Map

The score map is sent once after a successful parse and before playback starts. It maps compiled timeline events to source ranges. The IDE uses this for editor highlighting.

A score map is static for one `scoreId`. Live highlight frames only reference
event ids from this map.

### SCORE_MAP Payload

```text
u64 scoreId
u16 sourceCount
repeat sourceCount:
  u16 sourceId
  str sourceUri
  str sourcePath

u32 eventCount
repeat eventCount:
  i32 eventId
  u8  voiceIndex       1..3
  u8  noteKind
  u16 flags
  u64 startFrame
  u64 endFrame
  u16 sourceId
  u32 startLine
  u32 startColumn
  u32 endLine
  u32 endColumn
  str displayText
```

`eventId` values are unique within one `scoreId`.

`noteKind`:

```text
0 none/rest
1 note
2 noise
```

Event flags:

```text
bit 0 gate starts on this event
bit 1 legato or held from previous note
bit 2 retrigger gap event
bit 3 generated from repeated source range
bit 4 source range is approximate
```

For repeats, tuplets, and expanded structures, several timeline events MAY point to the same source range. Each still gets its own `eventId`.

A tune-level `LOOP` reuses the existing score map and event IDs on each pass.
Clients can keep the same map when the player jumps back to the loop start.

For imported files, `sourceId` references that imported source URI/path.

## 14. Highlight State

Highlight state is sent during playback at frame-event boundaries and MAY also be sent once per telemetry block for simplicity.

### HIGHLIGHT_STATE Payload

```text
u64 scoreId
u64 frameIndex
i32 activeEventVoice1
i32 activeEventVoice2
i32 activeEventVoice3
```

`-1` means no active highlight for that voice.

The IDE highlights the source ranges for the active event ids in the current `SCORE_MAP`.

The Java server is authoritative for highlight timing. The IDE MUST NOT attempt to re-expand repeats, tuplets, ties, gate-min behavior, or imports.

## 15. Voice State

Voice state reports SIDScore/SID playback state for visualizers. It does not expose MIDI.

### VOICE_STATE Payload

```text
u64 scoreId
u64 blockIndex
u64 frameIndex
f32 sampleRate

repeat 3 voices:
  u8  voiceIndex       1..3
  u8  noteKind
  u8  noteLetter
  i8  accidental
  i8  octave
  u8  waveMask
  u16 flags
  u16 freqReg
  u16 pulseWidth
  i8  pitchOffsetSemitones
  u8  reserved[3]
  f32 envelopeLevel
  f32 outputLevel
```

`noteKind`:

```text
0 none/rest
1 note
2 noise
```

`noteLetter`:

```text
0 C
1 D
2 E
3 F
4 G
5 A
6 B
255 none/noise
```

`accidental`:

```text
-1 flat
 0 natural
 1 sharp
```

`waveMask` uses SIDScore wave bits:

```text
bit 0 PULSE
bit 1 SAW
bit 2 TRI
bit 3 NOISE
```

Voice flags:

```text
bit 0 active
bit 1 gate
bit 2 sync
bit 3 ring
bit 4 filter routed
bit 5 done
bit 6 pulse width controlled by table
bit 7 waveform controlled by table
bit 8 pitch controlled by table
bit 9 gate controlled by table
```

`freqReg` is the effective SID frequency register after pitch table effects. `pulseWidth` is the current 12-bit SID pulse width value.

`envelopeLevel` and `outputLevel` are normalized `0.0..1.0` values intended for visualization, not sample-accurate synthesis.

The server emits a critical all-silent `VOICE_STATE` on stop, end-of-score, and before each new playback starts. The silent state clears active, gate, waveform, frequency, sync/ring, filter-route, envelope, and output state for all three SID voices so clients do not carry stale gate or waveform state into the next play.

## 16. Scope Data

The server supports two scope data formats:

- `SCOPE_BUCKETS`: compact min/max envelopes for low-bandwidth visualizers.
- `SCOPE_SAMPLES`: ordered per-voice samples from SRAP for line scopes that need
  to match the Java realtime player more closely.

Clients SHOULD request only one scope format unless they explicitly need both. `SCOPE_SAMPLES` preserves sample order and is the preferred format for external oscilloscope-style SRAP clients. `SCOPE_BUCKETS` is still useful for filled envelope displays or constrained transports.

### SCOPE_BUCKETS Payload

```text
u64 scoreId
u64 blockIndex
f32 sampleRate
u16 bucketCount
u16 samplesPerBucket

repeat 3 voices:
  u8 voiceIndex
  u8 reserved
  repeat bucketCount:
    i16 minSample
    i16 maxSample
```

Samples are signed normalized PCM values scaled to `i16`.

The server SHOULD choose bucket sizes based on the SRAP audio block size and the client capability. A typical first implementation can use 64 buckets per block.

### SCOPE_SAMPLES Payload

```text
u64 scoreId
u64 blockIndex
f32 sampleRate
u16 sampleCount
u16 reserved

repeat 3 voices:
  u8 voiceIndex
  u8 reserved
  repeat sampleCount:
    i16 sample
```

Samples are signed normalized PCM values scaled to `i16`, in playback order. Version 1 servers emit one `SCOPE_SAMPLES` frame per SRAP audio block when the client advertises the `SCOPE_SAMPLES` capability.

This frame is larger than `SCOPE_BUCKETS` but still modest on localhost. With 512 samples per block, 3 voices, and `i16` samples, the payload is roughly 3 KiB per block before the frame header.

## 17. Error Frames

### ERROR Payload

```text
u32 requestId          0 if not related to a command
u16 code
u16 flags
str message
```

Error codes:

```text
1 unsupported_version
2 invalid_frame
3 invalid_state
4 file_not_found
5 parse_error
6 resolve_error
7 playback_error
8 internal_error
9 export_error
```

Error messages are for diagnostics and logs. Clients should branch on `code`.

## 18. Timing

`frameIndex` means SIDScore player frame, not audio sample. It follows the
resolved score system:

- PAL: 50.124542 frames/second
- NTSC: 60.098814 frames/second

During a tune loop, `frameIndex` follows the position in the score and can
move backwards at a loop boundary. The first telemetry block after the jump
may already be several frames into the next pass. Playback stays in the
playing state across the jump.

`blockIndex` continues to increase across loop boundaries. Use it to order
audio blocks and use `frameIndex` to locate the current score event.

`timestampNanos` in the frame header is sender-local monotonic time and is only for latency estimation. It is not a wall-clock timestamp.

## 19. Implementation Notes

The Java implementation should introduce a dedicated server entry point, for
example:

```text
net.resheim.sidscore.SIDScorePlayerServer
```

The existing CLI can route `--player-server` to this class or keep it separate.

Recommended Java components:

- `SIDScorePlayerServer`: process mode, TCP server, command dispatch
- `SrapProtocol`: frame constants, encoder, decoder
- `PlaybackTelemetry`: immutable telemetry records
- `ScoreMapExporter`: builds `SCORE_MAP` from parse tree, resolved score, and frame event timing
- SRAP listener extension: emits `VOICE_STATE`, `SCOPE_BUCKETS`, and `HIGHLIGHT_STATE`

`RealtimeAudioPlayer` already supports `stop()`, `pause()`, and `resume()`. The server should call these for `STOP`, `PAUSE`, and `CONTINUE`.

The server should avoid letting network I/O block the audio thread. Telemetry frames should be written through a bounded queue. If the client falls behind, the server MAY drop `VOICE_STATE` and `SCOPE_BUCKETS` frames, but MUST preserve `PLAYBACK_STATE`, `SCORE_MAP`, `INSTRUMENT_STATE`, `HIGHLIGHT_STATE`, `MIDI_DEVICE_LIST`, `MIDI_STATE`, `EXPORT_RESULT`, and `ERROR` ordering.

## 20. Commodore Commander Integration

Commodore Commander backend responsibilities:

- Spawn the Java player server.
- Read the startup JSON line from stdout.
- Connect to the announced loopback port.
- Send `HELLO`.
- Send playback commands from UI actions.
- Send instrument commands from live instrument UI actions.
- Send MIDI scan/settings commands from live MIDI UI actions.
- Decode binary frames.
- Forward editor highlight events and visualization data to the frontend.

Commodore Commander frontend responsibilities:

- Render playback controls.
- Render and edit per-voice instrument settings.
- Render MIDI input device choices and per-voice MIDI routing.
- Highlight editor ranges using `SCORE_MAP` and `HIGHLIGHT_STATE`.
- Render voice state and scope buckets.

The frontend should not parse SIDScore for playback semantics.

## 21. Compatibility and Versioning

Protocol version 1 is intentionally small. Future versions may add:

- Seek/set-position command
- Raw binary sample streaming
- Multiple concurrent clients
- Remote authenticated mode
- More detailed filter telemetry
- Export of table step names/indices

New optional fields should usually be added through new frame types or flags. When an existing frame is extended in protocol version 1, the extension MUST be trailing-only, have a documented default when absent, and be safely ignorable by older receivers. `PLAY.tuneNumber` and `PLAY_SOURCE.tuneNumber` are examples of this compatibility pattern.
