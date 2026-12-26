/**
 * Copyright (c) 2026 Torkild Ulvøy Resheim.
 * SPDX-License-Identifier: EPL-2.0
 */
package net.resheim.sidscore.export;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import net.resheim.sidscore.export.SIDScoreExporter.EventDictionary;
import net.resheim.sidscore.export.SIDScoreExporter.VoiceData;
import net.resheim.sidscore.ir.FrameEventCompiler;
import net.resheim.sidscore.ir.SIDScoreIR.InstrumentIR;
import net.resheim.sidscore.ir.SIDScoreIR.TimedScore;

/** One decoder and instrument set per physical SID voice, with a stream for
 * each tune. Whole-tune loops reuse the same entry points as tune changes. */
record ModuleBank(List<Channel> channels, Map<Pitch, Integer> pitches) {
	// Keep the exact SID register pair and the original note/noise byte.
	// Controls and durations remain indexed by the voice's event number.
	record Pitch(int low, int high, int note) {
		static Pitch from(List<Integer> row) {
			return new Pitch(row.get(2), row.get(3), row.get(5));
		}
	}

	record Channel(List<InstrumentIR> profiles, EventDictionary dictionary,
			List<Integer> initial, List<Boolean> loops) {}

	Channel channel(int v) { return channels.get(v - 1); }

	static ModuleBank create(List<TimedScore> tunes) {
		if (tunes.size() < 2 || tunes.stream().allMatch(t -> t.voices().isEmpty())) return null;
		var first = tunes.getFirst();
		for (var tune : tunes) {
			if (tune.system() != first.system() || !tune.tables().equals(first.tables())) return null;
			if (tune.loop().isPresent()) {
				var loop = tune.loop().get();
				if (loop.start() != 0 || loop.passes() != 0) return null;
			}
		}
		List<Channel> channels = new ArrayList<>();
		for (int v = 1; v <= 3; v++) {
			List<InstrumentIR> profiles = new ArrayList<>();
			List<Integer> initial = new ArrayList<>();
			List<Boolean> loops = new ArrayList<>();
			List<VoiceData> streams = new ArrayList<>();
			for (var tune : tunes) {
				var voice = tune.voices().get(v);
				// A missing part needs a silent initialization to clear prior SID state.
				var current = voice == null ? null : voice.instrument();
				initial.add(index(profiles, current));
				var events = FrameEventCompiler.compileVoice(voice, tune);
				boolean loop = voice != null && tune.loop().isPresent();
				int end = loop ? FrameEventCompiler.eventIndex(events, tune.loop().get().end()) : events.size();
				loops.add(loop);
				Map<Integer, Integer> switches = new LinkedHashMap<>();
				List<Integer> raw = new ArrayList<>();
				for (var event : events.subList(0, end)) {
					if (event.frames() == 0) break;
					if (event.instrument() != null && !event.instrument().equals(current)) {
						current = event.instrument();
						switches.put(raw.size(), index(profiles, current));
						raw.addAll(List.of(0, 0, 0, 0, 0, 255));
					}
					raw.addAll(FrameEventCompiler.toBytes(List.of(event)));
				}
				if (loop && raw.isEmpty()) return null;
				streams.add(new VoiceData(raw, raw, false, switches));
			}
			var dict = EventDictionary.create(streams, "v" + v + "_");
			if (dict == null || profiles.size() > 256) return null;
			channels.add(new Channel(profiles, dict, initial, loops));
		}
		return new ModuleBank(channels, sharedPitches(channels));
	}

	static Map<Pitch, Integer> sharedPitches(List<Channel> channels) {
		Map<Pitch, Integer> ids = new LinkedHashMap<>();
		int savings = 0;
		for (var channel : channels) {
			var rows = channel.dictionary().rows();
			if (rows.isEmpty()) continue;
			// Replace three bytes per row with an index and one LDX per decoder.
			savings += 2 * rows.size() - 3;
			for (var row : rows) ids.computeIfAbsent(Pitch.from(row), key -> ids.size());
		}
		return ids.size() <= 256 && savings > 3 * ids.size() ? ids : Map.of();
	}

	private static int index(List<InstrumentIR> profiles, InstrumentIR instrument) {
		int index = profiles.indexOf(instrument);
		if (index >= 0) return index;
		profiles.add(instrument);
		return profiles.size() - 1;
	}

	void appendData(StringBuilder out) {
		if (!pitches.isEmpty()) {
			out.append("bank_pitch_lo:\n");
			EventDictionary.appendBytes(out, pitches.keySet().stream().map(Pitch::low).toList());
			out.append("bank_pitch_hi:\n");
			EventDictionary.appendBytes(out, pitches.keySet().stream().map(Pitch::high).toList());
			out.append("bank_pitch_note:\n");
			EventDictionary.appendBytes(out, pitches.keySet().stream().map(Pitch::note).toList());
		}
		for (int v = 1; v <= 3; v++) {
			var channel = channel(v);
			if (channel.dictionary().rows().isEmpty()) continue;
			String prefix = "v" + v + "_";
			channel.dictionary().appendColumns(out, pitches);
			var streams = channel.dictionary().streams();
			for (int i = 0; i < streams.size(); i++) {
				out.append(prefix + "tune" + i + ":\n");
				EventDictionary.appendBytes(out, streams.get(i));
			}
			out.append(prefix + "initial: .byte " + String.join(",", channel.initial().stream().map(Object::toString).toList()) + "\n");
			for (boolean end : List.of(false, true)) {
				if (end && !channel.loops().contains(true)) continue;
				for (String part : List.of("lo", "hi")) {
					out.append(prefix + (end ? "end_" : "start_") + part + ": .byte ");
					for (int i = 0; i < streams.size(); i++) {
						if (i != 0) out.append(",");
						if (end && !channel.loops().get(i)) {
							out.append("0"); // No valid stream can end at address zero.
						} else {
							out.append(part.equals("lo") ? "<(" : ">(").append(prefix + "tune" + i);
							if (end) out.append("+").append(streams.get(i).size() - 1);
							out.append(")");
						}
					}
					out.append("\n");
				}
			}
		}
	}

	void appendEntries(StringBuilder out) {
		for (int v = 1; v <= 3; v++) {
			if (channel(v).dictionary().rows().isEmpty()) continue;
			if (channel(v).loops().contains(true)) out.append("""
					v%1$d_check_loop:
					  lda v%1$d_cnt
					  ora v%1$d_cnt+1
					  bne v%1$d_continue
					  ldx sidscore_selected_tune
					  lda v%1$d_ptr
					  cmp v%1$d_end_lo-1,x
					  bne v%1$d_continue
					  lda v%1$d_ptr+1
					  cmp v%1$d_end_hi-1,x
					  beq v%1$d_start
					v%1$d_continue:
					  rts
					""".formatted(v));
			out.append("""
					v%1$d_start:
					  ldx sidscore_selected_tune
					  lda v%1$d_start_lo-1,x
					  sta v%1$d_ptr
					  lda v%1$d_start_hi-1,x
					  sta v%1$d_ptr+1
					  lda v%1$d_initial-1,x
					  tax
					  jmp v%1$d_init_instrument
					""".formatted(v));
		}
	}
}
