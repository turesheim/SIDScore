# AGENTS

## Project overview

- SIDScore is a Java/ANTLR-based DSL and toolchain for composing Commodore 64 music and sound effects.
- The main CLI entry point is `net.resheim.sidscore.SIDScoreCLI`.

## Repository layout

- `net.resheim.sidscore/` Maven module with sources, grammar, and build scripts.
- `net.resheim.sidscore/src/main/java/net/resheim/sidscore/` core Java code.
- `net.resheim.sidscore/SIDScoreLexer.g4` and `net.resheim.sidscore/SIDScoreParser.g4` ANTLR grammars.
- `net.resheim.sidscore/src/main/java/net/resheim/sidscore/parser/` generated parser code.
- `net.resheim.sidscore/lib/` local runtime jars (ANTLR runtime, KickAss assembler).
- `examples/` sample `.sidscore` files.
- `SIDScore_Language_Specification.md` language reference; this is the foundation for the parser and player behavior.

## Build and run

- Java requirement:
  - JDK 21 (module is compiled with `--release 21`).
  - If multiple JDKs are installed, set `JAVA_HOME=$(/usr/libexec/java_home -v 21)` before Maven commands.
- Build module:
  - `mvn -f net.resheim.sidscore/pom.xml -q package`
- Regenerate parser (only if the `.g4` grammars change; requires `antlr4` on PATH):
  - `cd net.resheim.sidscore && ./build-parser.sh`
- Run CLI from repo root after build:
  - `java -cp net.resheim.sidscore/bin/classes:net.resheim.sidscore/lib/antlr-runtime-4.13.1.jar net.resheim.sidscore.SIDScoreCLI examples/test.sidscore`
  - Use `--no-play` with `--wav`, `--asm`, `--prg`, or `--sid` to avoid realtime audio.

## Notes and conventions

- Do not edit generated parser files directly; update `.g4` sources and rerun `build-parser.sh`.
- `net.resheim.sidscore/bin` is the build output; avoid manual edits.
- Match existing Java formatting and keep changes minimal and localized.
- For every `.sid` file added under `examples/games/`, generate or update the adjacent `.sidscore` file with the same basename.
- When changes affect SID conversion, playback, or export semantics, regenerate all generated `examples/games/*.sidscore` files from their source `.sid` files and revalidate them.

## Tests

- For SRAP fidelity changes, compare both models with `python3 tests/benchmark/audio_compare.py --ricochet` after compiling. See tests/benchmark/README.md for the test-only reSIDfp setup.
- JUnit tests run as part of `mvn -f net.resheim.sidscore/pom.xml -q package`.
- Local Maven test and package builds automatically run `ViceTimingTest` with Python 3, VICE `x64sc` and C64 ROMs. Set `SIDSCORE_X64SC` to the executable path if it is outside PATH.
- Before reporting playback or exporter changes as verified, check the local timing result for Ricochet tunes 1, 4 and 10. For 2,000 frames per tune, each voice must stay within ±8 cycles of the PAL frame interval and the three final control writes must span at most 32 cycles. Investigate deviations before changing the limit.
- Run just this check with `mvn -f net.resheim.sidscore/pom.xml -Dtest=ViceTimingTest test`. CI skips it. If VICE is unavailable, `-DskipViceTiming=true` lets other tests run. Report the skipped check explicitly.
- Module export tests assemble with `net.resheim.sidscore/lib/KickAss.jar` and require `python3` to execute the generated 6502 code using the repository emulator.
- SRAP server tests need permission to bind local loopback ports.
- Run converter tests with `python3 -m unittest discover -s tools -p 'test_*.py'`.
- Also validate by running the CLI on an example file with `--no-play` and an output option.
