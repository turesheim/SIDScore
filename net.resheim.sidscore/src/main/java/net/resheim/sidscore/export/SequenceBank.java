/**
 * Copyright (c) 2026 Torkild Ulvøy Resheim.
 * SPDX-License-Identifier: EPL-2.0
 */
package net.resheim.sidscore.export;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.IntUnaryOperator;

import net.resheim.sidscore.ir.SIDScoreIR;

/** One-frame pitch or waveform steps. Index $ff disables the sequence.
 * Explicit successors allow different loops and holds to share one decoder. */
record SequenceBank(String kind, Map<String, Integer> starts, List<Integer> values, List<Integer> next) {
	static SequenceBank create(SIDScoreIR.TimedScore score, SIDScoreIR.TableType type, IntUnaryOperator encode) {
		boolean wave = type == SIDScoreIR.TableType.WAVE;
		Map<String, Integer> starts = new LinkedHashMap<>();
		List<Integer> values = new ArrayList<>(), next = new ArrayList<>();
		for (var table : score.tables().values()) {
			if (table.type() != type) continue;
			int first = values.size();
			if (table.steps().isEmpty() || first + table.steps().size() > 255) return null;
			starts.put(table.name(), first);
			for (var step : table.steps()) {
				if (!step.hold() && step.durationFrames() != 1) return null;
				if (wave && (!step.waveSet() || step.gate() != SIDScoreIR.TriState.UNSET
						|| step.sync() != SIDScoreIR.TriState.UNSET || step.ring() != SIDScoreIR.TriState.UNSET
						|| step.reset() || step.noteMode() != SIDScoreIR.NoteMode.NONE)) return null;
				int index = values.size();
				values.add(encode.applyAsInt(step.value()));
				boolean last = index + 1 == first + table.steps().size();
				// A held waveform stops writing. A held pitch keeps applying the
				// offset to the current note, including after a legato change.
				int hold = wave ? 255 : index;
				int successor = last ? (table.loop() ? first : hold) : index + 1;
				next.add(step.hold() ? hold : successor);
			}
		}
		return starts.isEmpty() ? null : new SequenceBank(wave ? "wave" : "pitch", starts, values, next);
	}

	void appendData(StringBuilder out) {
		out.append(kind + "_values:\n");
		SIDScoreExporter.EventDictionary.appendBytes(out, values);
		out.append(kind + "_next:\n");
		SIDScoreExporter.EventDictionary.appendBytes(out, next);
	}

	void select(InstrumentInit init, String voice, String table) {
		String name = voice + "_" + kind;
		init.operand("lda", Integer.toString(starts.getOrDefault(table, 255)));
		init.append("  sta " + name + "_first\n");
		// Waveforms wait for the next gate reset. Pitch can start in the
		// retrigger gap, with the original one-frame priming delay.
		if (kind.equals("pitch")) init.append("  sta " + name + "_idx\n");
	}

	String decoder(String voice) {
		String name = voice + "_" + kind;
		boolean pitch = kind.equals("pitch");
		StringBuilder out = new StringBuilder();
		out.append(name + "_first: .byte 255\n" + name + "seq_update:\n");
		out.append("  lda " + voice + "_active\n  beq !done+\n");
		if (pitch) {
			out.append("  lda " + voice + "_noise\n  bne !done+\n");
			out.append("  lda " + name + "_cnt\n  beq !+\n  dec " + name + "_cnt\n  rts\n!:\n");
		}
		out.append("  ldx " + name + "_idx\n  cpx #255\n  beq !done+\n");
		out.append("  lda " + kind + "_next,x\n  sta " + name + "_idx\n");
		if (pitch) {
			out.append("  lda pitch_values,x\n  sta " + name + "_off\n  jmp " + voice + "_apply_note\n");
		} else {
			out.append("  lda " + voice + "_ctrl\n  and #$0f\n  ora wave_values,x\n  sta " + voice + "_ctrl\n");
		}
		out.append("!done:\n  rts\n" + name + "seq_reset:\n");
		if (pitch) out.append("  lda #0\n  sta " + name + "_off\n  sta " + name + "_cnt\n");
		out.append("  lda " + name + "_first\n  sta " + name + "_idx\n  rts\n");
		return out.toString();
	}
}
