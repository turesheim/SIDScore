/**
 * Copyright (c) 2026 Torkild Ulvøy Resheim.
 * SPDX-License-Identifier: EPL-2.0
 */
package net.resheim.sidscore.ir;

import static org.junit.Assert.assertEquals;

import java.nio.file.Files;
import java.nio.file.Path;

import org.antlr.v4.runtime.CharStreams;
import org.antlr.v4.runtime.CommonTokenStream;
import org.antlr.v4.runtime.tree.ParseTreeWalker;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import net.resheim.sidscore.export.SIDScoreExporter;
import net.resheim.sidscore.parser.SIDScoreLexer;
import net.resheim.sidscore.parser.SIDScoreParser;
import net.resheim.sidscore.sid.SidModel;
import net.resheim.sidscore.sid.SidWaveforms;

/** Compare the SRAP music engine with the assembled player at video frame midpoints. */
public class PlaybackFidelityTest {
	@Rule public TemporaryFolder folder = new TemporaryFolder();
	private static final Path ROOT = Files.exists(Path.of("tools")) ? Path.of("") : Path.of("..");

	@Test public void ricochetIntro() throws Exception {
		compare(ROOT.resolve("examples/games/Ricochet.sidscore"), 1610);
	}

	@Test public void ntscTablesAndFilter() throws Exception {
		Path source = folder.getRoot().toPath().resolve("tables.sidscore");
		Files.writeString(source, """
				SYSTEM NTSC
				TEMPO 120
				TABLE wave shape { SAW @1 TRI @2 PULSE HOLD }
				TABLE pw width { $0200 @1 $0400 @3 $0600 HOLD }
				TABLE filter sweep { $0100 @1 $0200 @2 $0300 HOLD }
				TABLE pitch roll { 0 @1 +7 @1 +12 @1 LOOP }
				INSTR lead WAVE=PULSE ADSR=0,2,8,3 WAVESEQ=shape PWSEQ=width FILTER=LP CUTOFF=$0100 RES=2 FILTERSEQ=sweep
				INSTR pad WAVE=TRI ADSR=1,2,10,3 VIBRATO=4,16,24,6
				INSTR bass WAVE=SAW ADSR=2,3,8,5 PITCHSEQ=roll
				VOICE 1 lead: O4 C1
				VOICE 2 pad: O5 C1
				VOICE 3 bass: O2 C1
				""");
		compare(source, 100);
	}

	private void compare(Path source, int frames) throws Exception {
		var parser = new SIDScoreParser(new CommonTokenStream(new SIDScoreLexer(CharStreams.fromPath(source))));
		var builder = new ScoreBuildingListener(source);
		ParseTreeWalker.DEFAULT.walk(builder, parser.file());
		assertEquals(0, parser.getNumberOfSyntaxErrors());
		var score = new SIDScoreIR.Resolver().resolve(builder.buildScoreIR()).timedScore();
		boolean pal = score.system() == SIDScoreIR.VideoSystem.PAL;
		double rate = pal ? 50.124542 : 60.098814;
		float sr = 88200;
		var filter = new RealtimeAudioPlayer.FilterRuntime(rate);
		var tables = SidWaveforms.loadTables(SidModel.MOS6581, null);
		var voices = new RealtimeAudioPlayer.VoiceRuntime[3];
		var osc = new RealtimeAudioPlayer.OscState[3];
		for (int i = 0; i < 3; i++) {
			var voice = score.voices().get(i + 1);
			voices[i] = new RealtimeAudioPlayer.VoiceRuntime(i + 1, voice.instrument(),
					FrameEventCompiler.compileVoice(voice, score), pal ? 985248 : 1022727, rate,
					score.tables(), filter, tables, null);
			score.loop().ifPresent(voices[i]::setLoop);
		}
		byte[] trace = new byte[frames * 26];
		int sample = 0;
		for (int frame = 0; frame < frames; frame++) {
			while (sample < Math.round((frame + 0.5) * sr / rate)) {
				for (var v : voices) v.prepareSample(sr);
				for (int i = 0; i < 3; i++) osc[i] = voices[i].advanceOsc(sr);
				double wet = 0;
				for (int i = 0; i < 3; i++) {
					var mod = osc[(i + 2) % 3];
					voices[i].applySync(mod.msbRise);
					double value = voices[i].renderSample(sr, mod.msb);
					if (voices[i].filterRoute()) wet += value;
				}
				filter.apply(wet, sr);
				sample++;
			}
			int offset = 26 * frame;
			int routes = 0, active = 0;
			for (int i = 0; i < 3; i++) {
				var v = voices[i].snapshot(i + 1);
				var env = voices[i].adsr();
				if (voices[i].activeEvent()) active |= 1 << i;
				int wave = v.waveMask();
				int ctrl = ((wave & 1) << 6) | ((wave & 2) << 4) | ((wave & 4) << 2) | ((wave & 8) << 4);
				if (voices[i].filterRoute()) routes |= 1 << i;
				trace[offset++] = (byte) v.freqReg();
				trace[offset++] = (byte) (v.freqReg() >> 8);
				trace[offset++] = (byte) v.pulseWidth();
				trace[offset++] = (byte) (v.pulseWidth() >> 8);
				trace[offset++] = (byte) (ctrl | ((v.flags() >> 1) & 7));
				trace[offset++] = (byte) (env.a() << 4 | env.d());
				trace[offset++] = (byte) (env.s() << 4 | env.r());
			}
			trace[offset++] = (byte) (filter.cutoff() & 7);
			trace[offset++] = (byte) (filter.cutoff() >> 3);
			trace[offset++] = (byte) (filter.resonance() << 4 | routes);
			trace[offset++] = (byte) (filter.modeMask() << 4 | 15);
			trace[offset] = (byte) active;
		}
		Path dir = folder.getRoot().toPath();
		Files.write(dir.resolve("srap.bin"), trace);
		var exporter = new SIDScoreExporter();
		Path asm = dir.resolve("test.asm");
		exporter.writeStandaloneAsm(score, asm);
		exporter.assemble(asm, dir.resolve("test.prg"));
		var process = new ProcessBuilder("python3", ROOT.resolve("tools/playback_fidelity.py").toString(),
				dir.toString()).redirectErrorStream(true).start();
		var log = new String(process.getInputStream().readAllBytes());
		assertEquals(log, 0, process.waitFor());
	}
}
