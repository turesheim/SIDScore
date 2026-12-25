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
package net.resheim.sidscore.export;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;

import net.resheim.sidscore.export.driver.DriverAddresses;
import net.resheim.sidscore.ir.FrameEventCompiler;
import net.resheim.sidscore.ir.SIDScoreIR;
import net.resheim.sidscore.sid.SidModel;

public final class SIDScoreExporter {
	public static final int BASIC_LOAD_ADDR = 0x0801;
	public static final int LOAD_ADDR = 0x1000;
	public static final int INIT_ADDR = LOAD_ADDR + 7;
	public static final int PLAY_ADDR = 0x1400;
	public static final int NOTE_FREQ_TABLE_BYTES = 128 * 2;

	private static final int STANDALONE_START = 0x0810;
	private static final int STANDALONE_PLAY = STANDALONE_START + 10; // Three JSRs and RTS.
	private static final int STANDALONE_INIT = STANDALONE_PLAY + 3;

	private static final String KICKASS_JAR_PROPERTY = "sidscore.kickass.jar";
	private static final Path KICKASS_JAR = Path.of("lib/KickAss.jar");
	private static final double SID_CLOCK_NTSC = 1022727.0;
	private static final double SID_CLOCK_PAL = 985248.0;
	private static final double NOISE_HZ = 1000.0;
	private static final double VIBRATO_MAX_SEMITONES = 2.0;
	private static final int RASTER_LINE = 0;
	private static final int BUNDLE_MIN_INIT_ADDR = 0x3000;
	private static final int BUNDLE_INIT_GUARD_BYTES = 0x0100;
	private static final int BUNDLE_MAX_RAM_END = 0xA000;
	private static final int PRG_SELECTOR_MIN_ADDR = 0x2000;
	private static final int PRG_SELECTOR_GUARD_BYTES = 0x0100;
	private static final int PRG_SELECTOR_MAX_RAM_END = 0xFF00;
	private static final int PRG_SELECTOR_MAX_TUNES = 35;
	private static final int VOICE_SHORT_MAX_FRAMES = 0x3F;
	private static final int VOICE_CMD_NOTE_ON = 0x40;
	private static final int VOICE_CMD_NOTE_OFF = 0x80;
	private static final int VOICE_CMD_NOISE = 0xC0;
	private static final int VOICE_CMD_LONG = 0xC0;
	private static final int VOICE_LONG_REST = 0x00;
	private static final int VOICE_LONG_NOTE_ON = 0x01;
	private static final int VOICE_LONG_NOTE_OFF = 0x02;
	private static final int VOICE_LONG_NOISE = 0x03;
	private static final int VOICE_LONG_SILENCE = 0x04;
	private static final int COMPACT_VOICE_DECODER_MIN_SAVINGS = 754;
	// Net assembled cost of shared load/advance routines, state and init, less
	// the replaced per-voice code. Allow headroom over the 86-byte raw module.
	private static final int PATTERN_DECODER_BUDGET = 90;

	public static final record ProgramStats(int voiceEventBytes,
			int rawVoiceEventBytes,
			int tableBytes,
			int noteFreqTableBytes) {
		public int scoreBytes() {
			return voiceEventBytes + tableBytes;
		}

		public int voiceEventBytesSaved() {
			return Math.max(0, rawVoiceEventBytes - voiceEventBytes);
		}
	}

	public record TuneSize(int packedBytes, int unpackedBytes, int baseTune) {}
	public record SelectorStats(int copyAddress, int selectorAddress, List<TuneSize> tunes) {}

	private static final record SelectorPayload(byte[] packedBytes, int unpackedBytes, int base) {
	}

	private static final record SelectorMatch(int offset, int length) {
	}

	public void writeAsm(SIDScoreIR.TimedScore score, Path outAsm) throws IOException {
		writeAsm(score, outAsm, true);
	}

	public void writeAsm(SIDScoreIR.TimedScore score, Path outAsm, boolean installIrq) throws IOException {
		Files.writeString(outAsm, buildAsm(score, installIrq ? Layout.SELECTOR_IMAGE : Layout.PSID), StandardCharsets.US_ASCII);
	}

	/** Returns a relocatable module whose IRQ and placement are owned by the host. */
	public String toModuleAsm(SIDScoreIR.TimedScore score, String namespace) {
		return toModuleAsm(List.of(score), namespace);
	}

	/** All tunes share effect voice ownership; A selects a one-based tune on init. */
	public String toModuleAsm(List<SIDScoreIR.TimedScore> tunes, String namespace) {
		return SIDScoreModuleAsmGenerator.generate(tunes, namespace,
				score -> buildAsm(score, Layout.MODULE));
	}

	public void writeStandaloneAsm(SIDScoreIR.TimedScore score, Path outAsm) throws IOException {
		Files.writeString(outAsm, buildAsm(score, Layout.STANDALONE), StandardCharsets.US_ASCII);
	}

	private enum Layout { STANDALONE, SELECTOR_IMAGE, PSID, MODULE }

	private String buildAsm(SIDScoreIR.TimedScore score, Layout layout) {
		boolean module = layout == Layout.MODULE;
		boolean standalone = layout == Layout.STANDALONE;
		boolean installIrq = standalone || layout == Layout.SELECTOR_IMAGE;
		int start = standalone ? STANDALONE_START : LOAD_ADDR;
		int init = standalone ? STANDALONE_INIT : start + (installIrq ? 10 : 4);
		int play = standalone ? STANDALONE_PLAY : PLAY_ADDR;
		var encoding = encoding(score);
		boolean compactVoiceData = encoding.compact();
		VibratoTables vibratoTables = buildVibratoTables(score);
		StringBuilder sb = new StringBuilder();
		sb.append("// Generated by SIDScore\n");
		if (module) {
			sb.append("// Relocatable module: host calls init once and play once per video frame.\n");
			sb.append("// Uses SID $d400 and zero-page $fb-$fc; host owns IRQ and placement.\n\n");
		} else {
			sb.append("// BASIC stub at $0801 -> SYS " + start + "\n");
			sb.append("// start $" + hex4(start) + " init $" + hex4(init) + " play $" + hex4(play)
					+ " data (auto)\n\n");
		}
		sb.append("// voice data: " + (encoding.dictionary() != null ? "indexed events" : compactVoiceData ? "compact semantic stream" : "raw 6-byte events") + "\n\n");

		sb.append(module ? ".const SID_BASE = sidscore_music_sid\n" : ".const SID_BASE = $d400\n");
		sb.append(".const V1_FREQ = SID_BASE\n");
		sb.append(".const V1_PW   = SID_BASE+2\n");
		sb.append(".const V1_CTRL = SID_BASE+4\n");
		sb.append(".const V1_AD   = SID_BASE+5\n");
		sb.append(".const V1_SR   = SID_BASE+6\n");
		sb.append(".const V2_FREQ = SID_BASE+7\n");
		sb.append(".const V2_PW   = SID_BASE+9\n");
		sb.append(".const V2_CTRL = SID_BASE+11\n");
		sb.append(".const V2_AD   = SID_BASE+12\n");
		sb.append(".const V2_SR   = SID_BASE+13\n");
		sb.append(".const V3_FREQ = SID_BASE+14\n");
		sb.append(".const V3_PW   = SID_BASE+16\n");
		sb.append(".const V3_CTRL = SID_BASE+18\n");
		sb.append(".const V3_AD   = SID_BASE+19\n");
		sb.append(".const V3_SR   = SID_BASE+20\n");
		sb.append(".const SID_FCLO = SID_BASE+21\n");
		sb.append(".const SID_FCHI = SID_BASE+22\n");
		sb.append(".const SID_RESFILT = SID_BASE+23\n");
		sb.append(".const SID_VOL = SID_BASE+24\n\n");
		if (installIrq) {
			sb.append(".const SCREEN_RAM = $0400\n");
			sb.append(".const COLOR_RAM = $d800\n");
			sb.append(".const BORDER_COLOR = $d020\n");
			sb.append(".const BACKGROUND_COLOR = $d021\n\n");
		}

		sb.append(".const TMP_PTR = $fb\n\n");

		if (!module) {
			sb.append("*=$0801 \"BASIC\"\n");
			appendBasicSysStub(sb, start);

			sb.append("*=$" + hex4(start) + " \"INIT\"\n");
			sb.append("start:\n");
			sb.append("  jsr init\n");
			if (installIrq) {
				sb.append("  jsr sidscore_prg_visual_init\n");
				sb.append("  jsr install_irq\n");
			}
			sb.append("  rts\n\n");
			if (standalone) sb.append("play:\n  jmp play_frame\n");
		}

		sb.append("init:\n");
		if (!module) sb.append("  sei\n");
		sb.append("  lda #$00\n");
		sb.append("  ldx #$18\n");
		sb.append("sidscore_clear_sid:\n");
		sb.append(module ? "  sta SID_BASE,x\n" : "  sta $d400,x\n");
		sb.append("  dex\n");
		sb.append("  bpl sidscore_clear_sid\n");
		sb.append("  lda #$0f\n");
		sb.append("  sta SID_VOL\n");
		sb.append("  lda #$00\n");
		sb.append("  sta SID_FCLO\n");
		sb.append("  sta SID_FCHI\n");
		sb.append("  sta SID_RESFILT\n");
		sb.append("  sta filter_routes\n");

		if (score.loop().isPresent() && score.loop().get().passes() > 0) {
			sb.append("  lda #" + score.loop().get().passes() + "\n");
			for (int voice : score.voices().keySet())
				sb.append("  sta v" + voice + "_passes\n");
		}
		int filterRouteMask = 0;
		for (int v = 1; v <= 3; v++) {
			SIDScoreIR.TimedVoice tv = score.voices().get(v);
			SIDScoreIR.InstrumentIR instr = tv != null ? tv.instrument() : null;
			if (instrumentProfiles(tv).size() > 1) {
				sb.append("  jsr v" + v + "_instrument_0.init\n");
			} else if (tv != null && score.loop().isPresent()) {
				sb.append("  jsr v" + v + "_loop_init\n");
			} else {
				appendInstrumentInit(sb, instr, v, compactVoiceData);
			}
			if (instr != null && instr.filterModeMask() != 0)
				filterRouteMask |= 1 << (v - 1);
		}

		sb.append("\n");
		sb.append("  lda #<v1_data\n");
		sb.append("  sta v1_ptr\n");
		sb.append("  lda #>v1_data\n");
		sb.append("  sta v1_ptr+1\n");
		sb.append("  lda #<v2_data\n");
		sb.append("  sta v2_ptr\n");
		sb.append("  lda #>v2_data\n");
		sb.append("  sta v2_ptr+1\n");
		sb.append("  lda #<v3_data\n");
		sb.append("  sta v3_ptr\n");
		sb.append("  lda #>v3_data\n");
		sb.append("  sta v3_ptr+1\n");
		sb.append("  lda #$00\n");
		if (encoding.shared()) sb.append("  sta pattern_left\n  sta pattern_left+2\n  sta pattern_left+4\n");
		sb.append("  sta v1_cnt\n");
		sb.append("  sta v1_cnt+1\n");
		sb.append("  sta v2_cnt\n");
		sb.append("  sta v2_cnt+1\n");
		sb.append("  sta v3_cnt\n");
		sb.append("  sta v3_cnt+1\n");
		if (!module) sb.append("  cli\n");
		sb.append("  rts\n\n");

		if (installIrq) {
			sb.append("install_irq:\n");
			sb.append("  sei\n");
			sb.append("  lda $0314\n");
			sb.append("  sta old_irq\n");
			sb.append("  lda $0315\n");
			sb.append("  sta old_irq+1\n");
			sb.append("  lda #$7f\n");
			sb.append("  sta $dc0d\n");
			sb.append("  sta $dd0d\n");
			sb.append("  lda $dc0d\n");
			sb.append("  lda $dd0d\n");
			sb.append("  lda $d011\n");
			sb.append("  and #$7f\n");
			sb.append("  sta $d011\n");
			sb.append("  lda #$" + hex2(RASTER_LINE) + "\n");
			sb.append("  sta $d012\n");
			sb.append("  lda #$01\n");
			sb.append("  sta $d019\n");
			sb.append("  sta $d01a\n");
			sb.append("  lda #<irq\n");
			sb.append("  sta $0314\n");
			sb.append("  lda #>irq\n");
			sb.append("  sta $0315\n");
			sb.append("  cli\n");
			sb.append("  rts\n\n");

			sb.append("irq:\n");
			sb.append("  pha\n");
			sb.append("  txa\n");
			sb.append("  pha\n");
			sb.append("  tya\n");
			sb.append("  pha\n");
			sb.append("  lda $d019\n");
			sb.append("  and #$01\n");
			sb.append("  beq irq_done\n");
			sb.append("  sta $d019\n");
			sb.append("  jsr play\n");
			sb.append("  jsr sidscore_prg_border_fx\n");
			sb.append("irq_done:\n");
			sb.append("  pla\n");
			sb.append("  tay\n");
			sb.append("  pla\n");
			sb.append("  tax\n");
			sb.append("  pla\n");
			sb.append("  jmp (old_irq)\n\n");

			sb.append("old_irq:\n");
			sb.append("  .word 0\n\n");
		}

		sb.append("v1_ptr:\n");
		sb.append("  .word 0\n");
		sb.append("v2_ptr:\n");
		sb.append("  .word 0\n");
		sb.append("v3_ptr:\n");
		sb.append("  .word 0\n");
		sb.append("v1_cnt:\n");
		sb.append("  .word 0\n");
		sb.append("v2_cnt:\n");
		sb.append("  .word 0\n");
		sb.append("v3_cnt:\n");
		sb.append("  .word 0\n");
		sb.append("v1_pw_base:\n");
		sb.append("  .word 0\n");
		sb.append("v1_pw:\n");
		sb.append("  .word 0\n");
		sb.append("v1_pw_min:\n");
		sb.append("  .word 0\n");
		sb.append("v1_pw_max:\n");
		sb.append("  .word 0\n");
		sb.append("v1_pw_sweep:\n");
		sb.append("  .word 0\n");
		sb.append("v1_pw_cnt:\n");
		sb.append("  .word 0\n");
		sb.append("v1_pw_idx:\n");
		sb.append("  .byte 0\n");
		if (compactVoiceData) {
			sb.append("v1_ctrl_base:\n");
			sb.append("  .byte 0\n");
		}
		sb.append("v1_ctrl:\n");
		sb.append("  .byte 0\n");
		sb.append("v1_note_base:\n");
		sb.append("  .byte 0\n");
		sb.append("v1_wave_base:\n");
		sb.append("  .byte 0\n");
		sb.append("v1_wave_bits:\n");
		sb.append("  .byte 0\n");
		sb.append("v1_wave_ctrl:\n");
		sb.append("  .byte 0\n");
		sb.append("v1_wave_note:\n");
		sb.append("  .byte 0\n");
		sb.append("v1_wave_mode:\n");
		sb.append("  .byte 0\n");
		sb.append("v1_wave_cnt:\n");
		sb.append("  .word 0\n");
		sb.append("v1_wave_idx:\n");
		sb.append("  .byte 0\n");
		sb.append("v1_gate_cnt:\n");
		sb.append("  .word 0\n");
		sb.append("v1_gate_idx:\n");
		sb.append("  .byte 0\n");
		sb.append("v1_gate_on:\n");
		sb.append("  .byte 0\n");
		sb.append("v1_pitch_cnt:\n");
		sb.append("  .word 0\n");
		sb.append("v1_pitch_idx:\n");
		sb.append("  .byte 0\n");
		sb.append("v1_pitch_off:\n");
		sb.append("  .byte 0\n");
		sb.append("v1_vib_cnt:\n");
		sb.append("  .word 0\n");
		sb.append("v1_vib_ptr:\n");
		sb.append("  .word 0\n");
		sb.append("v1_vib_off:\n");
		sb.append("  .word 0\n");
		sb.append("v1_active:\n");
		sb.append("  .byte 0\n");
		sb.append("v1_noise:\n");
		sb.append("  .byte 0\n");
		sb.append("v1_filter_base:\n");
		sb.append("  .word 0\n");
		sb.append("v1_filter_cutoff:\n");
		sb.append("  .word 0\n");
		sb.append("v1_filter_res:\n");
		sb.append("  .byte 0\n");
		sb.append("v1_filter_mode:\n");
		sb.append("  .byte 0\n");
		sb.append("v1_filter_cnt:\n");
		sb.append("  .word 0\n");
		sb.append("v1_filter_idx:\n");
		sb.append("  .byte 0\n");
		sb.append("v2_pw_base:\n");
		sb.append("  .word 0\n");
		sb.append("v2_pw:\n");
		sb.append("  .word 0\n");
		sb.append("v2_pw_min:\n");
		sb.append("  .word 0\n");
		sb.append("v2_pw_max:\n");
		sb.append("  .word 0\n");
		sb.append("v2_pw_sweep:\n");
		sb.append("  .word 0\n");
		sb.append("v2_pw_cnt:\n");
		sb.append("  .word 0\n");
		sb.append("v2_pw_idx:\n");
		sb.append("  .byte 0\n");
		if (compactVoiceData) {
			sb.append("v2_ctrl_base:\n");
			sb.append("  .byte 0\n");
		}
		sb.append("v2_ctrl:\n");
		sb.append("  .byte 0\n");
		sb.append("v2_note_base:\n");
		sb.append("  .byte 0\n");
		sb.append("v2_wave_base:\n");
		sb.append("  .byte 0\n");
		sb.append("v2_wave_bits:\n");
		sb.append("  .byte 0\n");
		sb.append("v2_wave_ctrl:\n");
		sb.append("  .byte 0\n");
		sb.append("v2_wave_note:\n");
		sb.append("  .byte 0\n");
		sb.append("v2_wave_mode:\n");
		sb.append("  .byte 0\n");
		sb.append("v2_wave_cnt:\n");
		sb.append("  .word 0\n");
		sb.append("v2_wave_idx:\n");
		sb.append("  .byte 0\n");
		sb.append("v2_gate_cnt:\n");
		sb.append("  .word 0\n");
		sb.append("v2_gate_idx:\n");
		sb.append("  .byte 0\n");
		sb.append("v2_gate_on:\n");
		sb.append("  .byte 0\n");
		sb.append("v2_pitch_cnt:\n");
		sb.append("  .word 0\n");
		sb.append("v2_pitch_idx:\n");
		sb.append("  .byte 0\n");
		sb.append("v2_pitch_off:\n");
		sb.append("  .byte 0\n");
		sb.append("v2_vib_cnt:\n");
		sb.append("  .word 0\n");
		sb.append("v2_vib_ptr:\n");
		sb.append("  .word 0\n");
		sb.append("v2_vib_off:\n");
		sb.append("  .word 0\n");
		sb.append("v2_active:\n");
		sb.append("  .byte 0\n");
		sb.append("v2_noise:\n");
		sb.append("  .byte 0\n");
		sb.append("v2_filter_base:\n");
		sb.append("  .word 0\n");
		sb.append("v2_filter_cutoff:\n");
		sb.append("  .word 0\n");
		sb.append("v2_filter_res:\n");
		sb.append("  .byte 0\n");
		sb.append("v2_filter_mode:\n");
		sb.append("  .byte 0\n");
		sb.append("v2_filter_cnt:\n");
		sb.append("  .word 0\n");
		sb.append("v2_filter_idx:\n");
		sb.append("  .byte 0\n");
		sb.append("v3_pw_base:\n");
		sb.append("  .word 0\n");
		sb.append("v3_pw:\n");
		sb.append("  .word 0\n");
		sb.append("v3_pw_min:\n");
		sb.append("  .word 0\n");
		sb.append("v3_pw_max:\n");
		sb.append("  .word 0\n");
		sb.append("v3_pw_sweep:\n");
		sb.append("  .word 0\n");
		sb.append("v3_pw_cnt:\n");
		sb.append("  .word 0\n");
		sb.append("v3_pw_idx:\n");
		sb.append("  .byte 0\n");
		if (compactVoiceData) {
			sb.append("v3_ctrl_base:\n");
			sb.append("  .byte 0\n");
		}
		sb.append("v3_ctrl:\n");
		sb.append("  .byte 0\n");
		sb.append("v3_note_base:\n");
		sb.append("  .byte 0\n");
		sb.append("v3_wave_base:\n");
		sb.append("  .byte 0\n");
		sb.append("v3_wave_bits:\n");
		sb.append("  .byte 0\n");
		sb.append("v3_wave_ctrl:\n");
		sb.append("  .byte 0\n");
		sb.append("v3_wave_note:\n");
		sb.append("  .byte 0\n");
		sb.append("v3_wave_mode:\n");
		sb.append("  .byte 0\n");
		sb.append("v3_wave_cnt:\n");
		sb.append("  .word 0\n");
		sb.append("v3_wave_idx:\n");
		sb.append("  .byte 0\n");
		sb.append("v3_gate_cnt:\n");
		sb.append("  .word 0\n");
		sb.append("v3_gate_idx:\n");
		sb.append("  .byte 0\n");
		sb.append("v3_gate_on:\n");
		sb.append("  .byte 0\n");
		sb.append("v3_pitch_cnt:\n");
		sb.append("  .word 0\n");
		sb.append("v3_pitch_idx:\n");
		sb.append("  .byte 0\n");
		sb.append("v3_pitch_off:\n");
		sb.append("  .byte 0\n");
		sb.append("v3_vib_cnt:\n");
		sb.append("  .word 0\n");
		sb.append("v3_vib_ptr:\n");
		sb.append("  .word 0\n");
		sb.append("v3_vib_off:\n");
		sb.append("  .word 0\n");
		sb.append("v3_active:\n");
		sb.append("  .byte 0\n");
		sb.append("v3_noise:\n");
		sb.append("  .byte 0\n");
		sb.append("v3_filter_base:\n");
		sb.append("  .word 0\n");
		sb.append("v3_filter_cutoff:\n");
		sb.append("  .word 0\n");
		sb.append("v3_filter_res:\n");
		sb.append("  .byte 0\n");
		sb.append("v3_filter_mode:\n");
		sb.append("  .byte 0\n");
		sb.append("v3_filter_cnt:\n");
		sb.append("  .word 0\n");
		sb.append("v3_filter_idx:\n");
		sb.append("  .byte 0\n");
		sb.append("filter_routes:\n  .byte 0\n");
		sb.append("tmp_ptr_save:\n");
		sb.append("  .word 0\n\n");
		sb.append("tmp_byte:\n");
		sb.append("  .byte 0\n\n");
		sb.append("tmp_word:\n");
		sb.append("  .word 0\n\n");
		if (compactVoiceData) {
			sb.append("tmp_len:\n");
			sb.append("  .byte 0\n\n");
		}

		if (!module) sb.append("sidscore_state_end:\n");
		if (!module && !standalone) sb.append("*=$" + hex4(play) + " \"PLAYER\"\n");
		sb.append(standalone ? "play_frame:\n" : "play:\n");
		sb.append("  lda TMP_PTR\n");
		sb.append("  sta tmp_ptr_save\n");
		sb.append("  lda TMP_PTR+1\n");
		sb.append("  sta tmp_ptr_save+1\n");
		if (score.loop().isPresent()) {
			for (int voice : score.voices().keySet())
				sb.append("  jsr v" + voice + "_check_loop\n");
		}
		sb.append("  jsr v1_update\n");
		sb.append("  jsr v1_gateseq_update\n");
		sb.append("  jsr v1_waveseq_update\n");
		sb.append("  jsr v1_pwm_update\n");
		sb.append("  jsr v1_pitchseq_update\n");
		sb.append("  jsr v1_vibseq_update\n");
		sb.append("  jsr v1_filterseq_update\n");
		sb.append("  jsr v2_update\n");
		sb.append("  jsr v2_gateseq_update\n");
		sb.append("  jsr v2_waveseq_update\n");
		sb.append("  jsr v2_pwm_update\n");
		sb.append("  jsr v2_pitchseq_update\n");
		sb.append("  jsr v2_vibseq_update\n");
		sb.append("  jsr v2_filterseq_update\n");
		sb.append("  jsr v3_update\n");
		sb.append("  jsr v3_gateseq_update\n");
		sb.append("  jsr v3_waveseq_update\n");
		sb.append("  jsr v3_pwm_update\n");
		sb.append("  jsr v3_pitchseq_update\n");
		sb.append("  jsr v3_vibseq_update\n");
		sb.append("  jsr v3_filterseq_update\n");
		sb.append("  lda tmp_ptr_save\n");
		sb.append("  sta TMP_PTR\n");
		sb.append("  lda tmp_ptr_save+1\n");
		sb.append("  sta TMP_PTR+1\n");
		sb.append("  rts\n\n");

		if (score.loop().isPresent()) {
			for (var voice : score.voices().values())
				appendLoop(sb, score, voice, encoding);
		}
		if (encoding.shared()) VoiceCompression.appendDecoder(sb, compactVoiceData);
		for (int v = 1; v <= 3; v++) {
			if (compactVoiceData) {
				appendCompactVoiceUpdate(sb, "v" + v, v, freqRegFromHz(NOISE_HZ, score.system()), encoding.shared());
			} else {
				appendRawVoiceUpdate(sb, "v" + v, v, instrumentProfiles(score.voices().get(v)).size() > 1, encoding);
			}
		}

		for (int v = 1; v <= 3; v++) {
			List<SIDScoreIR.InstrumentIR> profiles = instrumentProfiles(score.voices().get(v));
			if (profiles.size() > 1) {
				appendSwitchingInstruments(sb, score, v, profiles);
			} else {
				var voice = score.voices().get(v);
				instrumentRoutines(score, v, voice == null ? null : voice.instrument(),
						vibratoTables.byVoice().get(v), filterRouteMask).values().forEach(sb::append);
			}
			appendApplyNote(sb, "v" + v, v);
		}

		if (!module) sb.append("sidscore_music_end:\n");
		if (installIrq) {
			appendPrgVisuals(sb, score, init, play);
		}

		if (!module) sb.append("*=* \"DATA\"\nsidscore_score_start:\n");
		if (encoding.dictionary() != null) encoding.dictionary().appendData(sb);
		else for (int v = 1; v <= 3; v++) appendVoiceData(sb, v, encoding);
		appendPwTables(sb, score);
		appendWaveTables(sb, score);
		appendGateTables(sb, score);
		appendPitchTables(sb, score);
		appendVibratoTables(sb, vibratoTables.tables());
		appendFilterTables(sb, score);
		appendNoteFreqTable(sb, score);
		if (!module) {
			// Measure emitted code and state, including the standalone play trampoline.
			// Skip the IRQ wrapper, screen, fixed-address gaps and BASIC launcher.
			String initEnd = installIrq ? "install_irq" : "v1_ptr";
			String playStart = standalone ? "play_frame" : "play";
			sb.append(".print \"SIDScore core bytes \" + ((" + initEnd + " - init) + "
					+ "(sidscore_state_end - v1_ptr) + (sidscore_music_end - " + playStart + ") + "
					+ (standalone ? "(init - play)" : "0") + " + (* - sidscore_score_start))\n");
		}

		return sb.toString();
	}

	private void appendInstrumentInit(StringBuilder sb, SIDScoreIR.InstrumentIR instr, int v, boolean compactVoiceData) {
		InstrumentInit init = new InstrumentInit();
		buildInstrumentInit(init, instr, v, compactVoiceData, false);
		sb.append(init.inline());
	}

	private void buildInstrumentInit(InstrumentInit sb, SIDScoreIR.InstrumentIR instr, int v,
			boolean compactVoiceData, boolean shared) {
		int ad = 0;
		int sr = 0;
		int pw = 0x0800;
		int pwMin = 0x0000;
		int pwMax = 0x0FFF;
		int pwSweep = 0;
		int waveBits = 0;
		int ctrlBase = 0;
		int filterModeMask = 0;
		int filterModeBits = 0;
		int filterRes = 0;
		int filterCutoff = 0;
		if (instr != null) {
			ad = ((instr.adsr().a() & 0x0f) << 4) | (instr.adsr().d() & 0x0f);
			sr = ((instr.adsr().s() & 0x0f) << 4) | (instr.adsr().r() & 0x0f);
			if (instr.pw().isPresent()) {
				pw = instr.pw().getAsInt();
			}
			if (instr.pwMin().isPresent()) {
				pwMin = instr.pwMin().getAsInt();
			}
			if (instr.pwMax().isPresent()) {
				pwMax = instr.pwMax().getAsInt();
			}
			pwSweep = instr.pwSweep();
			waveBits = waveMaskToCtrl(instr.waveMask()) & 0xF0;
			ctrlBase = waveBits | (instr.sync() ? 0x02 : 0x00) | (instr.ring() ? 0x04 : 0x00);
			filterModeMask = instr.filterModeMask();
			filterCutoff = instr.filterCutoff().orElse(0) & 0x07FF;
			filterRes = instr.filterRes().orElse(0) & 0x0F;
			if ((filterModeMask & SIDScoreIR.FilterMode.LP.mask) != 0)
				filterModeBits |= 0x10;
			if ((filterModeMask & SIDScoreIR.FilterMode.BP.mask) != 0)
				filterModeBits |= 0x20;
			if ((filterModeMask & SIDScoreIR.FilterMode.HP.mask) != 0)
				filterModeBits |= 0x40;
		}
		pw &= 0x0FFF;
		pwMin &= 0x0FFF;
		pwMax &= 0x0FFF;
		if (pwMin > pwMax) {
			int tmp = pwMin;
			pwMin = pwMax;
			pwMax = tmp;
		}
		if (pw < pwMin) pw = pwMin;
		if (pw > pwMax) pw = pwMax;

		int base = sidVoiceBase(v);
		sb.operand("lda", "$" + hex2(ad));
		sb.append("  sta $" + hex4(base + 5) + "\n");
		sb.operand("lda", "$" + hex2(sr));
		sb.append("  sta $" + hex4(base + 6) + "\n");
		sb.operand("lda", "$" + hex2(pw & 0xff));
		sb.append("  sta $" + hex4(base + 2) + "\n");
		sb.operand("lda", "$" + hex2((pw >> 8) & 0xff));
		sb.append("  sta $" + hex4(base + 3) + "\n");
		sb.append("  lda #$00\n");
		sb.append("  sta $" + hex4(base + 0) + "\n");
		sb.append("  sta $" + hex4(base + 1) + "\n");
		sb.append("  sta $" + hex4(base + 4) + "\n");

		String label = "v" + v;
		int sweepWord = pwSweep & 0xFFFF;
		sb.operand("lda", "$" + hex2(ctrlBase));
		if (compactVoiceData) {
			sb.append("  sta " + label + "_ctrl_base\n");
		}
		sb.append("  sta " + label + "_ctrl\n");
		sb.operand("lda", "$" + hex2(waveBits));
		sb.append("  sta " + label + "_wave_base\n");
		sb.append("  sta " + label + "_wave_bits\n");
		sb.operand("lda", "$" + hex2(pw & 0xff));
		sb.append("  sta " + label + "_pw_base\n");
		sb.append("  sta " + label + "_pw\n");
		sb.operand("lda", "$" + hex2((pw >> 8) & 0xff));
		sb.append("  sta " + label + "_pw_base+1\n");
		sb.append("  sta " + label + "_pw+1\n");
		sb.operand("lda", "$" + hex2(pwMin & 0xff));
		sb.append("  sta " + label + "_pw_min\n");
		sb.operand("lda", "$" + hex2((pwMin >> 8) & 0xff));
		sb.append("  sta " + label + "_pw_min+1\n");
		sb.operand("lda", "$" + hex2(pwMax & 0xff));
		sb.append("  sta " + label + "_pw_max\n");
		sb.operand("lda", "$" + hex2((pwMax >> 8) & 0xff));
		sb.append("  sta " + label + "_pw_max+1\n");
		sb.operand("lda", "$" + hex2(sweepWord & 0xff));
		sb.append("  sta " + label + "_pw_sweep\n");
		sb.operand("lda", "$" + hex2((sweepWord >> 8) & 0xff));
		sb.append("  sta " + label + "_pw_sweep+1\n");
		sb.append("  lda #$00\n");
		sb.append("  sta " + label + "_pw_cnt\n");
		sb.append("  sta " + label + "_pw_cnt+1\n");
		sb.append("  sta " + label + "_pw_idx\n");
		sb.append("  sta " + label + "_wave_cnt\n");
		sb.append("  sta " + label + "_wave_cnt+1\n");
		sb.append("  sta " + label + "_wave_idx\n");
		sb.append("  sta " + label + "_gate_cnt\n");
		sb.append("  sta " + label + "_gate_cnt+1\n");
		sb.append("  sta " + label + "_gate_idx\n");
		sb.append("  sta " + label + "_gate_on\n");
		sb.append("  sta " + label + "_pitch_cnt\n");
		sb.append("  sta " + label + "_pitch_cnt+1\n");
		sb.append("  sta " + label + "_pitch_idx\n");
		sb.append("  sta " + label + "_pitch_off\n");
		sb.append("  sta " + label + "_vib_cnt\n");
		sb.append("  sta " + label + "_vib_cnt+1\n");
		sb.append("  sta " + label + "_vib_ptr\n");
		sb.append("  sta " + label + "_vib_ptr+1\n");
		sb.append("  sta " + label + "_vib_off\n");
		sb.append("  sta " + label + "_vib_off+1\n");
		sb.append("  sta " + label + "_active\n");
		sb.append("  sta " + label + "_noise\n");

		int fcLo = filterCutoff & 0x07;
		int fcHi = (filterCutoff >> 3) & 0xFF;
		sb.operand("lda", "$" + hex2(fcLo));
		sb.append("  sta " + label + "_filter_base\n");
		sb.append("  sta " + label + "_filter_cutoff\n");
		sb.operand("lda", "$" + hex2(fcHi));
		sb.append("  sta " + label + "_filter_base+1\n");
		sb.append("  sta " + label + "_filter_cutoff+1\n");
		sb.operand("lda", "$" + hex2((filterRes << 4) & 0xF0));
		sb.append("  sta " + label + "_filter_res\n");
		sb.operand("lda", "$" + hex2(filterModeBits & 0x70));
		sb.append("  sta " + label + "_filter_mode\n");
		sb.append("  lda #$00\n");
		sb.append("  sta " + label + "_filter_cnt\n");
		sb.append("  sta " + label + "_filter_cnt+1\n");
		sb.append("  sta " + label + "_filter_idx\n");
		sb.append("  lda filter_routes\n  and #$" + hex2(0x07 ^ (1 << (v - 1))) + "\n");
		if (shared || filterModeMask != 0)
			sb.operand("ora", "$" + hex2(filterModeMask == 0 ? 0 : 1 << (v - 1)));
		sb.append("  sta filter_routes\n");
		// Preserve resonance while updating only this voice's routing bit.
		sb.append("  lda SID_RESFILT\n  and #$f8\n  ora filter_routes\n  sta SID_RESFILT\n");
	}

	public record ScoreParts(ProgramStats totals, List<Integer> voiceBytes, int dictionaryBytes) {}

	public ProgramStats estimateProgramStats(SIDScoreIR.TimedScore score) {
		return scoreParts(score).totals();
	}

	public ScoreParts scoreParts(SIDScoreIR.TimedScore score) {
		var encoding = encoding(score);
		int rawVoiceEventBytes = encoding.voices().stream().mapToInt(data -> data.rawBytes().size()).sum();

		int tableBytes = 0;
		for (SIDScoreIR.TableIR table : score.tables().values()) {
			int steps = table.steps().size();
			switch (table.type()) {
				case PW -> tableBytes += 2 + (steps * 4);     // count + loop + (dur,pw)
				case WAVE -> tableBytes += steps * 8;         // 8 bytes per step
				case GATE -> tableBytes += steps * 4;         // .word dur + gate + pad
				case PITCH -> tableBytes += steps * 4;        // .word dur + off + pad
				case FILTER -> tableBytes += steps * 4;       // .word dur + cutoff
				default -> {
					// not emitted by assembler backend
				}
			}
		}
		for (VibratoTable table : buildVibratoTables(score).tables()) {
			tableBytes += table.byteSize();
		}

		for (SIDScoreIR.TimedVoice voice : score.voices().values()) {
			List<SIDScoreIR.InstrumentIR> profiles = instrumentProfiles(voice);
			if (profiles.size() <= 1) continue;
			for (int i = 0; i < profiles.size(); i++) {
				VibratoTable table = profileVibrato(score, voice, profiles.get(i), i);
				if (table != null) tableBytes += table.byteSize();
			}
		}

		var totals = new ProgramStats(encoding.bytes() - encoding.saved(), rawVoiceEventBytes, tableBytes, NOTE_FREQ_TABLE_BYTES);
		List<Integer> parts = new ArrayList<>();
		for (int i = 0; i < encoding.voices().size(); i++) {
			var voice = encoding.voices().get(i);
			var stream = encoding.compact() ? voice.compactBytes() : voice.rawBytes();
			parts.add(encoding.dictionary() == null ? stream.size() - encoding.voice(i + 1).saved()
					: encoding.dictionary().streams().get(i).size());
		}
		int shared = totals.voiceEventBytes() - parts.stream().mapToInt(Integer::intValue).sum();
		return new ScoreParts(totals, List.copyOf(parts), shared);
	}

	private final boolean compress;

	public SIDScoreExporter() {
		this(true);
	}

	// Keep the original inline player available for differential runtime tests.
	SIDScoreExporter(boolean compress) {
		this.compress = compress;
	}

	private record Encoding(boolean compact, List<VoiceData> voices, List<VoiceCompression.Plan> plans,
			int bytes, int saved, EventDictionary dictionary) {
		boolean shared() { return saved > 0; }
		VoiceCompression.Plan voice(int index) {
			return shared() ? plans.get(index - 1) : VoiceCompression.Plan.INLINE;
		}
		int cost() {
			return bytes - saved + (shared() ? PATTERN_DECODER_BUDGET : 0) + (compact ? COMPACT_VOICE_DECODER_MIN_SAVINGS : 0);
		}
	}

	/** Each six-byte record becomes one token. Low tokens address parallel
	 * columns, the next value terminates playback, and $ff - profile switches
	 * instruments. Loop targets remain record boundaries, including switches. */
	private record EventDictionary(List<List<Integer>> rows, List<List<Integer>> streams, boolean shortDurations) {
		static EventDictionary create(List<VoiceData> voices) {
			Map<List<Integer>, Integer> ids = new LinkedHashMap<>();
			List<List<Integer>> streams = new ArrayList<>();
			int maxRows = 255;
			for (var voice : voices) {
				var bytes = voice.rawBytes();
				List<Integer> stream = new ArrayList<>();
				for (int offset = 0; offset < bytes.size(); offset += 6) {
					Integer profile = voice.switches().get(offset);
					if (profile != null) {
						int token = 255 - profile;
						maxRows = Math.min(maxRows, token - 1);
						stream.add(token);
					} else if (bytes.get(offset) == 0 && bytes.get(offset + 1) == 0) {
						break;
					} else {
						stream.add(ids.computeIfAbsent(bytes.subList(offset, offset + 6), key -> ids.size()));
					}
					if (ids.size() > maxRows) return null;
				}
				streams.add(stream);
			}
			for (var stream : streams) stream.add(ids.size());
			return new EventDictionary(List.copyOf(ids.keySet()), streams,
					ids.keySet().stream().allMatch(row -> row.get(1) == 0));
		}

		int byteSize() {
			return rows.size() * (shortDurations ? 5 : 6) + streams.stream().mapToInt(List::size).sum();
		}

		void appendData(StringBuilder sb) {
			for (int column = 0; column < 6; column++) {
				if (column == 1 && shortDurations) continue;
				sb.append("event_column_" + column + ":\n");
				int field = column;
				appendBytes(sb, rows.stream().map(row -> row.get(field)).toList());
			}
			for (int v = 0; v < streams.size(); v++) {
				sb.append("v" + (v + 1) + "_data:\n");
				appendBytes(sb, streams.get(v));
			}
		}

		private static void appendBytes(StringBuilder sb, List<Integer> bytes) {
			for (int i = 0; i < bytes.size(); i++) {
				sb.append(i % 16 == 0 ? "  .byte " : ", ").append(bytes.get(i));
				if (i % 16 == 15 || i + 1 == bytes.size()) sb.append("\n");
			}
		}
	}

	private Encoding encoding(SIDScoreIR.TimedScore score) {
		List<VoiceData> voices = new ArrayList<>();
		for (int v = 1; v <= 3; v++) {
			var voice = score.voices().get(v);
			voices.add(voice == null || voice.instrument() == null
					? new VoiceData(List.of(0), List.of(0, 0, 0, 0, 0, 0), true, Map.of())
					: buildVoiceData(voice, voice.instrument(), score));
		}
		var raw = encoding(score, voices, false);
		if (voices.stream().anyMatch(data -> !data.compactSupported())) {
			// A switch cannot be represented in the semantic stream. Try sharing
			// complete raw events across voices before settling on raw runs.
			if (compress && voices.stream().anyMatch(data -> !data.switches().isEmpty())
					&& score.voices().values().stream().allMatch(v -> instrumentProfiles(v).size() <= 256)) {
				var dict = EventDictionary.create(voices);
				if (dict != null && dict.byteSize() < raw.bytes() - raw.saved()) {
					return new Encoding(false, voices, List.of(), dict.byteSize(), 0, dict);
				}
			}
			return raw;
		}
		var compact = encoding(score, voices, true);
		return compact.cost() <= raw.cost() ? compact : raw;
	}

	private Encoding encoding(SIDScoreIR.TimedScore score, List<VoiceData> voices, boolean compact) {
		List<VoiceCompression.Plan> plans = new ArrayList<>();
		int total = 0, saved = 0;
		for (int v = 1; v <= 3; v++) {
			var data = voices.get(v - 1);
			var bytes = compact ? data.compactBytes() : data.rawBytes();
			total += bytes.size();
			if (!compress) continue;
			int start = -1, end = -1;
			var voice = score.voices().get(v);
			if (score.loop().isPresent() && voice != null) {
				var loop = score.loop().get();
				var events = FrameEventCompiler.compileVoice(voice, score);
				start = streamOffset(events, FrameEventCompiler.eventIndex(events, loop.start()), voice.instrument(), compact);
				end = streamOffset(events, FrameEventCompiler.eventIndex(events, loop.end()), voice.instrument(), compact);
			}
			var plan = VoiceCompression.plan(bytes, compact, start, end);
			plans.add(plan);
			saved += plan.saved();
		}
		return new Encoding(compact, voices, plans, total, saved > PATTERN_DECODER_BUDGET ? saved : 0, null);
	}

	public void assemble(Path asm, Path outPrg) throws IOException, InterruptedException {
		assembleWithCoreSize(asm, outPrg);
	}

	/** Player plus score bytes, when the backend emits SIDScore layout information. */
	public OptionalInt assembleWithCoreSize(Path asm, Path outPrg) throws IOException, InterruptedException {
		Path kickAssJar = resolveKickAssJar();
		if (kickAssJar == null) {
			throw new IOException("KickAssembler jar not found. Set -D" + KICKASS_JAR_PROPERTY
					+ "=<path> or place it at " + KICKASS_JAR + " or "
					+ Path.of("net.resheim.sidscore/lib/KickAss.jar"));
		}
		List<String> cmd = List.of(
				"java",
				"-jar",
				kickAssJar.toString(),
				asm.toString(),
				"-o",
				outPrg.toString()
		);
		ProcessBuilder pb = new ProcessBuilder(cmd);
		pb.redirectErrorStream(true);
		Process p = pb.start();
		byte[] out = p.getInputStream().readAllBytes();
		int code = p.waitFor();
		if (code != 0) {
			throw new IOException("KickAssembler failed (exit " + code + "):\n" + new String(out, StandardCharsets.UTF_8));
		}
		String prefix = "SIDScore core bytes ";
		return new String(out, StandardCharsets.UTF_8).lines().map(String::trim)
				.filter(line -> line.startsWith(prefix)).map(line -> line.substring(prefix.length()))
				.filter(value -> value.matches("[0-9]{1,5}")).mapToInt(Integer::parseInt).findFirst();
	}

	private Path resolveKickAssJar() {
		String configured = System.getProperty(KICKASS_JAR_PROPERTY, "").trim();
		if (!configured.isBlank()) {
			Path path = Path.of(configured);
			if (Files.isRegularFile(path)) {
				return path;
			}
		}
		if (Files.isRegularFile(KICKASS_JAR)) {
			return KICKASS_JAR;
		}
		Path repoRelative = Path.of("net.resheim.sidscore/lib/KickAss.jar");
		if (Files.isRegularFile(repoRelative)) {
			return repoRelative;
		}
		return null;
	}

	public void writeSid(Path prg, SIDScoreIR.TimedScore score, Path outSid) throws IOException {
		writeSid(prg, score, outSid, SidModel.MOS6581, new DriverAddresses(BASIC_LOAD_ADDR, LOAD_ADDR, PLAY_ADDR));
	}

	public void writeSid(Path prg, SIDScoreIR.TimedScore score, Path outSid, SidModel model) throws IOException {
		writeSid(prg, score, outSid, model, new DriverAddresses(BASIC_LOAD_ADDR, LOAD_ADDR, PLAY_ADDR));
	}

	public void writeSid(Path prg, SIDScoreIR.TimedScore score, Path outSid, SidModel model, DriverAddresses addresses) throws IOException {
		writeSid(prg, score, outSid, model, addresses, 1, 1);
	}

	public void writeSid(Path prg,
			SIDScoreIR.TimedScore score,
			Path outSid,
			SidModel model,
			DriverAddresses addresses,
			int songs,
			int startSong) throws IOException {
		byte[] prgBytes = Files.readAllBytes(prg);
		if (prgBytes.length < 2) {
			throw new IOException("PRG too small: " + prg);
		}
		byte[] data = prgBytes;

		DriverAddresses effective = addresses != null ? addresses : new DriverAddresses(BASIC_LOAD_ADDR, LOAD_ADDR, PLAY_ADDR);
		int prgLoadAddr = (prgBytes[0] & 0xFF) | ((prgBytes[1] & 0xFF) << 8);
		if (prgLoadAddr != effective.loadAddress()) {
			throw new IOException("PRG load address $" + hex4(prgLoadAddr)
					+ " does not match backend load address $" + hex4(effective.loadAddress()));
		}
		if (songs < 1 || songs > 0xFFFF) {
			throw new IOException("PSID tunes out of range (1..65535): " + songs);
		}
		if (startSong < 1 || startSong > songs) {
			throw new IOException("PSID start tune out of range (1.." + songs + "): " + startSong);
		}
		int initAddr = effective.initAddress();
		int playAddr = effective.playAddress();

		byte[] header = new byte[0x7C];
		writeAscii(header, 0x00, "PSID");
		write16be(header, 0x04, 2);      // version
		write16be(header, 0x06, 0x7C);   // data offset
		write16be(header, 0x08, 0);
		write16be(header, 0x0A, initAddr);
		write16be(header, 0x0C, playAddr);
		write16be(header, 0x0E, songs);
		write16be(header, 0x10, startSong);
		write32be(header, 0x12, 0);      // speed: 0 = VBI

		String title = score.title().orElse("SIDScore");
		String author = score.author().orElse("SIDScore");
		String released = score.released().orElse("2026");
		writePaddedAscii(header, 0x16, title, 32);
		writePaddedAscii(header, 0x36, author, 32);
		writePaddedAscii(header, 0x56, released, 32);

		int flags = 0;
		flags |= (score.system() == SIDScoreIR.VideoSystem.PAL) ? 0x04 : 0x08;
		flags |= (model != null ? model : SidModel.MOS6581).psidFlagBits();
		write16be(header, 0x76, flags);
		header[0x78] = 0; // start page
		header[0x79] = 0; // page length
		write16be(header, 0x7A, 0); // second SID addr

		byte[] out = new byte[header.length + data.length];
		System.arraycopy(header, 0, out, 0, header.length);
		System.arraycopy(data, 0, out, header.length, data.length);
		Files.write(outSid, out);
	}

	public void writeSidBundle(List<Path> tunePrgs,
			List<SIDScoreIR.TimedScore> tunes,
			Path outSid,
			SidModel model,
			DriverAddresses addresses) throws IOException, InterruptedException {
		writeSidBundle(tunePrgs, tunes, outSid, model, addresses, 1);
	}

	public void writeSidBundle(List<Path> tunePrgs,
			List<SIDScoreIR.TimedScore> tunes,
			Path outSid,
			SidModel model,
			DriverAddresses addresses,
			int startSong) throws IOException, InterruptedException {
		if (tunePrgs == null || tunePrgs.isEmpty()) {
			throw new IOException("SID bundle requires at least one PRG input");
		}
		if (tunes == null || tunes.isEmpty()) {
			throw new IOException("SID bundle requires score metadata");
		}
		if (tunePrgs.size() != tunes.size()) {
			throw new IOException("SID bundle PRG count (" + tunePrgs.size()
					+ ") does not match score count (" + tunes.size() + ")");
		}
		if (tunePrgs.size() == 1) {
			writeSid(tunePrgs.get(0), tunes.get(0), outSid, model, addresses, 1, startSong);
			return;
		}
		if (tunePrgs.size() > 255) {
			throw new IOException("SID bundle currently supports at most 255 tunes");
		}

		DriverAddresses effective = addresses != null ? addresses : new DriverAddresses(BASIC_LOAD_ADDR, LOAD_ADDR, PLAY_ADDR);
		List<byte[]> payloads = new ArrayList<>(tunePrgs.size());
		int maxImageBytes = 0;
		for (Path prgPath : tunePrgs) {
			byte[] prgBytes = Files.readAllBytes(prgPath);
			if (prgBytes.length < 2) {
				throw new IOException("PRG too small: " + prgPath);
			}
			int load = (prgBytes[0] & 0xFF) | ((prgBytes[1] & 0xFF) << 8);
			if (load != effective.loadAddress()) {
				throw new IOException("PRG load address $" + hex4(load) + " in " + prgPath
						+ " does not match backend load address $" + hex4(effective.loadAddress()));
			}
			byte[] image = Arrays.copyOfRange(prgBytes, 2, prgBytes.length);
			payloads.add(image);
			if (image.length > maxImageBytes) {
				maxImageBytes = image.length;
			}
		}

		int copyEndExclusive = effective.loadAddress() + maxImageBytes;
		if (copyEndExclusive > 0x10000) {
			throw new IOException("Bundle payload exceeds C64 address space");
		}

		int bundleInit = alignPage(Math.max(BUNDLE_MIN_INIT_ADDR, copyEndExclusive + BUNDLE_INIT_GUARD_BYTES));
		if (bundleInit >= BUNDLE_MAX_RAM_END) {
			throw new IOException("Bundle init address $" + hex4(bundleInit)
					+ " is outside safe RAM (<$A000). Reduce tune size/count.");
		}

		Path tmpAsm = Files.createTempFile("sidscore-bundle-", ".asm");
		Path tmpPrg = Files.createTempFile("sidscore-bundle-", ".prg");
		try {
			String asm = buildSidBundleAsm(payloads, effective, bundleInit);
			Files.writeString(tmpAsm, asm, StandardCharsets.US_ASCII);
			assemble(tmpAsm, tmpPrg);
			int bundleEnd = prgEndExclusive(tmpPrg);
			if (bundleEnd > BUNDLE_MAX_RAM_END) {
				throw new IOException("Bundle image ends at $" + hex4(bundleEnd - 1)
						+ " (>= $A000). Reduce tune size/count.");
			}
			DriverAddresses bundleAddresses = new DriverAddresses(
					effective.loadAddress(),
					bundleInit,
					effective.playAddress());
			writeSid(tmpPrg, tunes.get(0), outSid, model, bundleAddresses, tunes.size(), startSong);
		} finally {
			deleteIfExists(tmpAsm);
			deleteIfExists(tmpPrg);
		}
	}

	public void writePrgBundle(List<Path> tunePrgs,
			List<SIDScoreIR.TimedScore> tunes,
			Path outPrg,
			DriverAddresses addresses) throws IOException, InterruptedException {
		writePrgBundle(tunePrgs, tunes, null, outPrg, addresses);
	}

	public void writePrgBundle(List<Path> tunePrgs,
			List<SIDScoreIR.TimedScore> tunes,
			Path outAsm,
			Path outPrg,
			DriverAddresses addresses) throws IOException, InterruptedException {
		writePrgBundleWithStats(tunePrgs, tunes, outAsm, outPrg, addresses);
	}

	public SelectorStats writePrgBundleWithStats(List<Path> tunePrgs, List<SIDScoreIR.TimedScore> tunes,
			Path outAsm, Path outPrg, DriverAddresses addresses) throws IOException, InterruptedException {
		if (outPrg == null) {
			throw new IOException("PRG bundle requires an output PRG path");
		}
		Path asmPath = outAsm != null ? outAsm : Files.createTempFile("sidscore-prg-selector-", ".asm");
		try {
			var stats = writeSelector(tunePrgs, tunes, asmPath, addresses);
			assemble(asmPath, outPrg);
			int bundleEnd = prgEndExclusive(outPrg);
			if (bundleEnd > 0xA000) {
				throw new IOException("PRG selector image ends at $" + hex4(bundleEnd - 1)
						+ " (>= $A000). Reduce tune size/count or use --single-tune.");
			}
			return stats;
		} finally {
			if (outAsm == null) {
				deleteIfExists(asmPath);
			}
		}
	}

	public void writePrgBundleAsm(List<Path> tunePrgs,
			List<SIDScoreIR.TimedScore> tunes,
			Path outAsm,
			DriverAddresses addresses) throws IOException {
		writeSelector(tunePrgs, tunes, outAsm, addresses);
	}

	private SelectorStats writeSelector(List<Path> tunePrgs, List<SIDScoreIR.TimedScore> tunes,
			Path outAsm, DriverAddresses addresses) throws IOException {
		if (tunePrgs == null || tunePrgs.isEmpty()) {
			throw new IOException("PRG selector requires at least one PRG input");
		}
		if (tunes == null || tunes.isEmpty()) {
			throw new IOException("PRG selector requires score metadata");
		}
		if (tunePrgs.size() != tunes.size()) {
			throw new IOException("PRG selector PRG count (" + tunePrgs.size()
					+ ") does not match score count (" + tunes.size() + ")");
		}
		if (tunePrgs.size() > PRG_SELECTOR_MAX_TUNES) {
			throw new IOException("PRG selector supports at most " + PRG_SELECTOR_MAX_TUNES + " tunes");
		}

		DriverAddresses effective = addresses != null ? addresses : new DriverAddresses(BASIC_LOAD_ADDR, LOAD_ADDR, PLAY_ADDR);
		int copyAddress = effective.initAddress();
		List<byte[]> images = new ArrayList<>();
		for (Path path : tunePrgs) images.add(selectorPayload(path, effective));
		List<SelectorPayload> payloads = packSelector(images);
		int maxImageBytes = payloads.stream().mapToInt(SelectorPayload::unpackedBytes).max().orElseThrow();
		int totalPayloadBytes = payloads.stream().mapToInt(p -> p.packedBytes().length).sum();

		int copyEndExclusive = copyAddress + maxImageBytes;
		if (copyEndExclusive > 0x10000) {
			throw new IOException("PRG selector payload exceeds C64 address space");
		}

		int selectorAddress = alignPage(Math.max(PRG_SELECTOR_MIN_ADDR, copyEndExclusive + PRG_SELECTOR_GUARD_BYTES));
		if (selectorAddress >= 0xA000) {
			throw new IOException("PRG selector address $" + hex4(selectorAddress)
					+ " is outside visible RAM. Reduce tune size or use --single-tune.");
		}
		// Exact sizes (including the generated screen and tune tables) are checked by KickAssembler.
		if (selectorAddress + totalPayloadBytes > PRG_SELECTOR_MAX_RAM_END || 0x0900 + totalPayloadBytes > 0xA000) {
			throw new IOException("PRG selector payloads are too large. Reduce tune size/count or use --single-tune.");
		}

		String asm = buildPrgSelectorAsm(payloads, tunes, effective, selectorAddress, copyAddress);
		Files.writeString(outAsm, asm, StandardCharsets.US_ASCII);
		return new SelectorStats(copyAddress, selectorAddress, payloads.stream()
				.map(p -> new TuneSize(p.packedBytes().length, p.unpackedBytes(), p.base() + 1)).toList());
	}

	private void appendEventField(StringBuilder sb, EventDictionary dictionary, int column) {
		if (dictionary == null) sb.append("  iny\n  lda (TMP_PTR),y\n");
		else sb.append("  lda event_column_" + column + ",y\n");
	}

	private void appendRawVoiceUpdate(StringBuilder sb, String label, int voiceIndex, boolean switching, Encoding encoding) {
		boolean shared = encoding.shared();
		var dictionary = encoding.dictionary();
		int base = sidVoiceBase(voiceIndex);
		String cnt = label.toLowerCase() + "_cnt";
		String ptr = label.toLowerCase() + "_ptr";
		String ctrlVar = label.toLowerCase() + "_ctrl";
		String noteBase = label.toLowerCase() + "_note_base";
		String activeVar = label.toLowerCase() + "_active";
		String noiseVar = label.toLowerCase() + "_noise";

		sb.append(label + "_update:\n");
		sb.append("  lda " + cnt + "\n");
		sb.append("  ora " + cnt + "+1\n");
		sb.append("  beq " + label + "_load\n");
		sb.append("  lda " + cnt + "\n");
		sb.append("  bne " + label + "_dec_lo\n");
		sb.append("  dec " + cnt + "+1\n");
		sb.append("  lda #$ff\n");
		sb.append("  sta " + cnt + "\n");
		sb.append("  rts\n");
		sb.append(label + "_dec_lo:\n");
		sb.append("  dec " + cnt + "\n");
		sb.append("  rts\n\n");

		sb.append(label + "_load:\n");
		if (shared) {
			sb.append("  ldx #" + (voiceIndex - 1) * 2 + "\n  jsr pattern_load\n");
		} else {
			sb.append("  lda " + ptr + "\n");
			sb.append("  sta TMP_PTR\n");
			sb.append("  lda " + ptr + "+1\n");
			sb.append("  sta TMP_PTR+1\n");
		}
		sb.append("  ldy #$00\n");
		sb.append("  lda (TMP_PTR),y\n");
		if (dictionary != null) {
			sb.append("  cmp #" + dictionary.rows().size() + "\n  bcc " + label + "_lookup\n");
			if (switching) {
				sb.append("  beq " + label + "_end_marker\n  eor #$ff\n  tax\n");
				sb.append("  jsr " + label + "_init_instrument\n");
				sb.append("  inc " + ptr + "\n  bne " + label + "_load\n  inc " + ptr + "+1\n  jmp " + label + "_load\n");
				sb.append(label + "_end_marker:\n");
			}
			sb.append("  jmp " + label + "_done\n" + label + "_lookup:\n  tay\n");
			sb.append("  lda event_column_0,y\n  sta " + cnt + "\n");
			// Both count bytes are zero on entry, so short events need only the low byte.
			if (!dictionary.shortDurations()) sb.append("  lda event_column_1,y\n  sta " + cnt + "+1\n");
		} else {
			sb.append("  sta " + cnt + "\n");
			sb.append("  iny\n");
			sb.append("  lda (TMP_PTR),y\n");
			sb.append("  sta " + cnt + "+1\n");
			sb.append("  ora " + cnt + "\n");
			sb.append("  bne " + label + "_has_event\n");
			if (switching) {
				sb.append("  ldy #5\n  lda (TMP_PTR),y\n  cmp #$ff\n  bne " + label + "_end_marker\n");
				sb.append("  ldy #2\n  lda (TMP_PTR),y\n  tax\n  iny\n  lda (TMP_PTR),y\n  sta TMP_PTR+1\n  stx TMP_PTR\n");
				sb.append("  clc\n  lda " + ptr + "\n  adc #6\n  sta " + ptr + "\n  bcc " + label + "_instrument_advanced\n  inc " + ptr + "+1\n");
				sb.append(label + "_instrument_advanced:\n  jsr " + label + "_instrument_call\n  jmp " + label + "_load\n");
				sb.append(label + "_instrument_call:\n  jmp (TMP_PTR)\n");
				sb.append(label + "_end_marker:\n");
			}
			sb.append("  jmp " + label + "_done\n");
			sb.append(label + "_has_event:\n");
		}
		appendEventField(sb, dictionary, 2);
		sb.append("  sta $" + hex4(base + 0) + "\n");
		sb.append("  sta tmp_byte\n");
		appendEventField(sb, dictionary, 3);
		sb.append("  sta $" + hex4(base + 1) + "\n");
		sb.append("  ora tmp_byte\n");
		sb.append("  sta tmp_byte\n");
		appendEventField(sb, dictionary, 4);
		sb.append("  tax\n");
		sb.append("  and #$f7\n");
		sb.append("  sta $" + hex4(base + 4) + "\n");
		sb.append("  sta " + ctrlVar + "\n");
		sb.append("  txa\n");
		sb.append("  and #$01\n");
		sb.append("  ora tmp_byte\n");
		sb.append("  beq " + label + "_inactive\n");
		sb.append("  lda #$01\n");
		sb.append("  sta " + activeVar + "\n");
		sb.append("  jmp " + label + "_active_set\n");
		sb.append(label + "_inactive:\n");
		sb.append("  lda #$00\n");
		sb.append("  sta " + activeVar + "\n");
		sb.append(label + "_active_set:\n");
		sb.append("  txa\n");
		sb.append("  sta tmp_byte\n");
		appendEventField(sb, dictionary, 5);
		sb.append("  sta " + noteBase + "\n");
		sb.append("  and #$80\n");
		sb.append("  beq " + label + "_not_noise\n");
		sb.append("  lda #$01\n");
		sb.append("  sta " + noiseVar + "\n");
		sb.append("  lda " + noteBase + "\n");
		sb.append("  and #$7f\n");
		sb.append("  sta " + noteBase + "\n");
		sb.append("  jmp " + label + "_noise_done\n");
		sb.append(label + "_not_noise:\n");
		sb.append("  lda #$00\n");
		sb.append("  sta " + noiseVar + "\n");
		sb.append(label + "_noise_done:\n");
		sb.append("  lda " + activeVar + "\n");
		sb.append("  bne " + label + "_active_ok\n");
		sb.append("  jsr " + label + "_pitchseq_reset\n");
		sb.append("  jsr " + label + "_vibseq_reset\n");
		sb.append(label + "_active_ok:\n");
		sb.append("  lda tmp_byte\n");
		sb.append("  and #$01\n");
		sb.append("  beq " + label + "_pwm_no_reset\n");
		sb.append("  lda tmp_byte\n");
		sb.append("  and #$08\n");
		sb.append("  bne " + label + "_pwm_no_reset\n");
		sb.append("  jsr " + label + "_gateseq_reset\n");
		sb.append("  jsr " + label + "_waveseq_reset\n");
		sb.append("  jsr " + label + "_pwm_reset\n");
		sb.append("  jsr " + label + "_pitchseq_reset\n");
		sb.append("  jsr " + label + "_vibseq_reset\n");
		sb.append("  jsr " + label + "_filterseq_reset\n");
		sb.append(label + "_pwm_no_reset:\n");
		sb.append("  lda tmp_byte\n");
		sb.append("  and #$01\n");
		sb.append("  beq " + label + "_note_no_apply\n");
		sb.append("  lda " + noiseVar + "\n");
		sb.append("  bne " + label + "_note_no_apply\n");
		sb.append("  jsr " + label + "_apply_note\n");
		sb.append(label + "_note_no_apply:\n");
		if (shared) {
			sb.append("  ldx #" + (voiceIndex - 1) * 2 + "\n  lda #6\n  jsr pattern_advance\n");
		} else if (dictionary != null) {
			sb.append("  inc " + ptr + "\n  bne " + label + "_dec\n  inc " + ptr + "+1\n");
		} else {
			sb.append("  lda " + ptr + "\n");
			sb.append("  clc\n");
			sb.append("  adc #$06\n");
			sb.append("  sta " + ptr + "\n");
			sb.append("  bcc " + label + "_dec\n");
			sb.append("  inc " + ptr + "+1\n");
		}
		sb.append(label + "_dec:\n");
		sb.append("  jmp " + label + "_dec_lo\n");
		sb.append(label + "_done:\n");
		sb.append("  lda #$00\n");
		sb.append("  sta $" + hex4(base + 4) + "\n");
		sb.append("  sta " + ctrlVar + "\n");
		sb.append("  sta " + activeVar + "\n");
		sb.append("  sta " + noiseVar + "\n");
		sb.append("  jsr " + label + "_pitchseq_reset\n");
		sb.append("  jsr " + label + "_vibseq_reset\n");
		sb.append("  rts\n\n");
	}

	private void appendPrgVisuals(StringBuilder sb, SIDScoreIR.TimedScore score, int init, int play) {
		List<PrgScreenLine> lines = prgScreenLines(score, init, play);

		sb.append("sidscore_prg_visual_init:\n");
		sb.append("  lda #$06\n");
		sb.append("  sta BORDER_COLOR\n");
		sb.append("  lda #$00\n");
		sb.append("  sta BACKGROUND_COLOR\n");
		sb.append("  ldx #$00\n");
		sb.append("sidscore_prg_clear_loop:\n");
		sb.append("  lda #$20\n");
		for (int page = 0; page < 4; page++) {
			sb.append("  sta $" + hex4(0x0400 + page * 0x0100) + ",x\n");
		}
		sb.append("  lda #$0e\n");
		for (int page = 0; page < 4; page++) {
			sb.append("  sta $" + hex4(0xD800 + page * 0x0100) + ",x\n");
		}
		sb.append("  inx\n");
		sb.append("  bne sidscore_prg_clear_loop\n");
		for (int i = 0; i < lines.size(); i++) {
			sb.append("  jsr sidscore_prg_line_" + i + "\n");
		}
		sb.append("  rts\n\n");

		for (int i = 0; i < lines.size(); i++) {
			appendPrgScreenLine(sb, i, lines.get(i));
		}

		sb.append("sidscore_prg_border_fx:\n");
		sb.append("  lda v1_active\n");
		sb.append("  ora v2_active\n");
		sb.append("  ora v3_active\n");
		sb.append("  bne sidscore_prg_border_active\n");
		sb.append("  lda #$06\n");
		sb.append("  sta BORDER_COLOR\n");
		sb.append("  rts\n");
		sb.append("sidscore_prg_border_active:\n");
		sb.append("  inc sidscore_prg_border_phase\n");
		sb.append("  lda sidscore_prg_border_phase\n");
		sb.append("  lsr\n");
		sb.append("  lsr\n");
		sb.append("  and #$0f\n");
		sb.append("  tax\n");
		sb.append("  lda sidscore_prg_border_colors,x\n");
		sb.append("  sta BORDER_COLOR\n");
		sb.append("  rts\n");
		sb.append("sidscore_prg_border_phase:\n");
		sb.append("  .byte $00\n");
		sb.append("sidscore_prg_border_colors:\n");
		sb.append("  .byte $06, $0e, $03, $0f, $01, $0f, $03, $0e, $06, $0e, $03, $0d, $01, $0d, $03, $0e\n\n");
	}

	private List<PrgScreenLine> prgScreenLines(SIDScoreIR.TimedScore score, int init, int play) {
		List<PrgScreenLine> lines = new ArrayList<>();
		String title = score.title().orElse("Untitled");
		String author = score.author().orElse("Unknown author");
		String released = score.released().orElse("Unknown release");
		String system = score.system().name();
		String tempo = score.tempoBpm() + " BPM";

		lines.add(centeredPrgLine(1, 14, "SIDSCORE PRG PLAYER"));
		lines.add(centeredPrgLine(2, 3, "SID INFO"));
		lines.add(new PrgScreenLine(4, 2, 1, fitScreenText("TITLE: " + title, 36)));
		lines.add(new PrgScreenLine(5, 2, 1, fitScreenText("AUTHOR: " + author, 36)));
		lines.add(new PrgScreenLine(6, 2, 1, fitScreenText("RELEASED: " + released, 36)));
		lines.add(new PrgScreenLine(8, 2, 13, fitScreenText("SYSTEM: " + system + "  TEMPO: " + tempo, 36)));
		lines.add(centeredPrgLine(11, 7, "MADE WITH SIDSCORE"));
		lines.add(centeredPrgLine(13, 15, "INIT $" + hex4(init) + "  PLAY $" + hex4(play)));
		return lines;
	}

	private PrgScreenLine centeredPrgLine(int row, int color, String text) {
		String fitted = fitScreenText(text, 40);
		return new PrgScreenLine(row, Math.max(0, (40 - fitted.length()) / 2), color, fitted);
	}

	private String fitScreenText(String text, int maxLen) {
		StringBuilder out = new StringBuilder();
		String upper = text == null ? "" : text.toUpperCase(java.util.Locale.ROOT);
		for (int i = 0; i < upper.length() && out.length() < maxLen; i++) {
			char ch = upper.charAt(i);
			out.append(isSupportedScreenChar(ch) ? ch : ' ');
		}
		return out.toString().stripTrailing();
	}

	private boolean isSupportedScreenChar(char ch) {
		return (ch >= 'A' && ch <= 'Z')
				|| (ch >= '0' && ch <= '9')
				|| " .,:;-/+$()&!?".indexOf(ch) >= 0;
	}

	private void appendPrgScreenLine(StringBuilder sb, int index, PrgScreenLine line) {
		int screenAddress = 0x0400 + line.row() * 40 + line.column();
		int colorAddress = 0xD800 + line.row() * 40 + line.column();
		sb.append("sidscore_prg_line_" + index + ":\n");
		sb.append("  ldx #$00\n");
		sb.append("sidscore_prg_line_" + index + "_loop:\n");
		sb.append("  lda sidscore_prg_line_" + index + "_text,x\n");
		sb.append("  beq sidscore_prg_line_" + index + "_done\n");
		sb.append("  sta $" + hex4(screenAddress) + ",x\n");
		sb.append("  lda #$" + hex2(line.color()) + "\n");
		sb.append("  sta $" + hex4(colorAddress) + ",x\n");
		sb.append("  inx\n");
		sb.append("  jmp sidscore_prg_line_" + index + "_loop\n");
		sb.append("sidscore_prg_line_" + index + "_done:\n");
		sb.append("  rts\n");
		sb.append("sidscore_prg_line_" + index + "_text:\n");
		sb.append("  .byte ");
		for (int i = 0; i < line.text().length(); i++) {
			if (i > 0) {
				sb.append(", ");
			}
			sb.append("$").append(hex2(screenCode(line.text().charAt(i))));
		}
		if (!line.text().isEmpty()) {
			sb.append(", ");
		}
		sb.append("$00\n\n");
	}

	private int screenCode(char ch) {
		if (ch >= 'A' && ch <= 'Z') {
			return ch - 'A' + 1;
		}
		if (ch >= '0' && ch <= '9') {
			return ch;
		}
		return switch (ch) {
			case ' ' -> 0x20;
			case '.' -> 0x2E;
			case ',' -> 0x2C;
			case ':' -> 0x3A;
			case ';' -> 0x3B;
			case '-' -> 0x2D;
			case '/' -> 0x2F;
			case '+' -> 0x2B;
			case '$' -> 0x24;
			case '(' -> 0x28;
			case ')' -> 0x29;
			case '&' -> 0x26;
			case '!' -> 0x21;
			case '?' -> 0x3F;
			default -> 0x20;
		};
	}

	private static final record PrgScreenLine(int row, int column, int color, String text) {
	}

	private void appendCompactVoiceUpdate(StringBuilder sb, String label, int voiceIndex, int noiseFreq, boolean shared) {
		int base = sidVoiceBase(voiceIndex);
		String cnt = label.toLowerCase() + "_cnt";
		String ptr = label.toLowerCase() + "_ptr";
		String ctrlBase = label.toLowerCase() + "_ctrl_base";
		String ctrlVar = label.toLowerCase() + "_ctrl";
		String noteBase = label.toLowerCase() + "_note_base";
		String activeVar = label.toLowerCase() + "_active";
		String noiseVar = label.toLowerCase() + "_noise";

		sb.append(label + "_update:\n");
		sb.append("  lda " + cnt + "\n");
		sb.append("  ora " + cnt + "+1\n");
		sb.append("  beq " + label + "_load\n");
		sb.append("  lda " + cnt + "\n");
		sb.append("  bne " + label + "_dec_lo\n");
		sb.append("  dec " + cnt + "+1\n");
		sb.append("  lda #$ff\n");
		sb.append("  sta " + cnt + "\n");
		sb.append("  rts\n");
		sb.append(label + "_dec_lo:\n");
		sb.append("  dec " + cnt + "\n");
		sb.append("  rts\n\n");

		sb.append(label + "_load:\n");
		if (shared) {
			sb.append("  ldx #" + (voiceIndex - 1) * 2 + "\n  jsr pattern_load\n");
		} else {
			sb.append("  lda " + ptr + "\n");
			sb.append("  sta TMP_PTR\n");
			sb.append("  lda " + ptr + "+1\n");
			sb.append("  sta TMP_PTR+1\n");
		}
		sb.append("  ldy #$00\n");
		sb.append("  lda (TMP_PTR),y\n");
		sb.append("  bne " + label + "_has_command\n");
		sb.append("  jmp " + label + "_done\n");
		sb.append(label + "_has_command:\n");
		sb.append("  tax\n");
		sb.append("  iny\n");
		sb.append("  cpx #$" + hex2(VOICE_CMD_LONG) + "\n");
		sb.append("  beq " + label + "_long\n");
		sb.append("  bcs " + label + "_noise_short\n");
		sb.append("  txa\n");
		sb.append("  and #$3f\n");
		sb.append("  sta " + cnt + "\n");
		sb.append("  lda #$00\n");
		sb.append("  sta " + cnt + "+1\n");
		sb.append("  txa\n");
		sb.append("  and #$c0\n");
		sb.append("  cmp #$" + hex2(VOICE_CMD_NOTE_ON) + "\n");
		sb.append("  beq " + label + "_note_on_short\n");
		sb.append("  cmp #$" + hex2(VOICE_CMD_NOTE_OFF) + "\n");
		sb.append("  beq " + label + "_note_off_short\n");
		sb.append("  sty tmp_len\n");
		sb.append("  jmp " + label + "_rest_event\n\n");

		sb.append(label + "_note_on_short:\n");
		sb.append("  lda (TMP_PTR),y\n");
		sb.append("  sta " + noteBase + "\n");
		sb.append("  iny\n");
		sb.append("  sty tmp_len\n");
		sb.append("  jmp " + label + "_note_on_event\n\n");

		sb.append(label + "_note_off_short:\n");
		sb.append("  lda (TMP_PTR),y\n");
		sb.append("  sta " + noteBase + "\n");
		sb.append("  iny\n");
		sb.append("  sty tmp_len\n");
		sb.append("  jmp " + label + "_note_off_event\n\n");

		sb.append(label + "_noise_short:\n");
		sb.append("  txa\n");
		sb.append("  and #$3f\n");
		sb.append("  sta " + cnt + "\n");
		sb.append("  lda #$00\n");
		sb.append("  sta " + cnt + "+1\n");
		sb.append("  sty tmp_len\n");
		sb.append("  jmp " + label + "_noise_event\n\n");

		sb.append(label + "_long:\n");
		sb.append("  lda (TMP_PTR),y\n");
		sb.append("  sta tmp_byte\n");
		sb.append("  iny\n");
		sb.append("  lda (TMP_PTR),y\n");
		sb.append("  sta " + cnt + "\n");
		sb.append("  iny\n");
		sb.append("  lda (TMP_PTR),y\n");
		sb.append("  sta " + cnt + "+1\n");
		sb.append("  iny\n");
		sb.append("  lda " + cnt + "\n");
		sb.append("  ora " + cnt + "+1\n");
		sb.append("  bne " + label + "_long_has_duration\n");
		sb.append("  jmp " + label + "_done\n");
		sb.append(label + "_long_has_duration:\n");
		sb.append("  lda tmp_byte\n");
		sb.append("  cmp #$" + hex2(VOICE_LONG_NOTE_ON) + "\n");
		sb.append("  beq " + label + "_long_note_on\n");
		sb.append("  cmp #$" + hex2(VOICE_LONG_NOTE_OFF) + "\n");
		sb.append("  beq " + label + "_long_note_off\n");
		sb.append("  cmp #$" + hex2(VOICE_LONG_NOISE) + "\n");
		sb.append("  beq " + label + "_long_noise\n");
		sb.append("  cmp #$" + hex2(VOICE_LONG_SILENCE) + "\n");
		sb.append("  beq " + label + "_long_silence\n");
		sb.append("  sty tmp_len\n");
		sb.append("  jmp " + label + "_rest_event\n\n");

		sb.append(label + "_long_note_on:\n");
		sb.append("  lda (TMP_PTR),y\n");
		sb.append("  sta " + noteBase + "\n");
		sb.append("  iny\n");
		sb.append("  sty tmp_len\n");
		sb.append("  jmp " + label + "_note_on_event\n\n");

		sb.append(label + "_long_note_off:\n");
		sb.append("  lda (TMP_PTR),y\n");
		sb.append("  sta " + noteBase + "\n");
		sb.append("  iny\n");
		sb.append("  sty tmp_len\n");
		sb.append("  jmp " + label + "_note_off_event\n\n");

		sb.append(label + "_long_noise:\n");
		sb.append("  sty tmp_len\n");
		sb.append("  jmp " + label + "_noise_event\n\n");

		sb.append(label + "_long_silence:\n");
		sb.append("  sty tmp_len\n");
		sb.append("  jmp " + label + "_silence_event\n\n");

		sb.append(label + "_advance_ptr:\n");
		if (shared) {
			sb.append("  ldx #" + (voiceIndex - 1) * 2 + "\n  lda tmp_len\n  jmp pattern_advance\n");
		} else {
			sb.append("  lda " + ptr + "\n");
			sb.append("  clc\n");
			sb.append("  adc tmp_len\n");
			sb.append("  sta " + ptr + "\n");
			sb.append("  bcc " + label + "_advance_done\n");
			sb.append("  inc " + ptr + "+1\n");
			sb.append(label + "_advance_done:\n");
			sb.append("  rts\n\n");

		}
		sb.append(label + "_rest_event:\n");
		sb.append("  jsr " + label + "_advance_ptr\n");
		sb.append("  lda #$00\n");
		sb.append("  sta $" + hex4(base + 0) + "\n");
		sb.append("  sta $" + hex4(base + 1) + "\n");
		sb.append("  lda " + ctrlBase + "\n");
		sb.append("  and #$fe\n");
		sb.append("  sta $" + hex4(base + 4) + "\n");
		sb.append("  sta " + ctrlVar + "\n");
		sb.append("  lda #$00\n");
		sb.append("  sta " + noteBase + "\n");
		sb.append("  sta " + activeVar + "\n");
		sb.append("  sta " + noiseVar + "\n");
		sb.append("  jsr " + label + "_pitchseq_reset\n");
		sb.append("  jsr " + label + "_vibseq_reset\n");
		sb.append("  jmp " + label + "_dec_lo\n\n");

		sb.append(label + "_silence_event:\n");
		sb.append("  jsr " + label + "_advance_ptr\n");
		sb.append("  lda #$00\n");
		sb.append("  sta $" + hex4(base + 0) + "\n");
		sb.append("  sta $" + hex4(base + 1) + "\n");
		sb.append("  sta $" + hex4(base + 4) + "\n");
		sb.append("  sta " + ctrlVar + "\n");
		sb.append("  sta " + noteBase + "\n");
		sb.append("  sta " + activeVar + "\n");
		sb.append("  sta " + noiseVar + "\n");
		sb.append("  jsr " + label + "_pitchseq_reset\n");
		sb.append("  jsr " + label + "_vibseq_reset\n");
		sb.append("  jmp " + label + "_dec_lo\n\n");

		sb.append(label + "_note_on_event:\n");
		sb.append("  jsr " + label + "_advance_ptr\n");
		sb.append("  lda " + noteBase + "\n");
		sb.append("  and #$7f\n");
		sb.append("  sta " + noteBase + "\n");
		sb.append("  lda #$00\n");
		sb.append("  sta " + noiseVar + "\n");
		sb.append("  lda #$01\n");
		sb.append("  sta " + activeVar + "\n");
		sb.append("  lda " + ctrlBase + "\n");
		sb.append("  ora #$01\n");
		sb.append("  sta " + ctrlVar + "\n");
		sb.append("  sta $" + hex4(base + 4) + "\n");
		sb.append("  jsr " + label + "_gateseq_reset\n");
		sb.append("  jsr " + label + "_waveseq_reset\n");
		sb.append("  jsr " + label + "_pwm_reset\n");
		sb.append("  jsr " + label + "_pitchseq_reset\n");
		sb.append("  jsr " + label + "_vibseq_reset\n");
		sb.append("  jsr " + label + "_filterseq_reset\n");
		sb.append("  jsr " + label + "_apply_note\n");
		sb.append("  jmp " + label + "_dec_lo\n\n");

		sb.append(label + "_note_off_event:\n");
		sb.append("  jsr " + label + "_advance_ptr\n");
		sb.append("  lda " + noteBase + "\n");
		sb.append("  and #$7f\n");
		sb.append("  sta " + noteBase + "\n");
		sb.append("  lda #$00\n");
		sb.append("  sta " + noiseVar + "\n");
		sb.append("  lda #$01\n");
		sb.append("  sta " + activeVar + "\n");
		sb.append("  lda " + ctrlBase + "\n");
		sb.append("  and #$fe\n");
		sb.append("  sta " + ctrlVar + "\n");
		sb.append("  sta $" + hex4(base + 4) + "\n");
		sb.append("  jsr " + label + "_write_base_note\n");
		sb.append("  jmp " + label + "_dec_lo\n\n");

		sb.append(label + "_noise_event:\n");
		sb.append("  jsr " + label + "_advance_ptr\n");
		sb.append("  lda #$" + hex2(noiseFreq & 0xff) + "\n");
		sb.append("  sta $" + hex4(base + 0) + "\n");
		sb.append("  lda #$" + hex2((noiseFreq >> 8) & 0xff) + "\n");
		sb.append("  sta $" + hex4(base + 1) + "\n");
		sb.append("  lda #$00\n");
		sb.append("  sta " + noteBase + "\n");
		sb.append("  lda #$01\n");
		sb.append("  sta " + activeVar + "\n");
		sb.append("  sta " + noiseVar + "\n");
		sb.append("  lda " + ctrlBase + "\n");
		sb.append("  and #$0f\n");
		sb.append("  ora #$81\n");
		sb.append("  sta " + ctrlVar + "\n");
		sb.append("  sta $" + hex4(base + 4) + "\n");
		sb.append("  jsr " + label + "_gateseq_reset\n");
		sb.append("  jsr " + label + "_waveseq_reset\n");
		sb.append("  jsr " + label + "_pwm_reset\n");
		sb.append("  jsr " + label + "_pitchseq_reset\n");
		sb.append("  jsr " + label + "_vibseq_reset\n");
		sb.append("  jsr " + label + "_filterseq_reset\n");
		sb.append("  jmp " + label + "_dec_lo\n");

		sb.append(label + "_write_base_note:\n");
		sb.append("  lda " + noteBase + "\n");
		sb.append("  asl\n");
		sb.append("  tay\n");
		sb.append("  lda note_freq_table,y\n");
		sb.append("  sta $" + hex4(base + 0) + "\n");
		sb.append("  iny\n");
		sb.append("  lda note_freq_table,y\n");
		sb.append("  sta $" + hex4(base + 1) + "\n");
		sb.append("  rts\n\n");

		sb.append(label + "_done:\n");
		sb.append("  lda #$00\n");
		sb.append("  sta $" + hex4(base + 4) + "\n");
		sb.append("  sta " + ctrlVar + "\n");
		sb.append("  sta " + activeVar + "\n");
		sb.append("  sta " + noiseVar + "\n");
		sb.append("  jsr " + label + "_pitchseq_reset\n");
		sb.append("  jsr " + label + "_vibseq_reset\n");
		sb.append("  rts\n\n");
	}

	/** Test the stream pointer only after the current event has finished. The effects
	 * scheduler and the other voices keep running while this voice rewinds. */
	private void appendLoop(StringBuilder sb, SIDScoreIR.TimedScore score, SIDScoreIR.TimedVoice voice,
			Encoding encoding) {
		boolean compact = encoding.compact();
		var plan = encoding.voice(voice.index());
		var loop = score.loop().orElseThrow();
		var events = FrameEventCompiler.compileVoice(voice, score);
		int first = FrameEventCompiler.eventIndex(events, loop.start());
		int limit = FrameEventCompiler.eventIndex(events, loop.end());
		String v = "v" + voice.index();
		int stride = encoding.dictionary() == null ? 1 : 6;
		String start = v + "_data + " + plan.offset(streamOffset(events, first, voice.instrument(), compact), compact) / stride;
		String end = v + "_data + " + plan.offset(streamOffset(events, limit, voice.instrument(), compact), compact) / stride;
		String done = v + "_loop_done";
		var profiles = instrumentProfiles(voice);
		String init = v + "_loop_init";
		if (profiles.size() > 1) {
			var instrument = events.get(first).instrument();
			int index = instrument == null ? 0 : profiles.indexOf(instrument);
			init = v + "_instrument_" + index + ".init";
		} else {
			sb.append(init + ":\n");
			appendInstrumentInit(sb, voice.instrument(), voice.index(), compact);
			sb.append("  rts\n");
		}
		if (loop.passes() > 0) sb.append(v + "_passes: .byte 0\n");
		sb.append(v + "_check_loop:\n");
		sb.append("  lda " + v + "_cnt\n  ora " + v + "_cnt+1\n  bne " + done + "\n");
		sb.append("  lda " + v + "_ptr\n  cmp #<(" + end + ")\n  bne " + done + "\n");
		sb.append("  lda " + v + "_ptr+1\n  cmp #>(" + end + ")\n  bne " + done + "\n");
		if (loop.passes() > 0) {
			sb.append("  lda " + v + "_passes\n  cmp #1\n  beq " + done + "\n  dec " + v + "_passes\n");
		}
		sb.append("  lda #<(" + start + ")\n  sta " + v + "_ptr\n");
		sb.append("  lda #>(" + start + ")\n  sta " + v + "_ptr+1\n");
		sb.append("  jmp " + init + "\n" + done + ":\n  rts\n");
	}

	private int streamOffset(List<FrameEventCompiler.FrameEvent> events, int index,
			SIDScoreIR.InstrumentIR initial, boolean compact) {
		var prefix = events.subList(0, index);
		if (compact) return compressVoiceEvents(prefix, initial).size() - 1; // Exclude terminator.
		int bytes = index * 6;
		var current = initial;
		for (var event : prefix) {
			if (event.instrument() != null && !event.instrument().equals(current)) {
				current = event.instrument();
				bytes += 6;
			}
		}
		return bytes;
	}

	private void appendVoiceData(StringBuilder sb, int voiceIndex, Encoding encoding) {
		var plan = encoding.voice(voiceIndex);
		var data = encoding.voices().get(voiceIndex - 1);
		boolean compactVoiceData = encoding.compact();
		List<Integer> bytes = compactVoiceData ? data.compactBytes() : data.rawBytes();
		sb.append("// Voice " + voiceIndex + " " + (compactVoiceData ? "compact" : "raw")
				+ " event stream: " + (bytes.size() - plan.saved()) + " bytes");
		if (compactVoiceData) {
			sb.append(" (raw " + data.rawBytes().size() + ")");
		}
		sb.append("\n");
		sb.append("v" + voiceIndex + "_data:\n");
		var switches = data.switches();
		int next = 0;
		for (int i = 0; i < bytes.size();) {
			if (switches.containsKey(i)) {
				sb.append("  .word 0, v" + voiceIndex + "_instrument_" + switches.get(i) + ".init\n  .byte 0,$ff\n");
				i += 6;
			} else if (next < plan.calls().size() && plan.calls().get(next).start() == i) {
				var call = plan.calls().get(next++);
				sb.append(compactVoiceData ? "  .byte $40," + call.count() + "\n" : "  .word 0\n");
				sb.append("  .word v" + voiceIndex + "_data + " + call.target() + "\n");
				if (!compactVoiceData) sb.append("  .byte " + call.count() + "\n");
				i = call.end();
			} else {
				int end = Math.min(bytes.size(), i + (switches.isEmpty() ? 16 : 6));
				if (next < plan.calls().size()) end = Math.min(end, plan.calls().get(next).start());
				sb.append("  .byte ");
				while (i < end) {
					sb.append("$" + hex2(bytes.get(i++)));
					if (i < end) sb.append(", ");
				}
				sb.append("\n");
			}
		}
		sb.append("\n");
	}

	private static final record VibratoTables(Map<Integer, VibratoTable> byVoice, List<VibratoTable> tables) {
	}

	private static final record VibratoKey(SIDScoreIR.VideoSystem system, int referenceMidi,
			int delay, int rate, int amp, int inc) {
	}

	private static final record VibratoStep(int additionalFrames, int delta) {
	}

	private static final record VibratoTable(String name, VibratoKey key,
			List<VibratoStep> steps, int loopStartStep, boolean dense) {
		int byteSize() {
			return steps.size() * (dense() ? 2 : 4);
		}
	}

	private VibratoTables buildVibratoTables(SIDScoreIR.TimedScore score) {
		Map<Integer, VibratoTable> byVoice = new LinkedHashMap<>();
		Map<VibratoKey, VibratoTable> byKey = new LinkedHashMap<>();
		List<VibratoTable> tables = new ArrayList<>();
		for (int voiceIndex = 1; voiceIndex <= 3; voiceIndex++) {
			SIDScoreIR.TimedVoice tv = score.voices().get(voiceIndex);
			if (tv == null || tv.instrument() == null || instrumentProfiles(tv).size() > 1
					|| !tv.instrument().vibrato().active()) {
				continue;
			}
			int referenceMidi = firstMelodicMidi(tv);
			if (referenceMidi < 0) {
				continue;
			}
			SIDScoreIR.VibratoIR vibrato = tv.instrument().vibrato();
			VibratoKey key = new VibratoKey(score.system(), referenceMidi,
					vibrato.delay(), vibrato.rate(), vibrato.amp(), vibrato.inc());
			VibratoTable table = byKey.get(key);
			if (table == null) {
				table = buildVibratoTable(String.valueOf(tables.size()), key);
				byKey.put(key, table);
				tables.add(table);
			}
			byVoice.put(voiceIndex, table);
		}
		return new VibratoTables(byVoice, tables);
	}

	private int firstMelodicMidi(SIDScoreIR.TimedVoice tv) {
		for (SIDScoreIR.TimedEvent event : tv.events()) {
			if (event.type() == SIDScoreIR.TimedType.NOTE && event.pitchMidi().isPresent()) {
				return clampMidi(event.pitchMidi().getAsInt());
			}
		}
		return -1;
	}

	private VibratoTable buildVibratoTable(String name, VibratoKey key) {
		List<Integer> deltas = new ArrayList<>();
		for (int i = 0; i < key.delay(); i++) {
			deltas.add(0);
		}

		int phase = 0;
		int loopStartFrame;
		if (key.inc() == 0) {
			loopStartFrame = deltas.size();
		} else {
			loopStartFrame = -1;
			int depth = 0;
			while (loopStartFrame < 0) {
				depth = Math.min(key.amp(), depth + key.inc());
				phase = (phase + key.rate()) & 0xFF;
				if (depth >= key.amp()) {
					loopStartFrame = deltas.size();
				}
				deltas.add(vibratoDelta(key.referenceMidi(), key.system(), phase, depth));
			}
		}

		int period = vibratoPeriod(key.rate());
		int emittedLoopFrames = key.inc() == 0 ? 0 : 1;
		for (int i = emittedLoopFrames; i < period; i++) {
			phase = (phase + key.rate()) & 0xFF;
			deltas.add(vibratoDelta(key.referenceMidi(), key.system(), phase, key.amp()));
		}

		return compressVibratoTable(name, key, deltas, loopStartFrame);
	}

	private VibratoTable compressVibratoTable(String name, VibratoKey key,
			List<Integer> deltas, int loopStartFrame) {
		List<VibratoStep> steps = new ArrayList<>();
		compressVibratoRange(deltas, 0, loopStartFrame, steps);
		int loopStartStep = steps.size();
		compressVibratoRange(deltas, loopStartFrame, deltas.size(), steps);
		// Only the initial delay needs a counter when every following step
		// lasts a single frame. Leave small and sparse tables run-length encoded.
		boolean dense = compress && steps.size() >= 8 && steps.getFirst().additionalFrames() <= 255
				&& steps.stream().skip(1).allMatch(step -> step.additionalFrames() == 0);
		return new VibratoTable(name, key, List.copyOf(steps), loopStartStep, dense);
	}

	private void compressVibratoRange(List<Integer> deltas, int start, int end, List<VibratoStep> steps) {
		for (int index = start; index < end; ) {
			int delta = deltas.get(index);
			int run = 1;
			while (index + run < end && deltas.get(index + run) == delta && run < 0x10000) {
				run++;
			}
			steps.add(new VibratoStep(run - 1, delta));
			index += run;
		}
	}

	private int vibratoDelta(int referenceMidi, SIDScoreIR.VideoSystem system, int phase, int depth) {
		double radians = (phase / 256.0) * Math.PI * 2.0;
		double depthSemitones = (depth / 255.0) * VIBRATO_MAX_SEMITONES;
		double offsetSemitones = Math.sin(radians) * depthSemitones;
		int base = freqRegFromMidi(referenceMidi, system);
		int bent = freqRegFromMidi(referenceMidi + offsetSemitones, system);
		int delta = bent - base;
		if (delta < -32768) {
			return -32768;
		}
		if (delta > 32767) {
			return 32767;
		}
		return delta;
	}

	private int vibratoPeriod(int rate) {
		return 256 / gcd(256, rate & 0xFF);
	}

	private int gcd(int a, int b) {
		while (b != 0) {
			int tmp = a % b;
			a = b;
			b = tmp;
		}
		return Math.max(1, a);
	}

	private static String pwTableLabel(String name) {
		return "pw_table_" + name;
	}

	private static String waveTableLabel(String name) {
		return "wave_table_" + name;
	}

	private static String gateTableLabel(String name) {
		return "gate_table_" + name;
	}

	private static String pitchTableLabel(String name) {
		return "pitch_table_" + name;
	}

	private static String vibTableLabel(String name) {
		return "vib_table_" + name;
	}

	private static String filterTableLabel(String name) {
		return "filter_table_" + name;
	}

	// A step is applied on its load frame. Store only the remaining frames.
	// Carry stays clear for HOLD (zero duration) through the subsequent LDA/STA/INY.
	private void appendTableDuration(StringBuilder sb, String cnt) {
		sb.append("  sec\n  lda (TMP_PTR),y\n  sbc #1\n  sta " + cnt + "\n");
		sb.append("  iny\n  lda (TMP_PTR),y\n  sbc #0\n  sta " + cnt + "+1\n");
	}

	private void appendPwmUpdate(StringBuilder sb, String label, int voiceIndex, SIDScoreIR.TableIR pwTable) {
		int base = sidVoiceBase(voiceIndex);
		String cnt = label.toLowerCase() + "_pw_cnt";
		String idx = label.toLowerCase() + "_pw_idx";
		String pw = label.toLowerCase() + "_pw";
		String pwBase = label.toLowerCase() + "_pw_base";
		String pwMin = label.toLowerCase() + "_pw_min";
		String pwMax = label.toLowerCase() + "_pw_max";
		String pwSweep = label.toLowerCase() + "_pw_sweep";
		String activeVar = label.toLowerCase() + "_active";

		sb.append(label + "_pwm_update:\n");
		sb.append("  lda " + activeVar + "\n");
		sb.append("  bne " + label + "_pwm_active\n");
		sb.append("  rts\n");
		sb.append(label + "_pwm_active:\n");
		if (pwTable != null) {
			String tableLabel = pwTableLabel(pwTable.name()) + "_data";
			int count = pwTable.steps().size();
			int loopFlag = pwTable.loop() ? 1 : 0;

			sb.append("  lda " + cnt + "\n");
			sb.append("  ora " + cnt + "+1\n");
			sb.append("  beq " + label + "_pwm_load\n");
			sb.append("  lda " + cnt + "\n");
			sb.append("  bne " + label + "_pwm_dec_lo\n");
			sb.append("  dec " + cnt + "+1\n");
			sb.append("  lda #$ff\n");
			sb.append("  sta " + cnt + "\n");
			sb.append("  jmp " + label + "_pwm_write\n");
			sb.append(label + "_pwm_dec_lo:\n");
			sb.append("  dec " + cnt + "\n");
			sb.append("  jmp " + label + "_pwm_write\n\n");

			sb.append(label + "_pwm_load:\n");
			sb.append("  lda " + idx + "\n");
			sb.append("  cmp #$" + hex2(count) + "\n");
			sb.append("  bcc " + label + "_pwm_load_step\n");
			sb.append("  lda #$" + hex2(loopFlag) + "\n");
			sb.append("  beq " + label + "_pwm_hold\n");
			sb.append("  lda #$00\n");
			sb.append("  sta " + idx + "\n");
			sb.append(label + "_pwm_load_step:\n");
			sb.append("  lda #<" + tableLabel + "\n");
			sb.append("  sta TMP_PTR\n");
			sb.append("  lda #>" + tableLabel + "\n");
			sb.append("  sta TMP_PTR+1\n");
			sb.append("  ldy " + idx + "\n");
			sb.append("  tya\n");
			sb.append("  asl\n");
			sb.append("  asl\n");
			sb.append("  tay\n");
			appendTableDuration(sb, cnt);
			sb.append("  iny\n");
			sb.append("  lda (TMP_PTR),y\n");
			sb.append("  sta " + pw + "\n");
			sb.append("  iny\n");
			sb.append("  lda (TMP_PTR),y\n");
			sb.append("  sta " + pw + "+1\n");
			sb.append("  bcc " + label + "_pwm_hold\n");
			sb.append("  inc " + idx + "\n");
			sb.append("  jmp " + label + "_pwm_write\n");
			sb.append(label + "_pwm_hold:\n");
			sb.append("  lda #$" + hex2(count) + "\n");
			sb.append("  sta " + idx + "\n");
			sb.append("  lda #$00\n");
			sb.append("  sta " + cnt + "\n");
			sb.append("  sta " + cnt + "+1\n");
		} else {
			sb.append("  lda " + pwSweep + "\n");
			sb.append("  ora " + pwSweep + "+1\n");
			sb.append("  beq " + label + "_pwm_no_update\n");
			sb.append("  clc\n");
			sb.append("  lda " + pw + "\n");
			sb.append("  adc " + pwSweep + "\n");
			sb.append("  sta " + pw + "\n");
			sb.append("  lda " + pw + "+1\n");
			sb.append("  adc " + pwSweep + "+1\n");
			sb.append("  sta " + pw + "+1\n");
			sb.append("  lda " + pw + "+1\n");
			sb.append("  cmp " + pwMin + "+1\n");
			sb.append("  bcc " + label + "_pwm_set_min\n");
			sb.append("  bne " + label + "_pwm_check_max\n");
			sb.append("  lda " + pw + "\n");
			sb.append("  cmp " + pwMin + "\n");
			sb.append("  bcc " + label + "_pwm_set_min\n");
			sb.append(label + "_pwm_check_max:\n");
			sb.append("  lda " + pw + "+1\n");
			sb.append("  cmp " + pwMax + "+1\n");
			sb.append("  bcc " + label + "_pwm_write\n");
			sb.append("  bne " + label + "_pwm_set_max\n");
			sb.append("  lda " + pw + "\n");
			sb.append("  cmp " + pwMax + "\n");
			sb.append("  bcc " + label + "_pwm_write\n");
			sb.append(label + "_pwm_set_max:\n");
			sb.append("  lda " + pwMax + "\n");
			sb.append("  sta " + pw + "\n");
			sb.append("  lda " + pwMax + "+1\n");
			sb.append("  sta " + pw + "+1\n");
			sb.append("  jmp " + label + "_pwm_write\n");
			sb.append(label + "_pwm_set_min:\n");
			sb.append("  lda " + pwMin + "\n");
			sb.append("  sta " + pw + "\n");
			sb.append("  lda " + pwMin + "+1\n");
			sb.append("  sta " + pw + "+1\n");
			sb.append("  jmp " + label + "_pwm_write\n");
			sb.append(label + "_pwm_no_update:\n");
			sb.append("  rts\n\n");
		}

		sb.append(label + "_pwm_write:\n");
		sb.append("  lda " + pw + "\n");
		sb.append("  sta $" + hex4(base + 2) + "\n");
		sb.append("  lda " + pw + "+1\n");
		sb.append("  sta $" + hex4(base + 3) + "\n");
		sb.append("  rts\n\n");

		sb.append(label + "_pwm_reset:\n");
		sb.append("  lda " + pwBase + "\n");
		sb.append("  sta " + pw + "\n");
		sb.append("  lda " + pwBase + "+1\n");
		sb.append("  sta " + pw + "+1\n");
		sb.append("  lda #$00\n");
		sb.append("  sta " + cnt + "\n");
		sb.append("  sta " + cnt + "+1\n");
		sb.append("  sta " + idx + "\n");
		sb.append("  rts\n\n");
	}

	private void appendWaveSeqUpdate(StringBuilder sb, String label, int voiceIndex, SIDScoreIR.TableIR waveTable) {
		int base = sidVoiceBase(voiceIndex);
		String cnt = label.toLowerCase() + "_wave_cnt";
		String idx = label.toLowerCase() + "_wave_idx";
		String waveBits = label.toLowerCase() + "_wave_bits";
		String waveBase = label.toLowerCase() + "_wave_base";
		String waveCtrl = label.toLowerCase() + "_wave_ctrl";
		String waveNote = label.toLowerCase() + "_wave_note";
		String waveMode = label.toLowerCase() + "_wave_mode";
		String ctrl = label.toLowerCase() + "_ctrl";
		String gateOn = label.toLowerCase() + "_gate_on";
		String noteBase = label.toLowerCase() + "_note_base";
		String activeVar = label.toLowerCase() + "_active";
		String noiseVar = label.toLowerCase() + "_noise";
		String applyNote = label + "_apply_note";

		sb.append(label + "_waveseq_update:\n");
		sb.append("  lda " + activeVar + "\n");
		sb.append("  bne " + label + "_wave_active\n");
		sb.append("  rts\n");
		sb.append(label + "_wave_active:\n");
		if (waveTable != null) {
			String tableLabel = waveTableLabel(waveTable.name()) + "_data";
			int count = waveTable.steps().size();
			int loopFlag = waveTable.loop() ? 1 : 0;

			sb.append("  lda " + cnt + "\n");
			sb.append("  ora " + cnt + "+1\n");
			sb.append("  beq " + label + "_wave_load\n");
			sb.append("  lda " + cnt + "\n");
			sb.append("  bne " + label + "_wave_dec_lo\n");
			sb.append("  dec " + cnt + "+1\n");
			sb.append("  lda #$ff\n");
			sb.append("  sta " + cnt + "\n");
			sb.append("  jmp " + label + "_wave_write\n");
			sb.append(label + "_wave_dec_lo:\n");
			sb.append("  dec " + cnt + "\n");
			sb.append("  jmp " + label + "_wave_write\n\n");

			sb.append(label + "_wave_load:\n");
			sb.append("  lda " + idx + "\n");
			sb.append("  cmp #$" + hex2(count) + "\n");
			sb.append("  bcc " + label + "_wave_load_step\n");
			sb.append("  lda #$" + hex2(loopFlag) + "\n");
			sb.append("  beq " + label + "_wave_hold\n");
			sb.append("  lda #$00\n");
			sb.append("  sta " + idx + "\n");
			sb.append(label + "_wave_load_step:\n");
			sb.append("  lda #<" + tableLabel + "\n");
			sb.append("  sta TMP_PTR\n");
			sb.append("  lda #>" + tableLabel + "\n");
			sb.append("  sta TMP_PTR+1\n");
			sb.append("  ldy " + idx + "\n");
			sb.append("  tya\n");
			sb.append("  asl\n");
			sb.append("  asl\n");
			sb.append("  asl\n");
			sb.append("  tay\n");
			appendTableDuration(sb, cnt);
			sb.append("  iny\n");
			sb.append("  lda (TMP_PTR),y\n");
			sb.append("  sta " + waveBits + "\n");
			sb.append("  iny\n");
			sb.append("  lda (TMP_PTR),y\n");
			sb.append("  sta " + waveCtrl + "\n");
			sb.append("  iny\n");
			sb.append("  lda (TMP_PTR),y\n");
			sb.append("  sta " + waveNote + "\n");
			sb.append("  iny\n");
			sb.append("  lda (TMP_PTR),y\n");
			sb.append("  sta " + waveMode + "\n");
			sb.append("  bcc " + label + "_wave_hold\n");
			sb.append("  inc " + idx + "\n");
			sb.append("  jmp " + label + "_wave_write\n");
			sb.append(label + "_wave_hold:\n");
			sb.append("  lda #$" + hex2(count) + "\n");
			sb.append("  sta " + idx + "\n");
			sb.append("  lda #$00\n");
			sb.append("  sta " + cnt + "\n");
			sb.append("  sta " + cnt + "+1\n");
		} else {
			sb.append("  rts\n\n");
			sb.append(label + "_waveseq_reset:\n");
			sb.append("  rts\n\n");
			return;
		}

		sb.append(label + "_wave_write:\n");
		sb.append("  lda " + waveCtrl + "\n");
		sb.append("  and #$80\n");
		sb.append("  beq " + label + "_wave_no_wave\n");
		sb.append("  lda " + ctrl + "\n");
		sb.append("  and #$0f\n");
		sb.append("  ora " + waveBits + "\n");
		sb.append("  sta " + ctrl + "\n");
		sb.append(label + "_wave_no_wave:\n");

		sb.append("  lda " + waveCtrl + "\n");
		sb.append("  and #$02\n");
		sb.append("  beq " + label + "_wave_no_gate\n");
		sb.append("  lda " + ctrl + "\n");
		sb.append("  and #$fe\n");
		sb.append("  sta " + ctrl + "\n");
		sb.append("  lda " + waveCtrl + "\n");
		sb.append("  and #$01\n");
		sb.append("  ora " + ctrl + "\n");
		sb.append("  sta " + ctrl + "\n");
		sb.append("  lda " + waveCtrl + "\n");
		sb.append("  and #$01\n");
		sb.append("  sta " + gateOn + "\n");
		sb.append(label + "_wave_no_gate:\n");

		sb.append("  lda " + waveCtrl + "\n");
		sb.append("  and #$08\n");
		sb.append("  beq " + label + "_wave_no_ring\n");
		sb.append("  lda " + ctrl + "\n");
		sb.append("  and #$fb\n");
		sb.append("  sta " + ctrl + "\n");
		sb.append("  lda " + waveCtrl + "\n");
		sb.append("  and #$04\n");
		sb.append("  ora " + ctrl + "\n");
		sb.append("  sta " + ctrl + "\n");
		sb.append(label + "_wave_no_ring:\n");

		sb.append("  lda " + waveCtrl + "\n");
		sb.append("  and #$20\n");
		sb.append("  beq " + label + "_wave_no_sync\n");
		sb.append("  lda " + ctrl + "\n");
		sb.append("  and #$fd\n");
		sb.append("  sta " + ctrl + "\n");
		sb.append("  lda " + waveCtrl + "\n");
		sb.append("  and #$10\n");
		sb.append("  ora " + ctrl + "\n");
		sb.append("  sta " + ctrl + "\n");
		sb.append(label + "_wave_no_sync:\n");

		sb.append("  lda " + ctrl + "\n");
		sb.append("  sta $" + hex4(base + 4) + "\n");

		sb.append("  lda " + waveCtrl + "\n");
		sb.append("  and #$40\n");
		sb.append("  beq " + label + "_wave_no_reset\n");
		sb.append("  lda " + ctrl + "\n");
		sb.append("  ora #$08\n");
		sb.append("  sta $" + hex4(base + 4) + "\n");
		sb.append("  lda " + ctrl + "\n");
		sb.append("  sta $" + hex4(base + 4) + "\n");
		sb.append(label + "_wave_no_reset:\n");

		sb.append("  lda " + noiseVar + "\n");
		sb.append("  bne " + label + "_wave_no_note\n");
		sb.append("  lda " + waveMode + "\n");
		sb.append("  beq " + label + "_wave_no_note\n");
		sb.append("  cmp #$01\n");
		sb.append("  beq " + label + "_wave_note_abs\n");

		// relative note
		sb.append("  lda " + waveNote + "\n");
		sb.append("  tax\n");
		sb.append("  bpl " + label + "_wave_note_rel_pos\n");
		sb.append("  txa\n");
		sb.append("  eor #$ff\n");
		sb.append("  clc\n");
		sb.append("  adc #$01\n");
		sb.append("  sta tmp_byte\n");
		sb.append("  lda " + noteBase + "\n");
		sb.append("  sec\n");
		sb.append("  sbc tmp_byte\n");
		sb.append("  bcs " + label + "_wave_note_store\n");
		sb.append("  lda #$00\n");
		sb.append("  jmp " + label + "_wave_note_store\n");
		sb.append(label + "_wave_note_rel_pos:\n");
		sb.append("  txa\n");
		sb.append("  clc\n");
		sb.append("  adc " + noteBase + "\n");
		sb.append("  cmp #$80\n");
		sb.append("  bcc " + label + "_wave_note_store\n");
		sb.append("  lda #$7f\n");
		sb.append(label + "_wave_note_store:\n");
		sb.append("  sta " + noteBase + "\n");
		sb.append("  jmp " + label + "_wave_note_write\n");

		sb.append(label + "_wave_note_abs:\n");
		sb.append("  lda " + waveNote + "\n");
		sb.append("  cmp #$80\n");
		sb.append("  bcc " + label + "_wave_note_abs_ok\n");
		sb.append("  lda #$7f\n");
		sb.append(label + "_wave_note_abs_ok:\n");
		sb.append("  sta " + noteBase + "\n");

		sb.append(label + "_wave_note_write:\n");
		sb.append("  jsr " + applyNote + "\n");
		sb.append(label + "_wave_no_note:\n");
		sb.append("  rts\n\n");

		sb.append(label + "_waveseq_reset:\n");
		sb.append("  lda " + waveBase + "\n");
		sb.append("  sta " + waveBits + "\n");
		sb.append("  lda #$00\n");
		sb.append("  sta " + waveCtrl + "\n");
		sb.append("  sta " + waveNote + "\n");
		sb.append("  sta " + waveMode + "\n");
		sb.append("  lda #$00\n");
		sb.append("  sta " + cnt + "\n");
		sb.append("  sta " + cnt + "+1\n");
		sb.append("  sta " + idx + "\n");
		sb.append("  rts\n\n");
	}

	private void appendGateSeqUpdate(StringBuilder sb, String label, int voiceIndex, SIDScoreIR.TableIR gateTable) {
		int base = sidVoiceBase(voiceIndex);
		String cnt = label.toLowerCase() + "_gate_cnt";
		String idx = label.toLowerCase() + "_gate_idx";
		String gateOn = label.toLowerCase() + "_gate_on";
		String ctrl = label.toLowerCase() + "_ctrl";
		String activeVar = label.toLowerCase() + "_active";

		sb.append(label + "_gateseq_update:\n");
		sb.append("  lda " + activeVar + "\n");
		sb.append("  bne " + label + "_gate_active\n");
		sb.append("  rts\n");
		sb.append(label + "_gate_active:\n");
		if (gateTable != null) {
			String tableLabel = gateTableLabel(gateTable.name()) + "_data";
			int count = gateTable.steps().size();
			int loopFlag = gateTable.loop() ? 1 : 0;

			sb.append("  lda " + cnt + "\n");
			sb.append("  ora " + cnt + "+1\n");
			sb.append("  beq " + label + "_gate_load\n");
			sb.append("  lda " + cnt + "\n");
			sb.append("  bne " + label + "_gate_dec_lo\n");
			sb.append("  dec " + cnt + "+1\n");
			sb.append("  lda #$ff\n");
			sb.append("  sta " + cnt + "\n");
			sb.append("  jmp " + label + "_gate_write\n");
			sb.append(label + "_gate_dec_lo:\n");
			sb.append("  dec " + cnt + "\n");
			sb.append("  jmp " + label + "_gate_write\n\n");

			sb.append(label + "_gate_load:\n");
			sb.append("  lda " + idx + "\n");
			sb.append("  cmp #$" + hex2(count) + "\n");
			sb.append("  bcc " + label + "_gate_load_step\n");
			sb.append("  lda #$" + hex2(loopFlag) + "\n");
			sb.append("  beq " + label + "_gate_hold\n");
			sb.append("  lda #$00\n");
			sb.append("  sta " + idx + "\n");
			sb.append(label + "_gate_load_step:\n");
			sb.append("  lda #<" + tableLabel + "\n");
			sb.append("  sta TMP_PTR\n");
			sb.append("  lda #>" + tableLabel + "\n");
			sb.append("  sta TMP_PTR+1\n");
			sb.append("  ldy " + idx + "\n");
			sb.append("  tya\n");
			sb.append("  asl\n");
			sb.append("  asl\n");
			sb.append("  tay\n");
			appendTableDuration(sb, cnt);
			sb.append("  iny\n");
			sb.append("  lda (TMP_PTR),y\n");
			sb.append("  sta " + gateOn + "\n");
			sb.append("  bcc " + label + "_gate_hold\n");
			sb.append("  inc " + idx + "\n");
			sb.append("  jmp " + label + "_gate_write\n");
			sb.append(label + "_gate_hold:\n");
			sb.append("  lda #$" + hex2(count) + "\n");
			sb.append("  sta " + idx + "\n");
			sb.append("  lda #$00\n");
			sb.append("  sta " + cnt + "\n");
			sb.append("  sta " + cnt + "+1\n");
		} else {
			sb.append("  rts\n\n");
			sb.append(label + "_gateseq_reset:\n");
			sb.append("  rts\n\n");
			return;
		}

		sb.append(label + "_gate_write:\n");
		sb.append("  lda " + ctrl + "\n");
		sb.append("  and #$fe\n");
		sb.append("  ora " + gateOn + "\n");
		sb.append("  sta " + ctrl + "\n");
		sb.append("  sta $" + hex4(base + 4) + "\n");
		sb.append("  rts\n\n");

		sb.append(label + "_gateseq_reset:\n");
		sb.append("  lda #$01\n");
		sb.append("  sta " + gateOn + "\n");
		sb.append("  lda #$00\n");
		sb.append("  sta " + cnt + "\n");
		sb.append("  sta " + cnt + "+1\n");
		sb.append("  sta " + idx + "\n");
		sb.append("  rts\n\n");
	}

	private void appendPitchSeqUpdate(StringBuilder sb, String label, int voiceIndex, SIDScoreIR.TableIR pitchTable) {
		String cnt = label.toLowerCase() + "_pitch_cnt";
		String idx = label.toLowerCase() + "_pitch_idx";
		String pitchOff = label.toLowerCase() + "_pitch_off";
		String activeVar = label.toLowerCase() + "_active";
		String noiseVar = label.toLowerCase() + "_noise";
		String applyNote = label + "_apply_note";

		sb.append(label + "_pitchseq_update:\n");
		sb.append("  lda " + activeVar + "\n");
		sb.append("  bne " + label + "_pitch_check_noise\n");
		sb.append("  rts\n");
		sb.append(label + "_pitch_check_noise:\n");
		sb.append("  lda " + noiseVar + "\n");
		sb.append("  beq " + label + "_pitch_active\n");
		sb.append("  rts\n");
		sb.append(label + "_pitch_active:\n");
		if (pitchTable != null) {
			String tableLabel = pitchTableLabel(pitchTable.name()) + "_data";
			int count = pitchTable.steps().size();
			int loopFlag = pitchTable.loop() ? 1 : 0;

			sb.append("  lda " + cnt + "\n");
			sb.append("  ora " + cnt + "+1\n");
			sb.append("  beq " + label + "_pitch_load\n");
			sb.append("  lda " + cnt + "\n");
			sb.append("  bne " + label + "_pitch_dec_lo\n");
			sb.append("  dec " + cnt + "+1\n");
			sb.append("  lda #$ff\n");
			sb.append("  sta " + cnt + "\n");
			sb.append("  rts\n");
			sb.append(label + "_pitch_dec_lo:\n");
			sb.append("  dec " + cnt + "\n");
			sb.append("  rts\n\n");

			sb.append(label + "_pitch_load:\n");
			sb.append("  lda " + idx + "\n");
			sb.append("  cmp #$" + hex2(count) + "\n");
			sb.append("  bcc " + label + "_pitch_load_step\n");
			sb.append("  lda #$" + hex2(loopFlag) + "\n");
			sb.append("  beq " + label + "_pitch_hold\n");
			sb.append("  lda #$00\n");
			sb.append("  sta " + idx + "\n");
			sb.append(label + "_pitch_load_step:\n");
			sb.append("  lda #<" + tableLabel + "\n");
			sb.append("  sta TMP_PTR\n");
			sb.append("  lda #>" + tableLabel + "\n");
			sb.append("  sta TMP_PTR+1\n");
			sb.append("  ldy " + idx + "\n");
			sb.append("  tya\n");
			sb.append("  asl\n");
			sb.append("  asl\n");
			sb.append("  tay\n");
			appendTableDuration(sb, cnt);
			sb.append("  iny\n");
			sb.append("  lda (TMP_PTR),y\n");
			sb.append("  sta " + pitchOff + "\n");
			sb.append("  bcc " + label + "_pitch_hold\n");
			sb.append("  inc " + idx + "\n");
			sb.append("  jsr " + applyNote + "\n");
			sb.append("  rts\n");
			sb.append(label + "_pitch_hold:\n");
			sb.append("  lda #$" + hex2(count) + "\n");
			sb.append("  sta " + idx + "\n");
			sb.append("  lda #$00\n");
			sb.append("  sta " + cnt + "\n");
			sb.append("  sta " + cnt + "+1\n");
			sb.append("  jsr " + applyNote + "\n");
			sb.append("  rts\n");
		} else {
			sb.append("  rts\n");
		}
		sb.append(label + "_pitchseq_reset:\n");
		sb.append("  lda #$00\n");
		sb.append("  sta " + pitchOff + "\n");
		sb.append("  sta " + cnt + "\n");
		sb.append("  sta " + cnt + "+1\n");
		sb.append("  sta " + idx + "\n");
		sb.append("  rts\n\n");
	}

	private void appendVibSeqUpdate(StringBuilder sb, String label, int voiceIndex, VibratoTable vibTable) {
		String cnt = label.toLowerCase() + "_vib_cnt";
		String ptr = label.toLowerCase() + "_vib_ptr";
		String vibOff = label.toLowerCase() + "_vib_off";
		String activeVar = label.toLowerCase() + "_active";
		String noiseVar = label.toLowerCase() + "_noise";
		String applyNote = label + "_apply_note";

		sb.append(label + "_vibseq_update:\n");
		sb.append("  lda " + activeVar + "\n");
		sb.append("  bne " + label + "_vib_check_noise\n");
		sb.append("  rts\n");
		sb.append(label + "_vib_check_noise:\n");
		sb.append("  lda " + noiseVar + "\n");
		sb.append("  beq " + label + "_vib_active\n");
		sb.append("  rts\n");
		sb.append(label + "_vib_active:\n");
		if (vibTable != null) {
			String tableLabel = vibTableLabel(vibTable.name());
			sb.append("  lda " + cnt + "\n");
			sb.append("  ora " + cnt + "+1\n");
			sb.append("  beq " + label + "_vib_load\n");
			sb.append("  lda " + cnt + "\n");
			sb.append("  bne " + label + "_vib_dec_lo\n");
			sb.append("  dec " + cnt + "+1\n");
			sb.append("  lda #$ff\n");
			sb.append("  sta " + cnt + "\n");
			sb.append("  rts\n");
			sb.append(label + "_vib_dec_lo:\n");
			sb.append("  dec " + cnt + "\n");
			sb.append("  rts\n\n");

			sb.append(label + "_vib_load:\n");
			sb.append("  lda " + ptr + "\n");
			sb.append("  sta TMP_PTR\n");
			sb.append("  lda " + ptr + "+1\n");
			// A switch can create a gate-off event before the first vibrato
			// reset. Never dereference the cleared pointer as a zero-page table.
			sb.append("  sta TMP_PTR+1\n  ora TMP_PTR\n  beq " + label + "_vib_apply\n");
			if (vibTable.dense()) {
				int delay = vibTable.steps().getFirst().additionalFrames();
				if (delay != 0) {
					sb.append("  lda TMP_PTR+1\n  cmp #>" + tableLabel + "_data\n  bne " + label + "_vib_delta\n");
					sb.append("  lda TMP_PTR\n  cmp #<" + tableLabel + "_data\n  bne " + label + "_vib_delta\n");
					sb.append("  lda #" + delay + "\n  sta " + cnt + "\n" + label + "_vib_delta:\n");
				}
				sb.append("  ldy #0\n");
			} else {
				sb.append("  ldy #0\n  lda (TMP_PTR),y\n  sta " + cnt + "\n");
				sb.append("  iny\n  lda (TMP_PTR),y\n  sta " + cnt + "+1\n  iny\n");
			}
			sb.append("  lda (TMP_PTR),y\n");
			sb.append("  sta " + vibOff + "\n");
			sb.append("  iny\n");
			sb.append("  lda (TMP_PTR),y\n");
			sb.append("  sta " + vibOff + "+1\n");
			sb.append("  lda " + ptr + "\n");
			sb.append("  clc\n");
			sb.append(vibTable.dense() ? "  adc #2\n" : "  adc #4\n");
			sb.append("  sta " + ptr + "\n");
			sb.append("  bcc " + label + "_vib_ptr_advanced\n");
			sb.append("  inc " + ptr + "+1\n");
			sb.append(label + "_vib_ptr_advanced:\n");
			sb.append("  lda " + ptr + "\n");
			sb.append("  cmp #<" + tableLabel + "_end\n");
			sb.append("  bne " + label + "_vib_apply\n");
			sb.append("  lda " + ptr + "+1\n");
			sb.append("  cmp #>" + tableLabel + "_end\n");
			sb.append("  bne " + label + "_vib_apply\n");
			sb.append("  lda #<" + tableLabel + "_loop\n");
			sb.append("  sta " + ptr + "\n");
			sb.append("  lda #>" + tableLabel + "_loop\n");
			sb.append("  sta " + ptr + "+1\n");
			sb.append(label + "_vib_apply:\n");
			sb.append("  jsr " + applyNote + "\n");
			sb.append("  rts\n");
		} else {
			sb.append("  rts\n");
		}
		sb.append(label + "_vibseq_reset:\n");
		sb.append("  lda #$00\n");
		sb.append("  sta " + cnt + "\n");
		sb.append("  sta " + cnt + "+1\n");
		sb.append("  sta " + vibOff + "\n");
		sb.append("  sta " + vibOff + "+1\n");
		if (vibTable != null) {
			String tableLabel = vibTableLabel(vibTable.name());
			sb.append("  lda #<" + tableLabel + "_data\n");
			sb.append("  sta " + ptr + "\n");
			sb.append("  lda #>" + tableLabel + "_data\n");
			sb.append("  sta " + ptr + "+1\n");
		} else {
			sb.append("  sta " + ptr + "\n");
			sb.append("  sta " + ptr + "+1\n");
		}
		sb.append("  rts\n\n");
	}

	private void appendApplyNote(StringBuilder sb, String label, int voiceIndex) {
		int base = sidVoiceBase(voiceIndex);
		String noteBase = label.toLowerCase() + "_note_base";
		String pitchOff = label.toLowerCase() + "_pitch_off";
		String vibOff = label.toLowerCase() + "_vib_off";

		sb.append(label + "_apply_note:\n");
		sb.append("  lda " + pitchOff + "\n");
		sb.append("  bmi " + label + "_apply_note_neg\n");
		sb.append("  lda " + noteBase + "\n");
		sb.append("  clc\n");
		sb.append("  adc " + pitchOff + "\n");
		sb.append("  cmp #$80\n");
		sb.append("  bcc " + label + "_apply_note_ok\n");
		sb.append("  lda #$7f\n");
		sb.append("  bne " + label + "_apply_note_ok\n");
		sb.append(label + "_apply_note_neg:\n");
		sb.append("  lda " + pitchOff + "\n");
		sb.append("  eor #$ff\n");
		sb.append("  clc\n");
		sb.append("  adc #$01\n");
		sb.append("  sta tmp_byte\n");
		sb.append("  lda " + noteBase + "\n");
		sb.append("  sec\n");
		sb.append("  sbc tmp_byte\n");
		sb.append("  bcs " + label + "_apply_note_ok\n");
		sb.append("  lda #$00\n");
		sb.append(label + "_apply_note_ok:\n");
		sb.append("  asl\n");
		sb.append("  tay\n");
		sb.append("  lda note_freq_table,y\n");
		sb.append("  sta tmp_word\n");
		sb.append("  iny\n");
		sb.append("  lda note_freq_table,y\n");
		sb.append("  sta tmp_word+1\n");
		sb.append("  lda " + vibOff + "\n");
		sb.append("  ora " + vibOff + "+1\n");
		sb.append("  beq " + label + "_apply_note_write\n");
		sb.append("  lda " + vibOff + "+1\n");
		sb.append("  bmi " + label + "_apply_vib_neg\n");
		sb.append("  lda tmp_word\n");
		sb.append("  clc\n");
		sb.append("  adc " + vibOff + "\n");
		sb.append("  sta tmp_word\n");
		sb.append("  lda tmp_word+1\n");
		sb.append("  adc " + vibOff + "+1\n");
		sb.append("  sta tmp_word+1\n");
		sb.append("  bcc " + label + "_apply_note_write\n");
		sb.append("  lda #$ff\n");
		sb.append("  sta tmp_word\n");
		sb.append("  sta tmp_word+1\n");
		sb.append("  jmp " + label + "_apply_note_write\n");
		sb.append(label + "_apply_vib_neg:\n");
		sb.append("  lda tmp_word\n");
		sb.append("  clc\n");
		sb.append("  adc " + vibOff + "\n");
		sb.append("  sta tmp_word\n");
		sb.append("  lda tmp_word+1\n");
		sb.append("  adc " + vibOff + "+1\n");
		sb.append("  sta tmp_word+1\n");
		sb.append("  bcs " + label + "_apply_vib_nonzero\n");
		sb.append("  lda #$01\n");
		sb.append("  sta tmp_word\n");
		sb.append("  lda #$00\n");
		sb.append("  sta tmp_word+1\n");
		sb.append("  jmp " + label + "_apply_note_write\n");
		sb.append(label + "_apply_vib_nonzero:\n");
		sb.append("  lda tmp_word\n");
		sb.append("  ora tmp_word+1\n");
		sb.append("  bne " + label + "_apply_note_write\n");
		sb.append("  lda #$01\n");
		sb.append("  sta tmp_word\n");
		sb.append(label + "_apply_note_write:\n");
		sb.append("  lda tmp_word\n");
		sb.append("  sta $" + hex4(base + 0) + "\n");
		sb.append("  lda tmp_word+1\n");
		sb.append("  sta $" + hex4(base + 1) + "\n");
		sb.append("  rts\n\n");
	}

	private void appendFilterSeqUpdate(StringBuilder sb, String label, int voiceIndex, SIDScoreIR.TableIR filterTable,
			int filterRouteMask) {
		String cnt = label.toLowerCase() + "_filter_cnt";
		String idx = label.toLowerCase() + "_filter_idx";
		String cutoff = label.toLowerCase() + "_filter_cutoff";
		String base = label.toLowerCase() + "_filter_base";
		String res = label.toLowerCase() + "_filter_res";
		String mode = label.toLowerCase() + "_filter_mode";

		boolean filterEnabled = ((filterRouteMask >> (voiceIndex - 1)) & 0x01) != 0;
		sb.append(label + "_filterseq_update:\n");
		if (!filterEnabled) {
			sb.append("  rts\n\n");
			sb.append(label + "_filterseq_reset:\n");
			sb.append("  rts\n\n");
			return;
		}

		if (filterTable != null) {
			String tableLabel = filterTableLabel(filterTable.name()) + "_data";
			int count = filterTable.steps().size();
			int loopFlag = filterTable.loop() ? 1 : 0;

			sb.append("  lda " + cnt + "\n");
			sb.append("  ora " + cnt + "+1\n");
			sb.append("  beq " + label + "_filter_load\n");
			sb.append("  lda " + cnt + "\n");
			sb.append("  bne " + label + "_filter_dec_lo\n");
			sb.append("  dec " + cnt + "+1\n");
			sb.append("  lda #$ff\n");
			sb.append("  sta " + cnt + "\n");
			sb.append("  jmp " + label + "_filter_write\n");
			sb.append(label + "_filter_dec_lo:\n");
			sb.append("  dec " + cnt + "\n");
			sb.append("  jmp " + label + "_filter_write\n\n");

			sb.append(label + "_filter_load:\n");
			sb.append("  lda " + idx + "\n");
			sb.append("  cmp #$" + hex2(count) + "\n");
			sb.append("  bcc " + label + "_filter_load_step\n");
			sb.append("  lda #$" + hex2(loopFlag) + "\n");
			sb.append("  beq " + label + "_filter_hold\n");
			sb.append("  lda #$00\n");
			sb.append("  sta " + idx + "\n");
			sb.append(label + "_filter_load_step:\n");
			sb.append("  lda #<" + tableLabel + "\n");
			sb.append("  sta TMP_PTR\n");
			sb.append("  lda #>" + tableLabel + "\n");
			sb.append("  sta TMP_PTR+1\n");
			sb.append("  ldy " + idx + "\n");
			sb.append("  tya\n");
			sb.append("  asl\n");
			sb.append("  asl\n");
			sb.append("  tay\n");
			appendTableDuration(sb, cnt);
			sb.append("  iny\n");
			sb.append("  lda (TMP_PTR),y\n");
			sb.append("  sta " + cutoff + "\n");
			sb.append("  iny\n");
			sb.append("  lda (TMP_PTR),y\n");
			sb.append("  sta " + cutoff + "+1\n");
			sb.append("  bcc " + label + "_filter_hold\n");
			sb.append("  inc " + idx + "\n");
			sb.append("  jmp " + label + "_filter_write\n");
			sb.append(label + "_filter_hold:\n");
			sb.append("  lda #$" + hex2(count) + "\n");
			sb.append("  sta " + idx + "\n");
			sb.append("  lda #$00\n");
			sb.append("  sta " + cnt + "\n");
			sb.append("  sta " + cnt + "+1\n");
		}

		sb.append(label + "_filter_write:\n");
		sb.append("  lda " + cutoff + "\n");
		sb.append("  sta SID_FCLO\n");
		sb.append("  lda " + cutoff + "+1\n");
		sb.append("  sta SID_FCHI\n");
		sb.append("  lda " + res + "\n");
		if (filterRouteMask != 0) {
			sb.append("  ora filter_routes\n");
		}
		sb.append("  sta SID_RESFILT\n");
		sb.append("  lda " + mode + "\n");
		sb.append("  ora #$0f\n");
		sb.append("  sta SID_VOL\n");
		sb.append("  rts\n\n");

		sb.append(label + "_filterseq_reset:\n");
		sb.append("  lda " + base + "\n");
		sb.append("  sta " + cutoff + "\n");
		sb.append("  lda " + base + "+1\n");
		sb.append("  sta " + cutoff + "+1\n");
		sb.append("  lda #$00\n");
		sb.append("  sta " + cnt + "\n");
		sb.append("  sta " + cnt + "+1\n");
		sb.append("  sta " + idx + "\n");
		sb.append("  rts\n\n");
	}

	private void appendPwTables(StringBuilder sb, SIDScoreIR.TimedScore score) {
		if (score.tables().isEmpty())
			return;
		sb.append("// PWM tables\n");
		for (SIDScoreIR.TableIR table : score.tables().values()) {
			if (table.type() != SIDScoreIR.TableType.PW)
				continue;
			String label = pwTableLabel(table.name());
			sb.append(label + "_count:\n");
			sb.append("  .byte $" + hex2(table.steps().size()) + "\n");
			sb.append(label + "_loop:\n");
			sb.append("  .byte $" + hex2(table.loop() ? 1 : 0) + "\n");
			sb.append(label + "_data:\n");
			for (SIDScoreIR.TableStepIR step : table.steps()) {
				int dur = step.hold() ? 0 : step.durationFrames();
				int pw = step.value() & 0x0FFF;
				sb.append("  .word $" + hex4(dur) + ", $" + hex4(pw) + "\n");
			}
			sb.append("\n");
		}
	}

	private void appendWaveTables(StringBuilder sb, SIDScoreIR.TimedScore score) {
		if (score.tables().isEmpty())
			return;
		sb.append("// Wave tables\n");
		for (SIDScoreIR.TableIR table : score.tables().values()) {
			if (table.type() != SIDScoreIR.TableType.WAVE)
				continue;
			String label = waveTableLabel(table.name());
			sb.append(label + "_data:\n");
			for (SIDScoreIR.TableStepIR step : table.steps()) {
				int dur = step.hold() ? 0 : step.durationFrames();
				int waveBits = waveMaskToCtrl(step.value()) & 0xF0;
				int ctrl = 0;
				if (step.waveSet())
					ctrl |= 0x80;
				if (step.gate() != SIDScoreIR.TriState.UNSET) {
					ctrl |= 0x02;
					if (step.gate() == SIDScoreIR.TriState.ON)
						ctrl |= 0x01;
				}
				if (step.ring() != SIDScoreIR.TriState.UNSET) {
					ctrl |= 0x08;
					if (step.ring() == SIDScoreIR.TriState.ON)
						ctrl |= 0x04;
				}
				if (step.sync() != SIDScoreIR.TriState.UNSET) {
					ctrl |= 0x20;
					if (step.sync() == SIDScoreIR.TriState.ON)
						ctrl |= 0x10;
				}
				if (step.reset())
					ctrl |= 0x40;

				int noteMode = switch (step.noteMode()) {
				case ABS -> 1;
				case REL -> 2;
				default -> 0;
				};
				int noteVal = step.noteValue();
				if (noteMode == 1) {
					noteVal = clampMidi(noteVal);
				} else if (noteMode == 2) {
					if (noteVal < -128)
						noteVal = -128;
					if (noteVal > 127)
						noteVal = 127;
				} else {
					noteVal = 0;
				}
				int noteByte = noteVal & 0xFF;
				sb.append("  .byte $" + hex2(dur & 0xff) + ", $" + hex2((dur >> 8) & 0xff)
						+ ", $" + hex2(waveBits) + ", $" + hex2(ctrl) + ", $" + hex2(noteByte)
						+ ", $" + hex2(noteMode) + ", $00, $00\n");
			}
			sb.append("\n");
		}
	}

	private void appendGateTables(StringBuilder sb, SIDScoreIR.TimedScore score) {
		if (score.tables().isEmpty())
			return;
		sb.append("// Gate tables\n");
		for (SIDScoreIR.TableIR table : score.tables().values()) {
			if (table.type() != SIDScoreIR.TableType.GATE)
				continue;
			String label = gateTableLabel(table.name());
			sb.append(label + "_data:\n");
			for (SIDScoreIR.TableStepIR step : table.steps()) {
				int dur = step.hold() ? 0 : step.durationFrames();
				int gate = step.value() != 0 ? 1 : 0;
				sb.append("  .word $" + hex4(dur) + "\n  .byte $" + hex2(gate) + ", $00\n");
			}
			sb.append("\n");
		}
	}

	private void appendPitchTables(StringBuilder sb, SIDScoreIR.TimedScore score) {
		if (score.tables().isEmpty())
			return;
		sb.append("// Pitch tables\n");
		for (SIDScoreIR.TableIR table : score.tables().values()) {
			if (table.type() != SIDScoreIR.TableType.PITCH)
				continue;
			String label = pitchTableLabel(table.name());
			sb.append(label + "_data:\n");
			for (SIDScoreIR.TableStepIR step : table.steps()) {
				int dur = step.hold() ? 0 : step.durationFrames();
				int offset = step.value();
				if (offset < -128)
					offset = -128;
				if (offset > 127)
					offset = 127;
				int offByte = offset & 0xFF;
				sb.append("  .word $" + hex4(dur) + "\n  .byte $" + hex2(offByte) + ", $00\n");
			}
			sb.append("\n");
		}
	}

	private void appendVibratoTables(StringBuilder sb, List<VibratoTable> tables) {
		if (tables.isEmpty())
			return;
		sb.append("// VIBSEQ generated fine pitch tables (signed SID frequency deltas)\n");
		for (VibratoTable table : tables) {
			String label = vibTableLabel(table.name());
			sb.append("// " + label + ": ref MIDI " + table.key().referenceMidi()
					+ " delay " + table.key().delay()
					+ " rate " + table.key().rate()
					+ " amp " + table.key().amp()
					+ " inc " + table.key().inc() + "\n");
			sb.append(label + "_data:\n");
			for (int i = 0; i < table.steps().size(); i++) {
				if (i == table.loopStartStep()) {
					sb.append(label + "_loop:\n");
				}
				VibratoStep step = table.steps().get(i);
				sb.append("  .word ");
				if (!table.dense()) sb.append("$" + hex4(step.additionalFrames()) + ", ");
				sb.append("$" + hex4(step.delta() & 0xFFFF) + "\n");
			}
			sb.append(label + "_end:\n\n");
		}
	}

	private void appendFilterTables(StringBuilder sb, SIDScoreIR.TimedScore score) {
		if (score.tables().isEmpty())
			return;
		sb.append("// Filter tables (cutoff)\n");
		for (SIDScoreIR.TableIR table : score.tables().values()) {
			if (table.type() != SIDScoreIR.TableType.FILTER)
				continue;
			String label = filterTableLabel(table.name());
			sb.append(label + "_data:\n");
			for (SIDScoreIR.TableStepIR step : table.steps()) {
				int dur = step.hold() ? 0 : step.durationFrames();
				int cutoff = step.value() & 0x07FF;
				int fcLo = cutoff & 0x07;
				int fcHi = (cutoff >> 3) & 0xFF;
				int fcWord = (fcHi << 8) | fcLo;
				sb.append("  .word $" + hex4(dur) + ", $" + hex4(fcWord) + "\n");
			}
			sb.append("\n");
		}
	}

	private void appendNoteFreqTable(StringBuilder sb, SIDScoreIR.TimedScore score) {
		sb.append("// MIDI note -> SID frequency table\n");
		sb.append("note_freq_table:\n");
		for (int midi = 0; midi < 128; midi++) {
			int freq = freqRegFromMidi(midi, score.system());
			sb.append("  .word $" + hex4(freq) + "\n");
		}
		sb.append("\n");
	}

	private static List<SIDScoreIR.InstrumentIR> instrumentProfiles(SIDScoreIR.TimedVoice voice) {
		if (voice == null || voice.instrument() == null) return List.of();
		List<SIDScoreIR.InstrumentIR> profiles = new ArrayList<>();
		profiles.add(voice.instrument());
		for (SIDScoreIR.TimedEvent event : voice.events()) {
			SIDScoreIR.InstrumentIR instrument = event.instrument().orElse(voice.instrument());
			if (!profiles.contains(instrument)) profiles.add(instrument);
		}
		return profiles;
	}

	private Map<String, String> instrumentRoutines(SIDScoreIR.TimedScore score, int voice,
			SIDScoreIR.InstrumentIR instrument, VibratoTable vibrato, int routes) {
		String label = "v" + voice;
		Map<String, String> routines = new LinkedHashMap<>();
		StringBuilder body = new StringBuilder();
		appendPwmUpdate(body, label, voice, instrument == null ? null : instrument.pwSeq().map(score.tables()::get).orElse(null));
		routines.put("pwm", body.toString());
		body.setLength(0);
		appendWaveSeqUpdate(body, label, voice, instrument == null ? null : instrument.waveSeq().map(score.tables()::get).orElse(null));
		routines.put("waveseq", body.toString());
		body.setLength(0);
		appendGateSeqUpdate(body, label, voice, instrument == null ? null : instrument.gateSeq().map(score.tables()::get).orElse(null));
		routines.put("gateseq", body.toString());
		body.setLength(0);
		appendPitchSeqUpdate(body, label, voice, instrument == null ? null : instrument.pitchSeq().map(score.tables()::get).orElse(null));
		routines.put("pitchseq", body.toString());
		body.setLength(0);
		appendVibSeqUpdate(body, label, voice, vibrato);
		routines.put("vibseq", body.toString());
		body.setLength(0);
		appendFilterSeqUpdate(body, label, voice, instrument == null ? null : instrument.filterSeq().map(score.tables()::get).orElse(null), routes);
		routines.put("filterseq", body.toString());
		return routines;
	}

	/** Share complete update/reset pairs within a voice. Identical code includes
	 * identical resolved table labels, so different tables keep distinct targets. */
	private void appendSwitchingInstruments(StringBuilder sb, SIDScoreIR.TimedScore score, int voice,
			List<SIDScoreIR.InstrumentIR> profiles) {
		String label = "v" + voice;
		List<Map<String, String>> routines = new ArrayList<>();
		boolean indexed = compress && profiles.size() <= 256;
		List<InstrumentInit> inits = new ArrayList<>();
		List<StringBuilder> bodies = new ArrayList<>();
		for (int i = 0; i < profiles.size(); i++) {
			var instrument = profiles.get(i);
			var vibrato = profileVibrato(score, score.voices().get(voice), instrument, i);
			routines.add(instrumentRoutines(score, voice, instrument, vibrato,
					instrument.filterModeMask() != 0 ? 1 << (voice - 1) : 0));
			var init = new InstrumentInit();
			buildInstrumentInit(init, instrument, voice, false, indexed);
			inits.add(init);
			var body = new StringBuilder();
			if (vibrato != null) appendVibratoTables(body, List.of(vibrato));
			bodies.add(body);
		}

		for (String routine : routines.getFirst().keySet()) {
			Map<String, Integer> owners = new LinkedHashMap<>();
			for (int i = 0; i < profiles.size(); i++) owners.putIfAbsent(routines.get(i).get(routine), i);
			if (owners.size() == 1) {
				// Direct calls need neither vector storage nor per-switch setup.
				sb.append(routines.getFirst().get(routine));
				continue;
			}
			owners.forEach((code, index) -> bodies.get(index).append(code));
			for (String action : List.of("update", "reset")) {
				String name = label + "_" + routine + "_" + action;
				sb.append(name + ":\n  jmp (" + name + "_vector)\n  .align 2 // Avoid indirect-JMP page wrap.\n" + name + "_vector:\n  .word 0\n");
				for (int i = 0; i < profiles.size(); i++) {
					int owner = owners.get(routines.get(i).get(routine));
					String target = label + "_instrument_" + owner + "." + name;
					inits.get(i).operand("lda", "<" + target);
					inits.get(i).append("  sta " + name + "_vector\n");
					inits.get(i).operand("lda", ">" + target);
					inits.get(i).append("  sta " + name + "_vector+1\n");
				}
			}
		}
		if (indexed) InstrumentInit.appendShared(sb, label, inits);
		for (int i = 0; i < profiles.size(); i++) {
			sb.append(".namespace " + label + "_instrument_" + i + " {\ninit:\n");
			if (indexed) sb.append("  ldx #" + i + "\n  jmp " + label + "_init_instrument\n");
			else sb.append(inits.get(i).inline()).append("  rts\n");
			sb.append(bodies.get(i)).append("}\n");
		}
	}

	private VibratoTable profileVibrato(SIDScoreIR.TimedScore score, SIDScoreIR.TimedVoice voice,
			SIDScoreIR.InstrumentIR instrument, int profile) {
		int reference = voice.events().stream()
				.filter(e -> e.type() == SIDScoreIR.TimedType.NOTE
						&& e.instrument().orElse(voice.instrument()).equals(instrument))
				.mapToInt(e -> clampMidi(e.pitchMidi().orElseThrow())).findFirst().orElse(-1);
		if (!instrument.vibrato().active() || reference < 0) return null;
		var v = instrument.vibrato();
		return buildVibratoTable("v" + voice.index() + "_instrument_" + profile,
				new VibratoKey(score.system(), reference, v.delay(), v.rate(), v.amp(), v.inc()));
	}

	private static final record VoiceData(List<Integer> compactBytes, List<Integer> rawBytes, boolean compactSupported,
			Map<Integer, Integer> switches) {
	}

	private VoiceData buildVoiceData(SIDScoreIR.TimedVoice tv, SIDScoreIR.InstrumentIR instr,
								 SIDScoreIR.TimedScore score) {
		List<FrameEventCompiler.FrameEvent> events = FrameEventCompiler.compileVoice(tv, score);
		var profiles = instrumentProfiles(tv);
		if (profiles.size() > 1) {
			Map<Integer, Integer> switches = new LinkedHashMap<>();
			List<Integer> raw = new ArrayList<>();
			SIDScoreIR.InstrumentIR current = instr;
			for (FrameEventCompiler.FrameEvent event : events) {
				if (event.instrument() != null && !event.instrument().equals(current)) {
					current = event.instrument();
					// Preserve relocations separately from the stream used for matching.
					switches.put(raw.size(), profiles.indexOf(current));
					raw.addAll(List.of(0, 0, 0, 0, 0, 0xff));
				}
				raw.addAll(FrameEventCompiler.toBytes(List.of(event)));
			}
			return new VoiceData(raw, raw, false, switches);
		}
		List<Integer> raw = FrameEventCompiler.toBytes(events);
		List<Integer> compact;
		boolean compactSupported = true;
		try {
			compact = compressVoiceEvents(events, instr);
		} catch (IllegalStateException e) {
			compact = raw;
			compactSupported = false;
		}
		return new VoiceData(compact, raw, compactSupported, Map.of());
	}

	private List<Integer> compressVoiceEvents(List<FrameEventCompiler.FrameEvent> events,
			SIDScoreIR.InstrumentIR instr) {
		List<Integer> out = new ArrayList<>();
		int ctrlBase = (waveMaskToCtrl(instr.waveMask()) & 0xF0)
				| (instr.sync() ? 0x02 : 0x00)
				| (instr.ring() ? 0x04 : 0x00);
		boolean terminated = false;
		for (FrameEventCompiler.FrameEvent ev : events) {
			int frames = ev.frames();
			int ctrl = ev.ctrl() & 0xFF;
			int note = ev.baseNote() & 0xFF;
			if (frames == 0) {
				out.add(0);
				terminated = true;
				break;
			}
			if (frames < 0 || frames > 0xFFFF) {
				throw new IllegalArgumentException("Voice event duration out of range: " + frames);
			}
			if (ev.freq() == 0 && (ctrl & 0x01) == 0 && note == 0) {
				if (ctrl == (ctrlBase & 0xFE)) {
					appendCompactVoiceCommand(out, VOICE_LONG_REST, frames, 0);
				} else if (ctrl == 0) {
					appendCompactVoiceCommand(out, VOICE_LONG_SILENCE, frames, 0);
				} else {
					throw new IllegalStateException("Unsupported rest control byte in voice stream: $" + hex2(ctrl));
				}
				continue;
			}
			if ((note & 0x80) != 0) {
				int expectedCtrl = (ctrlBase & 0x0F) | 0x81;
				if (ctrl != expectedCtrl) {
					throw new IllegalStateException("Unsupported noise control byte in voice stream: $" + hex2(ctrl));
				}
				appendCompactVoiceCommand(out, VOICE_LONG_NOISE, frames, 0);
				continue;
			}
			int expectedCtrl = ctrlBase | (ctrl & 0x01);
			if (ev.freq() == 0 || ctrl != expectedCtrl) {
				throw new IllegalStateException("Unsupported event in compact voice stream: freq=$"
						+ hex4(ev.freq()) + " ctrl=$" + hex2(ctrl) + " note=$" + hex2(note));
			}
			int type = (ctrl & 0x01) != 0 ? VOICE_LONG_NOTE_ON : VOICE_LONG_NOTE_OFF;
			appendCompactVoiceCommand(out, type, frames, clampMidi(note));
		}
		if (!terminated) {
			out.add(0);
		}
		return out;
	}

	private void appendCompactVoiceCommand(List<Integer> out, int type, int frames, int note) {
		if (frames <= 0 || frames > 0xFFFF) {
			throw new IllegalArgumentException("Voice event duration out of range: " + frames);
		}
		if (frames <= VOICE_SHORT_MAX_FRAMES && type != VOICE_LONG_SILENCE) {
			switch (type) {
				case VOICE_LONG_REST -> out.add(frames);
				case VOICE_LONG_NOTE_ON -> {
					out.add(VOICE_CMD_NOTE_ON | frames);
					out.add(note & 0x7F);
				}
				case VOICE_LONG_NOTE_OFF -> {
					out.add(VOICE_CMD_NOTE_OFF | frames);
					out.add(note & 0x7F);
				}
				case VOICE_LONG_NOISE -> out.add(VOICE_CMD_NOISE | frames);
				default -> throw new IllegalArgumentException("Unknown voice event type: " + type);
			}
			return;
		}
		out.add(VOICE_CMD_LONG);
		out.add(type & 0xFF);
		out.add(frames & 0xFF);
		out.add((frames >> 8) & 0xFF);
		if (type == VOICE_LONG_NOTE_ON || type == VOICE_LONG_NOTE_OFF) {
			out.add(note & 0x7F);
		}
	}

	private int clampMidi(int midi) {
		if (midi < 0)
			return 0;
		if (midi > 127)
			return 127;
		return midi;
	}

	private int freqRegFromMidi(int midi, SIDScoreIR.VideoSystem system) {
		return freqRegFromMidi((double) midi, system);
	}

	private int freqRegFromMidi(double midi, SIDScoreIR.VideoSystem system) {
		double clamped = Math.max(0.0, Math.min(127.0, midi));
		double hz = 440.0 * Math.pow(2.0, (clamped - 69.0) / 12.0);
		return freqRegFromHz(hz, system);
	}

	private int freqRegFromHz(double hz, SIDScoreIR.VideoSystem system) {
		double fclk = system == SIDScoreIR.VideoSystem.PAL ? SID_CLOCK_PAL : SID_CLOCK_NTSC;
		int reg = (int) Math.round(hz * 16777216.0 / fclk);
		if (reg < 1) reg = 1;
		if (reg > 0xFFFF) reg = 0xFFFF;
		return reg;
	}

	private int waveMaskToCtrl(int waveMask) {
		int ctrl = 0;
		if ((waveMask & SIDScoreIR.Wave.TRI.mask) != 0) ctrl |= 0x10;
		if ((waveMask & SIDScoreIR.Wave.SAW.mask) != 0) ctrl |= 0x20;
		if ((waveMask & SIDScoreIR.Wave.PULSE.mask) != 0) ctrl |= 0x40;
		if ((waveMask & SIDScoreIR.Wave.NOISE.mask) != 0) ctrl |= 0x80;
		return ctrl;
	}

	private int sidVoiceBase(int voiceIndex) {
		return switch (voiceIndex) {
			case 1 -> 0xD400;
			case 2 -> 0xD407;
			case 3 -> 0xD40E;
			default -> 0xD400;
		};
	}

	private byte[] selectorPayload(Path prgPath, DriverAddresses addresses) throws IOException {
		byte[] prgBytes = Files.readAllBytes(prgPath);
		if (prgBytes.length < 2) {
			throw new IOException("PRG too small: " + prgPath);
		}
		int load = (prgBytes[0] & 0xFF) | ((prgBytes[1] & 0xFF) << 8);
		if (load != addresses.loadAddress()) {
			throw new IOException("PRG load address $" + hex4(load) + " in " + prgPath
					+ " does not match backend load address $" + hex4(addresses.loadAddress()));
		}
		int copyAddress = addresses.initAddress();
		int offset = copyAddress - load;
		if (offset < 0 || offset >= prgBytes.length - 2) {
			throw new IOException("Cannot strip PRG image " + prgPath + " to init address $" + hex4(copyAddress));
		}
		return Arrays.copyOfRange(prgBytes, 2 + offset, prgBytes.length);
	}

	// Similar tunes often contain the same player with different tables and screen text.
	// Decode a complete base first, then skip identical spans in place. Never chain bases.
	private List<SelectorPayload> packSelector(List<byte[]> images) {
		List<SelectorPayload> full = new ArrayList<>();
		for (byte[] image : images) {
			full.add(new SelectorPayload(compressSelectorPayload(image, null), image.length, -1));
		}
		List<SelectorPayload> packed = new ArrayList<>(full);
		int saved = 0;
		// Keep short players as potential bases. Small incidental matches in the
		// common startup stub alone are not worth a second decompression pass.
		for (int i = 0; i < images.size(); i++) {
			byte[] image = images.get(i);
			var best = full.get(i);
			for (int j = 0; j < i; j++) {
				if (packed.get(j).base() >= 0) continue;
				byte[] delta = compressSelectorPayload(image, images.get(j));
				if (delta.length < best.packedBytes().length) best = new SelectorPayload(delta, image.length, j);
			}
			int gain = full.get(i).packedBytes().length - best.packedBytes().length;
			if (gain > full.get(i).packedBytes().length / 8) {
				packed.set(i, best);
				saved += gain;
			}
		}
		// Upper bound for base dispatch, skip handling and one base index per tune.
		return saved > 80 + images.size() ? packed : full;
	}

	private byte[] compressSelectorPayload(byte[] raw, byte[] base) {
		List<Integer> out = new ArrayList<>();
		int pos = 0;
		int controlIndex = -1;
		int control = 0;
		int bit = 0;
		while (pos < raw.length) {
			if (bit == 0) {
				controlIndex = out.size();
				out.add(0);
				control = 0;
			}

			SelectorMatch match = findSelectorMatch(raw, pos);
			int skip = 0;
			while (base != null && skip < 255 && pos + skip < Math.min(base.length, raw.length)
					&& raw[pos + skip] == base[pos + skip]) skip++;
			if (skip > Math.max(3, match.length())) {
				control |= 1 << bit;
				out.add(0); // Reserved distance zero, followed by an in-place run length.
				out.add(0);
				out.add(skip);
				pos += skip;
			} else if (match.length() >= 3) {
				control |= (1 << bit);
				out.add(match.offset() & 0xFF);
				out.add(((match.offset() >> 8) << 4) | ((match.length() - 3) & 0x0F));
				pos += match.length();
			} else {
				out.add(raw[pos] & 0xFF);
				pos++;
			}

			bit++;
			if (bit == 8) {
				out.set(controlIndex, control & 0xFF);
				bit = 0;
			}
		}
		if (bit != 0 && controlIndex >= 0) {
			out.set(controlIndex, control & 0xFF);
		}
		byte[] packed = new byte[out.size()];
		for (int i = 0; i < out.size(); i++) {
			packed[i] = (byte) (out.get(i) & 0xFF);
		}
		return packed;
	}

	private SelectorMatch findSelectorMatch(byte[] raw, int pos) {
		if (pos + 3 > raw.length) {
			return new SelectorMatch(0, 0);
		}
		int bestOffset = 0;
		int bestLength = 0;
		int start = Math.max(0, pos - 0x0FFF);
		for (int candidate = pos - 1; candidate >= start; candidate--) {
			if (raw[candidate] != raw[pos]) {
				continue;
			}
			int length = 1;
			while (length < 18
					&& pos + length < raw.length
					&& raw[candidate + length] == raw[pos + length]) {
				length++;
			}
			if (length > bestLength && length >= 3) {
				bestLength = length;
				bestOffset = pos - candidate;
				if (bestLength == 18) {
					break;
				}
			}
		}
		return new SelectorMatch(bestOffset, bestLength);
	}

	private String buildPrgSelectorAsm(List<SelectorPayload> payloads,
			List<SIDScoreIR.TimedScore> tunes,
			DriverAddresses addresses,
			int selectorAddress,
			int copyAddress) throws IOException {
		StringBuilder sb = new StringBuilder();
		sb.append("// Generated by SIDScore\n");
		sb.append("// PRG subtune selector bundle\n\n");
		sb.append(".const SCREEN_RAM = $0400\n");
		sb.append(".const COLOR_RAM = $d800\n");
		sb.append(".const BORDER_COLOR = $d020\n");
		sb.append(".const BACKGROUND_COLOR = $d021\n");
		sb.append(".const SELECTOR_MATCH = $f9\n");
		sb.append(".const SELECTOR_SRC = $fb\n");
		sb.append(".const SELECTOR_DST = $fd\n\n");

		sb.append("*=$0801 \"BASIC\"\n");
		boolean delta = payloads.stream().anyMatch(payload -> payload.base() >= 0);
		// Load below BASIC ROM. Move whole pages backwards (source and destination
		// overlap) with ROM and I/O hidden before unpacking any selected tune.
		appendBasicSysStub(sb, 0x0810);
		sb.append("""
				*=$0810 "RELOCATE"
				  sei
				  lda $01
				  pha
				  lda #$30
				  sta $01
				  ldx #>(sidscore_load_end - $0900 + $ff)
				  ldy #0
				move_page:
				  dex
				  txa
				  clc
				  adc #$09
				  sta move_read+2
				  txa
				  clc
				  adc #>sidscore_selector_start
				  sta move_write+2
				move_byte:
				  dey
				move_read:
				  lda $0900,y
				move_write:
				  sta $2000,y
				  tya
				  bne move_byte
				  cpx #0
				  bne move_page
				  pla
				  sta $01
				  jmp sidscore_selector_start
				*=$0900 "SIDSCORE_PRG_SELECTOR"
				""");
		sb.append(".pseudopc $" + hex4(selectorAddress) + " {\n");
		sb.append("sidscore_selector_start:\n");
		sb.append("  cli\n");
		sb.append("  jsr sidscore_selector_screen\n");
		sb.append("sidscore_selector_wait:\n");
		sb.append("  jsr $ffe4\n");
		sb.append("  beq sidscore_selector_wait\n");
		sb.append("  jsr sidscore_selector_key_to_index\n");
		sb.append("  bcs sidscore_selector_wait\n");
		sb.append("  sta sidscore_selector_selected\n");
		sb.append("  jsr sidscore_selector_load\n");
		sb.append("  jsr $").append(hex4(addresses.initAddress())).append("\n");
		sb.append("sidscore_selector_running:\n");
		sb.append("  jsr $ffe4\n");
		sb.append("  beq sidscore_selector_running\n");
		sb.append("  jsr sidscore_selector_key_to_index\n");
		sb.append("  bcs sidscore_selector_running\n");
		sb.append("  sta sidscore_selector_selected\n");
		sb.append("  jsr sidscore_selector_load\n");
		sb.append("  jsr $").append(hex4(addresses.initAddress())).append("\n");
		sb.append("  jmp sidscore_selector_running\n\n");

		sb.append("sidscore_selector_key_to_index:\n");
		sb.append("  cmp #$31\n");
		sb.append("  bcc sidscore_selector_key_letter\n");
		sb.append("  cmp #$3a\n");
		sb.append("  bcs sidscore_selector_key_letter\n");
		sb.append("  sec\n");
		sb.append("  sbc #$31\n");
		sb.append("  cmp #$").append(hex2(payloads.size())).append("\n");
		sb.append("  bcs sidscore_selector_key_invalid\n");
		sb.append("  clc\n");
		sb.append("  rts\n");
		sb.append("sidscore_selector_key_letter:\n");
		sb.append("  cmp #$41\n");
		sb.append("  bcc sidscore_selector_key_invalid\n");
		sb.append("  cmp #$5b\n");
		sb.append("  bcs sidscore_selector_key_invalid\n");
		sb.append("  sec\n");
		sb.append("  sbc #$38\n");
		sb.append("  cmp #$").append(hex2(payloads.size())).append("\n");
		sb.append("  bcs sidscore_selector_key_invalid\n");
		sb.append("  clc\n");
		sb.append("  rts\n");
		sb.append("sidscore_selector_key_invalid:\n");
		sb.append("  sec\n");
		sb.append("  rts\n\n");

		sb.append("sidscore_selector_load:\n");
		sb.append("  sei\n");
		sb.append("  lda #$00\n");
		sb.append("  sta $d01a\n");
		sb.append("  lda #$01\n");
		sb.append("  sta $d019\n");
		sb.append("  lda #<$ea31\n");
		sb.append("  sta $0314\n");
		sb.append("  lda #>$ea31\n");
		sb.append("  sta $0315\n");
		sb.append("  lda $01\n");
		sb.append("  sta sidscore_selector_memcfg\n");
		sb.append("  lda #$30\n");
		sb.append("  sta $01\n");
		if (delta) sb.append("""
				  ldy sidscore_selector_selected
				  lda sidscore_selector_base,y
				  cmp #$ff
				  beq sidscore_selector_direct
				  tay
				  jsr sidscore_selector_decode
				sidscore_selector_direct:
				""");
		sb.append("  ldy sidscore_selector_selected\n");
		if (delta) sb.append("  jsr sidscore_selector_decode\n  jmp sidscore_selector_restore\nsidscore_selector_decode:\n");
		sb.append("  lda sidscore_selector_src_lo,y\n");
		sb.append("  sta SELECTOR_SRC\n");
		sb.append("  lda sidscore_selector_src_hi,y\n");
		sb.append("  sta SELECTOR_SRC+1\n");
		sb.append("  lda #$").append(hex2(copyAddress & 0xFF)).append("\n");
		sb.append("  sta SELECTOR_DST\n");
		sb.append("  lda #$").append(hex2((copyAddress >> 8) & 0xFF)).append("\n");
		sb.append("  sta SELECTOR_DST+1\n");
		sb.append("  lda sidscore_selector_unpacked_len_lo,y\n");
		sb.append("  sta sidscore_selector_remaining\n");
		sb.append("  lda sidscore_selector_unpacked_len_hi,y\n");
		sb.append("  sta sidscore_selector_remaining+1\n");
		sb.append("  lda #$00\n");
		sb.append("  sta sidscore_selector_bits\n");
		sb.append("sidscore_selector_unpack_loop:\n");
		sb.append("  lda sidscore_selector_remaining\n");
		sb.append("  ora sidscore_selector_remaining+1\n");
		sb.append("  bne sidscore_selector_unpack_continue\n");
		sb.append("  jmp sidscore_selector_copy_done\n");
		sb.append("sidscore_selector_unpack_continue:\n");
		sb.append("  lda sidscore_selector_bits\n");
		sb.append("  bne sidscore_selector_have_control\n");
		sb.append("  jsr sidscore_selector_read_byte\n");
		sb.append("  sta sidscore_selector_control\n");
		sb.append("  lda #$08\n");
		sb.append("  sta sidscore_selector_bits\n");
		sb.append("sidscore_selector_have_control:\n");
		sb.append("  lsr sidscore_selector_control\n");
		sb.append("  dec sidscore_selector_bits\n");
		sb.append("  bcs sidscore_selector_match\n");
		sb.append("  jsr sidscore_selector_read_byte\n");
		sb.append("  jsr sidscore_selector_store_byte\n");
		sb.append("  jmp sidscore_selector_unpack_loop\n");
		sb.append("sidscore_selector_match:\n");
		sb.append("  jsr sidscore_selector_read_byte\n");
		sb.append("  sta sidscore_selector_match_off\n");
		sb.append("  jsr sidscore_selector_read_byte\n");
		sb.append("  sta sidscore_selector_match_tmp\n");
		sb.append("  and #$0f\n");
		sb.append("  clc\n");
		sb.append("  adc #$03\n");
		sb.append("  sta sidscore_selector_match_len\n");
		sb.append("  lda sidscore_selector_match_tmp\n");
		sb.append("  lsr\n");
		sb.append("  lsr\n");
		sb.append("  lsr\n");
		sb.append("  lsr\n");
		sb.append("  sta sidscore_selector_match_off+1\n");
		if (delta) sb.append("""
				  ora sidscore_selector_match_off
				  bne sidscore_selector_distance
				  jsr sidscore_selector_read_byte
				  tax
				  clc
				  adc SELECTOR_DST
				  sta SELECTOR_DST
				  bcc sidscore_selector_skip
				  inc SELECTOR_DST+1
				sidscore_selector_skip:
				  txa
				  sta sidscore_selector_match_len
				  sec
				  lda sidscore_selector_remaining
				  sbc sidscore_selector_match_len
				  sta sidscore_selector_remaining
				  bcs sidscore_selector_skipped
				  dec sidscore_selector_remaining+1
				sidscore_selector_skipped:
				  jmp sidscore_selector_unpack_loop
				sidscore_selector_distance:
				""");
		sb.append("  lda SELECTOR_DST\n");
		sb.append("  sec\n");
		sb.append("  sbc sidscore_selector_match_off\n");
		sb.append("  sta SELECTOR_MATCH\n");
		sb.append("  lda SELECTOR_DST+1\n");
		sb.append("  sbc sidscore_selector_match_off+1\n");
		sb.append("  sta SELECTOR_MATCH+1\n");
		sb.append("sidscore_selector_match_loop:\n");
		sb.append("  ldy #$00\n");
		sb.append("  lda (SELECTOR_MATCH),y\n");
		sb.append("  jsr sidscore_selector_store_byte\n");
		sb.append("  inc SELECTOR_MATCH\n");
		sb.append("  bne sidscore_selector_match_ptr_ok\n");
		sb.append("  inc SELECTOR_MATCH+1\n");
		sb.append("sidscore_selector_match_ptr_ok:\n");
		sb.append("  dec sidscore_selector_match_len\n");
		sb.append("  bne sidscore_selector_match_loop\n");
		sb.append("  jmp sidscore_selector_unpack_loop\n");
		sb.append("sidscore_selector_read_byte:\n");
		sb.append("  ldy #$00\n");
		sb.append("  lda (SELECTOR_SRC),y\n");
		sb.append("  inc SELECTOR_SRC\n");
		sb.append("  bne sidscore_selector_read_done\n");
		sb.append("  inc SELECTOR_SRC+1\n");
		sb.append("sidscore_selector_read_done:\n");
		sb.append("  rts\n");
		sb.append("sidscore_selector_store_byte:\n");
		sb.append("  ldy #$00\n");
		sb.append("  sta (SELECTOR_DST),y\n");
		sb.append("  inc SELECTOR_DST\n");
		sb.append("  bne sidscore_selector_store_dst_ok\n");
		sb.append("  inc SELECTOR_DST+1\n");
		sb.append("sidscore_selector_store_dst_ok:\n");
		sb.append("  lda sidscore_selector_remaining\n");
		sb.append("  bne sidscore_selector_remaining_dec_lo\n");
		sb.append("  dec sidscore_selector_remaining+1\n");
		sb.append("  lda #$ff\n");
		sb.append("  sta sidscore_selector_remaining\n");
		sb.append("  rts\n");
		sb.append("sidscore_selector_remaining_dec_lo:\n");
		sb.append("  dec sidscore_selector_remaining\n");
		sb.append("  rts\n");
		sb.append("sidscore_selector_copy_done:\n");
		if (delta) {
			sb.append("  rts\nsidscore_selector_base:\n");
			for (var payload : payloads) sb.append("  .byte $" + hex2(payload.base() & 255) + "\n");
			sb.append("sidscore_selector_restore:\n");
		}
		sb.append("  lda sidscore_selector_memcfg\n");
		sb.append("  sta $01\n");
		sb.append("  rts\n\n");

		sb.append("sidscore_selector_screen:\n");
		sb.append("  lda #$06\n");
		sb.append("  sta BORDER_COLOR\n");
		sb.append("  lda #$00\n");
		sb.append("  sta BACKGROUND_COLOR\n");
		sb.append("  ldx #$00\n");
		sb.append("sidscore_selector_clear_loop:\n");
		sb.append("  lda #$20\n");
		for (int page = 0; page < 4; page++) {
			sb.append("  sta $").append(hex4(0x0400 + page * 0x0100)).append(",x\n");
		}
		sb.append("  lda #$0e\n");
		for (int page = 0; page < 4; page++) {
			sb.append("  sta $").append(hex4(0xD800 + page * 0x0100)).append(",x\n");
		}
		sb.append("  inx\n");
		sb.append("  bne sidscore_selector_clear_loop\n");
		List<PrgScreenLine> lines = prgSelectorLines(tunes);
		for (int i = 0; i < lines.size(); i++) {
			sb.append("  jsr sidscore_selector_line_").append(i).append("\n");
		}
		sb.append("  rts\n\n");
		for (int i = 0; i < lines.size(); i++) {
			appendSelectorScreenLine(sb, i, lines.get(i));
		}

		sb.append("sidscore_selector_selected:\n");
		sb.append("  .byte $00\n");
		sb.append("sidscore_selector_memcfg:\n");
		sb.append("  .byte $37\n");
		sb.append("sidscore_selector_remaining:\n");
		sb.append("  .word 0\n\n");
		sb.append("sidscore_selector_control:\n");
		sb.append("  .byte $00\n");
		sb.append("sidscore_selector_bits:\n");
		sb.append("  .byte $00\n");
		sb.append("sidscore_selector_match_off:\n");
		sb.append("  .word 0\n");
		sb.append("sidscore_selector_match_tmp:\n");
		sb.append("  .byte $00\n");
		sb.append("sidscore_selector_match_len:\n");
		sb.append("  .byte $00\n\n");
		sb.append(".if (* > $a000) .error \"Selector state overlaps BASIC ROM. Use --single-tune\"\n");
		sb.append("sidscore_selector_src_lo:\n");
		sb.append("  .byte ");
		for (int i = 0; i < payloads.size(); i++) {
			if (i > 0) {
				sb.append(", ");
			}
			sb.append("<sidscore_selector_tune_").append(i + 1).append("_data");
		}
		sb.append("\n");
		sb.append("sidscore_selector_src_hi:\n");
		sb.append("  .byte ");
		for (int i = 0; i < payloads.size(); i++) {
			if (i > 0) {
				sb.append(", ");
			}
			sb.append(">sidscore_selector_tune_").append(i + 1).append("_data");
		}
		sb.append("\n");
		sb.append("sidscore_selector_unpacked_len_lo:\n");
		sb.append("  .byte ");
		for (int i = 0; i < payloads.size(); i++) {
			if (i > 0) {
				sb.append(", ");
			}
			int length = payloads.get(i).unpackedBytes();
			if (length < 1 || length > 0xFFFF) {
				throw new IOException("Tune payload length out of range: " + length + " bytes");
			}
			sb.append("$").append(hex2(length & 0xFF));
		}
		sb.append("\n");
		sb.append("sidscore_selector_unpacked_len_hi:\n");
		sb.append("  .byte ");
		for (int i = 0; i < payloads.size(); i++) {
			if (i > 0) {
				sb.append(", ");
			}
			sb.append("$").append(hex2((payloads.get(i).unpackedBytes() >> 8) & 0xFF));
		}
		sb.append("\n\n");
		for (int i = 0; i < payloads.size(); i++) {
			sb.append("sidscore_selector_tune_").append(i + 1).append("_data:\n");
			appendAsmByteData(sb, payloads.get(i).packedBytes());
			sb.append("\n");
		}
		sb.append("""
				.if (* > $ff00) .error "Relocated SIDScore selector exceeds RAM"
				}
				sidscore_load_end:
				.if (* > $a000) .error "SIDScore selector too large for BASIC LOAD. Use --single-tune"
				""");
		return sb.toString();
	}

	private void appendBasicSysStub(StringBuilder sb, int sysAddress) {
		String sys = Integer.toString(sysAddress);
		int nextLine = BASIC_LOAD_ADDR + 4 + 2 + sys.length() + 1;
		List<Integer> bytes = new ArrayList<>();
		bytes.add(nextLine & 0xFF);
		bytes.add((nextLine >> 8) & 0xFF);
		bytes.add(0x0A);
		bytes.add(0x00);
		bytes.add(0x9E);
		bytes.add(0x20);
		for (int i = 0; i < sys.length(); i++) {
			bytes.add((int) sys.charAt(i));
		}
		bytes.add(0x00);
		bytes.add(0x00);
		bytes.add(0x00);
		sb.append("  .byte ");
		for (int i = 0; i < bytes.size(); i++) {
			if (i > 0) {
				sb.append(", ");
			}
			sb.append("$").append(hex2(bytes.get(i)));
		}
		sb.append("\n\n");
	}

	private List<PrgScreenLine> prgSelectorLines(List<SIDScoreIR.TimedScore> tunes) {
		List<PrgScreenLine> lines = new ArrayList<>();
		SIDScoreIR.TimedScore first = tunes.get(0);
		lines.add(centeredPrgLine(1, 14, "SIDSCORE PRG PLAYER"));
		lines.add(centeredPrgLine(2, 3, "SELECT SUBTUNE"));
		lines.add(new PrgScreenLine(4, 1, 1, fitScreenText("TITLE: " + first.title().orElse("Untitled"), 38)));
		lines.add(new PrgScreenLine(5, 1, 1, fitScreenText("AUTHOR: " + first.author().orElse("Unknown author"), 38)));
		for (int i = 0; i < tunes.size(); i++) {
			int column = i < 18 ? 1 : 21;
			int row = 6 + (i % 18);
			String title = tunes.get(i).title().orElse("Tune " + (i + 1));
			String label = selectorTuneLabel(i);
			lines.add(new PrgScreenLine(row, column, i == 0 ? 7 : 15,
					fitScreenText(label + " " + title, 18)));
		}
		return lines;
	}

	private String selectorTuneLabel(int index) {
		if (index < 9) {
			return Character.toString((char) ('1' + index));
		}
		return Character.toString((char) ('A' + (index - 9)));
	}

	private void appendSelectorScreenLine(StringBuilder sb, int index, PrgScreenLine line) {
		int screenAddress = 0x0400 + line.row() * 40 + line.column();
		int colorAddress = 0xD800 + line.row() * 40 + line.column();
		sb.append("sidscore_selector_line_" + index + ":\n");
		sb.append("  ldx #$00\n");
		sb.append("sidscore_selector_line_" + index + "_loop:\n");
		sb.append("  lda sidscore_selector_line_" + index + "_text,x\n");
		sb.append("  beq sidscore_selector_line_" + index + "_done\n");
		sb.append("  sta $" + hex4(screenAddress) + ",x\n");
		sb.append("  lda #$" + hex2(line.color()) + "\n");
		sb.append("  sta $" + hex4(colorAddress) + ",x\n");
		sb.append("  inx\n");
		sb.append("  jmp sidscore_selector_line_" + index + "_loop\n");
		sb.append("sidscore_selector_line_" + index + "_done:\n");
		sb.append("  rts\n");
		sb.append("sidscore_selector_line_" + index + "_text:\n");
		sb.append("  .byte ");
		for (int i = 0; i < line.text().length(); i++) {
			if (i > 0) {
				sb.append(", ");
			}
			sb.append("$").append(hex2(screenCode(line.text().charAt(i))));
		}
		if (!line.text().isEmpty()) {
			sb.append(", ");
		}
		sb.append("$00\n\n");
	}

	private String buildSidBundleAsm(List<byte[]> payloads, DriverAddresses addresses, int bundleInitAddress)
			throws IOException {
		int loadAddress = addresses.loadAddress();
		int targetInitAddress = addresses.initAddress();
		if (bundleInitAddress <= loadAddress) {
			throw new IOException("Bundle init address $" + hex4(bundleInitAddress)
					+ " must be above load address $" + hex4(loadAddress));
		}
		StringBuilder sb = new StringBuilder();
		sb.append("// Generated by SIDScore\n");
		sb.append("// Multi-tune bundle wrapper\n\n");
		sb.append(".const BUNDLE_SRC = $fb\n");
		sb.append(".const BUNDLE_DST = $fd\n\n");
		sb.append("*=$").append(hex4(loadAddress)).append(" \"BUNDLE_IMAGE\"\n");
		sb.append("  .fill $").append(hex4(bundleInitAddress - loadAddress)).append(", $00\n\n");
		sb.append("*=$").append(hex4(bundleInitAddress)).append(" \"BUNDLE_INIT\"\n");
		sb.append("bundle_init:\n");
		sb.append("  tay\n");
		sb.append("  cpy #$").append(hex2(payloads.size())).append("\n");
		sb.append("  bcc bundle_song_ok\n");
		sb.append("  ldy #$00\n");
		sb.append("bundle_song_ok:\n");
		sb.append("  lda bundle_src_lo,y\n");
		sb.append("  sta BUNDLE_SRC\n");
		sb.append("  lda bundle_src_hi,y\n");
		sb.append("  sta BUNDLE_SRC+1\n");
		sb.append("  lda #$").append(hex2(loadAddress & 0xFF)).append("\n");
		sb.append("  sta BUNDLE_DST\n");
		sb.append("  lda #$").append(hex2((loadAddress >> 8) & 0xFF)).append("\n");
		sb.append("  sta BUNDLE_DST+1\n");
		sb.append("  lda bundle_len_lo,y\n");
		sb.append("  sta bundle_copy_len\n");
		sb.append("  lda bundle_len_hi,y\n");
		sb.append("  sta bundle_copy_len+1\n");
		sb.append("bundle_copy_loop:\n");
		sb.append("  lda bundle_copy_len\n");
		sb.append("  ora bundle_copy_len+1\n");
		sb.append("  beq bundle_copy_done\n");
		sb.append("  ldy #$00\n");
		sb.append("  lda (BUNDLE_SRC),y\n");
		sb.append("  sta (BUNDLE_DST),y\n");
		sb.append("  inc BUNDLE_SRC\n");
		sb.append("  bne bundle_src_ok\n");
		sb.append("  inc BUNDLE_SRC+1\n");
		sb.append("bundle_src_ok:\n");
		sb.append("  inc BUNDLE_DST\n");
		sb.append("  bne bundle_dst_ok\n");
		sb.append("  inc BUNDLE_DST+1\n");
		sb.append("bundle_dst_ok:\n");
		sb.append("  lda bundle_copy_len\n");
		sb.append("  bne bundle_len_dec_lo\n");
		sb.append("  dec bundle_copy_len+1\n");
		sb.append("  lda #$ff\n");
		sb.append("  sta bundle_copy_len\n");
		sb.append("  jmp bundle_copy_loop\n");
		sb.append("bundle_len_dec_lo:\n");
		sb.append("  dec bundle_copy_len\n");
		sb.append("  jmp bundle_copy_loop\n");
		sb.append("bundle_copy_done:\n");
		sb.append("  jmp $").append(hex4(targetInitAddress)).append("\n\n");
		sb.append("bundle_copy_len:\n");
		sb.append("  .word 0\n\n");
		sb.append("bundle_src_lo:\n");
		sb.append("  .byte ");
		for (int i = 0; i < payloads.size(); i++) {
			if (i > 0) {
				sb.append(", ");
			}
			sb.append("<bundle_song_").append(i + 1).append("_data");
		}
		sb.append("\n");
		sb.append("bundle_src_hi:\n");
		sb.append("  .byte ");
		for (int i = 0; i < payloads.size(); i++) {
			if (i > 0) {
				sb.append(", ");
			}
			sb.append(">bundle_song_").append(i + 1).append("_data");
		}
		sb.append("\n");
		sb.append("bundle_len_lo:\n");
		sb.append("  .byte ");
		for (int i = 0; i < payloads.size(); i++) {
			if (i > 0) {
				sb.append(", ");
			}
			int length = payloads.get(i).length;
			if (length < 1 || length > 0xFFFF) {
				throw new IOException("Tune payload length out of range: " + length + " bytes");
			}
			sb.append("$").append(hex2(length & 0xFF));
		}
		sb.append("\n");
		sb.append("bundle_len_hi:\n");
		sb.append("  .byte ");
		for (int i = 0; i < payloads.size(); i++) {
			if (i > 0) {
				sb.append(", ");
			}
			int length = payloads.get(i).length;
			sb.append("$").append(hex2((length >> 8) & 0xFF));
		}
		sb.append("\n\n");
		for (int i = 0; i < payloads.size(); i++) {
			sb.append("bundle_song_").append(i + 1).append("_data:\n");
			appendAsmByteData(sb, payloads.get(i));
			sb.append("\n");
		}
		return sb.toString();
	}

	private static void appendAsmByteData(StringBuilder sb, byte[] data) {
		if (data.length == 0) {
			sb.append("  .byte $00\n");
			return;
		}
		for (int i = 0; i < data.length; i++) {
			if ((i % 16) == 0) {
				sb.append("  .byte ");
			} else {
				sb.append(", ");
			}
			sb.append("$").append(hex2(data[i] & 0xFF));
			if ((i % 16) == 15 || i == data.length - 1) {
				sb.append("\n");
			}
		}
	}

	private static int alignPage(int value) {
		return (value + 0xFF) & 0xFF00;
	}

	private static int prgEndExclusive(Path prgPath) throws IOException {
		byte[] bytes = Files.readAllBytes(prgPath);
		if (bytes.length < 2) {
			throw new IOException("PRG too small: " + prgPath);
		}
		int load = (bytes[0] & 0xFF) | ((bytes[1] & 0xFF) << 8);
		return load + (bytes.length - 2);
	}

	private static void deleteIfExists(Path path) throws IOException {
		if (path != null && Files.exists(path)) {
			Files.delete(path);
		}
	}

	private static String hex2(int v) {
		return String.format("%02X", v & 0xff);
	}

	private static String hex4(int v) {
		return String.format("%04X", v & 0xffff);
	}

	private static void writeAscii(byte[] buf, int off, String s) {
		byte[] b = s.getBytes(StandardCharsets.US_ASCII);
		System.arraycopy(b, 0, buf, off, b.length);
	}

	private static void writePaddedAscii(byte[] buf, int off, String s, int len) {
		byte[] b = s.getBytes(StandardCharsets.US_ASCII);
		int n = Math.min(len, b.length);
		System.arraycopy(b, 0, buf, off, n);
		for (int i = n; i < len; i++) buf[off + i] = 0;
	}

	private static void write16be(byte[] buf, int off, int v) {
		buf[off] = (byte) ((v >> 8) & 0xff);
		buf[off + 1] = (byte) (v & 0xff);
	}

	private static void write32be(byte[] buf, int off, int v) {
		buf[off] = (byte) ((v >> 24) & 0xff);
		buf[off + 1] = (byte) ((v >> 16) & 0xff);
		buf[off + 2] = (byte) ((v >> 8) & 0xff);
		buf[off + 3] = (byte) (v & 0xff);
	}
}
