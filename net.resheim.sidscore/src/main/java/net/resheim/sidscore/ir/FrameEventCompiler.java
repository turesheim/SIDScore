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
package net.resheim.sidscore.ir;

import java.util.ArrayList;
import java.util.List;

/**
 * Compiles TimedScore voice events into the same frame-based event stream
 * used by the exported ASM player. This keeps realtime playback and exports
 * aligned.
 */
public final class FrameEventCompiler {
	public static final record FrameEvent(int frames, int freq, int ctrl, int baseNote,
			SIDScoreIR.InstrumentIR instrument) {
		public FrameEvent(int frames, int freq, int ctrl, int baseNote) {
			this(frames, freq, ctrl, baseNote, null);
		}
	}

	private static final double SID_CLOCK_NTSC = 1022727.0;
	private static final double SID_CLOCK_PAL = 985248.0;
	private static final double NOISE_HZ = 1000.0;
	private static final double RASTER_RATE_PAL = 50.124542;
	private static final double RASTER_RATE_NTSC = 60.098814;
	private static final int RETRIG_GAP_FRAMES = 1;

	private FrameEventCompiler() {
	}

	static SIDScoreIR.FrameLoop resolveLoop(SIDScoreIR.TimedScore score, SIDScoreIR.LoopIR loop,
			SIDScoreIR.TimeSigIR meter) {
		int ticks = score.voices().values().stream().mapToInt(voice ->
				voice.events().stream().mapToInt(SIDScoreIR.TimedEvent::durationTicks).sum()).max().orElse(0);
		long bar = (long) meter.numerator() * score.ticksPerWhole();
		if (ticks <= 0 || meter.denominator() <= 0 || bar <= 0 || bar % meter.denominator() != 0)
			throw new IllegalArgumentException("LOOP requires music and a valid meter");
		long barTicks = bar / meter.denominator();
		if (loop.firstBar() - 1 > ticks / barTicks || loop.lastBar() > ticks / barTicks)
			throw new IllegalArgumentException("LOOP outside music");
		int start = (int) ((loop.firstBar() - 1) * barTicks);
		int end = loop.lastBar() == 0 ? ticks : (int) (loop.lastBar() * barTicks);
		double rate = score.system() == SIDScoreIR.VideoSystem.PAL ? RASTER_RATE_PAL : RASTER_RATE_NTSC;
		int first = Math.toIntExact(Math.round(score.durationSeconds(0, start) * rate));
		int limit = Math.toIntExact(Math.round(score.durationSeconds(0, end) * rate));
		if (start >= end) throw new IllegalArgumentException("LOOP starts after the last note");
		if (end == ticks) {
			// GATEMIN and minimum frame durations can push the final note past its nominal time.
			for (var voice : score.voices().values()) {
				var events = compileVoice(voice, score);
				int length = events.stream().filter(event -> event.instrument() != null)
						.mapToInt(FrameEvent::frames).sum();
				limit = Math.max(limit, length);
			}
		}
		return new SIDScoreIR.FrameLoop(first, limit, loop.passes());
	}

	/** Split sustained events at shared boundaries and pad shorter voices with silence. */
	private static List<FrameEvent> splitLoop(List<FrameEvent> events, SIDScoreIR.FrameLoop loop) {
		List<FrameEvent> result = new ArrayList<>();
		int frame = 0;
		for (FrameEvent event : events) {
			if (event.frames() == 0) break;
			int end = frame + event.frames();
			while (frame < end) {
				int next = end;
				if (frame < loop.start()) next = Math.min(next, loop.start());
				else if (frame < loop.end()) next = Math.min(next, loop.end());
				result.add(new FrameEvent(next - frame, event.freq(), event.ctrl(), event.baseNote(), event.instrument()));
				frame = next;
			}
		}
		while (frame < loop.end()) {
			int boundary = frame < loop.start() ? loop.start() : loop.end();
			int length = Math.min(65535, boundary - frame);
			result.add(new FrameEvent(length, 0, 0, 0));
			frame += length;
		}
		result.add(new FrameEvent(0, 0, 0, 0));
		return result;
	}

	public static int eventIndex(List<FrameEvent> events, int frame) {
		int index = 0;
		while (frame > 0 && index < events.size()) frame -= events.get(index++).frames();
		if (frame != 0) throw new IllegalArgumentException("Missing LOOP boundary");
		return index;
	}

	public static List<FrameEvent> compileVoice(SIDScoreIR.TimedVoice voice, SIDScoreIR.TimedScore score) {
		List<FrameEvent> out = new ArrayList<>();
		if (voice == null || voice.instrument() == null) {
			out.add(new FrameEvent(0, 0, 0, 0));
			return out;
		}

		SIDScoreIR.InstrumentIR instr = voice.instrument();

		double frameRate = score.system() == SIDScoreIR.VideoSystem.PAL ? RASTER_RATE_PAL : RASTER_RATE_NTSC;
		double rem = 0.0;
		int tick = 0;
		boolean lastGateOn = false;

		for (SIDScoreIR.TimedEvent ev : voice.events()) {
			SIDScoreIR.InstrumentIR selected = ev.instrument().orElse(voice.instrument());
			boolean changed = !selected.equals(instr);
			instr = selected;
			int ctrlBase = waveMaskToCtrl(instr.waveMask()) | (instr.sync() ? 0x02 : 0x00)
					| (instr.ring() ? 0x04 : 0x00);
			double framesExact = score.durationSeconds(tick, ev.durationTicks()) * frameRate + rem;
			tick += ev.durationTicks();
			int frames = (int) Math.max(1, Math.round(framesExact));
			rem = framesExact - frames;

			if ((ev.type() == SIDScoreIR.TimedType.NOTE || ev.type() == SIDScoreIR.TimedType.NOISE)
					&& instr.gateMin() > 0) {
				frames = Math.max(frames, instr.gateMin());
			}

			int freq = 0;
			int ctrl = ctrlBase;
			int baseNote = 0;
			boolean noise = ev.type() == SIDScoreIR.TimedType.NOISE;
			boolean sounding = noise || ev.type() == SIDScoreIR.TimedType.NOTE;
			if (sounding) {
				if (noise) {
					freq = freqRegFromHz(NOISE_HZ, score.system());
					baseNote = 0x80;
					ctrl = 0x80 | (ctrlBase & 0x06);
				} else {
					int midi = ev.pitchMidi().orElseThrow();
					freq = freqRegFromMidi(midi, score.system());
					baseNote = clampMidi(midi);
				}
				var gate = ev.gateMode().orElse(SIDScoreIR.GateMode.RETRIG);
				if (lastGateOn && (changed || gate == SIDScoreIR.GateMode.RETRIG)) {
					// Release before the beat so consecutive notes attack on the
					// same frame as notes following a rest on another voice.
					FrameEvent previous = out.getLast();
					int held = previous.frames() - RETRIG_GAP_FRAMES;
					if (held >= Math.max(1, previous.instrument().gateMin())) {
						out.set(out.size() - 1, new FrameEvent(held, previous.freq(), previous.ctrl(),
								previous.baseNote(), previous.instrument()));
						out.add(new FrameEvent(RETRIG_GAP_FRAMES, freq, ctrlBase, baseNote, instr));
					} else if (frames - RETRIG_GAP_FRAMES >= Math.max(1, instr.gateMin())) {
						out.add(new FrameEvent(RETRIG_GAP_FRAMES, freq, ctrlBase, baseNote, instr));
						frames -= RETRIG_GAP_FRAMES;
					}
				}
				ctrl |= 1;
			}
			lastGateOn = sounding;

			while (frames > 0) {
				int chunk = Math.min(frames, 0xFFFF);
				out.add(new FrameEvent(chunk, freq, ctrl, baseNote, instr));
				frames -= chunk;
			}
		}

		if (lastGateOn) {
			out.add(new FrameEvent(RETRIG_GAP_FRAMES, 0, 0, 0));
		}
		out.add(new FrameEvent(0, 0, 0, 0));
		return score.loop().map(loop -> splitLoop(out, loop)).orElse(out);
	}

	public static List<Integer> toBytes(List<FrameEvent> events) {
		List<Integer> out = new ArrayList<>();
		for (FrameEvent ev : events) {
			out.add(ev.frames() & 0xff);
			out.add((ev.frames() >> 8) & 0xff);
			out.add(ev.freq() & 0xff);
			out.add((ev.freq() >> 8) & 0xff);
			out.add(ev.ctrl() & 0xff);
			out.add(ev.baseNote() & 0xff);
		}
		return out;
	}

	private static int clampMidi(int midi) {
		if (midi < 0)
			return 0;
		if (midi > 127)
			return 127;
		return midi;
	}

	private static int freqRegFromMidi(int midi, SIDScoreIR.VideoSystem system) {
		double hz = 440.0 * Math.pow(2.0, (midi - 69) / 12.0);
		return freqRegFromHz(hz, system);
	}

	private static int freqRegFromHz(double hz, SIDScoreIR.VideoSystem system) {
		double fclk = system == SIDScoreIR.VideoSystem.PAL ? SID_CLOCK_PAL : SID_CLOCK_NTSC;
		int reg = (int) Math.round(hz * 16777216.0 / fclk);
		if (reg < 1)
			reg = 1;
		if (reg > 0xFFFF)
			reg = 0xFFFF;
		return reg;
	}

	private static int waveMaskToCtrl(int waveMask) {
		int ctrl = 0;
		if ((waveMask & SIDScoreIR.Wave.TRI.mask) != 0)
			ctrl |= 0x10;
		if ((waveMask & SIDScoreIR.Wave.SAW.mask) != 0)
			ctrl |= 0x20;
		if ((waveMask & SIDScoreIR.Wave.PULSE.mask) != 0)
			ctrl |= 0x40;
		if ((waveMask & SIDScoreIR.Wave.NOISE.mask) != 0)
			ctrl |= 0x80;
		return ctrl;
	}

}
