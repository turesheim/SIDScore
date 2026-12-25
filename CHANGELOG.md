# Changelog

## [Unreleased]

## [0.9.0] - 2026-12-25

### Added

- Loop a tune or a range of bars in realtime playback and C64 exports. Use `--loops` to set the WAV pass count.
- Export an individual tune from a multi-tune score with `--single-tune`.
- Ricochet title, start, game-over and high-score music, plus nine callable effects.
- Switch instruments within a voice using `INSTR=<name>` in playback and exports.

### Changed

- Documented tune loops and SRAP playback timing across loop boundaries. Replaced the waveform diagrams with SVGs.

## [0.8.0] - 2026-10-11

### Added

- Inline `TEMPO` changes affecting all voices in a tune, with independent tempo maps per subtune.
- Local MIDI regeneration with embedded instruments and preserved tempo changes.
- The `play` launcher with tune selection and song information.
- Relocatable C64 modules with callable effects and shared voice ownership across tunes.

### Fixed

- Repeated MIDI notes retain their attacks instead of being merged into held notes.
- Tied notes retain their initial attack when extended across a tempo change.
- Beethoven examples have separate melody, middle and bass instruments with audible sustain.
- MIDI-derived examples include their instrument definitions directly.
- Mozart KV309 grace-note timing and the K.2 minuet triplet.
- Music resumes at its current position after embedded effects finish.
- Inactive SID notation becomes rests, with refreshed game conversion examples.

### Changed

- GitHub Actions builds and publishes only when a GitHub release is published.
- Release tags must match the POM version and have release notes.

