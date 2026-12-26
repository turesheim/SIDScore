/**
 * Copyright (c) 2026 Torkild Ulvøy Resheim.
 * SPDX-License-Identifier: EPL-2.0
 */
package net.resheim.sidscore.export;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** One voice's initialization code with instrument-dependent operands kept
 * separate until we know which values actually vary across profiles. */
final class InstrumentInit {
	private final StringBuilder template = new StringBuilder();
	private final List<String> operands = new ArrayList<>();

	void append(String code) {
		template.append(code);
	}

	void operand(String instruction, String value) {
		template.append("  ").append(instruction).append(" %s\n");
		operands.add(value);
	}

	String inline() {
		return template.toString().formatted(operands.stream().map(value -> "#" + value).toArray());
	}

	/** X selects the profile. Equal columns share a table, constant columns
	 * remain immediate operands. No extra zero page or stack is required. */
	static void appendShared(StringBuilder out, String voice, List<InstrumentInit> profiles) {
		String template = profiles.getFirst().template.toString();
		if (profiles.stream().anyMatch(p -> !template.contentEquals(p.template))) {
			throw new IllegalStateException("Instrument initialization templates differ");
		}
		Map<List<String>, String> tables = new LinkedHashMap<>();
		List<String> args = new ArrayList<>();
		for (int i = 0; i < profiles.getFirst().operands.size(); i++) {
			int column = i;
			List<String> values = profiles.stream().map(p -> p.operands.get(column)).toList();
			if (values.stream().allMatch(values.getFirst()::equals)) {
				args.add("#" + values.getFirst());
			} else {
				String label = tables.computeIfAbsent(values, key -> voice + "_values_" + tables.size());
				args.add(label + ",x");
			}
		}
		out.append(voice).append("_init_instrument:\n").append(template.formatted(args.toArray())).append("  rts\n");
		tables.forEach((values, name) -> out.append(name).append(": .byte ").append(String.join(", ", values)).append('\n'));
	}
}
