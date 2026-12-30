package net.henrysmod;

/** Töne vom Handy-Modus: Tippen, App auf, App zu, Kamera und die Benachrichtigungen. Alle selbst berechnet. */
public final class PhoneSound {
	/** Benachrichtigungstöne: Kennung im Synth und Name. */
	public static final String[][] TONES = {{"notify", "Zwei-Ton"}, {"msg", "Blubb"}, {"t_glass", "Glas"}, {"t_marimba", "Marimba"}, {"t_drop", "Tropfen"}, {"t_crystal", "Kristall"},
		{"t_retro", "Retro"}, {"t_soft", "Sanft"}, {"t_ping", "Pling"}, {"t_harp", "Harfe"}, {"t_buzz", "Vibration"}, {"t_star", "Sternchen"}};

	private PhoneSound() {
	}

	private static void play(String id, float vol, float pitch) {
		if (vol > 0.004f) SoundMixer.play(new SynthSound("sb_" + id, Math.min(1, vol), pitch));
	}

	public static void tap() {
		play("ph_tap", 0.55f, 0.97f + (float) Math.random() * 0.06f);
	}

	public static void open() {
		play("ph_open", 0.5f, 1);
	}

	public static void back() {
		play("ph_back", 0.45f, 1);
	}

	public static void shutter() {
		play("camera", 0.8f, 1);
	}

	/** Klingeltöne und Töne beim Auflegen: Kennung im Synth und Name. */
	public static final String[][] RINGS = {{"t_marimba", "Marimba"}, {"r_classic", "Klassisch"}, {"r_melody", "Melodie"}, {"r_retro", "Retro"}, {"r_calm", "Ruhig"}, {"r_beat", "Beat"}, {"t_harp", "Harfe"}, {"t_crystal", "Kristall"}, {"t_star", "Sternchen"}, {"t_buzz", "Vibration"}};
	public static final String[][] HANGS = {{"h_beeps", "Drei Töne"}, {"h_down", "Runter"}, {"h_click", "Klack"}, {"h_soft", "Sanft"}, {"h_game", "Spiel vorbei"}, {"", "Kein Ton"}};

	private static String id(String[][] l, int i) {
		return l[Math.floorMod(i, l.length)][0];
	}

	/** Klingeln bei einem Anruf, leiser Freiton beim Anrufen. */
	public static void ring(boolean mine) {
		Config c = Config.get();
		play(mine ? "t_soft" : id(RINGS, c.telRing), mine ? 0.35f : c.telRingVol, 1);
	}

	public static void hang() {
		Config c = Config.get();
		if (!id(HANGS, c.telHang).isEmpty()) play(id(HANGS, c.telHang), c.telRingVol * 0.8f, 1);
	}

	public static void tone() {
		Config c = Config.get();
		play(TONES[Math.floorMod(c.msgTone, TONES.length)][0], c.msgVolume, 1);
	}
}
