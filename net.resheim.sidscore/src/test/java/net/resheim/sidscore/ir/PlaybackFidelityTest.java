/**
 * Copyright (c) 2026 Torkild Ulvøy Resheim.
 * SPDX-License-Identifier: EPL-2.0
 */
package net.resheim.sidscore.ir;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.io.ByteArrayOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;

import org.antlr.v4.runtime.CharStreams;
import org.antlr.v4.runtime.CommonTokenStream;
import org.antlr.v4.runtime.tree.ParseTreeWalker;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import net.resheim.sidscore.export.SIDScoreExporter;
import net.resheim.sidscore.export.SIDScoreModuleExporter;
import net.resheim.sidscore.parser.SIDScoreLexer;
import net.resheim.sidscore.parser.SIDScoreParser;
import net.resheim.sidscore.sid.SidModel;
import net.resheim.sidscore.sid.SidWaveforms;

/** Compare the SRAP music engine with the assembled player at video frame midpoints. */
public class PlaybackFidelityTest {
	@Rule public TemporaryFolder folder = new TemporaryFolder();
	private static final Path ROOT = Files.exists(Path.of("tools")) ? Path.of("") : Path.of("..");

	@Test public void maximumCutoffRemainsStableAtZeroResonance() {
		var filter = new RealtimeAudioPlayer.FilterRuntime(50.124542);
		float rate = 88200f; // SRAP's normal 2x oversampling
		filter.activate(SIDScoreIR.FilterMode.LP.mask, 0x7ff, 0, null, rate);
		for (int i = 0; i < 44100; i++) {
			double input = (i % 200) / 100.0 - 1.0;
			assertTrue(Math.abs(filter.apply(input, rate)) < 2.0);
		}
		for (int i = 0; i < 1000; i++) filter.apply(0, rate);
		assertEquals(0.0, filter.apply(0, rate), 1e-8);
		filter.activate(0, 0, 0, null, rate);
		assertEquals(0.5, filter.apply(0.5, rate), 0.0);
	}

	@Test public void sustainFollowsSidEnvelopeCounter() {
		for (int value = 0; value <= 15; value++) {
			var env = new RealtimeAudioPlayer.Env();
			env.setAdsr(0, 0, value, 0);
			env.noteOn(true, false);
			for (int i = 0; i < 2048; i++) env.next(44100);
			assertEquals("Sustain " + value, value / 15.0, env.next(44100), 1e-6);
			env.noteOff();
			for (int i = 0; i < 2048; i++) env.next(44100);
			assertEquals(0.0, env.next(44100), 1e-6);
		}
	}

	@Test public void ricochetIntro() throws Exception {
		var title = parseScore(ROOT.resolve("examples/games/Ricochet.sidscore"));
		compare(title, 2300); // Includes the restart after 28 bars.
	}

	@Test public void instrumentChangesAndReleaseGaps() throws Exception {
		Path source = folder.getRoot().toPath().resolve("transitions.sidscore");
		Files.writeString(source, """
				SYSTEM PAL
				TEMPO 120
				TABLE wave edge { SAW @1 PULSE HOLD }
				INSTR bright WAVE=PULSE ADSR=0,3,10,8 PW=$0380 WAVESEQ=edge
				INSTR soft WAVE=TRI ADSR=3,5,4,2
				VOICE 1 bright: O4 L16 C C soft C R bright C C R2
				VOICE 2 soft: O4 L16 C bright C R soft C C C R2
				VOICE 3 soft: O4 L16 C R bright C C soft R C R2
				""");
		compare(source, 75);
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

	private static int waveBits(int wave) {
		return ((wave & 1) << 6) | ((wave & 2) << 4) | ((wave & 4) << 2) | ((wave & 8) << 4);
	}

	@Test public void ricochetLiveEffectsOverGameMusic() throws Exception {
		compareEffects(ROOT.resolve("examples/games/Ricochet.sidscore").toAbsolutePath(), 5, 11);
	}

	@Test public void effectEnvelopeDefaultsAndResetPulses() throws Exception {
		// Exercise constant ADSR, changing ADSR and the full frame format.
		for (String settings : new String[] { "ATTACK=2 RELEASE=3", "SUSTAIN=0 @2", "VOLUME=15" }) {
			Path source = folder.getRoot().toPath().resolve("effects.sidscore");
			Files.writeString(source, """
					SYSTEM PAL
					TEMPO 120
					INSTR lead WAVE=TRI ADSR=0,2,8,3
					VOICE 1 lead: O4 C1
					TUNE 2 {
					  EFFECT Probe {
					    VOICE 3
					    LENGTH 5 TICKS
					    WAVE=SAW FREQ=$1234 GATE=ON
					    %s
					    AT 1 { RESET WAVE=PULSE PW=$0600 }
					    AT 3 { GATE=OFF }
					    AT 4 { RESET }
					  }
					}
					""".formatted(settings));
			compareEffects(source, 1, 1);
		}
	}

	private void compareEffects(Path source, int tune, int expectedCount) throws Exception {
		Path dir = folder.getRoot().toPath();
		var parser = new SIDScoreParser(new CommonTokenStream(new SIDScoreLexer(CharStreams.fromPath(source))));
		var builder = new ScoreBuildingListener(source);
		ParseTreeWalker.DEFAULT.walk(builder, parser.file());
		assertEquals(0, parser.getNumberOfSyntaxErrors());
		var vectors = new StringBuilder("*=$2000\n.word Score.init, Score.play\n");
		var reference = new ByteArrayOutputStream();
		reference.write(tune);
		reference.write(expectedCount);
		int count = 0;
		for (var entry : builder.buildScoreIR().songs().entrySet()) {
			for (var effect : entry.getValue().effects().values()) {
				vectors.append(".word Score.tune").append(entry.getKey()).append(".effect_")
						.append(effect.name()).append("\n");
				var frames = RealtimeAudioPlayer.EffectRuntime.compileLiveEffect(effect, 985248);
				reference.write(frames.size());
				for (var f : frames) {
					reference.write(f.freqReg);
					reference.write(f.freqReg >> 8);
					reference.write(f.pw);
					reference.write(f.pw >> 8);
					reference.write(waveBits(f.waveMask) | (f.gate ? 1 : 0) | (f.sync ? 2 : 0)
							| (f.ring ? 4 : 0) | (f.reset ? 8 : 0));
					reference.write(f.attack << 4 | f.decay);
					reference.write(f.sustain << 4 | f.release);
				}
				count++;
			}
		}
		assertEquals(expectedCount, count);
		Files.write(dir.resolve("effects.bin"), reference.toByteArray());
		Path asm = dir.resolve("host.asm");
		Files.writeString(asm, vectors.append(new SIDScoreModuleExporter().generate(source, "Score")));
		new SIDScoreExporter().assemble(asm, dir.resolve("host.prg"));
		probe(dir);
	}

	private void compare(Path source, int frames) throws Exception {
		compare(parseScore(source), frames);
	}

	@Test public void ricochetHighScoreAcrossLoop() throws Exception {
		var base = parseScore(ROOT.resolve("examples/games/Ricochet.sidscore"));
		var song = base.songs().get(4);
		var initials = new SIDScoreIR.ScoreIR(song.title(), base.author(), base.released(),
				song.tempoBpm().orElseThrow(), base.timeSig(), base.system(), base.defaultSwing(),
				base.tables(), base.instruments(), song.effects(), song.voices(),
				java.util.Map.of(), java.util.Map.of(), song.loop());
		compare(initials, 800); // 770 frames and the first 30 after restarting.
	}

	private SIDScoreIR.ScoreIR parseScore(Path source) throws Exception {
		var parser = new SIDScoreParser(new CommonTokenStream(new SIDScoreLexer(CharStreams.fromPath(source))));
		var builder = new ScoreBuildingListener(source);
		ParseTreeWalker.DEFAULT.walk(builder, parser.file());
		assertEquals(0, parser.getNumberOfSyntaxErrors());
		return builder.buildScoreIR();
	}

	private void compare(SIDScoreIR.ScoreIR input, int frames) throws Exception {
		var score = new SIDScoreIR.Resolver().resolve(input).timedScore();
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
				int ctrl = waveBits(v.waveMask());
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
		Path host = dir.resolve("music.asm");
		String module = exporter.toModuleAsm(score, "Score");
		assertFalse(module.contains("sfx_owner"));
		Files.writeString(host, "*=$2000\n.word Score.init, Score.play\n" + module);
		exporter.assemble(host, dir.resolve("music.prg"));
		probe(dir);
	}

	private void probe(Path dir) throws Exception {
		var process = new ProcessBuilder("python3", ROOT.resolve("tools/playback_fidelity.py").toString(),
				dir.toString()).redirectErrorStream(true).start();
		var log = new String(process.getInputStream().readAllBytes());
		assertEquals(log, 0, process.waitFor());
	}
}
