"""Compare music register state with the SRAP reference captured by PlaybackFidelityTest."""
from collections import Counter
from pathlib import Path
import sys

from module_runtime_probe import TracedMemory
from pattern_runtime_probe import machine, call, word


class GateClock(TracedMemory):
    def __setitem__(self, address, value):
        if address in (0xd404, 0xd40b, 0xd412):
            self.times.append(self.cpu.cpucycles)
        super().__setitem__(address, value)


def compare(directory):
    cpu = machine((directory / 'test.prg').read_bytes())
    clock = GateClock()
    clock.cpu, clock.times = cpu, []
    clock[:] = cpu.mem
    cpu.mem = clock
    reference = (directory / 'srap.bin').read_bytes()
    call(cpu, 0x081d)
    host = (directory / 'music.prg').read_bytes()
    music = machine(host)
    call(music, word(host, 2), 1)
    mismatches = Counter()
    assert reference and len(reference) % 26 == 0
    for frame in range(len(reference) // 26):
        before = cpu.mem[0xd400:0xd415]
        clock.times.clear()
        writes = call(cpu, 0x081a)
        a, b, c = clock.times[-3:]
        assert b - a == c - b == 8, (frame, clock.times)
        assert call(music, word(host, 4)) == writes, ('music-only module', frame)
        assert cpu.mem[0xd400:0xd419] == music.mem[0xd400:0xd419], frame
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


def live_effects(directory):
    host = (directory / 'host.prg').read_bytes()
    reference = (directory / 'effects.bin').read_bytes()
    init, play = word(host, 2), word(host, 4)
    baseline, mixed = machine(host), machine(host)
    for cpu in (baseline, mixed):
        call(cpu, init, reference[0])  # Both fixtures reserve voice 3 for effects.
        call(cpu, play)
    pos = 2
    for index in range(reference[1]):
        call(mixed, word(host, 6 + index * 2))
        length = reference[pos]
        pos += 1
        assert length > 0
        for frame in range(length + 1):
            clean = call(baseline, play)
            writes = call(mixed, play)
            def music(trace):
                return [(a, v) for a, v in trace if not 0xd40e <= a <= 0xd414]
            assert music(clean) == music(writes), (index, frame, 'music interrupted')
            if frame == length:
                assert baseline.mem[0xd400:0xd419] == mixed.mem[0xd400:0xd419], (index, 'release')
                continue
            expected = bytearray(reference[pos:pos + 7])
            pos += 7
            controls = [0] if frame == 0 else []
            if expected[4] & 8:
                # SRAP resets once, then renders the same frame with TEST clear.
                controls.append(expected[4])
                expected[4] &= ~8
            controls.append(expected[4])
            actual = mixed.mem[0xd40e:0xd415]
            assert expected == actual, (index, frame, expected.hex(), actual.hex())
            assert [v for a, v in writes if a == 0xd412] == controls, (index, frame, 'gate')
    assert pos == len(reference)


if __name__ == '__main__':
    root = Path(sys.argv[1])
    if (root / 'effects.bin').exists():
        live_effects(root)
    else:
        compare(root)
