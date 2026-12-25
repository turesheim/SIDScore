// SPDX-License-Identifier: EPL-2.0
package net.resheim.sidscore.ir;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ArrayBlockingQueue;

import net.resheim.sidscore.ir.SIDScoreIR.EffectIR;
import net.resheim.sidscore.ir.SIDScoreIR.EffectRetriggerMode;

/** A single playback session. Only the rendering thread touches active effects. */
public final class LiveEffects {
	public interface Listener {
		void changed(String name, int voice, String state);
	}

	private record Command(String name, boolean stop) {}
	static final class Playing {
		final EffectIR effect;
		final int voice;
		int tick;
		Playing(EffectIR effect, int voice) {
			this.effect = effect;
			this.voice = voice;
		}
	}

	final Map<String, EffectIR> catalog;
	final boolean solo;
	final Map<String, Playing> active = new LinkedHashMap<>();
	private final Set<Integer> musicVoices;
	private final Playing[] owners = new Playing[4];
	private final ArrayBlockingQueue<Command> commands = new ArrayBlockingQueue<>(128);
	private final Listener listener;

	public LiveEffects(Map<String, EffectIR> catalog, boolean solo, Set<Integer> musicVoices, Listener listener) {
		this.catalog = Map.copyOf(catalog);
		this.solo = solo;
		this.musicVoices = solo ? Set.of() : Set.copyOf(musicVoices);
		this.listener = listener;
	}

	public boolean submit(String name, boolean stop) {
		return (catalog.containsKey(name) || (stop && name.isEmpty()))
				&& commands.offer(new Command(name, stop));
	}

	void advance() {
		var it = active.values().iterator();
		while (it.hasNext()) {
			Playing current = it.next();
			if (++current.tick >= current.effect.lengthTicks()) {
				it.remove();
				release(current, "completed");
			}
		}
		for (int i = 0; i < 128; i++) {
			Command command = commands.poll();
			if (command == null) break;
			if (!command.stop()) {
				trigger(catalog.get(command.name()));
			} else if (command.name().isEmpty()) {
				active.values().forEach(value -> release(value, "stopped"));
				active.clear();
			} else {
				Playing current = active.remove(command.name());
				if (current != null) release(current, "stopped");
			}
		}
	}

	private void release(Playing current, String state) {
		if (current.voice != 0) owners[current.voice] = null;
		listener.changed(current.effect.name(), current.voice, state);
	}

	void trigger(EffectIR effect) {
		Playing current = active.get(effect.name());
		if (current != null && effect.retriggerMode() == EffectRetriggerMode.IGNORE) {
			listener.changed(effect.name(), current.voice, "ignored");
			return;
		}
		int voice = current != null ? current.voice : allocate(effect);
		if (voice < 0) {
			listener.changed(effect.name(), 0, "rejected");
			return;
		}
		if (voice != 0 && owners[voice] != null && current == null) {
			Playing victim = owners[voice];
			active.remove(victim.effect.name());
			release(victim, "preempted");
		}
		Playing next = new Playing(effect, voice);
		active.put(effect.name(), next);
		if (voice != 0) owners[voice] = next;
		listener.changed(effect.name(), voice, "active");
	}

	// Match the module player: unused by music, then music, then lower-priority effects.
	private int allocate(EffectIR effect) {
		if (!RealtimeAudioPlayer.EffectRuntime.effectControlsVoice(effect)) return 0;
		if (effect.preferredVoice().isEmpty()) {
			for (int v = 3; v >= 1; v--) {
				if (owners[v] == null && !musicVoices.contains(v)) return v;
			}
		}
		int first = effect.preferredVoice().orElse(3);
		int last = effect.preferredVoice().orElse(1);
		for (int v = first; v >= last; v--) if (owners[v] == null) return v;
		if (effect.retriggerMode() == EffectRetriggerMode.STEAL) {
			for (int v = first; v >= last; v--) {
				if (owners[v].effect.priority() < effect.priority()) return v;
			}
		}
		return -1;
	}
}
