/**
 * Copyright (c) 2026 Torkild Ulvøy Resheim.
 * SPDX-License-Identifier: EPL-2.0
 */
package net.resheim.sidscore.ir;

import java.util.*;

import org.antlr.v4.runtime.Token;

import net.resheim.sidscore.parser.SIDScoreParser.*;

/** Bind references to syntax, not pitches or events. Each use inherits its caller's state. */
public final class VoicePatterns {
	private static final int MAX_ITEMS = 1_000_000;
	private static final int MAX_DEPTH = 64;

	private final Map<VoiceItemContext, List<VoiceItemContext>> calls = new IdentityHashMap<>();
	private final Map<String, List<VoiceItemContext>> definitions = new LinkedHashMap<>();
	private final Map<String, Size> sizes = new HashMap<>();
	private final Set<String> active = new LinkedHashSet<>();

	private record Size(long items, int depth) {}

	public static VoicePatterns bind(FileContext file) {
		VoicePatterns patterns = new VoicePatterns();
		List<VoiceBlockContext> voices = new ArrayList<>();
		for (var stmt : file.stmt()) {
			patterns.add(stmt.patternDecl(), stmt.voiceBlock(), voices);
		}
		patterns.resolve(voices);
		for (var stmt : file.stmt()) {
			if (stmt.songBlock() == null) continue;
			voices.clear();
			patterns.definitions.clear();
			patterns.sizes.clear();
			for (var inner : stmt.songBlock().songStmt()) {
				patterns.add(inner.patternDecl(), inner.voiceBlock(), voices);
			}
			patterns.resolve(voices);
		}
		return patterns;
	}

	public List<VoiceItemContext> body(VoiceItemContext call) {
		return calls.get(call);
	}

	private void add(PatternDeclContext declaration, VoiceBlockContext voice, List<VoiceBlockContext> voices) {
		if (voice != null) voices.add(voice);
		if (declaration != null && definitions.putIfAbsent(declaration.name.getText(), declaration.voiceItem()) != null)
			throw error(declaration.name, "Duplicate pattern: " + declaration.name.getText());
	}

	private void resolve(List<VoiceBlockContext> voices) {
		for (var entry : definitions.entrySet()) {
			measure(entry.getKey(), entry.getValue().get(0).getStart());
		}
		for (var voice : voices) {
			measureItems(voice.voiceItem());
		}
	}

	private Size measure(String name, Token token) {
		if (sizes.containsKey(name)) return sizes.get(name);
		if (!definitions.containsKey(name)) throw error(token, "Undefined pattern: @" + name);
		if (!active.add(name)) throw error(token, "Recursive pattern: " + String.join(" -> ", active) + " -> " + name);
		if (active.size() > MAX_DEPTH) throw error(token, "Pattern nesting exceeds " + MAX_DEPTH);
		Size size = measureItems(definitions.get(name));
		active.remove(name);
		sizes.put(name, size);
		return size;
	}

	// Check even unused definitions, and bound repeated work before allocating IR.
	private Size measureItems(List<VoiceItemContext> items) {
		long count = 0;
		int depth = 0;
		for (var item : items) {
			count++;
			Size nested = null;
			if (item.AT() != null) {
				String name = item.ID().getText();
				Size target = measure(name, item.getStart());
				calls.put(item, definitions.get(name));
				nested = new Size(target.items, target.depth + 1);
			} else if (item.repeat() != null) {
				nested = measureItems(item.repeat().voiceItem());
			} else if (item.legatoScope() != null) {
				nested = measureItems(item.legatoScope().voiceItem());
			} else if (item.tuplet() != null) {
				nested = measureItems(item.tuplet().voiceItem());
			}
			if (nested != null) {
				int copies = item.repeat() == null ? 1 : Integer.parseInt(item.repeat().REPEAT_END().getText().substring(2));
				count += copies * nested.items;
				depth = Math.max(depth, nested.depth);
			}
			if (depth > MAX_DEPTH) throw error(item.getStart(), "Pattern nesting exceeds " + MAX_DEPTH);
			if (count > MAX_ITEMS && (depth > 0 || !active.isEmpty()))
				throw error(item.getStart(), "Expanded voice exceeds " + MAX_ITEMS + " items");
		}
		return new Size(count, depth);
	}

	private static ScoreBuildingListener.ValidationException error(Token token, String message) {
		return new ScoreBuildingListener.ValidationException(token.getLine(), token.getCharPositionInLine(), message);
	}
}
