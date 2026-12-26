/**
 * Copyright (c) 2026 Torkild Ulvøy Resheim.
 * SPDX-License-Identifier: EPL-2.0
 */
package net.resheim.sidscore.export;

import java.util.List;
import net.resheim.sidscore.ir.SIDScoreIR;

/** Listening aids for the PRG wrapper only. No SID writes or zero-page scratch. */
final class PrgClock {
	private PrgClock() {}

	static int row(int count) { return count > 12 ? 0 : 18; }

	static String heading(boolean selector) {
		return (selector ? " TUNE -  " : " TIME    ") + "00:00.00   SPACE MARK DEL CLEAR";
	}

	// The screen doubles as a list of 20-character entries. Copy newest first.
	// Check the last digit after copying in case the IRQ updated the clock.
	static void appendKeys(StringBuilder out, int count) {
		int slots = count > 12 ? 6 : 10;
		out.append("""
				.const mark_header = $0400 + %d*40
				.const mark_list = mark_header + 40
				mark_key:
				  cmp #$14
				  beq mark_clear
				  cmp #$20
				  beq mark_save
				  rts
				mark_clear:
				  lda #$20
				  ldx #%d
				!:
				  dex
				  sta mark_list,x
				  bne !-
				  rts
				mark_save:
				  lda mark_header+6
				  cmp #$2d
				  beq mark_done
				  ldx #%d
				!:
				  dex
				  lda mark_list,x
				  sta mark_list+20,x
				  cpx #0
				  bne !-
				mark_copy:
				  ldx #16
				!:
				  lda mark_header,x
				  sta mark_list,x
				  dex
				  bpl !-
				  lda mark_header+16
				  cmp mark_list+16
				  bne mark_copy
				mark_done:
				  lda #0
				  rts
				""".formatted(row(count), slots * 20, (slots - 1) * 20));
	}

	// Clock is advanced after play, never between the SID writes. Frame zero
	// displays zero. A 24-bit fraction keeps rounding drift below one tick/hour.
	static void appendTimer(StringBuilder out, List<SIDScoreIR.TimedScore> tunes) {
		int count = tunes.size();
		out.append(".const clock_digits = $0400 + " + row(count) + "*40 + 9\n");
		out.append("clock_keys: .byte ");
		for (int i = 0; i < count; i++) {
			if (i > 0) out.append(",");
			out.append(count == 1 ? 32 : i < 9 ? 49 + i : i - 8);
		}
		out.append("\n");
		for (int i = 0; i < 3; i++) {
			out.append("clock_loop_").append(i).append(": .byte ");
			for (int j = 0; j < count; j++) {
				if (j > 0) out.append(",");
				int end = tunes.get(j).loop().filter(l -> l.start() == 0 && l.passes() == 0)
						.map(SIDScoreIR.FrameLoop::end).orElse(0);
				out.append((end >> (8 * i)) & 255);
			}
			out.append("\n");
		}
		out.append("""
				clock_index: .byte 0
				clock_left: .fill 3,0
				clock_frac: .fill 3,0
				clock_pos: .byte 7,6,4,3,1,0
				clock_limit: .byte 58,58,58,54,58,58
				clock_select:
				  stx clock_index
				  lda clock_keys,x
				  sta clock_digits-3
				  lda #$40
				  sta $028a // Disable KERNAL key repeat while listening.
				  lda #1
				  sta clock_left
				  lda #0
				  sta clock_left+1
				  sta clock_left+2
				  jmp clock_zero
				clock_tick:
				  lda clock_left
				  bne !low+
				  lda clock_left+1
				  bne !mid+
				  dec clock_left+2
				!mid:
				  dec clock_left+1
				!low:
				  dec clock_left
				  lda clock_left
				  ora clock_left+1
				  ora clock_left+2
				  bne clock_advance
				  ldx clock_index
				  lda clock_loop_0,x
				  sta clock_left
				  lda clock_loop_1,x
				  sta clock_left+1
				  lda clock_loop_2,x
				  sta clock_left+2
				clock_zero:
				  lda #0
				  sta clock_frac
				  sta clock_frac+1
				  lda #$80
				  sta clock_frac+2
				  ldx #5
				  lda #$30
				!:
				  ldy clock_pos,x
				  sta clock_digits,y
				  dex
				  bpl !-
				  rts
				clock_advance:
				  ldx clock_index
				  clc
				""");
		for (int i = 0; i < 3; i++) {
			out.append("  lda clock_frac+" + i + "\n  adc clock_step_" + i + ",x\n  sta clock_frac+" + i + "\n");
		}
		out.append("""
				  bcc clock_one
				  jsr clock_one
				clock_one:
				  ldy #0
				clock_carry:
				  ldx clock_pos,y
				  inc clock_digits,x
				  lda clock_digits,x
				  cmp clock_limit,y
				  bcc clock_done
				  lda #$30
				  sta clock_digits,x
				  iny
				  cpy #6
				  bne clock_carry
				clock_done:
				  rts
				""");
		for (int i = 0; i < 3; i++) {
			out.append("clock_step_").append(i).append(": .byte ");
			for (int j = 0; j < count; j++) {
				if (j > 0) out.append(",");
				double rate = tunes.get(j).system() == SIDScoreIR.VideoSystem.PAL ? 50.124542 : 60.098814;
				long step = Math.round((100 / rate - 1) * (1 << 24));
				out.append((step >> (8 * i)) & 255);
			}
			out.append("\n");
		}
	}
}
