"""Compare SRAP and reSIDfp or VICE WAV captures without opening an audio device."""
import argparse
import csv
from array import array
import math
import os
from pathlib import Path
import shutil
import subprocess
import sys
import tempfile
import wave

HERE = Path(__file__).resolve().parent
ROOT = HERE.parents[1]
MODULE = ROOT / 'net.resheim.sidscore'
RATE = 44100
BLOCK = RATE // 100  # 10 ms
PAL_CLOCK = 985248


def samples(path):
    with wave.open(str(path), 'rb') as wav:
        if (wav.getnchannels(), wav.getsampwidth(), wav.getframerate()) != (1, 2, RATE):
            raise ValueError(f'{path}: expected mono 16-bit {RATE} Hz PCM')
        data = array('h', wav.readframes(wav.getnframes()))
        if len(data) != wav.getnframes() or len(data) < RATE or not any(data):
            raise ValueError(f'{path}: empty or incomplete audio')
    if sys.byteorder != 'little':
        data.byteswap()
    return data


def build_residfp(work):
    import shlex
    env = os.environ.copy()
    local = ROOT / 'externals/libresidfp-1.3.1/lib/pkgconfig'
    if (local / 'libresidfp.pc').exists():
        env['PKG_CONFIG_PATH'] = os.pathsep.join(filter(None, [str(local), env.get('PKG_CONFIG_PATH')]))
    compiler = os.environ.get('CXX', 'c++')
    if not shutil.which(compiler) or not shutil.which('pkg-config') or subprocess.call(
            ['pkg-config', '--exists', 'libresidfp'], env=env):
        raise SystemExit('Install a C++17 compiler, pkg-config and libresidfp as described in '
                         'tests/benchmark/README.md, or use --vsid.')

    def pkg_config(*options):
        return subprocess.check_output(['pkg-config', *options, 'libresidfp'], env=env, text=True).strip()

    flags = pkg_config('--cflags', '--libs')
    print('Audio reference: reSIDfp', pkg_config('--modversion'))
    binary = work / 'render'
    subprocess.run([compiler, '-std=c++17', HERE / 'render.cpp',
                    '-o', binary, *shlex.split(flags)], check=True)
    return binary


def render_residfp(binary, sid, model, tune, frames, recording):
    # Run the assembled PSID with the same CPU as the cycle-budget tests.
    # step() charges instruction cycles before the store reaches memory.
    sys.path.insert(0, str(ROOT / 'tools'))
    from player_profile import Player, call
    from module_runtime_probe import TracedMemory

    player = Player(sid)
    if player.clock != 1 or not 1 <= tune <= player.count:
        raise ValueError('Expected a PAL PSID with the requested tune')
    cpu = player.cpu
    rows = []

    class Trace(TracedMemory):
        start = 0

        def __setitem__(self, address, value):
            if isinstance(address, int) and 0xd400 <= address <= 0xd418:
                rows.append(f'{self.start + cpu.cpucycles} {address - 0xd400} {value}\n')
            super().__setitem__(address, value)

    memory = Trace()
    memory[:] = cpu.mem
    cpu.mem = memory
    for frame in range(frames + 1):
        memory.start = frame * 19656
        if frame == 0:
            call(cpu, player.init, tune - 1)
        else:
            call(cpu, player.play)
        if cpu.cpucycles > 19656:
            raise ValueError(f'PSID overran PAL frame {frame}')
        rows.append(f'{memory.start + 19656} -1 0\n')
    result = subprocess.run([binary, model], input=''.join(rows).encode('ascii'),
                            stdout=subprocess.PIPE, check=True, timeout=90)
    pcm = array('h', result.stdout)
    if sys.byteorder != 'little':
        pcm.byteswap()
    with wave.open(str(recording), 'wb') as wav:
        wav.setparams((1, 2, RATE, 0, 'NONE', ''))
        wav.writeframes(pcm.tobytes())


def capture(directory, vsid, model, tune, binary=None):
    directory.mkdir()
    score = ROOT / 'examples/games/Ricochet.sidscore' if tune else HERE / 'audio.sidscore'
    cp = os.pathsep.join(map(str, [MODULE / 'bin/classes', MODULE / 'lib/antlr-runtime-4.13.1.jar']))
    sid, wav, recording = (directory / f for f in ('score.sid', 'srap.wav', 'resid.wav'))
    args = ['java', '-cp', cp, 'net.resheim.sidscore.SIDScoreCLI', score, '--no-play',
            '--sid-model', model, '--sid', sid, '--wav', wav]
    if tune:
        args.extend(['--tune', str(tune), '--loops', '1'])
    subprocess.run(args, cwd=ROOT, check=True, stdout=subprocess.DEVNULL, timeout=90)
    srap = samples(wav)
    if binary:
        frames = math.ceil((len(srap)/RATE + 0.5) * PAL_CLOCK / 19656)
        render_residfp(binary, sid, model, tune or 1, frames, recording)
        return srap, samples(recording)
    # Give the PSID driver time to start and the recorder time to flush.
    cycles = round((len(srap) / RATE + 0.5) * PAL_CLOCK)
    args = [vsid, '-default', '-console', '-pal', '+warp', '-speed', '0',
            '-sounddev', 'wav', '-soundarg', recording, '-soundrate', str(RATE),
            '-soundoutput', '1', '-soundbufsize', '200', '-soundfragsize', '3',
            '-sidenginemodel', '256' if model == '6581' else '257', '-residsamp', '2',
            '-limitcycles', str(cycles), '-tune', str(tune or 1), sid]
    result = subprocess.run(args, cwd=directory, stdout=subprocess.PIPE,
                            stderr=subprocess.STDOUT, text=True, errors='replace', timeout=120)
    (directory / 'vice.log').write_text(result.stdout)
    if (f'reSID: MOS{model}' not in result.stdout
            or f'Playing tune {tune or 1} out of ' not in result.stdout
            or 'buffer overflow' in result.stdout.lower()
            or (result.returncode and 'cycle limit reached' not in result.stdout.lower())):
        raise RuntimeError(f'Invalid VICE recording for {model}\n{result.stdout[-1500:]}')
    resid = samples(recording)
    if len(resid) < len(srap) + RATE // 5:
        raise ValueError(f'{recording}: short recording')
    return srap, resid


def level(data):
    # Remove each window's DC component, including the offset of narrow pulses.
    mean = sum(data) / len(data)
    return math.sqrt(max(0, sum(x*x for x in data) / len(data) - mean*mean))


def envelope(data):
    return [level(data[i:i+BLOCK]) for i in range(0, len(data)-BLOCK+1, BLOCK)]


def correlation(x, y):
    a, b = sum(x)/len(x), sum(y)/len(y)
    denom = math.sqrt(sum((i-a)**2 for i in x) * sum((j-b)**2 for j in y))
    if not denom:
        raise ValueError('No envelope variation to align')
    return sum((i-a)*(j-b) for i, j in zip(x, y)) / denom


def align(srap, resid):
    # Exclude startup transients. Fit one constant offset, never stretch time.
    x, y = envelope(srap), envelope(resid)
    if len(x) < 100 or len(y) < len(x) + 15:
        raise ValueError('Short capture')
    start, stop = 20, len(x)-5
    score, lag = max((correlation(x[start:stop], y[start+i:stop+i]), i) for i in range(-10, 16))
    if lag in (-10, 15):
        raise ValueError('Best alignment at search boundary')
    return score, lag, x, y


def calibration(data, offset):
    def segment(start, end):
        return data[(start+offset)*BLOCK:(end+offset)*BLOCK]

    def rms(start, end):
        # Remove DC per block so the 6581 output stage settling during a
        # rest is not counted as a sustained tone.
        blocks = envelope(segment(start, end))
        return math.sqrt(sum(v*v for v in blocks)/len(blocks))

    full = rms(65, 90)
    if full < 100 or rms(110, 135) > full * 0.1:
        raise ValueError('Missing reference tone or unexpected sound during rest')
    # Count positive excursions using hysteresis to ignore ripple.
    high = False
    edges = []
    for i, sample in enumerate(segment(65, 90)):
        if sample < -full/2:
            high = False
        elif sample > full/2 and not high:
            high = True
            edges.append(i)
    if len(edges) < 2:
        raise ValueError('Missing pitch reference')
    pitch = RATE * (len(edges)-1) / (edges[-1]-edges[0])
    sustain = rms(175, 200)
    if sustain < full * 0.05:
        raise ValueError('Missing sustain')
    def crossing(start, stop, threshold, rising):
        for i in range(start, stop):
            if (rms(i, i+1) >= threshold) == rising:
                return (i-start)*10
        raise ValueError(f'No envelope crossing near {start*10} ms')
    peak = max(range(150, 170), key=lambda i: rms(i, i+1))
    if min(rms(i, i+25) for i in (315, 415, 515, 615)) < full * 0.05:
        raise ValueError('Silent pulse, noise or filter segment')
    # Eight eighth notes at 120 BPM. Count only upward crossings of
    # half the steady saw level, with hysteresis below the threshold.
    attacks = []
    armed = True
    # Require two blocks to reject single-block filter switching transients.
    levels = envelope(segment(700, 900))
    for i, value in enumerate(levels[:-1]):
        if value < 0.4 * full:
            armed = True
        elif armed and min(value, levels[i+1]) >= 0.5 * full:
            attacks.append(i)
            armed = False
    if len(attacks) != 8:
        raise ValueError(f'Expected eight attacks, detected {len(attacks)}')
    interval_error = max(abs(b - a - 25) for a, b in zip(attacks, attacks[1:]))
    bright, recovery = rms(965, 990), rms(1065, 1090)
    if min(bright, recovery) < full * 0.5:
        raise ValueError('Lost signal at maximum cutoff or on the following unfiltered note')
    return {
        'A4 Hz': pitch,
        'attack to 90% (ms)': crossing(150, 170, full*0.9, True),
        'decay to sustain (ms)': crossing(peak, 175, sustain*1.1, False),
        'sustain (%)': 100*sustain/full,
        'release to 10% (ms)': crossing(210, 245, sustain*0.1, False),
        '25% / 50% pulse RMS (%)': 100*rms(315, 340)/rms(415, 440),
        'noise / saw RMS (%)': 100*rms(515, 540)/full,
        'max interval error (ms)': 10*interval_error,
        'max cutoff / saw RMS (%)': 100*bright/full,
        'following saw RMS (%)': 100*recovery/full,
        'low-pass / saw RMS (%)': 100*rms(615, 640)/full,
    }


def listening_pair(path, srap, resid, lag):
    # Skip startup and compare the same eight seconds at a common AC RMS.
    clips = []
    for data, offset in ((srap, 0), (resid, lag)):
        start = (20 + offset) * BLOCK
        part = data[start:start+8*RATE]
        if len(part) != 8*RATE or not level(part):
            raise ValueError('Missing audio for listening pair')
        mean, rms = sum(part) / len(part), level(part)
        clips.append([(x-mean)/rms for x in part])
    gain = min(3200, 30000/max(max(map(abs, clip)) for clip in clips))
    with wave.open(str(path), 'wb') as wav:
        wav.setparams((1, 2, RATE, 0, 'NONE', ''))
        for index, clip in enumerate(clips):
            if index:
                wav.writeframes(bytes(RATE))  # 500 ms of mono 16-bit silence
            pcm = array('h', (round(x * gain * min(BLOCK, i, len(clip)-1-i) / BLOCK)
                              for i, x in enumerate(clip)))
            if sys.byteorder != 'little':
                pcm.byteswap()
            wav.writeframes(pcm.tobytes())


def report(model, tune, srap, resid, directory=None):
    score, lag, x, y = align(srap, resid)
    label = f'Ricochet tune {tune}' if tune else 'calibration'
    print(f'{model} {label}: envelope correlation {score:.3f}, reference offset {lag*10:+d} ms')
    if directory:
        with (directory / 'levels.csv').open('w', newline='') as out:
            rows = csv.writer(out)
            rows.writerow(['srap_ms', 'resid_ms', 'srap_ac_rms', 'resid_ac_rms'])
            for i in range(max(0, -lag), len(x)):
                rows.writerow([i*10, (i+lag)*10, round(x[i], 2), round(y[i+lag], 2)])
    if tune:
        if directory:
            listening_pair(directory / 'comparison.wav', srap, resid, lag)
        return
    # Fixture positions are relative to the start of the SRAP score.
    a, b = calibration(srap, 0), calibration(resid, lag)
    print(f'{"Measurement":26} {"SRAP":>8} {"Ref":>8}')
    for key in a:
        print(f'{key:26} {a[key]:8.1f} {b[key]:8.1f}')
    for metrics in (a, b):
        if abs(metrics['A4 Hz'] - 440) > 2:
            raise ValueError('Reference pitch outside 440 ±2 Hz')


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--model', choices=['6581', '8580'], help='default: both models')
    parser.add_argument('--ricochet', action='store_true', help='also compare one loop of tunes 1, 4 and 10')
    parser.add_argument('--vsid', nargs='?', const='vsid', default=os.environ.get('SIDSCORE_VSID'),
                        help='use VICE vsid for comparison instead of reSIDfp')
    parser.add_argument('--output', type=Path, help='new directory for paired WAV files, PSIDs and logs')
    args = parser.parse_args()
    vsid = shutil.which(args.vsid) if args.vsid else None
    if args.vsid and not vsid:
        parser.error('Install VICE vsid or set SIDSCORE_VSID to its executable path')
    with tempfile.TemporaryDirectory() as tmp:
        root = Path(tmp)
        binary = None if vsid else build_residfp(root)
        if args.output:
            root = args.output.resolve()
            root.mkdir(parents=True)
        for model in [args.model] if args.model else ['6581', '8580']:
            for tune in [0, 1, 4, 10] if args.ricochet else [0]:
                directory = root / f'{model}-{tune or "calibration"}'
                audio = capture(directory, Path(vsid).resolve() if vsid else None, model, tune, binary)
                report(model, tune, *audio, directory=directory if args.output else None)


if __name__ == '__main__':
    main()
