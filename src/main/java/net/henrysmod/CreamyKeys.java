package net.henrysmod;

import net.henrysmod.gui.CreamyKeysScreen;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.util.Util;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;

/** Tastatur-Sounds: spielt bei jedem Tastendruck den eingestellten Klang. Die Klänge berechnen {@link KeySynth} und {@link Synth}. */
public final class CreamyKeys {
	/** Maustasten zählen als Tasten ab dieser Nummer. */
	public static final int MOUSE = 1000;

	/** id = Kennung in KeySynth, tune = jede Taste hat ihren eigenen Ton. */
	public record Board(String id, String name, String info, boolean tune) {}

	public static final Board[] BOARDS = {
		new Board("cream", "Cremig", "Weich, rund und voll", false),
		new Board("butter", "Butter", "Schmilzt richtig weg", false),
		new Board("milk", "Milchshake", "Rundes, weiches Plopp", false),
		new Board("marsh", "Marshmallow", "Sehr weich, wie auf Watte", false),
		new Board("silk", "Seide", "Leicht, glatt und kurz", false),
		new Board("caramel", "Karamell", "Voll, warm, klingt nach", false),
		new Board("choco", "Schokolade", "Dunkel, tief und cremig", false),
		new Board("thock", "Tiefer Thock", "Satt mit viel Bass", false),
		new Board("marble", "Murmel", "Cremiges, helles Klackern", false),
		new Board("linear", "Linear", "Glatt und schnell", false),
		new Board("tactile", "Taktil", "Kleiner Knick, dann weich", false),
		new Board("clicky", "Clicky", "Klick, dann weich", false),
		new Board("alu", "Alu-Gehäuse", "Warm, klingt nach", false),
		new Board("wood", "Holz", "Warmes Klopfen", false),
		new Board("dome", "Gummi-Dome", "Sanftes Plopp", false),
		new Board("silent", "Leise", "Gedämpft, kaum zu hören", false),
		new Board("office", "Büro", "Einfache Büro-Tastatur", false),
		new Board("typer", "Schreibmaschine", "Typen mit Glöckchen", false),
		new Board("bubble", "Blubb", "Kleine Blasen", false),
		new Board("rain", "Regentropfen", "Tropfen in eine Pfütze", false),
		new Board("bit", "8-Bit", "Wie ein alter Automat", false),
		new Board("laser", "Laser", "Pew pew", false),
		new Board("piano", "Klavier", "Jede Taste ein eigener Ton", true),
		new Board("kalimba", "Kalimba", "Jede Taste ein sanfter Zupfton", true),
	};

	/** Eine Taste auf dem Bild: Nummer, Beschriftung, Lage und Größe in Tastenbreiten. */
	public record Key(int code, String label, float x, float y, float w, float h) {}

	public static final List<Key> KEYS = new ArrayList<>();
	private static final Map<Integer, Key> BY_CODE = new HashMap<>();
	public static final float COLS = 22.5f, ROWS = 6.25f;

	private static void row(float x, float y, Object... k) {
		for (int i = 0; i < k.length; i += 3) {
			float w = ((Number) k[i + 2]).floatValue();
			if (k[i] != null) add((Integer) k[i], (String) k[i + 1], x, y, w, 1);
			x += w;
		}
	}

	private static void add(int code, String label, float x, float y, float w, float h) {
		Key k = new Key(code, label, x, y, w, h);
		KEYS.add(k);
		BY_CODE.put(code, k);
	}

	static {
		row(0, 0, 256, "Esc", 1, null, "", 1, 290, "F1", 1, 291, "F2", 1, 292, "F3", 1, 293, "F4", 1, null, "", .5f, 294, "F5", 1, 295, "F6", 1, 296, "F7", 1, 297, "F8", 1,
			null, "", .5f, 298, "F9", 1, 299, "F10", 1, 300, "F11", 1, 301, "F12", 1, null, "", .25f, 283, "Druck", 1, 281, "Rollen", 1, 284, "Pause", 1);
		row(0, 1.25f, 96, "^", 1, 49, "1", 1, 50, "2", 1, 51, "3", 1, 52, "4", 1, 53, "5", 1, 54, "6", 1, 55, "7", 1, 56, "8", 1, 57, "9", 1, 48, "0", 1, 45, "ß", 1, 61, "´", 1, 259, "Rück", 2,
			null, "", .25f, 260, "Einfg", 1, 268, "Pos1", 1, 266, "Bild↑", 1, null, "", .25f, 282, "Num", 1, 331, "/", 1, 332, "*", 1, 333, "-", 1);
		row(0, 2.25f, 258, "Tab", 1.5f, 81, "Q", 1, 87, "W", 1, 69, "E", 1, 82, "R", 1, 84, "T", 1, 89, "Z", 1, 85, "U", 1, 73, "I", 1, 79, "O", 1, 80, "P", 1, 91, "Ü", 1, 93, "+", 1, null, "", 1.5f,
			null, "", .25f, 261, "Entf", 1, 269, "Ende", 1, 267, "Bild↓", 1, null, "", .25f, 327, "7", 1, 328, "8", 1, 329, "9", 1);
		row(0, 3.25f, 280, "Fest", 1.75f, 65, "A", 1, 83, "S", 1, 68, "D", 1, 70, "F", 1, 71, "G", 1, 72, "H", 1, 74, "J", 1, 75, "K", 1, 76, "L", 1, 59, "Ö", 1, 39, "Ä", 1, 92, "#", 1);
		row(18.5f, 3.25f, 324, "4", 1, 325, "5", 1, 326, "6", 1);
		row(0, 4.25f, 340, "Shift", 1.25f, 162, "<", 1, 90, "Y", 1, 88, "X", 1, 67, "C", 1, 86, "V", 1, 66, "B", 1, 78, "N", 1, 77, "M", 1, 44, ",", 1, 46, ".", 1, 47, "-", 1, 344, "Shift", 2.75f);
		row(16.25f, 4.25f, 265, "↑", 1);
		row(18.5f, 4.25f, 321, "1", 1, 322, "2", 1, 323, "3", 1);
		row(0, 5.25f, 341, "Strg", 1.25f, 343, "Win", 1.25f, 342, "Alt", 1.25f, 32, "Leertaste", 6.25f, 346, "AltGr", 1.25f, 347, "Win", 1.25f, 348, "Menü", 1.25f, 345, "Strg", 1.25f);
		row(15.25f, 5.25f, 263, "←", 1, 264, "↓", 1, 262, "→", 1);
		row(18.5f, 5.25f, 320, "0", 2, 330, ",", 1);
		add(257, "Enter", 13.75f, 2.25f, 1.25f, 2);
		add(334, "+", 21.5f, 2.25f, 1, 2);
		add(335, "Ent", 21.5f, 4.25f, 1, 2);
		add(MOUSE, "M1", 18.5f, 0, 1.33f, 1);
		add(MOUSE + 2, "M3", 19.83f, 0, 1.33f, 1);
		add(MOUSE + 1, "M2", 21.16f, 0, 1.34f, 1);
	}

	/** Beschriftung nach der echten Tastatur des Spielers (QWERTZ, QWERTY, AZERTY …). */
	public static String label(Key k) {
		if (k.code() < 256 && k.code() != 32) try {
			String n = GLFW.glfwGetKeyName(k.code(), 0);
			if (n != null && !n.isBlank()) return n.length() == 1 && !n.equals("ß") ? n.toUpperCase() : n;
		} catch (Throwable ignored) {
		}
		return k.label();
	}

	public static Key key(int code) {
		return BY_CODE.get(code);
	}

	public static Board board(String id) {
		for (Board b : BOARDS) if (b.id().equals(id)) return b;
		return BOARDS[0];
	}

	/** Wann wurde die Taste zuletzt gedrückt, und ist sie noch unten? Nur für das Licht im Menü. */
	private static final Map<Integer, Long> PRESSED = new HashMap<>();
	private static final Map<Integer, Boolean> DOWN = new HashMap<>();
	private static final Map<Integer, Long> UP_AT = new HashMap<>();

	public static long pressedAt(int code) {
		return PRESSED.getOrDefault(code, -100000L);
	}

	public static boolean down(int code) {
		return DOWN.getOrDefault(code, false);
	}

	/** Echter Tastendruck (action 1 = gedrückt, 0 = losgelassen, 2 = Wiederholung beim Halten). */
	public static void event(int code, int action) {
		if (action == 2 || code < 0) return;
		boolean mouse = code >= MOUSE;
		Screen sc = MinecraftClient.getInstance().currentScreen;
		boolean here = sc instanceof CreamyKeysScreen;
		// im Tastatur-Menü macht die Maus nur die angeklickte Taste
		if (mouse && here) return;
		if (action == 1) {
			PRESSED.put(code, Util.getMeasuringTimeMs());
			DOWN.put(code, true);
		} else DOWN.put(code, false);
		if (!Config.on("keys")) return;
		Config c = Config.get();
		if (mouse && !c.ckMouse) return;
		if (!here && (c.ckWhere == 1 && sc == null || c.ckWhere == 2 && sc != null)) return;
		play(code, action == 1);
	}

	/** Klick auf eine Taste im Menü. */
	public static void tap(int code) {
		long now = Util.getMeasuringTimeMs();
		PRESSED.put(code, now);
		UP_AT.put(code, now + 110);
		DOWN.put(code, true);
		play(code, true);
	}

	/** Angeklickte Tasten im Menü wieder hochkommen lassen. */
	public static void tick() {
		if (UP_AT.isEmpty()) return;
		long now = Util.getMeasuringTimeMs();
		for (Integer code : new ArrayList<>(UP_AT.keySet())) if (UP_AT.get(code) <= now) {
			UP_AT.remove(code);
			DOWN.put(code, false);
			play(code, false);
		}
	}

	public static void reset() {
		UP_AT.clear();
		DOWN.clear();
	}

	/** Art der Taste für den Klang: Leertaste, breite Taste oder normale. */
	private static char kind(int code) {
		if (code == 32) return 'b';
		return code == 257 || code == 259 || code == 340 || code == 344 || code == 335 || code == 320 || code == 334 || code == 280 ? 'm' : 'd';
	}

	private static int cream() {
		return Math.max(0, Math.min(KeySynth.STEPS, Math.round(Config.get().ckCream * KeySynth.STEPS)));
	}

	/** Zuletzt gespielte Fassung je Art, damit nie zweimal hintereinander genau dasselbe kommt. */
	private static final int[] LAST = new int[KeySynth.KINDS.length()];
	private static final Set<String> WARM = ConcurrentHashMap.newKeySet();

	/** Alle Klänge einer Tastatur im Hintergrund vorrechnen, damit jeder Anschlag sofort kommt. */
	private static void warm(Board b, int cream) {
		if (!WARM.add(b.id() + cream)) return;
		Thread t = new Thread(() -> {
			if (b.tune()) for (int i = 0; i < 20; i++) Synth.pcm(KeySynth.id(b.id(), 'n', i, cream));
			else for (int k = 0; k < KeySynth.COUNT.length; k++) for (int i = 0; i < KeySynth.COUNT[k]; i++) Synth.pcm(KeySynth.id(b.id(), KeySynth.KINDS.charAt(k), i, cream));
		}, "henrys-keys");
		t.setDaemon(true);
		t.start();
	}

	/** Eigene Einstellung der Taste oder null. */
	public static Config.KeySet own(int code) {
		return Config.get().ckKeys.get(String.valueOf(code));
	}

	public static String sound(int code) {
		Config.KeySet k = own(code);
		return k == null || k.sound == null || k.sound.isEmpty() ? Config.get().ckSound : k.sound;
	}

	private static void play(int code, boolean down) {
		Config c = Config.get();
		Config.KeySet k = own(code);
		if (k != null && k.mute || !down && !c.ckUp) return;
		String snd = sound(code);
		float vol = c.ckVol * (k == null ? 1f : k.vol), pitch = c.ckPitch * (k == null ? 1f : k.pitch);
		if (vol <= 0.005f) return;
		if (!snd.startsWith("k:")) {
			// Sound Mixer oder eigene Datei: nur beim Drücken
			if (down) SoundMixer.playKey(snd, Math.min(1f, vol), Math.max(0.5f, Math.min(2f, pitch)));
			return;
		}
		Board b = board(snd.substring(2));
		Key at = key(code);
		ThreadLocalRandom r = ThreadLocalRandom.current();
		int cream = cream();
		warm(b, cream);
		if (b.tune()) {
			if (!down) return;
			int n = at == null ? 5 : Math.max(-5, Math.min(14, Math.round(at.x() * 0.6f + (4 - at.y()) * 1.1f)));
			play(KeySynth.id(b.id(), 'n', n + 5, cream), vol, pitch, at, c);
			return;
		}
		// jede Taste hat wie auf einer echten Tastatur ihren festen eigenen Klang, dazu ist jeder Anschlag ein klein wenig anders
		pitch *= 1 + c.ckVary * (0.05f * ((code * 37 % 11) / 5f - 1) + 0.025f * (r.nextFloat() * 2 - 1));
		vol *= 1 - c.ckVary * 0.2f * r.nextFloat();
		if (b.id().equals("silent")) vol *= 0.45f;
		char kind = kind(code);
		if (!down) kind = kind == 'd' ? 'u' : 'v';
		int k0 = KeySynth.KINDS.indexOf(kind), n = r.nextInt(KeySynth.COUNT[k0]);
		if (n == LAST[k0]) n = (n + 1) % KeySynth.COUNT[k0];
		LAST[k0] = n;
		play(KeySynth.id(b.id(), kind, n, cream), down ? vol : vol * 0.34f, pitch, at, c);
	}

	private static void play(String id, float vol, float pitch, Key at, Config c) {
		SynthSound s = new SynthSound(id, Math.min(1f, vol), Math.max(0.5f, Math.min(2f, pitch)));
		if (c.ckPan && at != null) s.pan(((at.x() + at.w() / 2) / COLS - 0.42f) * 1.1f);
		SoundMixer.play(s);
	}
}
