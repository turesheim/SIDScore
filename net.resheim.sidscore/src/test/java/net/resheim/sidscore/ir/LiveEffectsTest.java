// SPDX-License-Identifier: EPL-2.0
package net.resheim.sidscore.ir;

import static org.junit.Assert.*;
import java.util.*;
import org.junit.Test;
import net.resheim.sidscore.ir.SIDScoreIR.*;

public class LiveEffectsTest {
	private EffectIR effect(String name, int voice, int priority, EffectRetriggerMode mode) {
		return new EffectIR(name, voice == 0 ? OptionalInt.empty() : OptionalInt.of(voice), 4, priority, mode,
				List.of(new EffectAssignmentIR(0, EffectParameter.GATE, EffectValueIR.onOff(true))));
	}

	@Test public void anyPrefersTheUnusedMusicVoiceAndFixedTargetsStayFixed() {
		var effects = Map.of("A", effect("A", 0, 1, EffectRetriggerMode.RESTART),
				"B", effect("B", 0, 1, EffectRetriggerMode.RESTART),
				"C", effect("C", 1, 1, EffectRetriggerMode.RESTART));
		var session = new LiveEffects(effects, false, Set.of(1, 3), (n, v, s) -> {});
		session.submit("A", false);
		session.submit("B", false);
		session.submit("C", false);
		session.advance();
		assertEquals(2, session.active.get("A").voice);
		assertEquals(3, session.active.get("B").voice);
		assertEquals(1, session.active.get("C").voice);
		session.submit("A", true);
		session.advance();
		session.submit("A", false);
		session.advance();
		assertEquals(2, session.active.get("A").voice);
		var solo = new LiveEffects(effects, true, Set.of(1, 3), (n, v, s) -> {});
		solo.submit("A", false);
		solo.advance();
		assertEquals(3, solo.active.get("A").voice);
	}

	@Test public void competingEffectsAndRelease() {
		var states = new ArrayList<String>();
		var session = new LiveEffects(Map.of(
				"A", effect("A", 0, 1, EffectRetriggerMode.IGNORE),
				"B", effect("B", 3, 1, EffectRetriggerMode.STEAL),
				"C", effect("C", 3, 2, EffectRetriggerMode.STEAL)),
				false, Set.of(), (name, voice, state) -> states.add(name + voice + state));
		assertFalse(session.submit("unknown", false));
		for (String name : List.of("A", "A", "B", "C")) assertTrue(session.submit(name, false));
		session.advance();
		assertEquals(List.of("A3active", "A3ignored", "B0rejected", "A3preempted", "C3active"), states);
		for (int i = 0; i < 4; i++) session.advance();
		assertEquals("C3completed", states.getLast());
		assertTrue(session.active.isEmpty());
	}

	@Test public void restartStopOneAndStopAll() {
		var session = new LiveEffects(Map.of(
				"A", effect("A", 1, 1, EffectRetriggerMode.RESTART),
				"B", effect("B", 2, 2, EffectRetriggerMode.IGNORE)), true, Set.of(), (n, v, s) -> {});
		session.submit("A", false);
		session.submit("B", false);
		session.advance();
		session.submit("A", false);
		session.submit("B", true);
		session.advance();
		assertEquals(0, session.active.get("A").tick);
		assertEquals(1, session.active.size());
		session.submit("", true);
		session.advance();
		assertTrue(session.active.isEmpty());
	}
}
