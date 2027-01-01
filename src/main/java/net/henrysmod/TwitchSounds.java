package net.henrysmod;

import net.minecraft.util.Util;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Zuschauer spielen mit einem Wort im Twitch-Chat einen Sound vom Soundboard ab. */
public final class TwitchSounds {
	/** Ein Wort und sein Sound (steht in der Config). */
	public static final class Entry {
		public String word = "", key = "";
		public float vol = 1f;

		public Entry() {
		}

		public Entry(String word, String key) {
			this.word = word;
			this.key = key;
		}
	}

	/** Bit in sbTwRoles hinter den Rollen aus Twitch.ROLES: jeder darf. */
	public static final int ALL = 1 << Twitch.ROLES.length;
	/** Wer zuletzt was abgespielt hat, für die Einblendung. Rolle -1 = ohne. */
	public static String who = "", word = "", sound = "";
	public static int role = -1;
	public static long at = -60000;
	private static long ready;

	private TwitchSounds() {
	}

	public static List<Entry> defaults() {
		return new ArrayList<>(List.of(new Entry("!airhorn", "s:airhorn"), new Entry("!tada", "s:tada"), new Entry("!lachen", "s:laugh"), new Entry("!boom", "s:boom")));
	}

	public static boolean on() {
		return Config.get().sbTwitch && Config.on("board");
	}

	/** Lautstärke eines Eintrags, 1 = normal. */
	public static float volume(Entry e) {
		return Math.max(0, Math.min(Soundboard.LOUD * Soundboard.LOUD, Config.get().sbTwVol * e.vol));
	}

	/** Neues Wort zu einem Sound, das es noch nicht gibt. */
	public static String fresh(String name) {
		String s = name.toLowerCase(Locale.ROOT).replace("ä", "ae").replace("ö", "oe").replace("ü", "ue").replace("ß", "ss").replaceAll("[^a-z0-9]", "");
		s = "!" + (s.isEmpty() ? "sound" : s.substring(0, Math.min(16, s.length())));
		String w = s;
		for (int i = 2; taken(w, null); i++) w = s + i;
		return w;
	}

	/** Gibt es das Wort schon bei einem anderen Eintrag? „!mc“ gehört dem Giveaway. */
	public static boolean taken(String w, Entry self) {
		if (w.strip().equalsIgnoreCase("!mc")) return true;
		for (Entry e : Config.get().sbTwList) if (e != self && e.word.strip().equalsIgnoreCase(w.strip())) return true;
		return false;
	}

	/** Eine Chat-Nachricht; owner = der Streamer selbst, der darf immer. */
	static void chat(String name, int roles, boolean owner, String msg) {
		if (!on()) return;
		Config c = Config.get();
		String text = msg.replaceAll("[\\x{E0000}\\p{Cntrl}]", "").strip(), first = text.split("\\s+", 2)[0];
		for (Entry e : c.sbTwList) {
			String w = e.word.strip();
			// Wörter ohne Ausrufezeichen zählen nur, wenn sonst nichts in der Nachricht steht
			if (w.isEmpty() || !w.equalsIgnoreCase(w.startsWith("!") ? first : text)) continue;
			if (!owner && (c.sbTwRoles & (roles | ALL)) == 0) return;
			long now = Util.getMeasuringTimeMs();
			if (now < ready) return;
			ready = now + Math.round(c.sbTwWait * 1000);
			who = name;
			word = w;
			sound = Soundboard.name(e.key);
			role = -1;
			for (int i = 0; i < Twitch.ROLES.length; i++) if ((roles >> i & 1) != 0) role = i;
			at = now;
			Soundboard.twitch(e.key, volume(e));
			return;
		}
	}
}
