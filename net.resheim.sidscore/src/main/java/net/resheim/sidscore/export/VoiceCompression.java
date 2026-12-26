/**
 * Copyright (c) 2026 Torkild Ulvøy Resheim.
 * SPDX-License-Identifier: EPL-2.0
 */
package net.resheim.sidscore.export;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Back references to previously emitted, uninterrupted runs of literal events. */
final class VoiceCompression {
	record Call(int start, int end, int target, int count) {}
	record Plan(List<Call> calls, int saved) {
		static final Plan INLINE = new Plan(List.of(), 0);

		int offset(int original, boolean compact) {
			int result = original;
			for (Call call : calls) {
				if (call.start >= original) break;
				if (original < call.end) throw new IllegalArgumentException("Loop inside reference");
				result -= call.end - call.start - callSize(compact);
			}
			return result;
		}
	}

	private static int callSize(boolean compact) {
		return compact ? 4 : 5;
	}

	// Offsets are measured in the original stream, including any instrument commands.
	// Mark those commands as barriers: their address placeholders are not comparable.
	static Plan plan(List<Integer> bytes, boolean compact, int loopStart, int loopEnd) {
		int size = callSize(compact);
		List<Integer> offsets = new ArrayList<>();
		List<List<Integer>> events = new ArrayList<>();
		for (int pos = 0; pos < bytes.size();) {
			int op = bytes.get(pos);
			if (compact && op == 0) break;
			int length = 6;
			if (compact) {
				if (op == 0xc0) {
					int type = bytes.get(pos + 1);
					length = type == 1 || type == 2 ? 5 : 4;
				} else length = op >= 0x40 && op < 0xc0 ? 2 : 1;
			}
			offsets.add(pos);
			events.add(!compact && op == 0 && bytes.get(pos + 1) == 0
					? null : bytes.subList(pos, pos + length));
			pos += length;
		}
		offsets.add(compact ? bytes.size() - 1 : bytes.size());

		Map<List<Integer>, ArrayDeque<Integer>> literals = new HashMap<>();
		List<Call> calls = new ArrayList<>();
		int saved = 0;
		int[] literalEnd = new int[events.size()];
		int[] packedOffset = new int[events.size()];
		int run = 0;
		for (int i = 0; i < events.size();) {
			int pos = offsets.get(i);
			if (pos == loopStart || pos == loopEnd) literals.clear();
			var event = events.get(i);
			if (event == null) {
				i++;
				continue;
			}
			var candidates = literals.computeIfAbsent(event, key -> new ArrayDeque<>());
			int best = 0, target = 0;
			for (int from : candidates) {
				int n = 1;
				// Never read through an earlier call or into the current replacement.
				int stop = literalEnd[from] == 0 ? i : literalEnd[from];
				int limit = Math.min(255, Math.min(stop - from, events.size() - i));
				while (n < limit && offsets.get(i + n) != loopStart && offsets.get(i + n) != loopEnd
						&& events.get(i + n) != null && events.get(i + n).equals(events.get(from + n))) n++;
				if (n > best) {
					best = n;
					target = packedOffset[from];
				}
				if (best == 255) break;
			}
			int end = offsets.get(i + best);
			if (best >= 2 && end - pos > size) {
				calls.add(new Call(pos, end, target, best));
				saved += end - pos - size;
				java.util.Arrays.fill(literalEnd, run, i, i);
				i += best;
				run = i;
			} else {
				if (candidates.size() == 64) candidates.removeFirst();
				packedOffset[i] = pos - saved;
				candidates.addLast(i++);
			}
		}
		return new Plan(calls, saved);
	}

	// X is the byte offset in the existing contiguous v1_ptr..v3_ptr words.
	// Restore the caller immediately after decoding its last event, before check_loop.
	static void appendDecoder(StringBuilder out, boolean compact) {
		out.append("""
				pattern_return: .fill 6,0
				pattern_left: .fill 5,0
				pattern_load:
				  lda v1_ptr,x
				  sta TMP_PTR
				  lda v1_ptr+1,x
				  sta TMP_PTR+1
				  ldy #0
				  lda (TMP_PTR),y
				""");
		out.append(compact ? """
				  cmp #$40
				  bne pattern_done
				  iny
				""" : """
				  bne pattern_done
				  iny
				  lda (TMP_PTR),y
				  bne pattern_done
				  ldy #4
				""");
		out.append("""
				  lda (TMP_PTR),y
				  beq pattern_done
				  sta pattern_left,x
				  clc
				  lda TMP_PTR
				  adc #""" + callSize(compact) + "\n");
		out.append("""
				  sta pattern_return,x
				  lda TMP_PTR+1
				  adc #0
				  sta pattern_return+1,x
				  ldy #2
				  lda (TMP_PTR),y
				  sta v1_ptr,x
				  iny
				  lda (TMP_PTR),y
				  sta v1_ptr+1,x
				  sta TMP_PTR+1
				  lda v1_ptr,x
				  sta TMP_PTR
				pattern_done:
				  rts
				pattern_advance:
				  ldy pattern_left,x
				  beq pattern_next
				  dec pattern_left,x
				  bne pattern_next
				  lda pattern_return,x
				  sta v1_ptr,x
				  lda pattern_return+1,x
				  sta v1_ptr+1,x
				  rts
				pattern_next:
				  clc
				  adc v1_ptr,x
				  sta v1_ptr,x
				  bcc pattern_done
				  inc v1_ptr+1,x
				  rts
				""");
	}
}
