"""Compare ordered SID writes frame by frame using actual assembled players."""
from pathlib import Path
import math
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
        cpu = machine(data)
        # A switch before a gate-on reset used to dereference a null vibrato
        # pointer. Make that change the pitch if it ever happens again.
        if stem == 'packed':
            cpu.mem[2:4] = bytes([7, 1])
        players.append((cpu, init, play, data))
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


def vibrato(directory, system):
    data = (directory / 'vibrato.prg').read_bytes()
    cpu = machine(data)
    call(cpu, 0x0810)
    clock = 985248 if system == 'PAL' else 1022727

    def expected(midi):
        hz = 440 * 2 ** ((max(0, min(127, midi)) - 69) / 12)
        return min(65535, round(hz * 16777216 / clock))

    for frame in range(96):
        call(cpu, 0x081a)
        for voice, note in enumerate((36, 84, (60, 72, 48)[frame // 8 % 3])):
            tick = max(0, frame + 1 - (4 if voice == 1 else 0))
            depth = min(64, tick * 16)
            bend = math.sin(tick * math.pi / 8) * 2 * depth / 255
            freq = word(cpu.mem, 0xd400 + voice * 7)
            assert abs(freq - expected(note + bend)) <= 1, (system, frame, voice, freq, expected(note + bend))

    # Exercise the assembled scaler at the MIDI floor and beyond SID saturation.
    for note in range(128):
        for bend in (-2, -0.125, 0, 0.125, 2):
            ratio = round((2 ** (bend / 12) - 1) * 65536) & 65535
            cpu.mem[0xfb:0xfd] = ratio.to_bytes(2, 'little')
            cpu.init(word(data, len(data) - 2), ratio >> 8, 0, note * 2)
            for _ in range(512):
                if not cpu.step():
                    break
            else:
                raise AssertionError('vibrato scaler stalled')
            freq = cpu.a | cpu.x << 8
            assert abs(freq - expected(note + bend)) <= 2, (note, bend, freq, expected(note + bend))


def sweep(directory):
    cpu = machine((directory / 'sweep.prg').read_bytes())
    call(cpu, 0x0810)
    for expected in [(16, 256), (4, 276), (4, 288), (4, 288)]:
        call(cpu, 0x081a)
        widths = word(cpu.mem, 0xd402), word(cpu.mem, 0xd409)
        assert widths == expected, (widths, expected)


def tables(directory):
    data = (directory / 'tables.prg').read_bytes()
    cpu = machine(data)
    start = int(data[8:data.index(0, 8)])
    assert start == 0x0810 and word(cpu.mem, start + 1) == 0x081d
    call(cpu, start)
    snapshots = []
    for _ in range(6):
        call(cpu, 0x081a)
        sid = cpu.mem[0xd400:0xd419]
        assert sid[23] == 0x21, sid[23]  # resonance 2, route voice 1
        snapshots.append((word(sid, 0), sid[4] & 0xf1, word(sid, 2), sid[21] | sid[22] << 3))
    freq, control, width, cutoff = zip(*snapshots)
    assert control == (0x21, 0x10, 0x10, 0x41, 0x41, 0x41), snapshots
    assert width == cutoff == (256, 512, 512, 768, 768, 768), snapshots
    assert freq[:3] == freq[3:] and freq[0] < freq[2] < freq[1], snapshots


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


def resident(directory):
    host = (directory / 'host.prg').read_bytes()
    module = machine(host)
    sid = (directory / 'all.sid').read_bytes()
    assert sid[:4] == b'PSID' and sid[14:18] == bytes([0, 10, 0, 10])
    assert sid[119] & 0x3c == 0x24  # PAL, 8580
    init, play = (int.from_bytes(sid[i:i+2], 'big') for i in (10, 12))
    psid = machine(sid[int.from_bytes(sid[6:8], 'big'):])
    prg = (directory / 'all.prg').read_bytes()
    assert len(prg) - 2 < 8192 and len(sid) - int.from_bytes(sid[6:8], 'big') - 2 < 8192
    selector = machine(prg)
    selector.mem[0x314:0x316] = bytes([0x31, 0xea])
    selector.mem[0xffe4] = selector.mem[0xea31] = 0x60  # GETIN, chained IRQ

    def key(pc, value):
        selector.init(pc, 0, 0, 0)
        selector.mem.writes.clear()
        for _ in range(50000):
            if selector.pc == 0xffe4:
                if value is None:
                    return selector.mem.writes
                selector.a = ord(value)
                selector.flags &= ~2
                value = None
            assert selector.step()
        raise AssertionError('selector did not return to GETIN')

    # Exercise all selector rows, including the stream crossing 256 bytes.
    for invalid in ('0', ':', '@', 'B'):
        assert not key(0x0810, invalid)
        for i, code in enumerate(b'123456789\x01'):
            offset = (6 + i) * 40 + 1
            assert selector.mem[0x400 + offset] == code
            assert selector.mem[0xd800 + offset] == (7 if i == 0 else 15)
    # Restart at the GETIN call after simulating each IRQ from a fresh stack.
    wait = 0x0813
    for index in [*range(10), 4, 0]:
        expected = call(module, word(host, 2), index + 1)
        assert expected == call(psid, init, index), index
        assert expected == key(wait, '123456789A'[index]), index
        assert not key(wait, 'B')
        irq = word(selector.mem, 0x314)
        assert irq != 0xea31
        audible = False
        for frame in range(1620 if index == 0 else 100):
            expected = call(module, word(host, 4))
            assert expected == call(psid, play), (index, frame)
            # Ricochet PAL budget for the PSID play callback, excluding host IRQ.
            assert psid.cpucycles * 5 < 312 * 63, (index, frame, psid.cpucycles)
            selector.mem[0xd019] = 1
            assert expected == call(selector, irq), (index, frame)
            audible |= any(selector.mem[a] & 1 for a in (0xd404, 0xd40b, 0xd412))
        assert audible, index


def bank(directory):
    players = []
    for name in ('separate', 'bank'):
        data = (directory / (name + '.prg')).read_bytes()
        players.append((machine(data), [word(data, i) for i in (2, 4, 6)]))
    # Keep both machines alive through tune changes, effects and a restart.
    for tune in [*range(1, 11), 1]:
        for frame in range({1: 1650, 2: 200, 3: 500, 4: 812, 10: 1570}.get(tune, 60)):
            traces = []
            for cpu, (init, play, launch) in players:
                writes = call(cpu, init, tune) if frame == 0 else []
                if frame in (173, 559, 1420):
                    writes.extend(call(cpu, launch))
                writes.extend(call(cpu, play))
                traces.append(writes)
            assert traces[0] == traces[1], (tune, frame, traces)


if __name__ == '__main__':
    directory = Path(sys.argv[1])
    if sys.argv[2] == 'resident':
        resident(directory)
    elif sys.argv[2] == 'bank':
        bank(directory)
    elif sys.argv[2] == 'tables':
        tables(directory)
    elif sys.argv[2] == 'vibrato':
        vibrato(directory, sys.argv[3])
    elif sys.argv[2] == 'sweep':
        sweep(directory)
    elif sys.argv[2] == 'selector':
        selector(directory)
    else:
        for suffix in sys.argv[3:]:
            compare(directory, suffix, int(sys.argv[2]))
