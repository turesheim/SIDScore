/**
 * Copyright (c) 2026 Torkild Ulvøy Resheim.
 * SPDX-License-Identifier: EPL-2.0
 */
package net.resheim.sidscore.export;

import java.util.List;

import net.resheim.sidscore.ir.SIDScoreIR.InstrumentIR;

/** A voice needs the union of features used by all of its instrument profiles. */
record VoiceFeatures(boolean gate, boolean wave, boolean pwmTable, boolean sweepUp, boolean sweepDown,
		boolean pitch, boolean vibrato, boolean filter,
		SequenceBank waveBank, SequenceBank pitchBank) {
	static final VoiceFeatures ALL = new VoiceFeatures(true, true, true, true, true, true, true, true, null, null);

	static VoiceFeatures of(List<InstrumentIR> profiles, SequenceBank waveBank, SequenceBank pitchBank) {
		return new VoiceFeatures(profiles.stream().anyMatch(i -> i.gateSeq().isPresent()),
				profiles.stream().anyMatch(i -> i.waveSeq().isPresent()),
				profiles.stream().anyMatch(i -> i.pwSeq().isPresent()),
				profiles.stream().anyMatch(i -> i.pwSweep() > 0),
				profiles.stream().anyMatch(i -> i.pwSweep() < 0),
				profiles.stream().anyMatch(i -> i.pitchSeq().isPresent()),
				profiles.stream().anyMatch(i -> i.vibrato().active()),
				profiles.stream().anyMatch(i -> i.filterModeMask() != 0), waveBank, pitchBank);
	}

	boolean pwm() { return pwmTable || sweepUp || sweepDown; }

	void appendCalls(StringBuilder out, String voice, String action, boolean includeVibrato) {
		if (gate) out.append("  jsr " + voice + "_gateseq_" + action + "\n");
		if (wave) out.append("  jsr " + voice + "_waveseq_" + action + "\n");
		if (pwm()) out.append("  jsr " + voice + "_pwm_" + action + "\n");
		if (pitch) out.append("  jsr " + voice + "_pitchseq_" + action + "\n");
		if (vibrato && includeVibrato) out.append("  jsr " + voice + "_vibseq_" + action + "\n");
		if (filter) out.append("  jsr " + voice + "_filterseq_" + action + "\n");
	}

	void resetPitch(StringBuilder out, String voice) {
		if (pitch) out.append("  jsr " + voice + "_pitchseq_reset\n");
		if (vibrato) out.append("  jsr " + voice + "_vibseq_reset\n");
	}

	void appendState(StringBuilder out, String voice, boolean compact) {
		if (pwm()) {
			words(out, voice, "pw_base", "pw", "pw_sweep");
			if (sweepDown) words(out, voice, "pw_min");
			if (sweepUp) words(out, voice, "pw_max");
			if (pwmTable) words(out, voice, "pw_cnt");
			bytes(out, voice, "pw_idx");
		}
		if (compact) bytes(out, voice, "ctrl_base");
		bytes(out, voice, "ctrl", "note_base");
		if (wave) {
			if (waveBank == null) {
				bytes(out, voice, "wave_base", "wave_bits", "wave_ctrl", "wave_note", "wave_mode");
				words(out, voice, "wave_cnt");
			}
			bytes(out, voice, "wave_idx");
		}
		if (gate) {
			words(out, voice, "gate_cnt");
			bytes(out, voice, "gate_idx");
		}
		if (gate || (wave && waveBank == null)) bytes(out, voice, "gate_on");
		if (pitch) {
			if (pitchBank == null) words(out, voice, "pitch_cnt");
			else bytes(out, voice, "pitch_cnt");
			bytes(out, voice, "pitch_idx", "pitch_off");
		}
		if (vibrato) {
			bytes(out, voice, "vib_cnt");
			words(out, voice, "vib_ptr", "vib_off");
		}
		bytes(out, voice, "active", "noise");
		if (filter) {
			words(out, voice, "filter_base", "filter_cutoff");
			bytes(out, voice, "filter_res", "filter_mode");
			words(out, voice, "filter_cnt");
			bytes(out, voice, "filter_idx");
		}
	}

	private static void words(StringBuilder out, String voice, String... names) {
		for (String name : names) out.append(voice + "_" + name + ":\n  .word 0\n");
	}

	private static void bytes(StringBuilder out, String voice, String... names) {
		for (String name : names) out.append(voice + "_" + name + ":\n  .byte 0\n");
	}
}
