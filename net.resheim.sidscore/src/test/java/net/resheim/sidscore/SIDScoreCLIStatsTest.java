/**
 * Copyright (c) 2026 Torkild Ulvøy Resheim.
 * SPDX-License-Identifier: EPL-2.0
 */
package net.resheim.sidscore;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Pattern;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

public class SIDScoreCLIStatsTest {
	@Rule public TemporaryFolder folder = new TemporaryFolder();

	private String export(String options) throws Exception {
		Path root = folder.getRoot().toPath();
		Path source = root.resolve("test.sidscore");
		Files.writeString(source, """
				SYSTEM PAL
				TEMPO 150
				INSTR lead WAVE=PULSE ADSR=1,2,10,3
				VOICE 1 lead: C4 D4
				TUNE 2 { VOICE 1 lead: E4 }
				""");
		var output = new ByteArrayOutputStream();
		var original = System.out;
		try (var capture = new PrintStream(output)) {
			System.setOut(capture);
			var args = new java.util.ArrayList<>(java.util.List.of(source.toString(), "--no-play"));
			for (String arg : options.split(" ")) args.add(arg.startsWith("--") ? arg : root.resolve(arg).toString());
			SIDScoreCLI.main(args.toArray(String[]::new));
		} finally {
			System.setOut(original);
		}
		return output.toString();
	}

	private int bytes(String log, String label) {
		var match = Pattern.compile(Pattern.quote(label) + "(\\d+)").matcher(log);
		assertTrue(log, match.find());
		return Integer.parseInt(match.group(1));
	}

	@Test public void bundledProgramDoesNotChangeSelectedWavTune() throws Exception {
		Path root = folder.getRoot().toPath();
		export("--wav first.wav");
		Path source = root.resolve("test.sidscore");
		SIDScoreCLI.main(new String[] { source.toString(), "--no-play", "--tune", "2",
				"--wav", root.resolve("second.wav").toString() });
		SIDScoreCLI.main(new String[] { source.toString(), "--no-play", "--tune", "2",
				"--wav", root.resolve("combined.wav").toString(), "--prg", root.resolve("both.prg").toString() });
		assertTrue(Files.mismatch(root.resolve("first.wav"), root.resolve("second.wav")) >= 0);
		assertEquals(-1, Files.mismatch(root.resolve("second.wav"), root.resolve("combined.wav")));
	}

	@Test public void standaloneAccountsForPlayerScoreAndWrapper() throws Exception {
		String log = export("--single-tune --prg intro.prg");
		long loaded = Files.size(folder.getRoot().toPath().resolve("intro.prg")) - 2;
		assertEquals(loaded, bytes(log, "Loaded image RAM: "));
		int player = bytes(log, "Runtime player: ");
		assertTrue(player > 256);
		assertEquals(player + bytes(log, "Score parts: "), bytes(log, "player + score: "));
		assertEquals(loaded, bytes(log, "player + score: ") + bytes(log, "Launch, IRQ, display and padding: "));
		assertTrue(log.contains(String.format("$0801-$%04X", 0x0800 + loaded)));
	}

	@Test public void residentBundlesCountTheModuleOnlyOnce() throws Exception {
		String log = export("--prg all.prg --sid all.sid --asm selector.asm --module-asm game.asm");
		Path root = folder.getRoot().toPath();
		assertEquals(Files.size(root.resolve("all.sid")) - 126, bytes(log, "SID image RAM: "));
		long loaded = Files.size(root.resolve("all.prg")) - 2;
		assertEquals(loaded, bytes(log, "PRG image RAM: "));
		assertEquals(loaded, bytes(log, "Resident module: ") + bytes(log, "PRG wrapper: "));
		assertEquals(bytes(log, "Resident module: "), bytes(log, "Runtime player: ")
				+ bytes(log, "music data: ") + bytes(log, "effect data: "));
		assertEquals(loaded, bytes(log, "Runtime RAM: "));
		assertTrue(Files.readString(root.resolve("selector.asm")).contains("sidscore_selector_wait:"));
		assertTrue(Files.readString(root.resolve("game.asm")).contains(".namespace Score"));
	}
}
