"""Exercise cycle accounting and before/after checks on a minimal SID writer."""
import contextlib
import io
from pathlib import Path
import tempfile
import unittest

from player_profile import profile


class PlayerProfileTest(unittest.TestCase):
    def setUp(self):
        directory = tempfile.TemporaryDirectory()
        self.addCleanup(directory.cleanup)
        self.root = Path(directory.name)
        self.log = io.StringIO()
        self.enterContext(contextlib.redirect_stdout(self.log))

    def image(self, name, control, clock=1):
        header = bytearray(124)
        header[:4] = b'PSID'
        header[5:16] = bytes.fromhex('02 00 7c 00 00 10 00 10 01 00 01')
        header[119] = clock << 2
        path = self.root / name
        # Init RTS. Play LDA, STA, LDA, STA, RTS. Both versions end gate-off.
        path.write_bytes(header + bytes([0, 16, 0x60, 0xa9, control, 0x8d, 4, 0xd4,
                                         0xa9, 0x20, 0x8d, 4, 0xd4, 0x60]))
        return path

    def test_intermediate_gate_write(self):
        before = self.image('before.sid', 0x21)
        after = self.image('after.sid', 0x41)
        with self.assertRaisesRegex(ValueError, r'tune 1, play frame 1, write 0.*d404'):
            profile(after, 2, reference=before)

    def test_reference_reports_ram_and_play_cost_changes(self):
        before = self.image('before.sid', 0x21)
        after = self.image('after.sid', 0x21)
        # One extra NOP before play returns. SID writes must stay identical.
        after.write_bytes(before.read_bytes()[:-1] + bytes([0xea, 0x60]))
        profile(after, 2, reference=before)
        self.assertIn('Image RAM: 13 bytes (+1 vs reference)', self.log.getvalue())
        self.assertIn('median +2, peak +2 cycles', self.log.getvalue())

    def test_play_budget_excludes_init(self):
        for clock, cycles in [(1, 19656), (2, 17095)]:
            sid = self.image('test.sid', 0x21, clock)
            profile(sid, 2, reference=sid)
            self.assertIn(f'{cycles} cycles/frame', self.log.getvalue())
            self.assertIn('peak 18 cycles', self.log.getvalue())
            with self.assertRaisesRegex(ValueError, 'observed peak exceeded'):
                profile(sid, 2, limit=0.01)
