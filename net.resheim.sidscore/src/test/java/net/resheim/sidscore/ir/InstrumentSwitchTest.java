/**
 * Copyright (c) 2026 Torkild Ulvøy Resheim.
 * SPDX-License-Identifier: EPL-2.0
 */
package net.resheim.sidscore.ir;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import org.antlr.v4.runtime.CharStreams;
import org.antlr.v4.runtime.CommonTokenStream;
import org.antlr.v4.runtime.tree.ParseTreeWalker;
import org.junit.Test;

import net.resheim.sidscore.parser.SIDScoreLexer;
import net.resheim.sidscore.parser.SIDScoreParser;
import net.resheim.sidscore.sid.SidModel;
import net.resheim.sidscore.sid.SidWaveforms;

public class InstrumentSwitchTest {
	private static final String HEADER = """
			TEMPO 120
			INSTR lead WAVE=PULSE ADSR=0,4,10,4 PW=$0800
			INSTR bass WAVE=SAW ADSR=2,3,8,5 GATE=LEGATO
			INSTR drum WAVE=NOISE ADSR=0,0,15,0
			""";

	@Test
	public void bareInstrumentNamesAreEquivalentToExplicitChanges() {
		String explicit = "VOICE 1 lead: O4 L8 ( C INSTR=comet D INSTR=lead )x2 "
				+ "(leg) E INSTR=comet F (end) INSTR=drum X INSTR=lead G\n"
				+ "INSTR comet WAVE=TRI ADSR=0,0,15,0";
		String body = explicit.replace("INSTR=", "");
		assertEquals(resolve(explicit).voices().get(1).events(), resolve(body).voices().get(1).events());
	}

	@Test
	public void bareNamesMustMatchAnInstrumentExactly() {
		for (String name : List.of("missing", "Bass", "shape")) {
			var error = assertThrows(IllegalStateException.class, () -> parse(
					"TABLE wave shape { TRI HOLD }\nTUNE 2 { VOICE 1 lead: C " + name + " D }"));
			assertTrue(error.getMessage().contains("TUNE 2 VOICE 1 references undefined instrument: " + name));
		}
		assertThrows(IllegalStateException.class, () -> resolve("VOICE 1 lead: C bass & C"));
		assertThrows(ScoreBuildingListener.ValidationException.class, () -> resolve("VOICE 1 lead: T{ C bass D E }"));
	}

	@Test
	public void changesPersistThroughRepeatsAndLegatoWithoutConsumingTime() {
		var score = resolve("VOICE 1 lead: L4 ( C INSTR=bass D INSTR=lead )x2 "
				+ "(leg) E INSTR=bass F G (end) A\nVOICE 2 lead: B");
		var events = score.voices().get(1).events();
		assertEquals(List.of("lead", "bass", "lead", "bass", "lead", "bass", "bass", "bass"),
				events.stream().map(e -> e.instrument().orElseThrow().name()).toList());
		assertEquals(384, events.stream().mapToInt(SIDScoreIR.TimedEvent::durationTicks).sum());
		assertEquals("lead", score.voices().get(2).events().get(0).instrument().orElseThrow().name());
		var frames = FrameEventCompiler.compileVoice(score.voices().get(1), score);
		assertTrue(frames.stream().anyMatch(e -> e.instrument() != null && e.instrument().name().equals("bass")
				&& (e.ctrl() & 0xf0) == 0x20));
		// Instrument changes force an attack even inside legato.
		assertEquals(0, frames.get(1).ctrl() & 1);
		assertEquals("bass", frames.get(1).instrument().name());
	}

	@Test
	public void validatesNoiseAgainstActiveInstrumentIncludingRepeatIterations() {
		resolve("VOICE 1 lead: C INSTR=drum X INSTR=lead D");
		resolve("VOICE 1 drum: ( INSTR=lead C INSTR=drum X )x2");
		assertThrows(IllegalStateException.class, () -> resolve("VOICE 1 drum: X INSTR=lead X"));
		assertThrows(IllegalStateException.class, () -> resolve("VOICE 1 drum: ( X INSTR=lead C )x2"));
		assertThrows(IllegalStateException.class, () -> resolve("VOICE 1 lead: INSTR=missing C"));
	}

	@Test
	public void rejectsTiesAcrossChangesAndStateChangesInTuplets() {
		assertThrows(IllegalStateException.class, () -> resolve("VOICE 1 lead: C INSTR=bass & C"));
		assertThrows(ScoreBuildingListener.ValidationException.class,
				() -> resolve("VOICE 1 lead: T{ C INSTR=bass D E }"));
		assertEquals(1, resolve("VOICE 1 lead: C INSTR=lead & C").voices().get(1).events().size());
	}

	@Test
	public void instrumentDefinitionAfterVoiceIsUnambiguousAndForwardReferencesWork() {
		var score = resolve("VOICE 1 lead: C INSTR=later D\nINSTR later WAVE=TRI ADSR=0,0,15,0");
		assertEquals("later", score.voices().get(1).events().get(1).instrument().orElseThrow().name());
	}

	@Test
	public void realtimeRuntimeLoadsAndRestoresInstrumentAndTables() {
		var score = resolve("TABLE wave shape { TRI HOLD }\n"
				+ "INSTR shaped WAVE=SAW ADSR=0,0,15,0 WAVESEQ=shape PW=$0200\n"
				+ "VOICE 1 lead: C4 INSTR=shaped D4 INSTR=lead E4");
		var voice = score.voices().get(1);
		var runtime = new RealtimeAudioPlayer.VoiceRuntime(1, voice.instrument(),
				FrameEventCompiler.compileVoice(voice, score), 985248.0, 50.124542, score.tables(),
				new RealtimeAudioPlayer.FilterRuntime(50.124542), SidWaveforms.loadTables(SidModel.MOS6581, null), null);
		for (int frame = 0; frame < 75; frame++) {
			float sampleRate = (float) 50.124542;
			runtime.prepareSample(sampleRate);
			runtime.advanceOsc(sampleRate);
			runtime.renderSample(sampleRate, false);
			if (frame == 0 || frame == 26 || frame == 51) {
				assertEquals(frame == 26 ? SIDScoreIR.Wave.TRI.mask : SIDScoreIR.Wave.PULSE.mask,
						runtime.snapshot(1).waveMask());
				assertEquals(frame == 26 ? 0x0200 : 0x0800, runtime.snapshot(1).pulseWidth());
			}
		}
	}

	@Test
	public void switchedInstrumentTablesAndGateMinimumAreValidatedAndCompiled() {
		assertThrows(IllegalStateException.class, () -> resolve(
				"INSTR bad WAVE=PULSE ADSR=0,0,15,0 WAVESEQ=missing\nVOICE 1 lead: C INSTR=bad D"));
		var score = resolve("INSTR slow WAVE=TRI ADSR=0,0,15,0 GATEMIN=30 SYNC=ON RING=ON\n"
				+ "VOICE 1 lead: C64 INSTR=slow D64");
		var frames = FrameEventCompiler.compileVoice(score.voices().get(1), score);
		assertEquals(1, frames.get(1).frames());
		assertEquals(0, frames.get(1).ctrl() & 1);
		assertEquals("slow", frames.get(2).instrument().name());
		assertEquals(30, frames.get(2).frames());
		assertEquals(0x17, frames.get(2).ctrl());
	}

	@Test
	public void tuneInstrumentSelectionsAreIndependent() {
		var score = parse("VOICE 1 lead: C INSTR=bass D\nTUNE 2 { VOICE 1 lead: E INSTR=drum X }");
		var tune = new SIDScoreIR.ScoreIR(score.title(), score.author(), score.released(), score.tempoBpm(),
				score.timeSig(), score.system(), score.defaultSwing(), score.tables(), score.instruments(),
				score.effects(), score.songs().get(2).voices(), Map.of(), Map.of());
		assertEquals("drum", new SIDScoreIR.Resolver().resolve(tune).timedScore().voices().get(1)
				.events().get(1).instrument().orElseThrow().name());
	}

	@Test
	public void patternsExpandWithCallerStateAndCarryChangesForward() {
		var named = resolve("""
				VOICE 1 lead: O3 L4 @part A
				VOICE 2 bass: O5 L8 @part B
				PATTERN part { @pair > L16 lead (leg) (@pair)x2 (end) }
				PATTERN pair { C bass D }
				""");
		var inline = resolve("""
				VOICE 1 lead: O3 L4 C bass D > L16 lead (leg) (C bass D)x2 (end) A
				VOICE 2 bass: O5 L8 C bass D > L16 lead (leg) (C bass D)x2 (end) B
				""");
		assertEquals(inline, named);
	}

	@Test
	public void declarationsAreSilentAndCallsUseOrdinaryVoiceRules() {
		assertEquals(resolve("VOICE 1 lead: C"),
				resolve("PATTERN unused { TEMPO 80 SWING 60 D } VOICE 1 lead: C"));
		assertEquals(resolve("VOICE 1 lead: C & C T{ E F G } TEMPO 90 drum X R"),
				resolve("PATTERN trip { E F G } PATTERN tail { & C T{ @trip } TEMPO 90 drum X R } VOICE 1 lead: C @tail"));
		assertThrows(ScoreBuildingListener.ValidationException.class,
				() -> resolve("PATTERN state { L4 C D E } VOICE 1 lead: T{ @state }"));
		assertEquals(1, resolve("INSTR PATTERN WAVE=TRI ADSR=0,0,15,0 VOICE 1 lead: PATTERN C")
				.voices().get(1).events().size());
	}

	@Test
	public void rejectsInvalidPatternGraphsWithSourceLocations() {
		for (String body : List.of("PATTERN riff { C } PATTERN riff { D }", "VOICE 1 lead: @missing",
				"PATTERN riff { @riff }", "PATTERN one { (@two)x2 } PATTERN two { @one }",
				"PATTERN local { C } TUNE 2 { VOICE 1 lead: @local }",
				"PATTERN huge { (C)x1000001 } VOICE 1 lead: @huge")) {
			var error = assertThrows(ScoreBuildingListener.ValidationException.class, () -> parse(body));
			assertEquals(5, error.line);
			assertTrue(error.col > 0);
		}
	}

	private static SIDScoreIR.TimedScore resolve(String body) {
		return new SIDScoreIR.Resolver().resolve(parse(body)).timedScore();
	}

	private static SIDScoreIR.ScoreIR parse(String body) {
		var parser = new SIDScoreParser(new CommonTokenStream(new SIDScoreLexer(CharStreams.fromString(HEADER + body))));
		var tree = parser.file();
		assertEquals(0, parser.getNumberOfSyntaxErrors());
		var builder = new ScoreBuildingListener(Path.of("instrument-switch.sidscore").toAbsolutePath());
		ParseTreeWalker.DEFAULT.walk(builder, tree);
		return builder.buildScoreIR();
	}
}
