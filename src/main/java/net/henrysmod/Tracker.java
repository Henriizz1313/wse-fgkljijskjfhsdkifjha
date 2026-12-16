package net.henrysmod;

import net.minecraft.util.Util;

import java.util.ArrayList;
import java.util.List;

/** Player Tracker: sammelt die Chat-Antwort von /stats und den Inhalt von /ecsee. */
public final class Tracker {
	public static boolean collecting;
	public static long until;
	public static final List<String> lines = new ArrayList<>();
	public static Snap ec;
	public static String ecName = "";

	public static void startStats() {
		lines.clear();
		collecting = true;
		until = Util.getMeasuringTimeMs() + 4000;
	}

	public static void onMessage(String text) {
		if (!collecting || text == null) return;
		if (Util.getMeasuringTimeMs() > until) {
			collecting = false;
			return;
		}
		String t = text.trim();
		if (!t.isEmpty() && lines.size() < 40) lines.add(t);
	}
}
