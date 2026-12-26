/**
 * Copyright (c) 2026 Torkild Ulvøy Resheim.
 * SPDX-License-Identifier: EPL-2.0
 */
package net.resheim.sidscore.export;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

import net.resheim.sidscore.ir.SIDScoreIR;

/** Coordinates music state and effect ownership across every tune in a module. */
final class SIDScoreModuleAsmGenerator {
	private SIDScoreModuleAsmGenerator() {}

	static String generate(List<SIDScoreIR.TimedScore> tunes, String namespace,
			Function<SIDScoreIR.TimedScore, String> musicGenerator, boolean shared, boolean specialize) {
		if (tunes == null || tunes.isEmpty()) throw new IllegalArgumentException("At least one tune is required");
		if (namespace == null || !namespace.matches("[A-Za-z_][A-Za-z0-9_]*")) {
			throw new IllegalArgumentException("Invalid KickAssembler namespace: " + namespace);
		}
		if (tunes.size() > 254) throw new IllegalArgumentException("Embedded module supports at most 254 tunes");
		if (tunes.stream().allMatch(tune -> tune.effects().isEmpty())) {
			return musicOnly(tunes, namespace, musicGenerator, shared);
		}
		// A waveform RESET pulses TEST during decoding. Keep those modules
		// synchronous so the pulse never runs one frame early.
		boolean prepareAhead = tunes.stream().flatMap(t -> t.tables().values().stream())
				.flatMap(table -> table.steps().stream()).noneMatch(step -> step.reset());
		List<SIDScoreIR.EffectIR> effects = new ArrayList<>();
		List<SIDScoreIR.VideoSystem> systems = new ArrayList<>();
		StringBuilder out = new StringBuilder(".namespace ").append(namespace).append(" {\n");
		out.append(".const TMP_PTR = $fb\n");
		out.append("// A=1..").append(tunes.size()).append(" selects tune; invalid A selects tune 1.\n");
		out.append("// Shared effect ownership, zero-page $fb-$fc; host owns IRQ and placement.\n");
		out.append("init:\n  cmp #1\n  bcc sidscore_select_first\n  cmp #")
				.append(tunes.size() + 1).append("\n  bcc sidscore_select_valid\n");
		out.append("sidscore_select_first:\n  lda #1\nsidscore_select_valid:\n  sta sidscore_selected_tune\n");
		out.append("  jsr effects_clear\n  lda #0\n  ldx #24\nsidscore_clear_hardware:\n")
				.append("  sta $d400,x\n  dex\n  bpl sidscore_clear_hardware\n");
		if (shared) {
			out.append("  jsr tune1.init\n");
		} else {
			out.append("  lda sidscore_selected_tune\n");
			for (int i = 1; i < tunes.size(); i++) {
				out.append("  cmp #").append(i).append("\n  bne !+\n  jsr tune").append(i)
						.append(".init\n  jmp sidscore_initialized\n!:\n");
			}
			out.append("  jsr tune").append(tunes.size()).append(".init\nsidscore_initialized:\n");
		}
		out.append("  jsr sidscore_restore_globals\n  jsr sidscore_publish_globals\n");
		// Only tunes with effects need startup dispatch. The tune number is
		// already validated, and effect calls may clobber A, so exit on a match.
		if (tunes.size() > 1) out.append("  lda sidscore_selected_tune\n");
		for (int i = 1; i <= tunes.size(); i++) {
			var startup = tunes.get(i - 1).effects().values();
			if (startup.isEmpty()) continue;
			if (tunes.size() > 1) {
				out.append("  cmp #").append(i).append("\n");
				// Keep the relative branch in range even for long lists of JSRs.
				if (startup.size() > 41) out.append("  beq !+\n  jmp sidscore_skip_").append(i).append("\n!:\n");
				else out.append("  bne sidscore_skip_").append(i).append("\n");
			}
			for (var effect : startup) {
				out.append("  jsr tune").append(i).append(".effect_").append(effect.name()).append("\n");
			}
			if (i < tunes.size()) {
				out.append(prepareAhead ? "  jmp sidscore_prepare\n" : "  rts\n");
			}
			out.append("sidscore_skip_").append(i).append(":\n");
		}
		out.append(prepareAhead ? "  jmp sidscore_prepare\n" : "  rts\n");
		out.append("\nplay:\n");
		// Prime frame zero in init. Publish before doing the variable-cost
		// work for the next frame. Live requests still apply on this call.
		String publish = "  jsr sidscore_publish_music\n  jsr sidscore_restore_globals\n  jsr effects_play\n";
		if (prepareAhead) {
			out.append(publish).append("  jsr sidscore_publish_globals\nsidscore_prepare:\n")
					.append("  lda #1\n  sta sidscore_keep_gate\n  sta sidscore_keep_gate+1\n  sta sidscore_keep_gate+2\n");
		}
		if (shared) {
			out.append(prepareAhead ? "  jmp tune1.play\n" : "  jsr tune1.play\n");
		} else {
			for (int i = 1; i <= tunes.size(); i++) {
				out.append("  lda sidscore_selected_tune\n  cmp #").append(i)
						.append("\n  bne sidscore_play_next_").append(i).append("\n")
						.append("  jsr tune").append(i).append(".play\n")
						.append("sidscore_play_next_").append(i).append(":\n");
			}
		}
		if (!prepareAhead) out.append(publish).append("  jmp sidscore_publish_globals\n\n");
		else if (!shared) out.append("  rts\n");
		out.append("sidscore_selected_tune:\n  .byte 1\nsidscore_music_sid:\n  .fill 25,0\n");
		// The allocator scans V3, V2, V1 by shifting the low bit out first.
		out.append("sidscore_music_masks:\n  .byte 0");
		for (var tune : tunes) {
			int mask = 0;
			for (int voice : tune.voices().keySet()) mask |= 1 << (3 - voice);
			out.append(",").append(mask);
		}
		out.append("\n");
		appendMusicWriters(out, prepareAhead);

		for (SIDScoreIR.EffectIR effect : tunes.get(0).effects().values()) {
			out.append("effect_").append(effect.name()).append(":\n  jmp tune1.effect_")
					.append(effect.name()).append("\n");
		}
		for (int i = 1; i <= tunes.size(); i++) {
			SIDScoreIR.TimedScore score = tunes.get(i - 1);
			out.append(".namespace tune").append(i).append(" {\n");
			// Each intercepted STA remains three bytes, preserving existing branch distances.
			String music = shared && i > 1 ? ".label init = tune1.init\n.label play = tune1.play\n" : musicGenerator.apply(score);
			for (int register = 0; register < 21; register++) {
				String write = "  sta sidscore_music_sid+" + register;
				if (register % 7 == 4) {
					// Final controls already use Vn_CTRL. Without TEST pulses
					// the only remaining control writes are instrument gate-offs.
					write = prepareAhead ? "  sta sidscore_keep_gate+" + (register / 7)
							: "  jsr sidscore_control_" + register;
				}
				music = music.replace("  sta $" + String.format("%04X", 0xd400 + register) + "\n", write + "\n");
			}
			out.append(music);
			for (SIDScoreIR.EffectIR effect : score.effects().values()) {
				String name = "tune" + i + "_" + effect.name();
				out.append("effect_").append(effect.name()).append(":\n  jmp effect_").append(name).append("\n");
				effects.add(new SIDScoreIR.EffectIR(name, effect.preferredVoice(), effect.lengthTicks(),
						effect.priority(), effect.retriggerMode(), effect.steps()));
				systems.add(score.system());
			}
			out.append("}\n");
		}
		StringBuilder effectCode = new StringBuilder();
		boolean voicesOnly = SIDScoreEffectAsmGenerator.append(effectCode, effects, systems, specialize);
		appendRestore(out, voicesOnly);
		out.append(effectCode);
		return out.append("}\n").toString();
	}

	/** The music engine already clears the SID on init. Without competing
	 * writers it can address the chip directly, including the filter registers. */
	private static String musicOnly(List<SIDScoreIR.TimedScore> tunes, String namespace,
			Function<SIDScoreIR.TimedScore, String> musicGenerator, boolean shared) {
		var out = new StringBuilder(".namespace ").append(namespace).append(" {\n");
		out.append(".const TMP_PTR = $fb\n// A selects 1..").append(tunes.size())
				.append(". Host owns the IRQ and reserves $fb-$fc during calls.\n");
		out.append("sidscore_selected_tune: .byte 1\ninit:\n  cmp #1\n  bcc first_tune\n  cmp #")
				.append(tunes.size() + 1).append("\n  bcc select_tune\nfirst_tune:\n  lda #1\n")
				.append("select_tune:\n  sta sidscore_selected_tune\n");
		int engines = shared ? 1 : tunes.size();
		for (String action : List.of("init", "play")) {
			if (action.equals("play")) {
				out.append("play:\n");
				if (engines > 1) out.append("  lda sidscore_selected_tune\n");
			}
			for (int i = 1; i < engines; i++) {
				out.append("  cmp #").append(i).append("\n  bne !+\n  jmp tune").append(i)
						.append(".").append(action).append("\n!:\n");
			}
			out.append("  jmp tune").append(engines).append(".").append(action).append("\n");
		}
		for (int i = 1; i <= engines; i++) {
			out.append(".namespace tune").append(i).append(" {\n")
					.append(musicGenerator.apply(tunes.get(i - 1))).append("}\n");
		}
		return out.append("}\n").toString();
	}

	private static void appendMusicWriters(StringBuilder out, boolean prepareAhead) {
		if (prepareAhead) out.append("sidscore_keep_gate: .fill 3,1\n");
		for (int voice = 1; !prepareAhead && voice <= 3; voice++) {
			int ctrl = (voice - 1) * 7 + 4;
			out.append("sidscore_control_").append(ctrl).append(":\n  php\n  pha\n  lda sfx_owner+")
					.append(voice).append("\n  bne !+\n  pla\n  sta $").append(String.format("%04x", 0xd400 + ctrl))
					.append("\n  plp\n  rts\n!:\n  pla\n  plp\n  rts\n");
		}
		// Decode first so no intermediate pitch or pulse width is audible while
		// another voice is unpacking a pattern. Release only unclaimed voices.
		out.append("sidscore_publish_music:\n");
		for (int voice = 1; voice <= 3; voice++) {
			int base = (voice - 1) * 7;
			out.append("  lda sfx_claim+").append(voice).append("\n  bne !skip+\n")
					.append("  ldx sfx_owner+").append(voice).append("\n");
			if (prepareAhead) {
				out.append("  bne !close+\n  ldx sidscore_keep_gate+").append(voice - 1)
						// Balance the two absolute stores on release (11 cycles either way).
						.append("\n  beq !close+\n  nop\n  nop\n  nop\n  jmp !ready+\n!close:\n");
			} else {
				out.append("  beq !ready+\n");
			}
			out.append("  sta sfx_owner+").append(voice).append("\n  sta $")
					.append(String.format("%04x", 0xd404 + base)).append("\n!ready:\n!skip:\n");
		}
		// Finish all conditional gate-offs before starting the pitch burst.
		for (int voice = 1; voice <= 3; voice++) {
			int base = (voice - 1) * 7;
			out.append("  lda sfx_claim+").append(voice).append("\n  bne !skip+\n");
			for (int offset : new int[] { 0, 1, 2, 3, 5, 6 }) publish(out, base + offset);
			out.append("!skip:\n");
		}
		for (int voice = 1; voice <= 3; voice++) {
			out.append("  lda sfx_claim+").append(voice).append("\n  bne !+\n");
			publish(out, (voice - 1) * 7 + 4);
			out.append("!:\n");
		}
		out.append("  rts\n");
	}

	private static void publish(StringBuilder out, int register) {
		out.append("  lda sidscore_music_sid+").append(register).append("\n  sta $")
				.append(String.format("%04x", 0xd400 + register)).append("\n");
	}

	private static void appendRestore(StringBuilder out, boolean voicesOnly) {
		if (!voicesOnly) out.append("sidscore_effect_globals: .fill 4,0\n");
		out.append("sidscore_restore_globals:\n");
		for (int register = 21; !voicesOnly && register <= 24; register++) {
			out.append("  lda sidscore_music_sid+").append(register).append("\n  sta sidscore_effect_globals+")
					.append(register - 21).append("\n");
			if (register == 23) out.append("  sta sfx_shadow417\n");
			if (register == 24) out.append("  sta sfx_shadow418\n");
		}
		out.append("  rts\nsidscore_publish_globals:\n");
		for (int register = 21; register <= 24; register++) {
			out.append(voicesOnly ? "  lda sidscore_music_sid+" : "  lda sidscore_effect_globals+")
					.append(voicesOnly ? register : register - 21).append("\n  sta $")
					.append(String.format("%04x", 0xd400 + register)).append("\n");
		}
		out.append("  rts\n");
	}
}
