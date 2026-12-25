"""Compare ordered SID writes frame by frame using actual assembled players."""
from pathlib import Path
import sys

from module_runtime_probe import TracedMemory
from siddump import CPU


def word(data, pos):
    return int.from_bytes(data[pos:pos+2], 'little')


def machine(data):
    cpu = CPU()
    cpu.mem = TracedMemory()
    load = word(data, 0)
    cpu.mem[load:load+len(data)-2] = data[2:]
    cpu.mem[1] = 0x37
    return cpu


def call(cpu, addr, tune=0):
    cpu.init(addr, tune, 0, 0)
    cpu.mem.writes.clear()
    for _ in range(100000):
        if not cpu.step():
            return cpu.mem.writes
    raise AssertionError(f'no return at {cpu.pc:04x}')


def compare(directory, suffix, frames):
    players = []
    for stem in ('inline', 'packed'):
        data = (directory / (stem + suffix)).read_bytes()
        if suffix == '.sid':
            assert data[:4] == b'PSID'
            init = int.from_bytes(data[10:12], 'big')
            play = int.from_bytes(data[12:14], 'big')
            data = data[int.from_bytes(data[6:8], 'big'):]
        elif suffix == '.module':
            init, play = word(data, 2), word(data, 4)
        else:
            init, play = 0x1000, 0x1400
        players.append((machine(data), init, play, data))
    sizes = [len(data)-2 for _, _, _, data in players]
    assert sizes[1] <= sizes[0], sizes
    peaks = [0, 0]
    for frame in range(frames):
        traces = []
        for index, (cpu, init, play, data) in enumerate(players):
            trace = []
            if frame in (0, 173, 339):
                trace.extend(call(cpu, init, 2 if frame == 173 else 1))
            if suffix == '.module' and frame in (81, 201, 421):
                trace.extend(call(cpu, word(data, 6)))
            trace.extend(call(cpu, play))
            peaks[index] = max(peaks[index], cpu.cpucycles)
            traces.append(trace)
        assert traces[0] == traces[1], (suffix, frame, traces)
    print(suffix, 'bytes', sizes, 'peak cycles', peaks)


def selector(directory):
    data = (directory / 'selector.prg').read_bytes()
    assert len(data)-2 + word(data, 0) <= 0xa000
    cpu = machine(data)
    cpu.init(int(data[8:data.index(0, 8)]), 0, 0, 0)
    cpu.mem[0xffe4] = 0x60  # KERNAL GETIN
    tunes = sorted(directory.glob('tune-*.prg'))
    for index in [*range(len(tunes)), 0]:
        for _ in range(2000000):
            if cpu.pc == 0xffe4:
                cpu.a = ord('123456789ABCDEFGHIJKLMNOPQRSTUVWXYZ'[index])
                cpu.flags &= ~2
            if cpu.pc == 0x1000:
                expected = tunes[index].read_bytes()
                raw = expected[2 + 0x1000 - word(expected, 0):]
                assert cpu.mem[1] == 0x37
                assert cpu.mem[0x1000:0x1000+len(raw)] == raw, index
                cpu.step()
                break
            assert cpu.step()
        else:
            raise AssertionError(f'selector stalled at {cpu.pc:04x}')


if __name__ == '__main__':
    directory = Path(sys.argv[1])
    if sys.argv[2] == 'selector':
        selector(directory)
    else:
        for suffix in sys.argv[3:]:
            compare(directory, suffix, int(sys.argv[2]))
