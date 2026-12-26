"""Profile SIDScore PSID exports in the repository 6502 emulator."""
import argparse
from pathlib import Path
from statistics import median

from pattern_runtime_probe import call, machine, word


class Player:
    def __init__(self, path):
        data = path.read_bytes()
        if data[:4] != b'PSID' or len(data) < 124:
            raise ValueError(f'{path}: expected a SIDScore PSID export')

        def be(offset):
            return int.from_bytes(data[offset:offset + 2], 'big')

        image = data[be(6):]
        self.init, self.play, self.count = be(10), be(12), be(14)
        self.clock = (be(118) >> 2) & 3
        if (be(8) or be(18) or be(20) or self.clock not in (1, 2)
                or not self.count or len(image) < 3):
            raise ValueError(f'{path}: expected VBI playback, embedded load address and PAL or NTSC')
        start = word(image, 0)
        self.ram = len(image) - 2
        end = start + self.ram
        if end > 65536 or not all(start <= addr < end for addr in (self.init, self.play)):
            raise ValueError(f'{path}: invalid image or entry point')
        self.cpu = machine(image)


def profile(path, frames, tune=None, reference=None, limit=None):
    player = Player(path)
    baseline = Player(reference) if reference else None
    if baseline and (baseline.clock, baseline.count) != (player.clock, player.count):
        raise ValueError('reference clock or tune count differs')
    if frames < 1 or (tune is not None and not 1 <= tune <= player.count):
        raise ValueError('invalid frame count or tune number')
    system, line, lines = ('PAL', 63, 312) if player.clock == 1 else ('NTSC', 65, 263)
    budget = line * lines
    print(f'{system}, {budget} cycles/frame, {frames} frames/tune, play calls only')
    delta = f' ({player.ram - baseline.ram:+d} vs reference)' if baseline else ''
    print(f'Image RAM: {player.ram} bytes{delta}')
    over = False
    for number in [tune] if tune else range(1, player.count + 1):
        reference_costs = []

        def checked_call(entry, frame):
            writes = call(player.cpu, getattr(player, entry), number - 1 if entry == 'init' else 0)
            if baseline:
                expected = call(baseline.cpu, getattr(baseline, entry), number - 1 if entry == 'init' else 0)
                if entry == 'play':
                    reference_costs.append(baseline.cpu.cpucycles)
                if writes != expected:
                    index = next((i for i, pair in enumerate(zip(writes, expected)) if pair[0] != pair[1]),
                                 min(len(writes), len(expected)))
                    def describe(trace):
                        return '$%04x=$%02x' % trace[index] if index < len(trace) else 'end of writes'
                    raise ValueError(f'tune {number}, {entry} frame {frame}, write {index}: '
                                     f'expected {describe(expected)}, got {describe(writes)}')
            return player.cpu.cpucycles

        checked_call('init', 0)
        costs = [checked_call('play', frame) for frame in range(1, frames + 1)]
        typical, peak = median(costs), max(costs)
        delta = (f' (vs reference: median {typical - median(reference_costs):+g}, '
                 f'peak {peak - max(reference_costs):+d} cycles)') if baseline else ''
        print(f'Tune {number}: median {typical:g} cycles ({100*typical/budget:.2f}%), '
              f'peak {peak} cycles ({100*peak/budget:.2f}%, {peak/line:.1f} lines) '
              f'at frame {costs.index(peak)+1}{delta}')
        over |= limit is not None and 100 * peak > limit * budget
    if baseline:
        print('All ordered SID writes match the reference.')
    if over:
        raise ValueError(f'observed peak exceeded {limit:g}% of the frame')


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('sid', type=Path)
    parser.add_argument('--frames', type=int, default=1800)
    parser.add_argument('--tune', type=int, help='one-based tune number (default all)')
    parser.add_argument('--reference', type=Path, help='fail at first differing SID write')
    parser.add_argument('--max-peak-percent', type=float, help='fail above this frame budget')
    args = parser.parse_args()
    try:
        profile(args.sid, args.frames, args.tune, args.reference, args.max_peak_percent)
    except (OSError, ValueError, AssertionError) as error:
        parser.error(str(error))
