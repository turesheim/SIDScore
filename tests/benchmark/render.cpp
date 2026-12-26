// Test-only renderer. Input rows contain absolute PAL cycles, SID offset and value.
#include <residfp/residfp.h>
#include <iostream>
#include <string>

int main(int argc, char** argv) {
    if (argc != 2) return 1;
    std::string model(argv[1]);
    if (model != "8580" && model != "6581") return 1;
    reSIDfp::residfp sid;
    if (!sid.setChipModel(model == "8580" ? reSIDfp::CSG8580 : reSIDfp::MOS6581)
        || !sid.setSamplingParameters(985248, reSIDfp::RESAMPLE, 44100)) return 2;
    sid.enableFilter(true);
    sid.reset();

    unsigned long long cycle = 0, time;
    int reg, value;
    short pcm[1024];
    while (std::cin >> time >> reg >> value) {
        // One frame at most between rows. Even at 44.1 kHz this fits 1024 samples.
        if (time < cycle || time - cycle > 19656 || reg < -1 || reg > 24 ||
            value < 0 || value > 255) return 3;
        int count = sid.clock(static_cast<unsigned>(time - cycle), pcm);
        std::cout.write(reinterpret_cast<const char*>(pcm), count * sizeof(short));
        if (!std::cout) return 4;
        if (reg >= 0) sid.write(reg, value);
        cycle = time;
    }
    return std::cin.eof() ? 0 : 5;
}
