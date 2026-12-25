"""Check loop boundaries in the assembled SIDScoreModuleExporterTest fixture."""
import sys
from pathlib import Path

from siddump import CPU


def run(program):
    data = Path(program).read_bytes()
    load, init, play = (int.from_bytes(data[i:i + 2], "little") for i in (0, 2, 4))
    cpu = CPU()
    cpu.mem[load:load + len(data) - 2] = data[2:]

    def call(entry, tune=0):
        cpu.init(entry, tune, 0, 0)
        for _ in range(100000):
            if not cpu.step():
                return
        raise AssertionError("Loop player did not return")

    for tune in (1, 2, 1):
        call(init, tune)
        frames = []
        for _ in range(130):
            call(play)
            frames.append(bytes(cpu.mem[0xD400:0xD415]))
        lead = [frame[:7] for frame in frames]
        assert lead[25:50] == lead[50:75] == lead[75:100]
        assert lead[0:25] != lead[25:50]
        if tune == 1:
            assert lead[26][4] == 0x11 and lead[101][4] == 0x41
            assert lead[125][4] == 0
            assert all(frame[11] & 1 == 0 for frame in frames[25:])
            assert [i for i, frame in enumerate(frames) if frame[18] & 1] == list(range(58))
        else:
            assert lead[100:125] == lead[25:50]


if __name__ == "__main__":
    run(sys.argv[1])
