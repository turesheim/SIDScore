/**
 * Copyright (c) 2026 Torkild Ulvøy Resheim.
 * This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License 2.0
 * which is available at https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 *
 * Contributors:
 * Torkild Ulvøy Resheim <torkildr@gmail.com> - initial API and implementation
 */
package net.resheim.sidscore;

import org.antlr.v4.runtime.*;
import org.antlr.v4.runtime.tree.ParseTree;
import org.antlr.v4.runtime.tree.ParseTreeWalker;

import net.resheim.sidscore.export.SIDScoreExporter;
import net.resheim.sidscore.export.driver.SidDriverBackend;
import net.resheim.sidscore.export.driver.SidDriverRegistry;
import net.resheim.sidscore.ir.RealtimeAudioPlayer;
import net.resheim.sidscore.ir.SIDScoreIR;
import net.resheim.sidscore.ir.ScoreBuildingListener;
import net.resheim.sidscore.midi.MidiInputRouter;
import net.resheim.sidscore.parser.SIDScoreLexer;
import net.resheim.sidscore.parser.SIDScoreParser;
import net.resheim.sidscore.sid.SidModel;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;
import java.util.TreeMap;
import java.util.stream.Collectors;

/**
 * Minimal test-main:
 * - Reads a .sidscore file
 * - Parses with ANTLR
 * - Builds ScoreIR via ScoreBuildingListener
 * - Resolves to TimedScore (ticks + gate modes)
 * - Prints a short summary + first events per voice
 *
 * Usage:
 *   java SIDScoreCLI demo.sidscore
 */ 
  public final class SIDScoreCLI {
  private static final record ParsedScore(SIDScoreIR.ScoreIR scoreIR, SIDScoreIR.Resolver.Result resolved) {}

  private static final String DEFAULT_DRIVER = "sidscore";
  private static final String USAGE = "Usage: java SIDScoreCLI <file.sidscore> [--stitch <more.sidscore>]... "
      + "[--wav <out.wav> [--loops <passes>]] [--asm <out.asm>] [--module-asm <include.asm>] [--prg <out.prg>] [--sid <out.sid>] [--tune <n>] "
      + "[--single-tune] [--driver <id>] [--list-drivers] "
      + "[--sid-model <6581|8580>] [--sid-waveforms <path>] [--midi] [--midi-device <index|name>] "
      + "[--midi-map <voice:channel,...>] [--list-midi-devices] [--no-play]\n"
      + "       java SIDScoreCLI --midi-probe [--midi-device <index|name>|--all] [--seconds <n>] "
      + "[--midi-map <voice:channel,...>]\n"
      + "       java SIDScoreCLI --player-server [--port <port>] [--midi] [--midi-device <index|name>] "
      + "[--midi-map <voice:channel,...>]";

  public static void main(String[] args) throws Exception {
    if (args.length > 0 && "--player-server".equals(args[0])) {
      String[] serverArgs = java.util.Arrays.copyOfRange(args, 1, args.length);
      SIDScorePlayerServer.main(serverArgs);
      return;
    }
    if (args.length > 0 && "--midi-probe".equals(args[0])) {
      String[] probeArgs = java.util.Arrays.copyOfRange(args, 1, args.length);
      runMidiProbe(probeArgs);
      return;
    }

    SidDriverRegistry driverRegistry = SidDriverRegistry.load();

    if (args.length == 1 && "--list-drivers".equals(args[0])) {
      printDrivers(driverRegistry);
      return;
    }
    if (args.length == 1 && "--list-midi-devices".equals(args[0])) {
      printMidiDevices();
      return;
    }
    if (args.length < 1 || args[0].startsWith("--")) {
      System.err.println(USAGE);
      System.exit(2);
    }

    Path sourcePath = Path.of(args[0]);
    Path wavOut = null;
    Path asmOut = null;
    Path moduleOut = null;
    Path prgOut = null;
    Path sidOut = null;
    Path sidWaveforms = null;
    SidModel sidModel = SidModel.DEFAULT;
    String driverId = DEFAULT_DRIVER;
    int selectedTune = 1;
    boolean singleTune = false;
    int loopPasses = 0;
    boolean noPlay = false;
    boolean midiEnabled = false;
    String midiDeviceSelector = null;
    Map<Integer, Integer> midiVoiceMap = MidiInputRouter.defaultVoiceChannelMap();
    List<Path> stitchInputs = new ArrayList<>();
    for (int i = 1; i < args.length; i++) {
      switch (args[i]) {
        case "--single-tune" -> singleTune = true;
        case "--stitch" -> {
          if (i + 1 >= args.length) {
            System.err.println(USAGE);
            System.exit(2);
          }
          stitchInputs.add(Path.of(args[++i]));
        }
        case "--loops" -> {
          loopPasses = ++i < args.length && args[i].matches("[0-9]{1,3}") ? Integer.parseInt(args[i]) : 0;
          if (loopPasses < 1 || loopPasses > 255) {
            System.err.println("--loops requires a pass count from 1 to 255");
            System.exit(2);
          }
        }
        case "--wav" -> {
          if (i + 1 >= args.length) {
            System.err.println(USAGE);
            System.exit(2);
          }
          wavOut = Path.of(args[++i]);
        }
        case "--asm", "--module-asm" -> {
          boolean include = args[i].equals("--module-asm");
          if (i + 1 >= args.length) {
            System.err.println(USAGE);
            System.exit(2);
          }
          if (include) moduleOut = Path.of(args[++i]);
          else asmOut = Path.of(args[++i]);
        }
        case "--prg" -> {
          if (i + 1 >= args.length) {
            System.err.println(USAGE);
            System.exit(2);
          }
          prgOut = Path.of(args[++i]);
        }
        case "--sid" -> {
          if (i + 1 >= args.length) {
            System.err.println(USAGE);
            System.exit(2);
          }
          sidOut = Path.of(args[++i]);
        }
        case "--tune", "--subtune" -> {
          if (i + 1 >= args.length) {
            System.err.println(USAGE);
            System.exit(2);
          }
          try {
            selectedTune = Integer.parseInt(args[++i]);
          } catch (NumberFormatException e) {
            System.err.println("--tune requires a positive integer");
            System.err.println(USAGE);
            System.exit(2);
          }
          if (selectedTune < 1) {
            System.err.println("--tune requires a positive integer");
            System.err.println(USAGE);
            System.exit(2);
          }
        }
        case "--sid-model" -> {
          if (i + 1 >= args.length) {
            System.err.println(USAGE);
            System.exit(2);
          }
          try {
            sidModel = SidModel.parse(args[++i]);
          } catch (IllegalArgumentException e) {
            System.err.println(e.getMessage());
            System.err.println(USAGE);
            System.exit(2);
          }
        }
        case "--sid-waveforms" -> {
          if (i + 1 >= args.length) {
            System.err.println(USAGE);
            System.exit(2);
          }
          sidWaveforms = Path.of(args[++i]);
        }
        case "--driver" -> {
          if (i + 1 >= args.length) {
            System.err.println(USAGE);
            System.exit(2);
          }
          driverId = args[++i];
        }
        case "--list-drivers" -> {
          printDrivers(driverRegistry);
          return;
        }
        case "--list-midi-devices" -> {
          printMidiDevices();
          return;
        }
        case "--midi" -> midiEnabled = true;
        case "--midi-device" -> {
          if (i + 1 >= args.length) {
            System.err.println(USAGE);
            System.exit(2);
          }
          midiDeviceSelector = args[++i];
          midiEnabled = true;
        }
        case "--midi-map" -> {
          if (i + 1 >= args.length) {
            System.err.println(USAGE);
            System.exit(2);
          }
          try {
            midiVoiceMap = MidiInputRouter.parseVoiceChannelMap(args[++i]);
          } catch (IllegalArgumentException e) {
            System.err.println(e.getMessage());
            System.err.println(USAGE);
            System.exit(2);
          }
          midiEnabled = true;
        }
        case "--no-play" -> noPlay = true;
        default -> {
          System.err.println(USAGE);
          System.exit(2);
        }
      }
    }

    if (singleTune && (!stitchInputs.isEmpty() || (sidOut == null && asmOut == null && prgOut == null && moduleOut == null))) {
      System.err.println("--single-tune requires --sid, --asm, --module-asm or --prg and is incompatible with --stitch");
      System.exit(2);
    }
    if (!stitchInputs.isEmpty()) {
      if (sidOut == null) {
        System.err.println("--stitch requires --sid <out.sid>");
        System.exit(2);
      }
      if (!noPlay) {
        System.err.println("--stitch requires --no-play");
        System.exit(2);
      }
      if (moduleOut != null || asmOut != null || prgOut != null || wavOut != null) {
        System.err.println("--stitch is only supported for SID export");
        System.exit(2);
      }
    }

    if (midiEnabled && noPlay) {
      System.err.println("--midi requires realtime playback and cannot be used with --no-play");
      System.exit(2);
    }
    if (midiEnabled && wavOut != null) {
      System.err.println("--midi cannot be combined with --wav recording");
      System.exit(2);
    }

    if (noPlay && moduleOut == null && wavOut == null && asmOut == null && prgOut == null && sidOut == null) {
      System.err.println("--no-play requires an output option (e.g. --wav, --asm, --prg, --sid)");
      System.exit(2);
    }

    ParsedScore parsed = parseResolved(sourcePath);
    printWarnings(parsed.resolved(), sourcePath.toString());
    SIDScoreIR.ScoreIR scoreIR = parsed.scoreIR();
    SIDScoreIR.TimedScore baseTimed = parsed.resolved().timedScore();
    SIDScoreIR.TimedScore timed = baseTimed;
    boolean bundle = !singleTune && (!scoreIR.subtunes().isEmpty() || !scoreIR.songs().isEmpty() || !stitchInputs.isEmpty());
    boolean wholeScoreProgramExport = bundle
        && (prgOut != null || asmOut != null);
    boolean sidBundleOnlySelection = selectedTune > 1 && sidOut != null && bundle
        && !wholeScoreProgramExport && asmOut == null && wavOut == null && noPlay;
    // A bundled program contains every tune, but its accompanying audio
    // must use the selected tune for both loop validation and rendering.
    if (selectedTune > 1 && !sidBundleOnlySelection && (!wholeScoreProgramExport || wavOut != null || !noPlay)) {
      try {
        timed = resolveSelectedTune(sourcePath, scoreIR, selectedTune);
      } catch (IllegalArgumentException | IllegalStateException e) {
        System.err.println(e.getMessage());
        System.exit(2);
        return;
      }
    }
    if (loopPasses != 0 && (wavOut == null || timed.loop().isEmpty())) {
      System.err.println("--loops requires --wav and a tune with a LOOP declaration");
      System.exit(2);
    }
    SidDriverBackend driver = driverRegistry.find(driverId).orElse(null);
    if (driver == null) {
      System.err.println("Unknown driver backend: " + driverId);
      printDrivers(driverRegistry);
      System.exit(2);
      return;
    }
    List<String> sidBundleSources = new ArrayList<>();
    List<SIDScoreIR.TimedScore> sidBundleTunes = new ArrayList<>();
    if (bundle && (moduleOut != null || sidOut != null || wholeScoreProgramExport)) {
      Map<Integer, SIDScoreIR.TimedScore> inlineSongs = new TreeMap<>();
      for (var entry : scoreIR.songs().entrySet()) {
        int number = entry.getKey();
        if (number <= 1) {
          throw new IllegalStateException("TUNE number must be >= 2, got " + number);
        }
        SIDScoreIR.ScoreIR inlineScoreIR = buildInlineSongScore(scoreIR, entry.getValue());
        SIDScoreIR.Resolver.Result inlineResult = new SIDScoreIR.Resolver().resolve(inlineScoreIR);
        printWarnings(inlineResult, sourcePath + " [TUNE " + number + "]");
        inlineSongs.put(number, inlineResult.timedScore());
      }

      Map<Integer, Path> externalSubtunes = new TreeMap<>();
      for (var entry : scoreIR.subtunes().entrySet()) {
        int number = entry.getKey();
        if (number <= 1) {
          throw new IllegalStateException("IMPORT AS number must be >= 2, got " + number);
        }
        if (inlineSongs.containsKey(number)) {
          throw new IllegalStateException("Duplicate subtune number " + number
              + " in both TUNE and IMPORT definitions");
        }
        externalSubtunes.put(number, entry.getValue().toAbsolutePath().normalize());
      }
      int nextImplicitSong = maxSongNumber(inlineSongs, externalSubtunes) + 1;
      for (Path stitchPath : stitchInputs) {
        while (inlineSongs.containsKey(nextImplicitSong) || externalSubtunes.containsKey(nextImplicitSong)) {
          nextImplicitSong++;
        }
        externalSubtunes.put(nextImplicitSong, stitchPath.toAbsolutePath().normalize());
        nextImplicitSong++;
      }
      validateContiguousSongs(inlineSongs, externalSubtunes);

      if (!inlineSongs.isEmpty() || !externalSubtunes.isEmpty()) {
        sidBundleSources.add(sourcePath.toString());
        sidBundleTunes.add(baseTimed);
        int maxSong = Math.max(
            inlineSongs.isEmpty() ? 1 : inlineSongs.keySet().stream().max(Integer::compareTo).orElse(1),
            externalSubtunes.isEmpty() ? 1 : externalSubtunes.keySet().stream().max(Integer::compareTo).orElse(1));
        for (int song = 2; song <= maxSong; song++) {
          SIDScoreIR.TimedScore inlineTimed = inlineSongs.get(song);
          if (inlineTimed != null) {
            sidBundleSources.add(sourcePath + " [TUNE " + song + "]");
            sidBundleTunes.add(inlineTimed);
            continue;
          }
          Path tunePath = externalSubtunes.get(song);
          if (tunePath == null) {
            throw new IllegalStateException("Subtune numbers must be contiguous starting at 1 (missing tune " + song + ")");
          }
          ParsedScore extra = parseResolved(tunePath);
          printWarnings(extra.resolved(), tunePath.toString());
          sidBundleSources.add(tunePath.toString());
          sidBundleTunes.add(extra.resolved().timedScore());
        }
      }
    }

    System.out.println("Source: " + sourcePath);
    SIDScoreExporter exporter = new SIDScoreExporter();
    var summaryTune = selectedTune <= sidBundleTunes.size() ? sidBundleTunes.get(selectedTune - 1) : timed;
    printScoreSummary(scoreIR, summaryTune, selectedTune, sidBundleTunes);
    if ("sidscore".equalsIgnoreCase(driver.id())) {
      var parts = exporter.scoreParts(summaryTune);
      var stats = parts.totals();
      System.out.println("Score parts: " + parts.totals().scoreBytes() + " bytes for tune " + selectedTune
          + " (V1/V2/V3 " + parts.voiceBytes() + ", shared dictionary " + parts.dictionaryBytes()
          + ", tables " + parts.totals().tableBytes() + ")");
      System.out.println("Score Data: voice-events=" + stats.voiceEventBytes() + " bytes (raw "
          + stats.rawVoiceEventBytes() + ", saved " + stats.voiceEventBytesSaved() + "), tables="
          + stats.tableBytes() + " bytes");
    }

    if (moduleOut != null) {
      if (!"sidscore".equalsIgnoreCase(driver.id())) throw new IllegalArgumentException("--module-asm requires the sidscore driver");
      if (moduleOut.equals(asmOut) || (prgOut != null && asmOut == null && moduleOut.equals(withExtension(prgOut, ".asm")))
          || (sidOut != null && sidBundleTunes.isEmpty() && moduleOut.equals(withExtension(sidOut, ".asm")))) {
        throw new IllegalArgumentException("Use a distinct --module-asm output path, for example music.module.asm");
      }
      Files.writeString(moduleOut, exporter.toModuleAsm(sidBundleTunes.isEmpty() ? List.of(timed) : sidBundleTunes, "Score"));
      System.out.println("ASM include: " + moduleOut + " (Score.init, Score.play)");
    }
    if (asmOut != null || prgOut != null || sidOut != null) {
      System.out.println("Driver: " + driver.id() + " (" + driver.description() + ")");

      Path asmForPrg = null;
      Path asmForSid = null;
      OptionalInt coreBytes = OptionalInt.empty();
      boolean prgBundleExport = prgOut != null && !sidBundleTunes.isEmpty();
      boolean asmOnlyPrgBundleExport = asmOut != null && prgOut == null && !sidBundleTunes.isEmpty();

      if (sidOut != null && sidBundleTunes.isEmpty()) {
        asmForSid = asmOut != null ? asmOut : withExtension(sidOut, ".asm");
      }
      if (prgOut != null) {
        if (asmOut != null && asmForSid != null) {
          asmForPrg = withExtension(prgOut, ".asm");
        } else {
          asmForPrg = asmOut != null ? asmOut : withExtension(prgOut, ".asm");
        }
      }
      if (sidOut != null && prgOut != null && asmForSid != null && asmForPrg != null
          && asmForSid.equals(asmForPrg)) {
        asmForSid = withExtension(sidOut, ".sid.asm");
      }
      if (asmOut != null && prgOut == null && asmForSid == null) {
        asmForPrg = asmOut;
      }

      if (asmForPrg != null && !prgBundleExport && !asmOnlyPrgBundleExport) {
        deleteIfExists(asmForPrg);
        driver.writeStandaloneAsm(timed, asmForPrg);
        System.out.println("ASM: " + asmForPrg);
      }
      if (asmForSid != null && (asmForPrg == null || !asmForSid.equals(asmForPrg))) {
        deleteIfExists(asmForSid);
        driver.writeAsm(timed, asmForSid, false);
        System.out.println("ASM (SID): " + asmForSid);
      }

      Path prgForPrg = null;
      if (asmOnlyPrgBundleExport) {
        writePrgSelectorBundle(driver, exporter, sidBundleTunes, sidBundleSources, asmForPrg, null);
        System.out.println("ASM: " + asmForPrg);
      }
      if (prgOut != null) {
        prgForPrg = prgOut;
        if (prgBundleExport) {
          if (asmForPrg == null) {
            asmForPrg = withExtension(prgForPrg, ".asm");
          }
          writePrgSelectorBundle(driver, exporter, sidBundleTunes, sidBundleSources, asmForPrg, prgForPrg);
          System.out.println("ASM: " + asmForPrg);
          System.out.println("PRG: " + prgForPrg + " tunes=" + sidBundleTunes.size());
        } else {
          if (asmForPrg == null) {
            asmForPrg = withExtension(prgForPrg, ".asm");
            deleteIfExists(asmForPrg);
            driver.writeStandaloneAsm(timed, asmForPrg);
            System.out.println("ASM: " + asmForPrg);
          }
          deleteIfExists(prgForPrg);
          coreBytes = exporter.assembleWithCoreSize(asmForPrg, prgForPrg);
          System.out.println("PRG: " + prgForPrg);
          printProgramStats(driver, exporter, timed, prgForPrg, coreBytes);
        }
      }

      if (sidOut != null) {
        if (!driver.supportsSidExport()) {
          throw new IllegalStateException("Driver backend does not support SID export: " + driver.id());
        }
        if (sidBundleTunes.isEmpty()) {
          Path prgForSid = (prgForPrg != null && asmForSid != null && asmForSid.equals(asmForPrg))
              ? prgForPrg
              : withExtension(sidOut, ".prg");
          if (prgForPrg != null && prgForSid.equals(prgForPrg)
              && asmForSid != null && asmForPrg != null && !asmForSid.equals(asmForPrg)) {
            prgForSid = withExtension(sidOut, ".sid.prg");
          }
          if (asmForSid == null) {
            asmForSid = withExtension(sidOut, ".asm");
            deleteIfExists(asmForSid);
            driver.writeAsm(timed, asmForSid, false);
            System.out.println("ASM (SID): " + asmForSid);
          }
          if (prgForPrg == null || !prgForSid.equals(prgForPrg)) {
            deleteIfExists(prgForSid);
            coreBytes = exporter.assembleWithCoreSize(asmForSid, prgForSid);
            System.out.println("PRG (SID): " + prgForSid);
          }
          deleteIfExists(sidOut);
          exporter.writeSid(prgForSid, timed, sidOut, sidModel, driver.psidAddresses());
          System.out.println("SID: " + sidOut);
          printProgramStats(driver, exporter, timed, prgForSid, coreBytes);
          System.out.println("SID Size: " + Files.size(sidOut) + " bytes");
        } else {
          if (selectedTune > sidBundleTunes.size()) {
            System.err.println("TUNE " + selectedTune + " is not defined");
            System.exit(2);
            return;
          }
          if ("sidscore".equalsIgnoreCase(driver.id()) && exporter.supportsResidentBundle(sidBundleTunes)) {
            var stats = exporter.writeResidentSid(sidBundleTunes, sidOut, sidModel, selectedTune);
            System.out.println("SID (bundle): " + sidOut + " tunes=" + sidBundleTunes.size());
            System.out.println("SID Size: " + Files.size(sidOut) + " bytes");
            printResidentStats("SID", stats);
          } else {
            Path bundleDir = Files.createTempDirectory("sidscore-bundle-");
            List<Path> tunePrgs = new ArrayList<>();
            try {
              for (int i = 0; i < sidBundleTunes.size(); i++) {
                SIDScoreIR.TimedScore tune = sidBundleTunes.get(i);
                Path tuneAsm = bundleDir.resolve("tune-" + (i + 1) + ".asm");
                Path tunePrg = bundleDir.resolve("tune-" + (i + 1) + ".prg");
                driver.writeAsm(tune, tuneAsm, false);
                var size = exporter.assembleWithCoreSize(tuneAsm, tunePrg);
                tunePrgs.add(tunePrg);
                System.out.println("SID Tune " + (i + 1) + ": " + sidBundleSources.get(i));
                printTuneParts(driver, exporter, tune, size, prgImageBytes(tunePrg));
              }
              deleteIfExists(sidOut);
              exporter.writeSidBundle(tunePrgs, sidBundleTunes, sidOut, sidModel, driver.psidAddresses(), selectedTune);
              System.out.println("SID (bundle): " + sidOut + " tunes=" + sidBundleTunes.size());
              if (Files.exists(sidOut)) {
                System.out.println("SID Size: " + Files.size(sidOut) + " bytes");
                // PSID data offset is big endian. The embedded PRG starts with a little-endian load address.
                byte[] sid = Files.readAllBytes(sidOut);
                int offset = ((sid[6] & 255) << 8) | (sid[7] & 255);
                printMemory("SID image", (sid[offset] & 255) | ((sid[offset + 1] & 255) << 8), sid.length - offset - 2);
              }
            } finally {
              deleteRecursively(bundleDir);
            }
          }
        }
      }
      System.out.println();
    }

    if (loopPasses != 0) {
      var loop = timed.loop().orElseThrow();
      timed = timed.withLoop(new SIDScoreIR.FrameLoop(loop.start(), loop.end(), loopPasses));
    }

	// Play music (and optionally capture WAV)
	if (noPlay) {
		if (wavOut != null) {
			deleteIfExists(wavOut);
			new RealtimeAudioPlayer(sidModel, sidWaveforms).renderToWav(timed, wavOut);
			System.out.println("WAV: " + wavOut);
		}
	} else if (wavOut != null) {
		deleteIfExists(wavOut);
		new RealtimeAudioPlayer(sidModel, sidWaveforms).play(timed, wavOut);
		System.out.println("WAV: " + wavOut);
	} else if (midiEnabled) {
		RealtimeAudioPlayer player = new RealtimeAudioPlayer(sidModel, sidWaveforms);
		logMidi("opening MIDI input selector='" + printableMidiSelector(midiDeviceSelector) + "' map="
				+ formatMidiMap(midiVoiceMap));
		try (MidiInputRouter midi = MidiInputRouter.open(midiDeviceSelector, midiVoiceMap,
				message -> logMidi("event " + message))) {
			Thread shutdownHook = new Thread(() -> {
				player.stop();
				midi.close();
			}, "sidscore-midi-shutdown");
			Runtime.getRuntime().addShutdownHook(shutdownHook);
			try {
				logMidi("opened MIDI input '" + midi.deviceName() + "' map=" + formatMidiMap(midi.voiceChannelMap()));
				System.out.println("MIDI Input: " + midi.deviceName());
				System.out.println("MIDI Map: " + formatMidiMap(midi.voiceChannelMap()));
				System.out.println("MIDI playback active. Press Ctrl+C to stop.");
				player.play(timed, midi);
			} finally {
				try {
					Runtime.getRuntime().removeShutdownHook(shutdownHook);
				} catch (IllegalStateException ignored) {
					// JVM shutdown already in progress.
				}
			}
		} catch (Exception e) {
			logMidi("MIDI input failed: " + e.getMessage());
			System.err.println("MIDI input failed: " + e.getMessage());
			System.err.println("Use --list-midi-devices to see available MIDI inputs.");
			System.exit(1);
		}
	} else {
		new RealtimeAudioPlayer(sidModel, sidWaveforms).play(timed);
	}

  }

  private static void printScoreSummary(SIDScoreIR.ScoreIR scoreIR,
                                        SIDScoreIR.TimedScore timed,
                                        int selectedTune,
                                        List<SIDScoreIR.TimedScore> bundledTunes) {
    System.out.println("Selected tune: " + selectedTune);
    System.out.println("Title: " + timed.title().orElse("(none)"));
    System.out.println("Author: " + timed.author().orElse("(none)"));
    System.out.println("Released: " + timed.released().orElse("(none)"));
    System.out.println("Tempo: " + timed.tempoBpm() + " BPM");
    for (var change : timed.tempoChanges()) {
      System.out.println("  Tempo at tick " + change.tick() + ": " + change.tempoBpm() + " BPM");
    }
    System.out.println("Ticks: " + timed.ticksPerWhole() + " per whole note");
    System.out.println("System: " + timed.system());
    System.out.println("Voices: " + timed.voices().size());
    System.out.println();

    // --- Voice summaries ---
    for (int v = 1; v <= 3; v++) {
      SIDScoreIR.TimedVoice tv = timed.voices().get(v);
      if (tv == null) continue;
      int events = tv.events().size();
      int ticks = tv.events().stream().mapToInt(SIDScoreIR.TimedEvent::durationTicks).sum();
      System.out.println("VOICE " + v + ": events=" + events + " ticks=" + ticks);
    }

    Map<Integer, String> tunes = new TreeMap<>();
    tunes.put(1, scoreIR.title().orElse("(none)"));
    for (var entry : scoreIR.songs().entrySet()) {
      tunes.put(entry.getKey(), entry.getValue().title().orElse(scoreIR.title().orElse("(none)")));
    }
    for (var entry : scoreIR.subtunes().entrySet()) {
      tunes.put(entry.getKey(), "IMPORT " + entry.getValue());
    }
    for (int i = 0; i < bundledTunes.size(); i++) {
      tunes.put(i + 1, bundledTunes.get(i).title().orElse("(none)"));
    }
    System.out.println();
    System.out.println("Subtunes: " + tunes.size());
    for (var entry : tunes.entrySet()) {
      String selected = entry.getKey() == selectedTune ? " (selected)" : "";
      System.out.println("  " + entry.getKey() + ": " + entry.getValue() + selected);
    }
    System.out.println();
  }

  private static ParsedScore parseResolved(Path sourcePath) throws Exception {
    String src = Files.readString(sourcePath);

    SIDScoreLexer lexer = new SIDScoreLexer(CharStreams.fromString(src));
    CommonTokenStream tokens = new CommonTokenStream(lexer);
    SIDScoreParser parser = new SIDScoreParser(tokens);

    parser.removeErrorListeners();
    parser.addErrorListener(new ThrowingErrorListener());

    ParseTree tree = parser.file();
    ScoreBuildingListener builder = new ScoreBuildingListener(sourcePath);
    ParseTreeWalker.DEFAULT.walk(builder, tree);

    SIDScoreIR.ScoreIR scoreIR = builder.buildScoreIR();
    SIDScoreIR.Resolver.Result resolved = new SIDScoreIR.Resolver().resolve(scoreIR);
    return new ParsedScore(scoreIR, resolved);
  }

  private static SIDScoreIR.TimedScore resolveSelectedTune(Path sourcePath,
                                                           SIDScoreIR.ScoreIR scoreIR,
                                                           int tuneNumber) throws Exception {
    if (tuneNumber <= 1) {
      throw new IllegalArgumentException("Selected subtune must be >= 2 when resolving alternate tune bodies");
    }
    SIDScoreIR.SongIR inlineSong = scoreIR.songs().get(tuneNumber);
    if (inlineSong != null) {
      SIDScoreIR.ScoreIR inlineScoreIR = buildInlineSongScore(scoreIR, inlineSong);
      SIDScoreIR.Resolver.Result inlineResult = new SIDScoreIR.Resolver().resolve(inlineScoreIR);
      printWarnings(inlineResult, sourcePath + " [TUNE " + tuneNumber + "]");
      return inlineResult.timedScore();
    }

    Path externalTune = scoreIR.subtunes().get(tuneNumber);
    if (externalTune != null) {
      Path tunePath = externalTune.toAbsolutePath().normalize();
      ParsedScore extra = parseResolved(tunePath);
      printWarnings(extra.resolved(), tunePath.toString());
      return extra.resolved().timedScore();
    }

    throw new IllegalStateException("TUNE " + tuneNumber + " is not defined");
  }

  private static void printWarnings(SIDScoreIR.Resolver.Result result, String sourceLabel) {
    var warnings = result.diagnostics().messages().stream()
        .filter(m -> m.severity() == SIDScoreIR.Diagnostics.Severity.WARNING)
        .collect(Collectors.toList());
    if (warnings.isEmpty()) {
      return;
    }
    System.out.println("Warnings (" + sourceLabel + "):");
    for (var w : warnings) {
      System.out.println("  - " + w.text());
    }
    System.out.println();
  }

  private static int maxSongNumber(Map<Integer, SIDScoreIR.TimedScore> inlineSongs, Map<Integer, Path> externalSongs) {
    int inlineMax = inlineSongs.isEmpty() ? 1 : inlineSongs.keySet().stream().max(Integer::compareTo).orElse(1);
    int externalMax = externalSongs.isEmpty() ? 1 : externalSongs.keySet().stream().max(Integer::compareTo).orElse(1);
    return Math.max(inlineMax, externalMax);
  }

  private static void validateContiguousSongs(Map<Integer, SIDScoreIR.TimedScore> inlineSongs,
                                              Map<Integer, Path> externalSongs) {
    if (inlineSongs.isEmpty() && externalSongs.isEmpty()) {
      return;
    }
    int expected = 1;
    int max = maxSongNumber(inlineSongs, externalSongs);
    while (expected <= max) {
      if (expected != 1 && !inlineSongs.containsKey(expected) && !externalSongs.containsKey(expected)) {
        throw new IllegalStateException("Subtune numbers must be contiguous starting at 1 (missing tune " + expected + ")");
      }
      expected += 1;
    }
  }

  private static SIDScoreIR.ScoreIR buildInlineSongScore(SIDScoreIR.ScoreIR base, SIDScoreIR.SongIR song) {
    int tempo = song.tempoBpm().isPresent() ? song.tempoBpm().getAsInt() : base.tempoBpm();
    Map<String, SIDScoreIR.EffectIR> effects = new LinkedHashMap<>();
    if (!song.effects().isEmpty()) {
      effects.putAll(song.effects());
    } else {
      effects.putAll(base.effects());
      effects.putAll(song.effects());
    }
    return new SIDScoreIR.ScoreIR(
        song.title().isPresent() ? song.title() : base.title(),
        song.author().isPresent() ? song.author() : base.author(),
        song.released().isPresent() ? song.released() : base.released(),
        tempo,
        song.timeSig().isPresent() ? song.timeSig() : base.timeSig(),
        song.system().isPresent() ? song.system() : base.system(),
        song.defaultSwing().isPresent() ? song.defaultSwing().get() : base.defaultSwing(),
        base.tables(),
        base.instruments(),
        java.util.Collections.unmodifiableMap(effects),
        song.voices(),
        Map.of(),
        Map.of(), song.loop());
  }

  private static void deleteRecursively(Path path) throws Exception {
    if (path == null || !Files.exists(path)) {
      return;
    }
    try (var stream = Files.walk(path)) {
      var paths = stream
          .sorted((a, b) -> Integer.compare(b.getNameCount(), a.getNameCount()))
          .toList();
      for (Path p : paths) {
        Files.deleteIfExists(p);
      }
    }
  }

  private static void writePrgSelectorBundle(SidDriverBackend driver,
                                             SIDScoreExporter exporter,
                                             List<SIDScoreIR.TimedScore> tunes,
                                             List<String> sources,
                                             Path outAsm,
                                             Path outPrg) throws Exception {
    if (outAsm == null && outPrg == null) {
      throw new IllegalArgumentException("PRG selector export requires ASM or PRG output");
    }
    deleteIfExists(outAsm);
    deleteIfExists(outPrg);
    if ("sidscore".equalsIgnoreCase(driver.id()) && exporter.supportsResidentBundle(tunes)) {
      var stats = exporter.writeResidentPrg(tunes, outAsm, outPrg);
      if (outPrg != null) printResidentStats("PRG", stats);
      return;
    }
    Path bundleDir = Files.createTempDirectory("sidscore-prg-selector-");
    List<OptionalInt> cores = new ArrayList<>();
    List<Path> tunePrgs = new ArrayList<>();
    try {
      for (int i = 0; i < tunes.size(); i++) {
        SIDScoreIR.TimedScore tune = tunes.get(i);
        Path tuneAsm = bundleDir.resolve("tune-" + (i + 1) + ".asm");
        Path tunePrg = bundleDir.resolve("tune-" + (i + 1) + ".prg");
        driver.writeAsm(tune, tuneAsm, true);
        var core = exporter.assembleWithCoreSize(tuneAsm, tunePrg);
        cores.add(core);
        tunePrgs.add(tunePrg);
        String source = i < sources.size() ? sources.get(i) : "TUNE " + (i + 1);
        System.out.println("PRG Tune " + (i + 1) + ": " + source);
        if (outPrg == null) printTuneParts(driver, exporter, tune, core, prgImageBytes(tunePrg));
      }
      if (outPrg != null) {
        var stats = exporter.writePrgBundleWithStats(tunePrgs, tunes, outAsm, outPrg, driver.psidAddresses());
        printProgramBundleStats(driver, exporter, outPrg, tunes, cores, stats);
      } else {
        exporter.writePrgBundleAsm(tunePrgs, tunes, outAsm, driver.psidAddresses());
      }
    } finally {
      deleteRecursively(bundleDir);
    }
  }

  private static Path withExtension(Path path, String ext) {
    String name = path.getFileName().toString();
    int dot = name.lastIndexOf('.');
    String base = dot >= 0 ? name.substring(0, dot) : name;
    String newName = base + ext;
    Path parent = path.getParent();
    return parent == null ? Path.of(newName) : parent.resolve(newName);
  }

  private static void deleteIfExists(Path path) throws Exception {
    if (path == null) return;
    if (Files.exists(path)) {
      if (Files.isDirectory(path)) {
        throw new IllegalStateException("Output path is a directory: " + path);
      }
      Files.delete(path);
    }
  }

  private static void printDrivers(SidDriverRegistry registry) {
    System.out.println("Available driver backends:");
    for (SidDriverBackend backend : registry.list()) {
      System.out.println("  - " + backend.id() + ": " + backend.description());
    }
  }

  private static void printMidiDevices() {
    List<MidiInputRouter.InputDevice> devices = MidiInputRouter.listInputDevices();
    if (devices.isEmpty()) {
      System.out.println("No MIDI input devices found.");
      return;
    }
    System.out.println("Available MIDI input devices:");
    for (MidiInputRouter.InputDevice device : devices) {
      System.out.println("  [" + device.index() + "] " + device.displayName()
          + " selector='" + device.displayName() + "'"
          + " (name='" + device.name() + "', vendor='" + device.vendor()
          + "', description='" + device.description() + "', version='" + device.version() + "')");
    }
  }

  private static void runMidiProbe(String[] args) throws Exception {
    String selector = null;
    Map<Integer, Integer> midiVoiceMap = MidiInputRouter.defaultVoiceChannelMap();
    int seconds = 10;
    boolean all = false;
    for (int i = 0; i < args.length; i++) {
      switch (args[i]) {
        case "--midi-device" -> {
          if (i + 1 >= args.length) {
            System.err.println(USAGE);
            System.exit(2);
          }
          selector = args[++i];
        }
        case "--midi-map" -> {
          if (i + 1 >= args.length) {
            System.err.println(USAGE);
            System.exit(2);
          }
          midiVoiceMap = MidiInputRouter.parseVoiceChannelMap(args[++i]);
        }
        case "--seconds" -> {
          if (i + 1 >= args.length) {
            System.err.println(USAGE);
            System.exit(2);
          }
          seconds = Math.max(1, Integer.parseInt(args[++i]));
        }
        case "--all" -> all = true;
        default -> {
          System.err.println(USAGE);
          System.exit(2);
        }
      }
    }
    if (all && selector != null) {
      System.err.println("--midi-probe uses either --all or --midi-device, not both");
      System.exit(2);
    }
    List<String> selectors = new ArrayList<>();
    if (all) {
      List<MidiInputRouter.InputDevice> devices = MidiInputRouter.listInputDevices();
      if (devices.isEmpty()) {
        System.out.println("No MIDI input devices found.");
        return;
      }
      for (MidiInputRouter.InputDevice device : devices) {
        selectors.add(Integer.toString(device.index()));
      }
    } else {
      if (selector == null && MidiInputRouter.listInputDevices().isEmpty()) {
        System.out.println("No MIDI input devices found.");
        return;
      }
      selectors.add(selector);
    }

    List<MidiInputRouter> routers = new ArrayList<>();
    try {
      for (String probeSelector : selectors) {
        String label = printableMidiSelector(probeSelector);
        logMidi("probe opening selector='" + label + "' map=" + formatMidiMap(midiVoiceMap));
        MidiInputRouter router = MidiInputRouter.open(probeSelector, midiVoiceMap,
            message -> logMidi("probe [" + label + "] " + message));
        routers.add(router);
        System.out.println("MIDI Probe Input: " + router.deviceName() + " selector='" + label + "'");
      }
      System.out.println("MIDI probe active for " + seconds + "s. Press keys or move controls now.");
      Thread.sleep(seconds * 1000L);
    } finally {
      for (MidiInputRouter router : routers) {
        router.close();
      }
    }
  }

  private static String formatMidiMap(Map<Integer, Integer> voiceChannelMap) {
    return voiceChannelMap.entrySet().stream()
        .map(e -> "voice " + e.getKey() + " <- channel " + e.getValue())
        .collect(Collectors.joining(", "));
  }

  private static void logMidi(String message) {
    System.out.println("[sidscore-midi] " + message);
    System.out.flush();
  }

  private static String printableMidiSelector(String selector) {
    return selector == null || selector.isBlank() ? "<default>" : selector;
  }

  private static void printResidentStats(String format, SIDScoreExporter.BundleStats stats) {
    printMemory(format + " image", stats.load(), stats.bytes());
    System.out.printf("Resident module: %d bytes, %s wrapper: %d bytes%n",
        stats.module(), format, stats.bytes() - stats.module());
    if (stats.music() >= 0) {
      System.out.printf("  Runtime player: %d bytes, music data: %d bytes, effect data: %d bytes%n",
          stats.module() - stats.music() - stats.effects(), stats.music(), stats.effects());
    }
    System.out.printf("Runtime RAM: %d bytes (resident image)%n", stats.bytes());
  }

  private static void printMemory(String name, int start, long bytes) {
    long end = start + bytes - 1;
    System.out.printf("%s RAM: %d bytes ($%04X-$%04X)%s%n", name, bytes, start, end,
        end > 0xffff ? " exceeds C64 address space" : "");
  }

  private static void printTuneParts(SidDriverBackend driver, SIDScoreExporter exporter,
                                     SIDScoreIR.TimedScore tune, OptionalInt core, long imageBytes) {
    if (!"sidscore".equalsIgnoreCase(driver.id()) || core.isEmpty()) {
      System.out.println("  Runtime player size unavailable for " + driver.id());
      return;
    }
    var stats = exporter.estimateProgramStats(tune);
    int player = core.getAsInt() - stats.scoreBytes();
    String table = stats.noteFreqTableBytes() == 0 ? "" : " and " + stats.noteFreqTableBytes() + "-byte frequency table";
    System.out.printf("  Runtime player: %d bytes (includes state%s)%n", player, table);
    System.out.printf("  Score: %d bytes (events %d, tables %d), player + score: %d bytes%n",
        stats.scoreBytes(), stats.voiceEventBytes(), stats.tableBytes(), core.getAsInt());
    System.out.printf("  Launch, IRQ, display and padding: %d bytes%n", imageBytes - core.getAsInt());
  }

  private static long printImage(SidDriverBackend driver, Path prgPath) throws Exception {
    long bytes = prgImageBytes(prgPath);
    int load = read16le(prgPath);
    System.out.println("Compiled With Driver: " + driver.id());
    System.out.println("Program Size: " + bytes + " bytes (load $" + hex4(load) + ")");
    printMemory("Loaded image", load, bytes);
    return bytes;
  }

  private static void printProgramStats(SidDriverBackend driver, SIDScoreExporter exporter,
                                        SIDScoreIR.TimedScore timed, Path prgPath, OptionalInt core) throws Exception {
    long bytes = printImage(driver, prgPath);
    printTuneParts(driver, exporter, timed, core, bytes);
  }

  private static void printProgramBundleStats(SidDriverBackend driver, SIDScoreExporter exporter, Path path,
                                              List<SIDScoreIR.TimedScore> tunes, List<OptionalInt> cores,
                                              SIDScoreExporter.SelectorStats stats) throws Exception {
    long bytes = printImage(driver, path);
    int packed = 0, largest = 0;
    System.out.println("PRG Selector: tunes=" + tunes.size());
    for (int i = 0; i < tunes.size(); i++) {
      var part = stats.tunes().get(i);
      packed += part.packedBytes();
      largest = Math.max(largest, part.unpackedBytes());
      String base = part.baseTune() == 0 ? "" : " (delta from tune " + part.baseTune() + ")";
      System.out.printf("Tune %d: %d packed bytes%s, %d bytes unpacked%n",
          i + 1, part.packedBytes(), base, part.unpackedBytes());
      printTuneParts(driver, exporter, tunes.get(i), cores.get(i), part.unpackedBytes());
    }
    // The loader moves whole pages from $0900. Only one unpacked tune is resident.
    int loader = 0x0900 - read16le(path);
    long relocated = bytes - loader;
    long pages = (relocated + 255) & ~255L;
    System.out.printf("PRG parts: loader %d, selector %d, packed tunes %d bytes%n",
        loader, relocated - packed, packed);
    printMemory("Unpacked tune slot", stats.copyAddress(), largest);
    printMemory("Relocated selector and packed tunes", stats.selectorAddress(), pages);
    System.out.printf("Runtime RAM: %d bytes (largest tune + page-rounded selector)%n", largest + pages);
  }

  private static long prgImageBytes(Path prgPath) throws Exception {
    byte[] bytes = Files.readAllBytes(prgPath);
    if (bytes.length < 2) {
      throw new IllegalStateException("PRG too small: " + prgPath);
    }
    return bytes.length - 2L;
  }

  private static int read16le(Path path) throws Exception {
    byte[] bytes = Files.readAllBytes(path);
    if (bytes.length < 2) {
      throw new IllegalStateException("File too small: " + path);
    }
    return (bytes[0] & 0xFF) | ((bytes[1] & 0xFF) << 8);
  }

  private static String hex4(int v) {
    return String.format("%04x", v & 0xFFFF);
  }

  /** ErrorListener that throws immediately on syntax errors. */
  static final class ThrowingErrorListener extends BaseErrorListener {
    @Override
    public void syntaxError(Recognizer<?, ?> recognizer,
                            Object offendingSymbol,
                            int line, int charPositionInLine,
                            String msg,
                            RecognitionException e) {
      throw new RuntimeException("Syntax error at " + line + ":" + charPositionInLine + " - " + msg, e);
    }
  }
}
