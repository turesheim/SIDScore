"""Measure Ricochet's final control writes on all three voices in PAL VICE."""
import argparse
import os
from pathlib import Path
import re
import shutil
import subprocess
import tempfile

ROOT = Path(__file__).resolve().parents[2]
FRAME = 312 * 63
SAMPLES = 2000
MAX_ERROR = 8
MAX_SPAN = 32


def export(prg):
    module = ROOT / 'net.resheim.sidscore'
    cp = os.pathsep.join(map(str, [module / 'bin/classes', module / 'lib/antlr-runtime-4.13.1.jar']))
    subprocess.run(['java', '-cp', cp, 'net.resheim.sidscore.SIDScoreCLI',
                    'examples/games/Ricochet.sidscore', '--no-play', '--tune', '10',
                    '--prg', prg], cwd=ROOT, check=True, stdout=subprocess.DEVNULL)


def addresses(prg):
    # The selector calls Score.init immediately after converting to a one-based
    # tune number. Trace its argument to verify the injected key was accepted.
    data = prg.read_bytes()
    load = int.from_bytes(data[:2], 'little')
    code = data[2:]
    select = re.search(rb'\x78\x69\x01\x20(..)', code[:128], re.S)
    # Locate the final group of three STA instructions, excluding earlier
    # gate-offs. Absolute addresses move with player size and placement.
    gates = list(re.finditer(rb'(\x8d\x04\xd4).{8}(\x8d\x0b\xd4).{8}(\x8d\x12\xd4)\x60', code, re.S))
    if load != 0x0801 or not select or len(gates) != 1:
        raise ValueError('Cannot identify the Ricochet selector and final control writes in this PRG')
    return int.from_bytes(select[1], 'little'), tuple(load + gates[0].start(i) for i in (1, 2, 3))


def measure(work, vice, prg, tune, key):
    init, gates = addresses(prg)
    commands = work / f'{tune}.mon'
    log = work / f'{tune}.log'
    points = ''.join(f'trace exec ${pc:04x}\n' for pc in (init, *gates))
    commands.write_text(f'> 0277 {ord(key):02x}\n> c6 01\n{points}x\n')
    result = subprocess.run([vice, '-default', '-pal', '-console', '-warp', '+sound',
                             '-limitcycles', str(40000000 + SAMPLES * FRAME),
                             '-monlog', '-monlogname', log, '-initbreak', '0x0810',
                             '-moncommands', commands, '-autostart', prg],
                            cwd=work, stdout=subprocess.PIPE, stderr=subprocess.STDOUT,
                            text=True, errors='replace', timeout=120)
    # x64sc reports reaching the requested cycle limit as an error.
    if result.returncode and 'cycle limit reached' not in result.stdout.lower():
        raise RuntimeError(result.stdout[-1500:])
    trace = log.read_text(errors='replace') if log.exists() else ''
    selected = re.findall(rf'^\.C:{init:04x}\s+.*?A:([0-9a-f]{{2}})', trace, re.I | re.M)
    if [int(value, 16) for value in selected] != [tune]:
        raise ValueError(f'Expected one init for tune {tune}, got {selected}. Check VICE and C64 ROMs.')
    return check_timing(trace, gates, tune)


def check_timing(trace, gates, tune):
    # Trace the final STA instructions, ignoring earlier instrument gate-offs.
    columns = []
    passed = True
    for voice, (pc, register) in enumerate(zip(gates, (4, 11, 18)), 1):
        pattern = rf'^\.C:{pc:04x}\s+8D {register:02X} D4\s+.*?(\d+)[ \t]*$'
        stamps = re.findall(pattern, trace, re.I | re.M)
        if len(stamps) < SAMPLES:
            raise ValueError(f'Tune {tune} V{voice}: expected {SAMPLES} writes, got {len(stamps)}')
        ticks = list(map(int, stamps[:SAMPLES]))
        columns.append(ticks)
        errors = [b - a - FRAME for a, b in zip(ticks, ticks[1:])]
        worst = max(errors, key=abs)
        print(f'Tune {tune} V{voice}: {SAMPLES} writes, interval error {min(errors):+d} to '
              f'{max(errors):+d} cycles, worst at write {errors.index(worst) + 2}')
        if abs(worst) > MAX_ERROR:
            passed = False

    widest = 0
    for frame, (first, second, third) in enumerate(zip(*columns), 1):
        if not first < second < third:
            raise ValueError(f'Tune {tune} frame {frame}: control writes out of order')
        widest = max(widest, third - first)
    print(f'Tune {tune}: maximum V1 to V3 span {widest} cycles')
    return passed and widest <= MAX_SPAN


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--vice', default=os.environ.get('SIDSCORE_X64SC', 'x64sc'), help='x64sc executable on PATH or absolute path')
    parser.add_argument('--prg', type=Path, help='test an existing Ricochet selector instead of exporting')
    args = parser.parse_args()
    vice = shutil.which(args.vice)
    if not vice:
        parser.error('Install VICE x64sc with C64 ROMs or set SIDSCORE_X64SC to its executable path.')
    with tempfile.TemporaryDirectory() as tmp:
        work = Path(tmp)
        prg = args.prg.resolve() if args.prg else work / 'Ricochet.prg'
        if not args.prg:
            export(prg)
        results = [measure(work, str(Path(vice).resolve()), prg, tune, key) for tune, key in [(1, '1'), (4, '4'), (10, 'A')]]
        if not all(results):
            raise SystemExit(f'FAIL: interval error exceeded {MAX_ERROR} or voice span exceeded {MAX_SPAN} cycles')
        print(f'PASS: intervals within ±{MAX_ERROR} PAL cycles, voice span at most {MAX_SPAN} cycles')


if __name__ == '__main__':
    main()
