/**
 * Copyright (c) 2026 Torkild Ulvøy Resheim.
 * SPDX-License-Identifier: EPL-2.0
 */
package net.resheim.sidscore.export;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import org.antlr.v4.runtime.CharStreams;
import org.antlr.v4.runtime.CommonTokenStream;
import org.antlr.v4.runtime.tree.ParseTreeWalker;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import net.resheim.sidscore.ir.SIDScoreIR;
import net.resheim.sidscore.ir.SIDScoreIR.TimedScore;
import net.resheim.sidscore.ir.ScoreBuildingListener;
import net.resheim.sidscore.parser.SIDScoreLexer;
import net.resheim.sidscore.parser.SIDScoreParser;

public class VoiceCompressionTest {
	@Rule public TemporaryFolder folder = new TemporaryFolder();

	static TimedScore score(Path path) throws Exception {
		var lexer = new SIDScoreLexer(CharStreams.fromPath(path));
		var parser = new SIDScoreParser(new CommonTokenStream(lexer));
		var builder = new ScoreBuildingListener(path);
		ParseTreeWalker.DEFAULT.walk(builder, parser.file());
		assertEquals(0, parser.getNumberOfSyntaxErrors());
		return new SIDScoreIR.Resolver().resolve(builder.buildScoreIR()).timedScore();
	}

	private TimedScore fixture(String system, String body) throws Exception {
		Path source = folder.getRoot().toPath().resolve("test.sidscore");
		Files.writeString(source, """
				SYSTEM %s
				TEMPO 150
				SWING 60
				INSTR lead WAVE=PULSE ADSR=1,2,10,3 PW=$0600 GATE=RETRIGGER
				INSTR reed WAVE=TRI ADSR=0,2,10,1
				PATTERN inner { C D R E }
				PATTERN outer { @inner G A @inner }
				%s
				""".formatted(system, body));
		return score(source);
	}

	static void export(Path dir, TimedScore score, boolean packed, boolean module) throws Exception {
		String stem = packed ? "packed" : "inline";
		var exporter = new SIDScoreExporter(packed);
		Path asm = dir.resolve(stem + ".asm");
		Path prg = dir.resolve(stem + ".prg");
		exporter.writeAsm(score, asm);
		exporter.assemble(asm, prg);
		exporter.writeAsm(score, dir.resolve(stem + "-sid.asm"), false);
		Path player = dir.resolve(stem + "-sid.prg");
		exporter.assemble(dir.resolve(stem + "-sid.asm"), player);
		exporter.writeSid(player, score, dir.resolve(stem + ".sid"));
		if (module) {
			Path host = dir.resolve(stem + "-host.asm");
			Files.writeString(host, "*=$3000\n.word Score.init, Score.play, Score.effect_Ping\n"
					+ exporter.toModuleAsm(List.of(score, score), "Score"));
			exporter.assemble(host, dir.resolve(stem + ".module"));
		}
	}

	private void probe(String... args) throws Exception {
		Path root = Files.exists(Path.of("tools")) ? Path.of("") : Path.of("..");
		var cmd = new ArrayList<>(List.of("python3", root.resolve("tools/pattern_runtime_probe.py").toString(),
				folder.getRoot().toString()));
		cmd.addAll(List.of(args));
		Process process = new ProcessBuilder(cmd).redirectErrorStream(true).start();
		String output = new String(process.getInputStream().readAllBytes());
		assertEquals(output, 0, process.waitFor());
		System.out.print(output);
	}

	@Test public void comparePlayers() throws Exception {
		Path dir = folder.getRoot().toPath();
		for (String system : List.of("PAL", "NTSC")) {
			var tune = fixture(system, """
					LOOP FOREVER
					VOICE 1 lead: O4 L16 (@outer)x5 reed O3 L8 (@outer)x3
					VOICE 2 lead: O3 L16 (@inner)x12
					VOICE 3 lead: O5 L16 (@inner)x12
					EFFECT Ping {
					  VOICE 1 LENGTH 4 TICKS
					  WAVE=SAW ADSR=0,2,10,1 PITCH=C5 GATE=ON
					  GATE=OFF @3
					}
					""");
			export(dir, tune, false, true);
			export(dir, tune, true, true);
			long saved = Files.size(dir.resolve("inline.prg")) - Files.size(dir.resolve("packed.prg"));
			assertTrue(saved > 0);
			int streamSavings = new SIDScoreExporter(false).estimateProgramStats(tune).voiceEventBytes()
					- new SIDScoreExporter().estimateProgramStats(tune).voiceEventBytes();
			long moduleSavings = Files.size(dir.resolve("inline.module")) - Files.size(dir.resolve("packed.module"));
			assertTrue("decoder exceeds budget", streamSavings * 2L - moduleSavings <= 180);
			probe("1800", ".prg", ".sid", ".module");
		}
	}

	@Test public void compactCallsSurviveLoopsAndPageCrossings() throws Exception {
		var random = new java.util.Random(33);
		var body = new StringBuilder("LOOP FOREVER\nVOICE 1 lead: (");
		for (int i = 0; i < 230; i++) {
			body.append("CDEFGAB".charAt(random.nextInt(7))).append(8 << random.nextInt(3)).append(' ');
		}
		var tune = fixture("NTSC", body + ")x3");
		Path dir = folder.getRoot().toPath();
		export(dir, tune, false, false);
		export(dir, tune, true, false);
		var asm = Files.readString(dir.resolve("packed.asm"));
		assertTrue(asm.contains("compact semantic stream"));
		assertTrue(asm.contains("pattern_load:"));
		probe("7500", ".prg", ".sid");
	}

	@Test public void sweepsStartAtBaseAndClampWithoutWrapping() throws Exception {
		Path dir = folder.getRoot().toPath();
		for (String system : List.of("PAL", "NTSC")) {
			var tune = fixture(system, """
					INSTR down WAVE=PULSE ADSR=1,2,10,3 PW=$0010 PWMIN=$0004 PWMAX=$0400 PWSWEEP=-12
					INSTR up WAVE=PULSE ADSR=1,2,10,3 PW=$0100 PWMIN=$0010 PWMAX=$0120 PWSWEEP=+20
					VOICE 1 down: C1
					VOICE 2 up: C1
					VOICE 3 reed: C1
					""");
			var exporter = new SIDScoreExporter();
			Path asm = dir.resolve("sweep.asm");
			exporter.writeStandaloneAsm(tune, asm);
			var text = Files.readString(asm);
			assertTrue(text.contains("v1_pwm_update:"));
			assertTrue(!text.contains("v1_pw_max:") && !text.contains("v2_pw_min:"));
			assertTrue(!text.contains("v1_pw_cnt:") && !text.contains("v2_pw_cnt:"));
			assertTrue(!text.contains("v3_pwm_update:") && !text.contains("v3_pw_cnt:"));
			assertTrue(!text.contains("lda SID_RESFILT"));
			exporter.assemble(asm, dir.resolve("sweep.prg"));
			probe("sweep");
		}
	}

	@Test public void sharedSequencesMatchSeparatePlayersThroughSwitchesAndLoops() throws Exception {
		Path dir = folder.getRoot().toPath();
		for (int duration : List.of(1, 2)) {
			var tune = fixture("PAL", """
					LOOP FOREVER
					TABLE wave shape { SAW @%d TRI HOLD }
					TABLE pitch bend { -7 @%d +12 @1 LOOP }
					TABLE pitch fall { +5 @1 -1 HOLD }
					INSTR up WAVE=PULSE ADSR=0,2,8,3 PW=$0200 PWSWEEP=+100 WAVESEQ=shape PITCHSEQ=bend
					INSTR down WAVE=PULSE ADSR=0,2,8,3 PW=$0300 PWSWEEP=-50 PITCHSEQ=fall
					VOICE 1 up: O4 C4 down D4 reed E4 up F4
					EFFECT Ping {
					  VOICE 3 LENGTH 4 TICKS
					  WAVE=SAW ADSR=0,2,10,1 PITCH=C5 GATE=ON
					  GATE=OFF @3
					}
					""".formatted(duration, duration));
			var exporter = new SIDScoreExporter();
			for (boolean banked : List.of(false, true)) {
				String module = exporter.toModuleAsm(List.of(tune, tune), "Score", banked);
				assertEquals(banked && duration == 1, module.contains("pitch_next:"));
				assertEquals(banked && duration == 1, module.contains("wave_next:"));
				Path host = dir.resolve("steps.asm");
				Files.writeString(host, "*=$3000\n.word Score.init, Score.play, Score.effect_Ping\n" + module);
				exporter.assemble(host, dir.resolve(banked ? "packed.module" : "inline.module"));
			}
			probe("500", ".module");
		}
	}

	@Test public void instrumentTablesAdvanceOnTheSpecifiedFrame() throws Exception {
		Path dir = folder.getRoot().toPath();
		for (String system : List.of("PAL", "NTSC")) {
			var tune = fixture(system, """
					TABLE wave shape { SAW @1 TRI @2 PULSE HOLD }
					TABLE pitch roll { 0 @1 +12 @1 +7 @1 LOOP }
					TABLE gate chops { ON @1 OFF @2 ON HOLD }
					TABLE pw width { $0100 @1 $0200 @2 $0300 HOLD }
					TABLE filter sweep { $0100 @1 $0200 @2 $0300 HOLD }
					INSTR test WAVE=PULSE ADSR=0,2,8,3 WAVESEQ=shape PITCHSEQ=roll GATESEQ=chops
					  PWSEQ=width FILTER=LP CUTOFF=$0100 RES=2 FILTERSEQ=sweep
					VOICE 1 test: O4 C1
					""");
			var exporter = new SIDScoreExporter();
			Path asm = dir.resolve("tables.asm");
			exporter.writeStandaloneAsm(tune, asm);
			exporter.assemble(asm, dir.resolve("tables.prg"));
			probe("tables");
		}
	}

	@Test public void indexedInstrumentsAndVibratoIgnoreZeroPageContents() throws Exception {
		Path dir = folder.getRoot().toPath();
		for (String system : List.of("PAL", "NTSC")) {
			var tune = fixture(system, """
					INSTR swell WAVE=SAW ADSR=2,6,6,4 VIBRATO=8,16,24,6 FILTER=LP CUTOFF=$0200 RES=3
					INSTR slow WAVE=PULSE ADSR=0,4,8,2 PW=$0480 VIBRATO=5,16,1,0
					LOOP FOREVER
					VOICE 1 lead: O4 L8 (C swell D E slow F G reed A lead B)x6
					VOICE 2 reed: O3 L8 (@inner)x10
					""");
			export(dir, tune, false, false);
			export(dir, tune, true, false);
			String asm = Files.readString(dir.resolve("packed.asm"));
			assertTrue(asm.contains("event_column_0:"));
			assertTrue(asm.contains("v1_init_instrument:"));
			assertTrue(asm.contains("v1_vib_delta:"));
			assertTrue(Files.size(dir.resolve("packed.prg")) < Files.size(dir.resolve("inline.prg")));
			probe("1800", ".prg", ".sid");
		}
	}

	@Test public void vibratoFollowsPitchAndSharesOneCycleAcrossVoices() throws Exception {
		Path dir = folder.getRoot().toPath();
		for (String system : List.of("PAL", "NTSC")) {
			var tune = fixture(system, """
					TEMPO 60
					INSTR low WAVE=TRI ADSR=0,3,8,2 VIBRATO=0,16,64,16
					INSTR high WAVE=SAW ADSR=0,3,8,2 VIBRATO=4,16,64,16
					TABLE pitch jumps { 0 @8 +12 @8 -12 @8 LOOP }
					INSTR moving WAVE=TRI ADSR=0,3,8,2 VIBRATO=0,16,64,16 PITCHSEQ=jumps
					VOICE 1 low: O2 C1
					VOICE 2 high: O6 C1
					VOICE 3 moving: O4 C1
					""");
			var exporter = new SIDScoreExporter();
			Path asm = dir.resolve("vibrato.asm");
			exporter.writeStandaloneAsm(tune, asm);
			String text = Files.readString(asm);
			assertTrue(text.contains("vib_table_0_data:") && !text.contains("vib_table_1_data:"));
			assertEquals(3 * 4 + (3 + 16) * 2 + 4, exporter.estimateProgramStats(tune).tableBytes());
			Files.writeString(asm, text + "\n.word vib_scale\n");
			exporter.assemble(asm, dir.resolve("vibrato.prg"));
			probe("vibrato", system);
		}
	}

	@Test public void indexedEventsPreserveLongDurations() throws Exception {
		var tune = fixture("PAL", "TEMPO 40\nVOICE 1 lead: O4 (C1 reed D1 lead E1)x4");
		Path dir = folder.getRoot().toPath();
		export(dir, tune, false, false);
		export(dir, tune, true, false);
		assertTrue(Files.readString(dir.resolve("packed.asm")).contains("event_column_1:"));
		probe("1400", ".prg");
	}

	@Test public void selectorReconstructsEachPlayer() throws Exception {
		var exporter = new SIDScoreExporter();
		Path dir = folder.getRoot().toPath();
		List<TimedScore> tunes = new ArrayList<>();
		List<Path> programs = new ArrayList<>();
		for (int i = 0; i < 3; i++) {
			var tune = fixture("PAL", "VOICE 1 lead: O" + (3+i) + " L16 (@outer)x8");
			tunes.add(tune);
			var asm = dir.resolve("tune-" + i + ".asm");
			var prg = dir.resolve("tune-" + i + ".prg");
			exporter.writeAsm(tune, asm);
			exporter.assemble(asm, prg);
			programs.add(prg);
		}
		Path asm = dir.resolve("selector.asm");
		exporter.writePrgBundle(programs, tunes, asm, dir.resolve("selector.prg"), null);
		assertTrue(Files.readString(asm).contains("sidscore_selector_base:"));
		probe("selector");
	}

	@Test public void tinyStreamsStayInline() throws Exception {
		var tune = fixture("PAL", "VOICE 1 lead: @inner");
		var full = new SIDScoreExporter(false).toModuleAsm(tune, "Score");
		var specialized = new SIDScoreExporter().toModuleAsm(tune, "Score");
		assertTrue(!specialized.contains("pattern_load:"));
		assertEquals(full.substring(full.indexOf("v1_data:")), specialized.substring(specialized.indexOf("v1_data:")));
		assertTrue(specialized.length() < full.length());
	}

	@Test public void sharedRicochetPlayerMatchesSeparateEngines() throws Exception {
		Path root = Files.exists(Path.of("tools")) ? Path.of("") : Path.of("..");
		Path source = root.resolve("examples/games/Ricochet.sidscore").toAbsolutePath();
		var parser = new SIDScoreParser(new CommonTokenStream(new SIDScoreLexer(CharStreams.fromPath(source))));
		var builder = new ScoreBuildingListener(source);
		ParseTreeWalker.DEFAULT.walk(builder, parser.file());
		assertEquals(0, parser.getNumberOfSyntaxErrors());
		var tunes = new SIDScoreModuleExporter().resolveTunes(builder.buildScoreIR());
		assertEquals(12, tunes.size());
		var exporter = new SIDScoreExporter();
		Path dir = folder.getRoot().toPath();
		for (boolean shared : List.of(false, true)) {
			String name = shared ? "bank" : "separate";
			Path asm = dir.resolve(name + ".asm");
			Files.writeString(asm, "*=$1800\n.word Score.init, Score.play, Score.tune6.effect_Launch\n"
					+ exporter.toModuleAsm(tunes, "Score", shared));
			exporter.assemble(asm, dir.resolve(name + ".prg"));
		}
		// Compare identical hosts so the compression check scales with the arrangement.
		assertTrue(Files.size(dir.resolve("bank.prg")) < Files.size(dir.resolve("separate.prg")));
		probe("bank");
		exporter.writeResidentPrg(tunes, null, dir.resolve("all.prg"));
		exporter.writeResidentSid(tunes, dir.resolve("all.sid"), net.resheim.sidscore.sid.SidModel.MOS8580, 5);
		// Assemble the include at a different host address with no launcher or IRQ.
		Files.writeString(dir.resolve("music.asm"), exporter.toModuleAsm(tunes, "Score"));
		Path host = dir.resolve("host.asm");
		Files.writeString(host, "*=$4000\n.word Score.init, Score.play\n#import \"music.asm\"\n");
		exporter.assemble(host, dir.resolve("host.prg"));
		probe("resident");
	}
}
