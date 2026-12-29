package fi.dy.masa.picktweak.net;

import java.util.function.IntPredicate;

/** 只保护快捷栏。主背包索引不能参与 Java 的位移取模。 */
public final class HotbarPolicy {
	private HotbarPolicy() {}

	public static boolean locked(int mask, int slot) {
		return slot >= 0 && slot < 9 && (mask & (1 << slot)) != 0;
	}

	public static int target(int mask, int selected, IntPredicate empty, boolean swap) {
		int first = -1;
		for (int offset = 0; offset < 9; offset++) {
			int slot = (selected + offset) % 9;
			if (locked(mask, slot)) continue;
			if (empty.test(slot)) return slot;
			if (first < 0) first = slot;
		}
		return swap ? first : -1;
	}
}
