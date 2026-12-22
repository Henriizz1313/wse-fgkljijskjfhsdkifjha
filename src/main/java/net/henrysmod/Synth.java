package net.henrysmod;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Eigene Sounds, komplett berechnet (keine Dateien): Bässe, Klingen, Glocken, Retro-Töne und Klicks. */
public final class Synth {
	public static final int RATE = 44100;
	private static final double TAU = Math.PI * 2;
	private static final Map<String, short[]> PCM = new ConcurrentHashMap<>();
	private static final Map<String, float[]> WAVES = new ConcurrentHashMap<>();

	private final float[] b;
	private int seed = 12345;

	private Synth(double sec) {
		b = new float[(int) (sec * RATE)];
	}

	// ------------------------------------------------------------ Bausteine

	private float rnd() {
		seed = seed * 1103515245 + 12345;
		return ((seed >> 16) & 0x7FFF) / 16383.5f - 1f;
	}

	private static double env(double t, double a, double d) {
		return t < a ? t / a : Math.exp(-(t - a) / d);
	}

	/** Ton, dessen Höhe von f0 nach f1 gleitet; wave 0 = Sinus, 1 = Rechteck, 2 = Säge, 3 = Dreieck. */
	private Synth tone(double at, double f0, double f1, double tau, double amp, double a, double d, int wave) {
		double ph = 0;
		for (int i = (int) (at * RATE); i < b.length; i++) {
			double t = i / (double) RATE - at, e = env(t, a, d);
			if (t > a && e < 1e-4) break;
			ph += (f1 + (f0 - f1) * Math.exp(-t / tau)) / RATE;
			double p = ph - Math.floor(ph), v = switch (wave) {
				case 1 -> p < 0.5 ? 0.6 : -0.6;
				case 2 -> p * 1.4 - 0.7;
				case 3 -> Math.abs(p * 4 - 2) - 1;
				default -> Math.sin(p * Math.PI * 2);
			};
			b[i] += (float) (v * amp * e);
		}
		return this;
	}

	/** Rauschen durch einen Bandfilter, dessen Mitte von f0 nach f1 gleitet; q = Schärfe (0,1 scharf … 1,5 weich). */
	private Synth noise(double at, double f0, double f1, double tau, double q, double amp, double a, double d, boolean low) {
		double lo = 0, bp = 0;
		for (int i = (int) (at * RATE); i < b.length; i++) {
			double t = i / (double) RATE - at, e = env(t, a, d);
			if (t > a && e < 1e-4) break;
			double f = 2 * Math.sin(Math.PI * Math.min(9000, f1 + (f0 - f1) * Math.exp(-t / tau)) / RATE);
			lo += f * bp;
			bp += f * (rnd() - lo - q * bp);
			b[i] += (float) ((low ? lo : bp) * amp * e);
		}
		return this;
	}

	/** Glocke/Metall: mehrere Teiltöne, die hohen verklingen schneller. */
	private Synth bell(double at, double f, double amp, double d, double... ratio) {
		for (int k = 0; k < ratio.length; k++) tone(at, f * ratio[k], f * ratio[k], 1, amp / (1 + k * 0.7), 0.001, d / (1 + k * 0.55), 0);
		return this;
	}

	/** Frequenzmodulation: glasige, metallische Töne. */
	private Synth fm(double at, double f, double ratio, double index, double amp, double d) {
		for (int i = (int) (at * RATE); i < b.length; i++) {
			double t = i / (double) RATE - at, e = env(t, 0.002, d);
			if (t > 0.01 && e < 1e-4) break;
			b[i] += (float) (Math.sin(2 * Math.PI * f * t + index * Math.exp(-t / (d * 0.5)) * Math.sin(2 * Math.PI * f * ratio * t)) * amp * e);
		}
		return this;
	}

	private Synth drive(double k) {
		for (int i = 0; i < b.length; i++) b[i] = (float) Math.tanh(b[i] * k);
		return this;
	}

	/** Raumklang aus vier Echos mit Rückkopplung. */
	private Synth room(double mix, double len) {
		int[] dl = {1557, 1277, 1931, 2203};
		float[] wet = new float[b.length];
		for (int n : dl) {
			float[] z = new float[n];
			float lp = 0, fb = (float) Math.pow(0.001, n / (len * RATE));
			for (int i = 0, k = 0; i < b.length; i++, k = (k + 1) % n) {
				float y = z[k];
				lp += (y - lp) * 0.45f;
				z[k] = b[i] + lp * fb;
				wet[i] += y * 0.35f;
			}
		}
		for (int i = 0; i < b.length; i++) b[i] += (float) (wet[i] * mix);
		return this;
	}

	/** Gleichanteil weg, Ende ausblenden, auf gleiche Lautheit bringen. */
	private short[] done() {
		float hp = 0, px = 0;
		for (int i = 0; i < b.length; i++) {
			float x = b[i];
			hp = 0.9965f * (hp + x - px);
			px = x;
			b[i] = hp;
		}
		int fade = Math.min(b.length / 4, RATE / 25), win = RATE / 20;
		for (int i = 0; i < fade; i++) b[b.length - 1 - i] *= i / (float) fade;
		double peak = 1e-6, loud = 1e-9;
		for (int i = 0; i < b.length; i += win) {
			double s = 0;
			for (int k = i; k < Math.min(b.length, i + win); k++) {
				s += b[k] * b[k];
				peak = Math.max(peak, Math.abs(b[k]));
			}
			loud = Math.max(loud, Math.sqrt(s / win));
		}
		double g = Math.min(0.92 / peak, 0.30 / loud);
		short[] o = new short[b.length];
		for (int i = 0; i < b.length; i++) o[i] = (short) Math.round(Math.max(-1, Math.min(1, b[i] * g)) * 32000);
		return o;
	}

	// ------------------------------------------------------------ Die Sounds

	/** Tonfolge: wave wie bei tone, step = Abstand, d = Ausklang der Töne, last = Ausklang des letzten. */
	private static Synth melody(double sec, int wave, double step, double d, double last, double... f) {
		Synth s = new Synth(sec);
		for (int i = 0; i < f.length; i++) {
			double k = i == f.length - 1 ? last : d;
			s.tone(i * step, f[i], f[i], 1, 0.45, 0.003, k, wave).tone(i * step, f[i] * 2, f[i] * 2, 1, 0.1, 0.003, k * 0.7, 0);
		}
		return s;
	}

	/** Gezupfte Saiten (Karplus-Strong), nacheinander im Abstand step. */
	private static Synth pluck(double sec, double step, double... f) {
		Synth s = new Synth(sec);
		for (int k = 0; k < f.length; k++) {
			int n = Math.max(2, (int) Math.round(RATE / f[k]));
			float[] z = new float[n];
			for (int i = 0; i < n; i++) z[i] = s.rnd() * 0.5f;
			for (int i = 1; i < n; i++) z[i] = (z[i] + z[i - 1]) * 0.5f;
			for (int i = (int) (k * step * RATE), j = 0; i < s.b.length; i++, j = (j + 1) % n) {
				float v = z[j];
				z[j] = 0.4985f * (v + z[(j + 1) % n]);
				s.b[i] += v;
			}
		}
		return s;
	}

	private static Synth chimes(double sec, double step, double... f) {
		Synth s = new Synth(sec);
		for (int i = 0; i < f.length; i++) s.bell(i * step, f[i], 0.5, 0.22, 1, 3.01, 5.2);
		return s.room(0.35, 1.0);
	}

	private static Synth crush(Synth s, int hold, int steps) {
		for (int i = 0; i < s.b.length; i++) s.b[i] = Math.round(s.b[i - i % hold] * steps) / (float) steps;
		return s;
	}

	private static Synth rocks() {
		Synth s = new Synth(1.3);
		double at = 0;
		for (int i = 0; i < 15; i++) {
			double f = 260 + (i * 173) % 520, a = 1.0 - i * 0.05;
			s.noise(at, f * 5, f * 2, 0.02, 0.6, a, 0.0006, 0.016, false).tone(at, f, f * 0.5, 0.02, a * 0.7, 0.0008, 0.03, 0);
			at += 0.035 + (i * 7 % 5) * 0.012;
		}
		return s.noise(0, 300, 120, 0.3, 0.8, 0.8, 0.02, 0.35, true).drive(1.4).room(0.3, 0.8);
	}

	private static Synth fairy() {
		Synth s = new Synth(1.6);
		double[] f = {2093, 2349, 2637, 3136, 3520, 4186, 4699};
		for (int i = 0; i < 16; i++) s.bell(i * 0.045, f[(i * 3 + i / 4) % 7], 0.32 - i * 0.012, 0.14, 1, 2.76);
		return s.room(0.6, 1.3);
	}

	private static Synth zap() {
		Synth s = new Synth(0.9);
		for (int i = 0; i < 11; i++) s.noise(i * 0.028 + (i * 5 % 3) * 0.007, 2400 + i * 977 % 5200, 1500, 0.02, 0.2, 1.1 - i * 0.07, 0.0005, 0.012, false);
		return s.tone(0, 118, 112, 1, 0.5, 0.002, 0.12, 2).tone(0, 1900, 240, 0.05, 0.4, 0.001, 0.09, 1).drive(1.8).room(0.35, 0.8);
	}

	private static Synth heal() {
		Synth s = new Synth(1.6);
		double[] f = {523, 659, 784, 1047, 1319};
		for (int i = 0; i < f.length; i++) s.tone(i * 0.08, f[i], f[i], 1, 0.35, 0.03, 0.30, 0).tone(i * 0.08, f[i] * 2, f[i] * 2, 1, 0.12, 0.03, 0.22, 3);
		return s.noise(0.1, 4000, 8000, 0.3, 0.4, 0.08, 0.2, 0.2, false).room(0.6, 1.4);
	}

	private static Synth starfall() {
		Synth s = new Synth(1.7);
		for (int i = 0; i < 9; i++) {
			double f = 4600 - i * 330, at = i * 0.095;
			s.tone(at, f, f * 0.55, 0.12, 0.3, 0.003, 0.09, 0).bell(at + 0.05, f * 0.5, 0.16, 0.13, 1, 2.01);
		}
		return s.room(0.65, 1.4);
	}

	private static Synth beat() {
		Synth s = new Synth(1.5);
		for (double at : new double[]{0, 0.50, 0.62}) s.tone(at, 190, 48, 0.025, 1.1, 0.001, 0.13, 0);
		for (double at : new double[]{0.25, 0.75}) s.noise(at, 2600, 1800, 0.03, 0.9, 0.9, 0.0008, 0.05, false).tone(at, 240, 170, 0.02, 0.5, 0.001, 0.04, 3);
		for (int i = 0; i < 8; i++) s.noise(i * 0.125, 8200, 8200, 1, 0.5, 0.28, 0.0005, 0.012, false);
		return s.tone(1.0, 190, 41, 0.03, 1.2, 0.001, 0.2, 0).noise(1.0, 6000, 4000, 0.1, 0.6, 0.5, 0.001, 0.14, false).drive(1.5);
	}

	private static Synth roll() {
		Synth s = new Synth(1.5);
		for (int i = 0; i < 22; i++) s.noise(i * 0.042, 2400, 1700, 0.02, 0.9, 0.25 + i * 0.03, 0.0008, 0.022, false).tone(i * 0.042, 210, 170, 0.02, 0.15 + i * 0.015, 0.001, 0.02, 3);
		return s.noise(0.93, 7000, 5200, 0.2, 0.7, 1.0, 0.001, 0.16, false).tone(0.93, 160, 50, 0.03, 1.1, 0.001, 0.13, 0).room(0.25, 0.7);
	}

	private static Synth sleigh() {
		Synth s = new Synth(1.3);
		for (int i = 0; i < 6; i++) {
			double at = i * 0.15, a = i % 2 == 0 ? 0.5 : 0.3;
			for (int k = 0; k < 4; k++) s.bell(at + k * 0.007, 4100 + k * 397, a * 0.6, 0.05, 1, 1.31, 1.73);
			s.noise(at, 8600, 7600, 0.03, 0.5, a * 0.5, 0.001, 0.03, false);
		}
		return s.room(0.25, 0.7);
	}

	/** Feder: Ton, dessen Höhe schnell schwingt und dabei steigt. */
	private static Synth wobble(Synth s, double f0, double f1, double rate, double depth) {
		double ph = 0;
		for (int i = 0; i < s.b.length; i++) {
			double t = i / (double) RATE, dur = s.b.length / (double) RATE, e = env(t, 0.003, 0.22);
			ph += (f0 + (f1 - f0) * t / dur) * (1 + depth * Math.exp(-t * 3) * Math.sin(TAU * rate * (1 + t) * t)) / RATE;
			s.b[i] += (float) ((Math.sin(TAU * ph) + 0.4 * Math.sin(TAU * ph * 3) + 0.2 * Math.sin(TAU * ph * 5)) * e * 0.6);
		}
		return s;
	}

	private static Synth fart() {
		Synth s = new Synth(0.8);
		double ph = 0;
		float lp = 0;
		for (int i = 0; i < s.b.length; i++) {
			double t = i / (double) RATE, e = Math.min(1, t / 0.02) * Math.max(0, 1 - t / 0.62);
			ph += (88 - 34 * t + 13 * Math.sin(t * 61) + 7 * Math.sin(t * 137)) / RATE;
			double p = ph - Math.floor(ph);
			lp += ((float) ((p < 0.32 ? 1 : -0.35) + s.rnd() * 0.3) - lp) * 0.14f;
			s.b[i] = (float) (lp * e);
		}
		return s.drive(1.8);
	}

	private static Synth sad() {
		Synth s = new Synth(1.9);
		double[] f = {294, 277, 262, 247};
		for (int k = 0; k < f.length; k++) {
			double at = k * 0.3, len = k == 3 ? 0.75 : 0.27, ph = 0;
			float lp = 0;
			for (int i = (int) (at * RATE); i < Math.min(s.b.length, (int) ((at + len) * RATE)); i++) {
				double t = i / (double) RATE - at, e = Math.min(1, t / 0.03) * Math.min(1, (len - t) / 0.06);
				ph += f[k] * (1 + (k == 3 ? 0.035 * Math.sin(t * 34) : 0)) / RATE;
				double p = ph - Math.floor(ph), open = 0.05 + 0.16 * Math.sin(Math.PI * Math.min(1, t / len));
				lp += (float) (((p * 2 - 1) - lp) * open);
				s.b[i] += (float) (lp * e);
			}
		}
		return s.drive(1.5).room(0.2, 0.6);
	}

	/**
	 * Tastatur-Anschlag, id = "ck_" + Tastatur + "_" + Art + Nummer. Art: d = Taste, b = große Taste (Leertaste, Enter), u = Loslassen,
	 * n = Ton einer Tonleiter. Aufbau: Kontakt, Aufschlag auf der Platte, Nachklang des Gehäuses.
	 */
	private static Synth keyboard(String id) {
		String[] p = id.split("_");
		char kind = p[2].charAt(0);
		int n = Integer.parseInt(p[2].substring(1));
		boolean big = kind == 'b', up = kind == 'u';
		// jede Nummer klingt ein wenig anders, wie echte Tasten
		double v = (1 + 0.035 * (n % 4 - 1.5)) * (big ? 0.74 : up ? 1.32 : 1), l = big ? 1.45 : up ? 0.55 : 1;
		Synth s = new Synth(p[1].equals("kalimba") || p[1].equals("piano") ? 0.9 : big ? 0.34 : 0.24);
		s.seed = 777 + n * 7919 + kind * 131;
		double hit = up ? 0 : 0.005;
		switch (p[1]) {
			case "cream" -> s.noise(0, 2600 * v, 1700 * v, 0.004, 0.6, 0.34, 0.0006, 0.0035 * l, false).noise(hit, 1250 * v, 950 * v, 0.008, 0.4, 0.38, 0.0008, 0.007 * l, false).noise(hit, 620 * v, 430 * v, 0.012, 0.28, 1.0, 0.0012, 0.015 * l, false)
				.tone(hit, 300 * v, 215 * v, 0.012, 0.75, 0.0012, 0.020 * l, 0).tone(hit, 640 * v, 560 * v, 0.02, 0.22, 0.001, 0.012 * l, 0).room(0.07, 0.10);
			case "thock" -> s.noise(0, 1700 * v, 1000 * v, 0.004, 0.9, 0.14, 0.0006, 0.003 * l, false).noise(hit, 380 * v, 230 * v, 0.016, 0.3, 1.0, 0.0012, 0.022 * l, false)
				.tone(hit, 190 * v, 128 * v, 0.018, 1.0, 0.0014, 0.034 * l, 0).room(0.09, 0.13);
			case "marble" -> s.noise(0, 4200 * v, 3000 * v, 0.004, 0.6, 0.22, 0.0004, 0.002 * l, false).tone(hit, 980 * v, 930 * v, 0.01, 0.7, 0.0008, 0.011 * l, 0)
				.tone(hit, 1540 * v, 1500 * v, 0.01, 0.35, 0.0006, 0.008 * l, 0).noise(hit, 900 * v, 700 * v, 0.01, 0.25, 0.7, 0.0008, 0.011 * l, false).tone(hit, 330 * v, 270 * v, 0.01, 0.3, 0.001, 0.014 * l, 0);
			case "linear" -> s.noise(0, 3600 * v, 2200 * v, 0.005, 0.7, 0.4, 0.0005, 0.0035 * l, false).noise(hit, 1250 * v, 850 * v, 0.008, 0.4, 0.9, 0.0008, 0.009 * l, false).tone(hit, 420 * v, 300 * v, 0.01, 0.4, 0.001, 0.013 * l, 0);
			case "tactile" -> s.noise(0, 2900 * v, 2100 * v, 0.004, 0.5, 0.6, 0.0004, 0.0028 * l, false).noise(hit + 0.006, 980 * v, 640 * v, 0.01, 0.35, 1.0, 0.0008, 0.012 * l, false)
				.tone(hit + 0.006, 350 * v, 250 * v, 0.01, 0.55, 0.001, 0.016 * l, 0);
			case "clicky" -> s.bell(0, 4100 * v, 0.55, 0.0045 * l, 1, 1.47, 1.93).noise(0, 6200 * v, 4800 * v, 0.004, 0.4, 0.9, 0.0002, 0.0022 * l, false)
				.noise(up ? 0.004 : 0.013, 1500 * v, 1000 * v, 0.008, 0.4, 0.8, 0.0006, 0.009 * l, false).tone(up ? 0.004 : 0.013, 430 * v, 320 * v, 0.01, 0.35, 0.001, 0.012 * l, 0);
			case "silent" -> s.noise(0, 900 * v, 420 * v, 0.01, 0.9, 0.9, 0.0025, 0.012 * l, true).tone(0, 170 * v, 120 * v, 0.015, 0.6, 0.003, 0.018 * l, 0);
			case "typer" -> s.noise(0, 5600 * v, 2600 * v, 0.006, 0.5, 1.1, 0.0003, 0.006 * l, false).bell(0, 1900 * v, 0.25, 0.018 * l, 1, 2.3, 3.6).tone(0, 260 * v, 140 * v, 0.01, 0.5, 0.0005, 0.014 * l, 0)
				.noise(up ? 0.01 : 0.03, 3200 * v, 2400 * v, 0.01, 0.4, 0.35, 0.0004, 0.004, false).bell(big ? 0.02 : 1, 2637, 0.35, 0.10, 1, 2.01);
			case "alu" -> s.noise(0, 3900 * v, 2700 * v, 0.005, 0.5, 0.5, 0.0004, 0.003 * l, false).noise(hit, 1100 * v, 800 * v, 0.01, 0.35, 0.9, 0.0008, 0.010 * l, false)
				.bell(hit, 1720 * v, 0.22, 0.045 * l, 1, 1.58, 2.31).tone(hit, 380 * v, 290 * v, 0.01, 0.4, 0.001, 0.015 * l, 0).room(0.12, 0.2);
			case "wood" -> s.bell(hit, 610 * v, 0.7, 0.020 * l, 1, 2.57, 4.1).noise(0, 2200 * v, 1400 * v, 0.008, 0.7, 0.4, 0.0005, 0.004 * l, false).noise(hit, 520 * v, 420 * v, 0.01, 0.3, 0.5, 0.001, 0.014 * l, false);
			case "dome" -> s.noise(0, 800 * v, 520 * v, 0.012, 0.6, 1.0, 0.002, 0.013 * l, false).tone(0.003, 260 * v, 165 * v, 0.014, 0.85, 0.002, 0.024 * l, 0).noise(0.016, 1500 * v, 1100 * v, 0.01, 0.7, 0.18, 0.001, 0.006 * l, false);
			case "office" -> s.noise(0, 2600 * v, 1700 * v, 0.006, 0.7, 0.9, 0.0008, 0.007 * l, false).noise(0.009, 1300 * v, 900 * v, 0.01, 0.7, 0.8, 0.001, 0.010 * l, false).noise(0.020, 3400 * v, 2900 * v, 0.01, 0.6, 0.25, 0.0006, 0.004 * l, false);
			case "bubble" -> s.tone(0, 340 * v, 1050 * v, 0.030, 0.8, 0.002, 0.020 * l, 0);
			case "rain" -> s.tone(0, 1900 * v, 1150 * v, 0.010, 0.4, 0.001, 0.011 * l, 0).tone(0.018, 760 * v, 1500 * v, 0.030, 0.6, 0.002, 0.020 * l, 0).room(0.25, 0.25);
			case "bit" -> s.tone(0, 880 * v, 440 * v, 0.012, 0.5, 0.0005, 0.018 * l, 1).noise(0, 5000 * v, 3000 * v, 0.01, 0.7, 0.2, 0.0004, 0.004, false);
			case "laser" -> s.tone(0, 2500 * v, 320 * v, 0.022, 0.5, 0.0008, 0.024 * l, 3).tone(0, 1250 * v, 160 * v, 0.022, 0.3, 0.0008, 0.024 * l, 1);
			case "piano" -> {
				double f = note(kind == 'n' ? n - 5 : big ? -5 : 4, 261.63);
				s.tone(0, f, f, 1, 0.7, 0.002, 0.20, 3).tone(0, f * 2.003, f * 2.003, 1, 0.22, 0.002, 0.11, 0).tone(0, f * 3.01, f * 3.01, 1, 0.09, 0.002, 0.07, 0).noise(0, 1500, 900, 0.01, 0.9, 0.12, 0.0006, 0.004, false).room(0.15, 0.5);
			}
			case "kalimba" -> {
				double f = note(kind == 'n' ? n - 5 : big ? -5 : 4, 392.0);
				s.tone(0, f, f, 1, 0.8, 0.0015, 0.16, 0).tone(0, f * 5.4, f * 5.4, 1, 0.16, 0.001, 0.018, 0).noise(0, 2600, 1800, 0.006, 0.7, 0.22, 0.0005, 0.004, false).room(0.2, 0.5);
			}
			default -> s.noise(0, 1500 * v, 900 * v, 0.01, 0.6, 1, 0.001, 0.01 * l, false);
		}
		// große Tasten klappern leicht nach (Stabilisator)
		if (big && !p[1].matches("bubble|rain|bit|laser|piano|kalimba|silent|dome")) s.noise(0.014, 1900, 1500, 0.01, 0.6, 0.16, 0.0008, 0.005, false);
		return s;
	}

	/** Pentatonik: klingt immer schön, egal in welcher Reihenfolge getippt wird. */
	private static double note(int n, double base) {
		int[] st = {0, 2, 4, 7, 9};
		return base * Math.pow(2, Math.floorDiv(n, 5) + st[Math.floorMod(n, 5)] / 12.0);
	}

	private static Synth build(String id) {
		if (id.startsWith("ck_")) return keyboard(id);
		switch (id) {
			case "bassdrop": return new Synth(0.9).tone(0, 230, 41, 0.07, 1, 0.002, 0.26, 0).noise(0, 3000, 900, 0.02, 0.8, 0.5, 0.001, 0.02, false).drive(2.2);
			case "punch": return new Synth(0.35).tone(0, 260, 58, 0.025, 1.1, 0.001, 0.075, 0).noise(0, 2600, 700, 0.02, 0.9, 1.1, 0.001, 0.03, false).noise(0.012, 500, 260, 0.03, 1.1, 0.7, 0.001, 0.05, true).drive(2.4);
			case "quake": return new Synth(1.5).tone(0, 95, 34, 0.12, 1, 0.004, 0.42, 0).noise(0, 420, 110, 0.25, 0.8, 1.4, 0.01, 0.4, true).tone(0.05, 41, 37, 0.4, 0.6, 0.03, 0.5, 3).drive(1.8).room(0.3, 0.9);
			case "cannon": return new Synth(1.3).noise(0, 5200, 220, 0.07, 0.9, 1.6, 0.001, 0.16, true).tone(0, 150, 38, 0.06, 1.1, 0.001, 0.24, 0).drive(2.6).room(0.55, 1.1);
			case "thunder": {
				Synth s = new Synth(1.9);
				double[] at = {0, 0.045, 0.10, 0.19, 0.33};
				for (int i = 0; i < at.length; i++) s.noise(at[i], 6500 - i * 900, 300, 0.05, 0.8, 1.2 - i * 0.18, 0.001, 0.05 + i * 0.03, false);
				return s.noise(0.05, 500, 90, 0.4, 0.8, 1.5, 0.03, 0.5, true).drive(1.6).room(0.6, 1.6);
			}
			case "katana": return new Synth(0.95).noise(0, 1800, 7800, 0.09, 0.35, 0.9, 0.055, 0.045, false).bell(0.075, 3150, 0.42, 0.26, 1, 1.51, 2.03, 2.47).noise(0.07, 7000, 5000, 0.05, 0.5, 0.5, 0.001, 0.02, false).room(0.35, 0.8);
			case "clash": return new Synth(0.9).noise(0, 6000, 3800, 0.03, 0.6, 1.0, 0.001, 0.022, false).bell(0, 1420, 0.5, 0.20, 1, 1.59, 2.31, 3.17, 4.23).bell(0.028, 1810, 0.28, 0.16, 1, 1.43, 2.6).room(0.25, 0.7);
			case "anvil": return new Synth(1.1).bell(0, 610, 0.6, 0.30, 1, 2.76, 4.12, 5.40, 8.93).noise(0, 4200, 2600, 0.02, 0.7, 0.8, 0.001, 0.014, false).tone(0, 190, 95, 0.02, 0.7, 0.001, 0.05, 0).room(0.2, 0.7);
			case "dagger": return new Synth(0.4).noise(0, 2500, 8200, 0.05, 0.4, 0.9, 0.03, 0.022, false).bell(0.045, 4300, 0.28, 0.07, 1, 1.4, 1.93);
			case "crystal": {
				Synth s = new Synth(1.3);
				double[] f = {2093, 2637, 3136, 3951, 4186, 5274};
				for (int i = 0; i < 9; i++) s.bell(i * 0.026 + (i * 7 % 5) * 0.006, f[(i * 5 + 2) % 6], 0.34 - i * 0.02, 0.20, 1, 2.01, 2.99);
				return s.noise(0, 8000, 6500, 0.03, 0.6, 0.35, 0.001, 0.02, false).room(0.45, 1.2);
			}
			case "bell": return new Synth(1.6).bell(0, 880, 0.6, 0.50, 0.5, 1, 1.19, 1.5, 2, 2.74, 3.01).room(0.35, 1.3);
			case "magic": {
				Synth s = new Synth(1.2);
				double[] f = {659, 880, 988, 1319, 1760, 1976};
				for (int i = 0; i < f.length; i++) s.fm(i * 0.052, f[i], 3.01, 1.6, 0.42, 0.20);
				return s.noise(0.05, 5000, 9000, 0.3, 0.5, 0.12, 0.18, 0.14, false).room(0.5, 1.2);
			}
			case "portal": return new Synth(1.2).tone(0, 90, 520, 0.35, 0.5, 0.12, 0.28, 2).tone(0, 92, 527, 0.35, 0.5, 0.12, 0.28, 2).noise(0, 400, 4200, 0.3, 0.3, 0.5, 0.2, 0.2, false).tone(0.32, 1040, 780, 0.2, 0.3, 0.02, 0.2, 0).room(0.6, 1.1);
			case "ice": {
				Synth s = new Synth(0.9);
				for (int i = 0; i < 14; i++) s.noise(i * i * 0.0021, 4200 + i * 310 % 3100, 5200, 0.02, 0.25, 1.0 - i * 0.05, 0.0005, 0.008 + i % 3 * 0.006, false);
				return s.bell(0, 3520, 0.22, 0.13, 1, 1.35, 1.72).bell(0.07, 4700, 0.16, 0.12, 1, 1.41).room(0.3, 0.7);
			}
			case "angel": {
				Synth s = new Synth(1.7);
				for (double f : new double[]{523.25, 659.25, 783.99, 1046.5})
					for (double det : new double[]{0.997, 1, 1.004}) s.tone(0, f * det, f * det, 1, 0.16, 0.10, 0.42, 3).tone(0, f * det * 2, f * det * 2, 1, 0.05, 0.12, 0.3, 0);
				return s.bell(0, 2093, 0.18, 0.3, 1, 2).room(0.7, 1.6);
			}
			case "headshot": return new Synth(0.6).bell(0, 1976, 0.55, 0.14, 1, 1.5, 2.01).noise(0, 7000, 4000, 0.02, 0.6, 0.7, 0.0005, 0.012, false).tone(0, 210, 80, 0.02, 0.8, 0.001, 0.045, 0).drive(1.3);
			case "coin": return new Synth(0.75).tone(0, 987.8, 987.8, 1, 0.5, 0.001, 0.05, 1).tone(0.075, 1318.5, 1318.5, 1, 0.55, 0.001, 0.19, 1).tone(0.075, 2637, 2637, 1, 0.12, 0.001, 0.12, 0);
			case "powerup": {
				Synth s = new Synth(0.75);
				double[] f = {392, 523, 659, 784, 1047, 1319};
				for (int i = 0; i < f.length; i++) s.tone(i * 0.055, f[i], f[i], 1, 0.42, 0.002, i == f.length - 1 ? 0.14 : 0.035, 1);
				return s;
			}
			case "laser": return new Synth(0.45).tone(0, 3200, 170, 0.055, 0.7, 0.001, 0.10, 2).tone(0, 3230, 174, 0.055, 0.5, 0.001, 0.09, 1).drive(1.5).room(0.15, 0.4);
			case "bithit": {
				Synth s = new Synth(0.35).tone(0, 520, 70, 0.05, 0.8, 0.001, 0.07, 1).noise(0, 3000, 1200, 0.04, 1.2, 1.0, 0.001, 0.05, false);
				// grobe Auflösung wie bei alten Konsolen
				for (int i = 0; i < s.b.length; i++) s.b[i] = Math.round(s.b[i - i % 7] * 7) / 7f;
				return s;
			}
			case "combo": return new Synth(0.8).fm(0, 784, 2, 1.2, 0.5, 0.09).fm(0.085, 988, 2, 1.2, 0.5, 0.09).fm(0.17, 1319, 2, 1.4, 0.6, 0.20).tone(0.17, 180, 70, 0.03, 0.6, 0.001, 0.06, 0).room(0.2, 0.6);
			case "ko": return new Synth(1.2).tone(0, 210, 46, 0.05, 1.1, 0.001, 0.22, 0).noise(0, 3500, 500, 0.04, 0.9, 0.9, 0.001, 0.05, false).tone(0.10, 587, 294, 0.12, 0.3, 0.004, 0.22, 2).tone(0.10, 440, 220, 0.12, 0.3, 0.004, 0.22, 2).drive(1.7).room(0.35, 0.9);
			case "softclick": return new Synth(0.12).tone(0, 1150, 620, 0.008, 0.8, 0.0008, 0.011, 0).noise(0, 3500, 2500, 0.01, 1.0, 0.25, 0.0005, 0.004, false);
			case "key": return new Synth(0.16).noise(0, 4200, 2600, 0.01, 0.5, 1.0, 0.0004, 0.004, false).tone(0, 420, 240, 0.01, 0.5, 0.0005, 0.012, 0).noise(0.052, 5200, 3600, 0.01, 0.5, 0.55, 0.0004, 0.003, false);
			case "bubble": return new Synth(0.2).tone(0, 330, 1150, 0.045, 0.8, 0.003, 0.030, 0);
			case "wood": return new Synth(0.18).bell(0, 830, 0.8, 0.022, 1, 2.57, 4.1).noise(0, 2200, 1500, 0.01, 0.8, 0.4, 0.0005, 0.004, false);
			case "glasstick": return new Synth(0.4).bell(0, 3136, 0.6, 0.06, 1, 1.5, 2.76);
			case "meteor": return new Synth(1.6).noise(0, 900, 5200, 0.25, 0.5, 0.5, 0.22, 0.05, false).noise(0.26, 4200, 160, 0.08, 0.9, 1.7, 0.001, 0.26, true).tone(0.26, 170, 33, 0.07, 1.2, 0.001, 0.36, 0).drive(2.3).room(0.5, 1.2);
			case "shock": return new Synth(1.1).tone(0, 620, 36, 0.05, 1.0, 0.001, 0.30, 0).tone(0, 640, 39, 0.055, 0.5, 0.001, 0.26, 3).noise(0.02, 1800, 260, 0.12, 0.5, 0.8, 0.02, 0.16, false).drive(1.9).room(0.4, 0.9);
			case "hammer": return new Synth(0.6).noise(0, 3600, 900, 0.015, 0.8, 1.2, 0.0005, 0.02, false).tone(0, 320, 70, 0.02, 1.1, 0.0008, 0.09, 0).bell(0, 420, 0.3, 0.10, 1, 2.2, 3.7).drive(2);
			case "ram": return new Synth(0.7).tone(0, 140, 52, 0.04, 1.2, 0.002, 0.14, 0).bell(0, 210, 0.5, 0.06, 1, 1.6, 2.5, 3.3).noise(0.01, 1400, 400, 0.03, 0.9, 0.9, 0.001, 0.05, true).drive(2.1).room(0.3, 0.6);
			case "rocks": return rocks();
			case "timpani": return new Synth(1.5).tone(0, 118, 98, 0.05, 1, 0.002, 0.42, 0).tone(0, 177, 147, 0.05, 0.5, 0.002, 0.28, 0).tone(0, 236, 196, 0.05, 0.25, 0.002, 0.18, 0).noise(0, 900, 300, 0.02, 0.9, 0.6, 0.001, 0.03, true).room(0.5, 1.3);
			case "draw": return new Synth(0.9).noise(0, 2600, 8600, 0.22, 0.18, 0.8, 0.16, 0.07, false).bell(0.17, 3700, 0.35, 0.24, 1, 1.47, 2.09).room(0.3, 0.7);
			case "sabre": return new Synth(0.6).noise(0, 900, 5200, 0.07, 0.35, 1.0, 0.05, 0.05, false).noise(0.07, 6200, 3000, 0.03, 0.6, 0.7, 0.001, 0.03, false).tone(0.075, 180, 80, 0.02, 0.6, 0.001, 0.04, 0);
			case "double": return new Synth(0.75).noise(0, 1200, 6800, 0.05, 0.35, 0.9, 0.03, 0.03, false).bell(0.045, 2900, 0.35, 0.09, 1, 1.52, 2.4).noise(0.15, 1500, 7800, 0.05, 0.35, 1.0, 0.03, 0.035, false).bell(0.20, 3500, 0.42, 0.16, 1, 1.52, 2.4).room(0.25, 0.6);
			case "axe": return new Synth(0.5).noise(0, 700, 2600, 0.05, 0.5, 0.7, 0.035, 0.03, false).tone(0.05, 240, 85, 0.02, 1.1, 0.0008, 0.07, 0).noise(0.05, 2900, 900, 0.015, 0.8, 1.1, 0.0005, 0.025, false).bell(0.05, 690, 0.3, 0.05, 1, 2.3, 3.9).drive(1.8);
			case "arrow": return new Synth(0.5).noise(0, 5200, 2400, 0.04, 0.25, 0.7, 0.025, 0.02, false).tone(0.055, 300, 130, 0.015, 1, 0.0005, 0.035, 0).tone(0.06, 96, 92, 1, 0.5, 0.002, 0.09, 2).noise(0.055, 2600, 1300, 0.01, 0.7, 0.9, 0.0005, 0.012, false);
			case "scythe": return new Synth(1.0).noise(0, 500, 4200, 0.16, 0.3, 1.0, 0.13, 0.08, false).bell(0.14, 2350, 0.36, 0.30, 1, 1.33, 1.78, 2.51).room(0.5, 1.0);
			case "block": return new Synth(0.7).bell(0, 330, 0.7, 0.11, 1, 1.83, 2.71, 4.4).noise(0, 2400, 900, 0.02, 0.8, 0.9, 0.0005, 0.02, false).tone(0, 160, 90, 0.02, 0.9, 0.001, 0.06, 0).drive(1.5).room(0.2, 0.5);
			case "fairy": return fairy();
			case "fireball": return new Synth(1.1).noise(0, 300, 1900, 0.12, 0.6, 1.0, 0.10, 0.10, false).noise(0.16, 2600, 260, 0.10, 0.8, 1.5, 0.004, 0.20, true).tone(0.16, 130, 48, 0.05, 0.8, 0.002, 0.18, 0).drive(1.7).room(0.35, 0.9);
			case "zap": return zap();
			case "heal": return heal();
			case "ghost": return new Synth(1.6).noise(0, 500, 1300, 0.4, 0.12, 0.6, 0.3, 0.3, false).tone(0.05, 420, 610, 0.4, 0.25, 0.25, 0.32, 0).tone(0.05, 427, 603, 0.4, 0.25, 0.25, 0.32, 0).room(0.9, 1.6);
			case "timestop": return new Synth(1.4).tone(0, 1500, 45, 0.22, 0.6, 0.01, 0.34, 3).noise(0, 6000, 200, 0.2, 0.3, 0.7, 0.02, 0.26, false).bell(0.42, 1568, 0.25, 0.04, 1, 2.7).bell(0.67, 1568, 0.22, 0.04, 1, 2.7).room(0.6, 1.3);
			case "stars": return starfall();
			case "level": return melody(1.2, 1, 0.09, 0.05, 0.3, 523, 523, 523, 698, 880, 1047);
			case "gameover": return melody(1.4, 1, 0.17, 0.10, 0.3, 494, 466, 440, 330);
			case "jump": return new Synth(0.35).tone(0, 260, 900, 0.10, 0.7, 0.002, 0.08, 1);
			case "pixelboom": return crush(new Synth(0.9).noise(0, 3500, 180, 0.12, 1.2, 1.5, 0.001, 0.20, true).tone(0, 190, 40, 0.08, 0.8, 0.001, 0.16, 1), 13, 6);
			case "triple": return new Synth(1.0).bell(0, 1175, 0.4, 0.06, 1, 1.5).bell(0.1, 1480, 0.45, 0.06, 1, 1.5).bell(0.2, 1760, 0.6, 0.26, 1, 1.5, 2).tone(0, 170, 70, 0.02, 0.5, 0.001, 0.04, 0).tone(0.1, 180, 70, 0.02, 0.5, 0.001, 0.04, 0).tone(0.2, 200, 60, 0.03, 0.9, 0.001, 0.09, 0).room(0.3, 0.8);
			case "bonus": return melody(0.8, 1, 0.045, 0.03, 0.14, 1047, 1319, 1568, 2093, 1568, 2093);
			case "alarm": return new Synth(0.8).tone(0, 880, 880, 1, 0.5, 0.004, 0.09, 1).tone(0.18, 660, 660, 1, 0.5, 0.004, 0.09, 1).tone(0.36, 880, 880, 1, 0.5, 0.004, 0.12, 1);
			case "plasma": return new Synth(0.6).tone(0, 1400, 220, 0.09, 0.6, 0.001, 0.12, 3).noise(0, 5200, 900, 0.07, 0.3, 0.8, 0.001, 0.09, false).tone(0, 95, 60, 0.05, 0.6, 0.001, 0.08, 0).drive(1.6).room(0.25, 0.6);
			case "drop": return new Synth(0.35).tone(0, 720, 1650, 0.03, 0.7, 0.002, 0.022, 0).tone(0.07, 980, 2100, 0.03, 0.3, 0.002, 0.018, 0).room(0.3, 0.4);
			case "switch": return new Synth(0.16).noise(0, 3000, 1800, 0.01, 0.6, 1.0, 0.0004, 0.005, false).tone(0, 210, 130, 0.01, 0.7, 0.0005, 0.012, 0).noise(0.03, 5200, 4000, 0.01, 0.5, 0.5, 0.0004, 0.003, false);
			case "typewriter": return new Synth(0.22).noise(0, 5600, 2600, 0.006, 0.5, 1.1, 0.0003, 0.006, false).bell(0, 1900, 0.25, 0.018, 1, 2.3, 3.6).tone(0, 260, 140, 0.01, 0.5, 0.0005, 0.014, 0);
			case "pen": return new Synth(0.2).noise(0, 6400, 4600, 0.01, 0.4, 0.9, 0.0003, 0.0025, false).noise(0.075, 4800, 3600, 0.01, 0.4, 1.0, 0.0003, 0.003, false).bell(0.075, 3900, 0.12, 0.012, 1, 1.6);
			case "pop": return new Synth(0.16).tone(0, 260, 780, 0.018, 0.9, 0.0015, 0.018, 0).noise(0, 1500, 900, 0.01, 0.9, 0.3, 0.0005, 0.004, false);
			case "marble": return new Synth(0.35).bell(0, 2350, 0.6, 0.03, 1, 1.72, 2.63).bell(0.09, 2350, 0.3, 0.02, 1, 1.72).bell(0.145, 2350, 0.16, 0.015, 1, 1.72);
			case "tick": return new Synth(0.12).bell(0, 2700, 0.5, 0.008, 1, 1.9, 3.1).noise(0, 5000, 3800, 0.01, 0.5, 0.6, 0.0003, 0.003, false);
			case "card": return new Synth(0.18).noise(0, 2200, 6200, 0.03, 0.6, 0.8, 0.018, 0.012, false).noise(0.032, 3200, 1500, 0.01, 0.8, 0.8, 0.0005, 0.006, false);
			case "harp": return pluck(1.8, 0.055, 262, 330, 392, 523, 659, 784, 1047).room(0.4, 1.3);
			case "piano": return pluck(1.7, 0, 262, 330, 392, 523).tone(0, 131, 131, 1, 0.4, 0.003, 0.4, 3).room(0.35, 1.2);
			case "musicbox": return chimes(1.7, 0.13, 1319, 1047, 1175, 784, 1047, 1319);
			case "marimba": return new Synth(0.9).bell(0, 523, 0.7, 0.09, 1, 3.93).bell(0.1, 659, 0.7, 0.09, 1, 3.93).bell(0.2, 784, 0.7, 0.13, 1, 3.93).room(0.25, 0.7);
			case "bass808": return new Synth(1.3).tone(0, 180, 49, 0.03, 1.1, 0.002, 0.42, 0).noise(0, 2600, 1800, 0.01, 0.8, 0.3, 0.0005, 0.006, false).drive(2.6);
			case "beat": return beat();
			case "gong": return new Synth(2.2).bell(0, 110, 0.7, 0.75, 1, 1.52, 2.03, 2.74, 3.41, 4.43, 5.7).noise(0, 500, 1900, 0.2, 0.3, 0.35, 0.09, 0.4, false).room(0.5, 1.7);
			case "roll": return roll();
			case "fanfare": return melody(1.3, 2, 0.11, 0.07, 0.34, 392, 392, 392, 523, 659, 784).room(0.35, 0.9);
			case "sleigh": return sleigh();
			case "boing": return wobble(new Synth(0.9), 170, 260, 11, 0.45);
			case "duck": return new Synth(0.45).tone(0, 900, 1500, 0.03, 0.5, 0.008, 0.06, 2).tone(0.13, 1500, 800, 0.05, 0.6, 0.006, 0.07, 2).noise(0, 3000, 3000, 1, 0.3, 0.15, 0.02, 0.1, false);
			case "horn": return new Synth(0.8).tone(0, 311, 311, 1, 0.5, 0.01, 0.07, 2).tone(0, 392, 392, 1, 0.5, 0.01, 0.07, 2).tone(0.2, 311, 311, 1, 0.5, 0.01, 0.16, 2).tone(0.2, 392, 392, 1, 0.5, 0.01, 0.16, 2).drive(1.6);
			case "fart": return fart();
			case "sad": return sad();
			case "cuckoo": return new Synth(1.0).tone(0, 784, 784, 1, 0.7, 0.02, 0.08, 0).tone(0, 1568, 1568, 1, 0.12, 0.02, 0.05, 0).tone(0.28, 622, 622, 1, 0.7, 0.02, 0.12, 0).tone(0.28, 1244, 1244, 1, 0.12, 0.02, 0.07, 0).room(0.3, 0.7);
			case "slip": return new Synth(0.55).tone(0, 300, 2300, 0.16, 0.6, 0.02, 0.10, 0).tone(0, 306, 2330, 0.16, 0.2, 0.02, 0.09, 3);
			case "bonk": return new Synth(0.5).bell(0, 370, 0.8, 0.07, 1, 2.4, 4.6).tone(0, 740, 330, 0.03, 0.6, 0.0008, 0.06, 0).tone(0, 150, 80, 0.02, 0.6, 0.001, 0.05, 0).room(0.2, 0.4);
			default: return new Synth(0.05);
		}
	}

	public static short[] pcm(String id) {
		return PCM.computeIfAbsent(id, k -> build(k).done());
	}

	public static float seconds(String id) {
		short[] p = PCM.get(id);
		return p == null ? 0.6f : p.length / (float) RATE;
	}

	/** Kurvenbild mit n Balken (0..1); null, solange noch gerechnet wird. */
	public static float[] wave(String id, int n) {
		float[] w = WAVES.get(id);
		if (w == null) net.henrysmod.gui.Previews.later("synth|" + id, () -> {
			short[] p = pcm(id);
			// Stille am Ende nicht zeigen
			int end = p.length;
			while (end > n && Math.abs(p[end - 1]) < 260) end--;
			float[] o = new float[n];
			for (int i = 0; i < n; i++) {
				double s = 0;
				int a = (int) ((long) end * i / n), z = Math.max(a + 1, (int) ((long) end * (i + 1) / n));
				for (int k = a; k < z; k++) s = Math.max(s, Math.abs(p[k]) / 32000.0);
				o[i] = (float) Math.pow(s, 0.7);
			}
			WAVES.put(id, o);
		});
		return w;
	}

	static ByteBuffer buffer(String id) {
		short[] p = pcm(id);
		ByteBuffer bb = ByteBuffer.allocateDirect(p.length * 2).order(ByteOrder.nativeOrder());
		bb.asShortBuffer().put(p);
		return bb;
	}

	/** Fertiger Klang für die Minecraft-Soundausgabe. */
	public static net.minecraft.client.sound.StaticSound sound(String id) {
		return new net.minecraft.client.sound.StaticSound(buffer(id), new javax.sound.sampled.AudioFormat(RATE, 16, 1, true, ByteOrder.nativeOrder() == ByteOrder.BIG_ENDIAN));
	}
}
