"""Compare music register state with the SRAP reference captured by PlaybackFidelityTest."""
from collections import Counter
from pathlib import Path
import sys

from pattern_runtime_probe import machine, call, word


def compare(directory):
    cpu = machine((directory / 'test.prg').read_bytes())
    reference = (directory / 'srap.bin').read_bytes()
    call(cpu, 0x0810)
    mismatches = Counter()
    assert reference and len(reference) % 26 == 0
    for frame in range(len(reference) // 26):
        before = cpu.mem[0xd400:0xd415]
        writes = call(cpu, 0x081a)
        # No voice decoding between the three final control writes.
        assert [addr for addr, _ in writes[-3:]] == [0xd404, 0xd40b, 0xd412], frame
        for addr, value in writes:
            reg = addr - 0xd400
            if 0 <= reg < 21:
                if reg % 7 in (5, 6) and before[reg] != value:
                    assert not before[reg - reg % 7 + 4] & 1, (frame, addr, value)
                before[reg] = value
        row = reference[frame * 26:(frame + 1) * 26]
        sid = cpu.mem[0xd400:0xd419]
        for reg in (4, 11, 18):
            attacks = [value for addr, value in writes if addr == 0xd400 + reg and value & 1]
            assert not attacks or attacks == [row[reg]], (frame, reg, attacks, row[reg])
        for i in range(25):
            # In a rest SRAP retains a nominal oscillator frequency and pulse
            # width while the player stops the oscillator. Still check gate,
            # waveform, envelope registers, filter and all pitched retrigger gaps.
            if i < 21 and i % 7 < 4 and not row[25] & (1 << (i // 7)):
                assert not word(sid, i - i % 7), (frame, i, sid.hex())
                continue
            if i < 21 and i % 7 == 1:
                continue
            if i < 21 and i % 7 == 0:
                if abs(word(sid, i) - word(row, i)) <= 2:
                    continue
            elif row[i] == sid[i]:
                continue
            mismatches[i] += 1
            if mismatches[i] <= 3:
                print(f'frame {frame} register {0xd400+i:04x} SRAP {row.hex()} C64 {sid.hex()}')
    assert not mismatches, mismatches


if __name__ == '__main__':
    compare(Path(sys.argv[1]))
