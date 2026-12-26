// SPDX-License-Identifier: EPL-2.0
package net.resheim.sidscore.ir;

import java.io.DataOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.IntUnaryOperator;

import org.antlr.v4.runtime.CharStreams;
import org.antlr.v4.runtime.CommonTokenStream;
import org.antlr.v4.runtime.tree.ParseTreeWalker;

import net.resheim.sidscore.export.SIDScoreModuleExporter;
import net.resheim.sidscore.ir.SIDScoreIR.EffectIR;
import net.resheim.sidscore.parser.SIDScoreLexer;
import net.resheim.sidscore.parser.SIDScoreParser;

/** Feed the test host and SRAP identical trigger masks. Frame numbers start at zero. */
public class Reference {
    private static final List<String> KEYS = List.of("Launch", "PaddleHit", "PaddlePower", "BrickScore",
            "BallLost", "PaddleShrink", "LevelStart", "PaddleGrow", "ExtraLife", "Magnet", "ExtraBall");

    public static void main(String[] args) throws Exception {
        Path dir = Path.of(args[0]);
        Path source = Path.of("examples/games/Ricochet.sidscore").toAbsolutePath();
        Files.writeString(dir.resolve("score.asm"), new SIDScoreModuleExporter().generate(source, "Score"));
        var parser = new SIDScoreParser(new CommonTokenStream(new SIDScoreLexer(CharStreams.fromPath(source))));
        var builder = new ScoreBuildingListener(source);
        ParseTreeWalker.DEFAULT.walk(builder, parser.file());
        var score = builder.buildScoreIR();
        Map<String, EffectIR> catalog = new LinkedHashMap<>();
        for (var song : score.songs().values()) catalog.putAll(song.effects());
        if (!catalog.keySet().containsAll(KEYS)) throw new AssertionError("Ricochet effect names changed");
        run(dir, score, catalog, "baseline", 5, 1600, f -> 0);
        run(dir, score, catalog, "normal", 5, 1600, f -> switch (f % 128) {
            case 0 -> 1;
            case 24, 96 -> 2;
            case 40, 55, 70 -> 8;
            default -> 0;
        });
        // Launch ends just as PaddleHit arrives. Voice 3 should stay available.
        run(dir, score, catalog, "handoff", 5, 64, f -> switch (f) {
            case 0 -> 1;
            case 9 -> 2;
            case 15 -> 8;
            case 24 -> 0x0b;
            case 29 -> 4;
            default -> 0;
        });
        run(dir, score, catalog, "powerups", 5, 128, f -> switch (f) {
            case 0, 72 -> 1 << 9;
            case 32, 80 -> 1 << 10;
            default -> 0;
        });
        run(dir, score, catalog, "heavy", 5, 512, f -> f % 8 == 0 ? 0x0b : 0);
        run(dir, score, catalog, "extreme", 5, 128, f -> (1 << KEYS.size()) - 1);
        run(dir, score, catalog, "contention", 1, 256, f -> f % 16 == 0 ? 0x0b : 0);
        run(dir, score, catalog, "priority", 5, 128, f -> switch (f % 32) {
            case 0 -> 0x0b;
            case 1 -> 0x10;
            case 2 -> 1;
            case 3 -> 2;
            default -> 0;
        });
        for (int tune : List.of(1, 5)) {
            var target = score;
            if (tune != 1) {
                var song = score.songs().get(tune);
                target = new SIDScoreIR.ScoreIR(song.title(), song.author(), song.released(),
                        song.tempoBpm().orElse(score.tempoBpm()), song.timeSig().or(score::timeSig),
                        song.system().or(score::system), song.defaultSwing().orElse(score.defaultSwing()),
                        score.tables(), score.instruments(), song.effects(), song.voices(),
                        Map.of(), Map.of(), song.loop());
            }
            int end = new SIDScoreIR.Resolver().resolve(target).timedScore().loop().orElseThrow().end();
            run(dir, score, catalog, "loop" + tune, tune, end + 1,
                    f -> f == end - 1 ? 2 : f == end ? 0x19 : 0);
            run(dir, score, catalog, "prepare" + tune, tune, end + 1,
                    f -> f == end - 2 ? 2 : f == end - 1 ? 0x19 : 0);
        }
    }

    private static void run(Path dir, SIDScoreIR.ScoreIR score, Map<String, EffectIR> catalog,
            String name, int tune, int frames, IntUnaryOperator schedule) throws Exception {
        var voices = tune == 1 ? score.voices() : score.songs().get(tune).voices();
        var status = new LinkedHashMap<String, Integer>();
        var session = new LiveEffects(catalog, false, voices.keySet(),
                (effect, voice, state) -> status.merge(state, 1, Integer::sum));
        var data = new LinkedHashMap<String, List<RealtimeAudioPlayer.EffectRuntime.EffectFrameState>>();
        catalog.forEach((key, effect) -> data.put(key, RealtimeAudioPlayer.EffectRuntime.compileLiveEffect(effect, 985248)));
        try (var out = new DataOutputStream(Files.newOutputStream(dir.resolve(name + ".trace")))) {
            out.writeByte(tune);
            for (int frame = 0; frame < frames + 32; frame++) {
                int mask = frame < frames ? schedule.applyAsInt(frame) : 0;
                out.writeShort(mask);
                for (int i = 0; i < KEYS.size(); i++)
                    if ((mask & (1 << i)) != 0) session.submit(KEYS.get(i), false);
                session.advance();
                byte[] expected = new byte[24];
                for (var playing : session.active.values()) {
                    var f = data.get(playing.effect.name()).get(playing.tick);
                    int pos = (playing.voice - 1) * 8;
                    expected[pos++] = (byte) (KEYS.indexOf(playing.effect.name()) + 1);
                    expected[pos++] = (byte) f.freqReg;
                    expected[pos++] = (byte) (f.freqReg >> 8);
                    expected[pos++] = (byte) f.pw;
                    expected[pos++] = (byte) (f.pw >> 8);
                    int wave = f.waveMask;
                    expected[pos++] = (byte) (((wave & 1) << 6) | ((wave & 2) << 4) | ((wave & 4) << 2)
                            | ((wave & 8) << 4) | (f.gate ? 1 : 0) | (f.sync ? 2 : 0)
                            | (f.ring ? 4 : 0) | (f.reset ? 8 : 0));
                    expected[pos++] = (byte) (f.attack << 4 | f.decay);
                    expected[pos] = (byte) (f.sustain << 4 | f.release);
                }
                out.write(expected);
            }
        }
        if (!session.active.isEmpty()) throw new AssertionError(name + " did not drain");
        if (name.equals("priority") && (!status.containsKey("rejected") || !status.containsKey("preempted")))
            throw new AssertionError(status);
        System.out.println(name + " " + status);
    }
}
