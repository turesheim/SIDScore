"""Build and execute the synthetic PAL game host against SRAP."""
import argparse
import os
from pathlib import Path
import shutil
from statistics import median
import subprocess
import sys
import tempfile

HERE = Path(__file__).resolve().parent
ROOT = HERE.parents[1]
MODULE = ROOT / 'net.resheim.sidscore'
sys.path.insert(0, str(ROOT / 'tools'))
from pattern_runtime_probe import call, machine, word
from module_runtime_probe import TracedMemory


class Memory(TracedMemory):
    def __init__(self):
        super().__init__()
        self.depth = 0
        self.zp = set()
        self.last_write = {}

    def __setitem__(self, addr, value):
        if isinstance(addr, int):
            if addr < 256:
                self.zp.add(addr)
            elif addr < 512:
                self.depth = max(self.depth, 512 - addr)
            elif 0xd400 <= addr <= 0xd414:
                self.last_write[addr] = self.cpu.cpucycles
        super().__setitem__(addr, value)


def run_trace(host, path):
    trace = path.read_bytes()
    tune = trace[0]
    baseline, mixed = machine(host), machine(host)
    memory = Memory()
    memory[:] = mixed.mem
    memory.cpu = mixed
    mixed.mem = memory
    vectors = 2 + 0x1000 - word(host, 0)
    init, tick, play, owners = (word(host, vectors + i) for i in (0, 2, 4, 6))
    for cpu in (baseline, mixed):
        cpu.mem[0xfb:0xfd] = b'\x55\xaa'
        call(cpu, init, tune)
    memory.depth = 0  # Exclude initialization from the stack measurement.
    costs = []
    gate_times = []
    for frame, offset in enumerate(range(1, len(trace), 26)):
        mask = int.from_bytes(trace[offset:offset+2], 'big')
        call(baseline, play)
        mixed.init(tick, mask & 255, mask >> 8, 0)
        memory.writes.clear()
        memory.last_write.clear()
        for _ in range(20000):
            if not mixed.step():
                break
        else:
            raise AssertionError('tick failed to return')
        costs.append(mixed.cpucycles)
        where = (path.stem, frame, hex(mask))
        assert mixed.sp == 255 and memory[0xfb:0xfd] == b'\x55\xaa', where
        assert memory.zp <= {0xfb, 0xfc}, (where, memory.zp)
        expected = baseline.mem[0xd400:0xd419]
        for voice in range(3):
            pos = offset + 2 + voice * 8
            key = trace[pos]
            owner = memory[owners + voice + 1]
            assert owner == key, (where, voice+1, 'owner', owner, key)
            if key:
                expected[voice*7:voice*7+7] = trace[pos+1:pos+8]
                ctrl = 0xd404 + voice * 7
                start = mask & (1 << (key - 1))
                writes = [(a - ctrl + 4, v) for a, v in memory.writes if ctrl-4 <= a <= ctrl+2]
                assert [a for a, _ in writes] == ([4] if start else []) + [0, 1, 2, 3, 5, 6, 4], (where, key, writes)
                assert [v for a, v in writes if a == 4] == ([0] if start else []) + [expected[ctrl-0xd400]], (where, 'gate')
        if not any(memory[owners+1:owners+4]):
            # With no effects, all music pitches and controls must land in a
            # single three-line PAL window, even on a pattern or loop restart.
            times = memory.last_write
            gates = [times[a] for a in (0xd404, 0xd40b, 0xd412)]
            if mask == 0 and path.stem in ('baseline', 'loop1', 'prepare1'):
                gate_times.append(gates[0])
            assert max(gates) - min(gates) <= 32, (where, gates)
            for base in (0xd400, 0xd407, 0xd40e):
                assert 0 < times[base+4] - times[base] <= 3 * 63, (where, times)
        actual = memory[0xd400:0xd419]
        assert actual == expected, (where, 'expected', expected.hex(), 'got', actual.hex())
    assert not any(memory[owners+1:owners+4]), (path.stem, 'effect did not release')
    if gate_times:
        # Same host dispatch, no active effects. Decoding a pattern or changing
        # instruments must not postpone the attack by a raster line.
        jitter = max(gate_times) - min(gate_times)
        print(f'{path.stem} gate spread: {jitter} cycles')
        assert jitter < 63, (path.stem, jitter)
    peak = max(costs)
    print(f'{path.stem:12} {len(costs):5} {min(costs):5} {median(costs):6g} {peak:5} '
          f'{peak/63:6.1f} {100*peak/19656:6.2f}% {costs.index(peak):5} {memory.depth:5}')
    assert peak < 19656, (path.stem, 'exceeded one PAL frame', peak)


def execute(*args):
    result = subprocess.run(args, cwd=ROOT, stdout=subprocess.PIPE, stderr=subprocess.STDOUT, text=True)
    if result.returncode:
        raise RuntimeError(result.stdout)
    return result.stdout


def assemble(source, output):
    execute('java', '-jar', MODULE / 'lib/KickAss.jar', source, '-o', output)
    return output.read_bytes()


def fixtures(work):
    """Exercise both subtunes where present, including the FRAME alias."""
    snapshots = {}
    host = work / 'fixture.asm'
    host.write_text('*=$2000\n.word Score.init, Score.play\n#import "fixture.module.asm"\n')
    for score in sorted(HERE.parent.glob('*.sidscore')):
        execute('./play', score, '--no-play', '--module-asm', work / 'fixture.module.asm')
        image = assemble(host, work / 'fixture.prg')
        cpu = machine(image)
        for tune in range(1, 3 if score.stem in ('effects', 'effect_only') else 2):
            call(cpu, word(image, 2), tune)
            rows = []
            for _ in range(210):
                call(cpu, word(image, 4))
                rows.append(cpu.mem[0xd400:0xd419])
            snapshots[score.stem, tune] = rows

    # Verify the sequences themselves, including the transitions out of rests.
    gate = snapshots['gateseq', 1]
    assert [row[4] & 1 for row in gate[:6]] == [1, 1, 0, 1, 1, 0], 'gate loop'
    notes = snapshots['legato', 1]
    assert word(notes[0], 0) != word(notes[25], 0) and all(row[4] & 1 for row in notes[:199]), 'legato'
    assert not notes[199][4] & 1 and notes[200][4] & 1, 'retrigger'
    pitch = [word(row, 0) for row in snapshots['pitchseq', 1][:9]]
    assert pitch[0] == pitch[1] == pitch[4] == pitch[8] and pitch[2] > pitch[0] > pitch[6], 'pitch'
    pw = snapshots['pwseq', 1]
    assert word(pw[0], 2) == 0x800 and word(pw[1], 2) == 0x7f0, 'pulse sweep'
    assert [word(pw[i], 9) for i in range(100, 117, 4)] == [0x600, 0x800, 0xa00, 0x800, 0x600], 'pulse table'
    wave = snapshots['waveseq', 1]
    assert wave[0][4] == 0x21 and wave[200][11] == 0x11, 'held waveforms'
    assert [row[18] for row in wave[:5]] == [0x21, 0x41, 0x11, 0x41, 0x21], 'wave loop'
    sync = snapshots['sync_ring', 1][0]
    assert sync[4] == 0x63 and sync[18] == 0x15, 'sync and ring'
    assert snapshots['effect_only', 1][0][18] == 0x11, 'any voice'
    assert snapshots['effect_only', 2][0][18] == 0x81, 'noise'
    assert snapshots['effects', 1][0][4] == 0x41, 'laser'
    separate = snapshots['effect_with_voice', 1]
    same = snapshots['effect_same_voice', 1]
    assert snapshots['effects', 2] == separate, 'FRAME and AT differ'
    assert same[0][4] == 0x81 and separate[0][4] == 0x41, 'voice allocation'
    assert same[1][21:] == bytes([0, 0x40, 0x80, 0x3c]), 'filter and volume'
    assert same[8:] == separate[8:] and same[8][4] == 0x41, 'music restoration'
    print(f'Checked {len(snapshots)} fixture selections.')


def benchmark(work, output):
    cp = os.pathsep.join(map(str, [work, MODULE / 'bin/classes', MODULE / 'lib/antlr-runtime-4.13.1.jar']))
    execute('javac', '-cp', cp, '-d', work, HERE / 'Reference.java')
    print(execute('java', '-cp', cp, 'net.resheim.sidscore.ir.Reference', work))
    source = work / 'host.asm'
    shutil.copyfile(HERE / 'host.asm', source)
    host = assemble(source, work / 'benchmark.prg')
    print('scenario     frames   min median  peak  lines   frame%  tick stack')
    for trace in sorted(work.glob('*.trace')):
        run_trace(host, trace)
    fixtures(work)
    if output:
        output.write_bytes(host)


if __name__ == '__main__':
    if not __debug__:
        raise SystemExit('Run without -O so fidelity assertions are active')
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--prg', type=Path, help='save the interactive C64 test host')
    args = parser.parse_args()
    with tempfile.TemporaryDirectory() as tmp:
        benchmark(Path(tmp), args.prg)
