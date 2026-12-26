/**
 * Copyright (c) 2026 Torkild Ulvøy Resheim.
 * SPDX-License-Identifier: EPL-2.0
 */
package net.resheim.sidscore.export;

import static org.junit.Assert.assertEquals;
import static org.junit.Assume.assumeFalse;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.Test;

/** Exercise the exported selector in local VICE builds, including VIC-II stalls. */
public class ViceTimingTest {
	@Test
	public void ricochetPalTiming() throws Exception {
		assumeFalse("VICE timing is local only", Boolean.parseBoolean(System.getenv("CI"))
				|| Boolean.parseBoolean(System.getenv("GITHUB_ACTIONS")));
		assumeFalse("VICE timing explicitly skipped", Boolean.getBoolean("skipViceTiming"));

		Path root = Files.isDirectory(Path.of("tests/benchmark")) ? Path.of("") : Path.of("..");
		var process = new ProcessBuilder("python3", root.resolve("tests/benchmark/vice_timing.py").toString())
				.redirectErrorStream(true).start();
		String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
		System.out.print(output);
		assertEquals(output, 0, process.waitFor());
	}
}
