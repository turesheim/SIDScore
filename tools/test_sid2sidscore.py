import math
import unittest

import sid2sidscore as sid2


def make_row(frame: int, freq: int | None, note: str | None = "C4") -> sid2.DumpRow:
    return sid2.DumpRow(
        frame=frame,
        voices=[
            sid2.VoiceState(freq=freq, note=note, wave=0x41, adsr=(0, 4, 10, 4), pulse=0x0800),
            sid2.VoiceState(),
            sid2.VoiceState(),
        ],
        filter=sid2.FilterState(),
    )


class Sid2SidScoreVibratoTest(unittest.TestCase):
    def test_zero_frequency_with_gate_is_rest(self) -> None:
        rows = [make_row(0, 0, "C-0")]

        self.assertEqual(["R8"], sid2.notation_for_voice(rows, 1, 1))

    def test_missing_note_with_gate_is_rest(self) -> None:
        rows = [make_row(0, sid2.freq_reg_from_midi(60, "PAL"), None)]

        self.assertEqual(["R8"], sid2.notation_for_voice(rows, 1, 1))

    def test_missing_frequency_is_rest(self) -> None:
        self.assertEqual(["R8"], sid2.notation_for_voice([make_row(0, None)], 1, 1))

    def test_lowest_note_with_positive_frequency_is_preserved(self) -> None:
        rows = [make_row(0, sid2.freq_reg_from_midi(12, "PAL"), "C-0")]
        self.assertEqual(["O0 C8"], sid2.notation_for_voice(rows, 1, 1))

    def test_detects_stable_pitch_vibrato(self) -> None:
        delay = 4
        rate = 16
        amp = 64
        phase = 0
        rows: list[sid2.DumpRow] = []

        for frame in range(96):
            if frame < delay:
                offset = 0.0
            else:
                phase = (phase + rate) & 0xFF
                offset = math.sin((phase / 256.0) * math.pi * 2.0)
                offset *= (amp / 255.0) * sid2.VIBRATO_MAX_SEMITONES
            rows.append(make_row(frame, sid2.freq_reg_from_midi(60 + offset, "PAL")))

        vibrato = sid2.detect_voice_vibrato(rows, 1, len(rows), "PAL")

        self.assertIsNotNone(vibrato)
        assert vibrato is not None
        self.assertEqual(delay, vibrato.delay)
        self.assertEqual(rate, vibrato.rate)
        self.assertGreaterEqual(vibrato.amp, amp - 4)
        self.assertLessEqual(vibrato.amp, amp + 4)
        self.assertEqual(0, vibrato.inc)

    def test_rejects_monotonic_pitch_slide(self) -> None:
        rows = [
            make_row(frame, sid2.freq_reg_from_midi(60 + frame / 95.0, "PAL"))
            for frame in range(96)
        ]

        self.assertIsNone(sid2.detect_voice_vibrato(rows, 1, len(rows), "PAL"))

    def test_instrument_line_emits_vibrato_parameter(self) -> None:
        line = sid2.instrument_line(
            1,
            1,
            sid2.VoiceState(wave=0x40, adsr=(1, 2, 3, 4), pulse=0x0800),
            sid2.VibratoSetting(delay=3, rate=12, amp=40, inc=0),
        )

        self.assertIn("VIBRATO=3,12,40,0", line)


class PatternNotationTest(unittest.TestCase):
    def test_shares_exact_bars_within_a_tune_and_keeps_the_tail(self):
        bar = ["O4 C8", "R8"] * 4
        voices = {1: bar * 2 + ["O5 C8"], 2: bar}
        patterns, parts = sid2.pattern_notation(voices)
        self.assertEqual({"bar1": tuple(bar)}, patterns)
        self.assertEqual({1: ["(@bar1)x2", "O5 C8"], 2: ["@bar1"]}, parts)
        self.assertEqual((patterns, parts), sid2.pattern_notation(voices))
        self.assertEqual(({}, {1: bar}), sid2.pattern_notation({1: bar}))

    def test_adjacent_bars_and_silence_only_need_repeats(self):
        bar = ["O3 D8", "R8"] * 4
        patterns, parts = sid2.pattern_notation({1: bar * 3, 2: ["R8"] * 17, 3: []})
        self.assertFalse(patterns)
        self.assertEqual(["(" + " ".join(bar) + ")x3"], parts[1])
        self.assertEqual(["(R8)x16", "R8"], parts[2])
        self.assertEqual([], parts[3])


if __name__ == "__main__":
    unittest.main()
