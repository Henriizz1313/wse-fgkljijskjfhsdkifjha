package net.henrysmod;

import java.util.Random;

/** Die Sounds fürs Soundboard, alle berechnet: Hupen, Stimmen, Publikum, Sirenen, Bässe, Wetter und Technik. */
final class SynthBoard {
	private static final int RATE = Synth.RATE;
	private static final double TAU = Math.PI * 2;
	/** Klangfarben der Vokale: je drei Resonanzen in Hertz. */
	private static final double[] A = {760, 1250, 2600}, E = {500, 1850, 2550}, I = {300, 2250, 3000}, O = {470, 850, 2500}, U = {330, 760, 2400};

	private SynthBoard() {
	}

	// ------------------------------------------------------------ Bausteine

	interface Curve {
		double at(double p);
	}

	/** Stimme: Stimmband-Impulse durch drei Resonanzen; hz und Vokal ändern sich über die Dauer. */
	private static Synth voice(Synth s, double at, double len, double amp, Curve hz, double[] from, double[] to, double breath) {
		double ph = 0;
		double[] lo = new double[3], bp = new double[3];
		int a = (int) (at * RATE), n = (int) (len * RATE);
		for (int i = 0; i < n && a + i < s.b.length; i++) {
			double p = i / (double) n, e = Math.min(1, p * len / 0.025) * Math.min(1, (1 - p) * len / 0.06);
			ph += hz.at(p) * (1 + 0.012 * Math.sin(TAU * 5.3 * i / RATE)) / RATE;
			double q = ph - Math.floor(ph), src = (q < 0.4 ? Math.sin(Math.PI * q / 0.4) : 0) - 0.25 + breath * s.rnd(), out = 0;
			for (int k = 0; k < 3; k++) {
				double f = 2 * Math.sin(Math.PI * (from[k] + (to[k] - from[k]) * p) / RATE);
				lo[k] += f * bp[k];
				bp[k] += f * (src - lo[k] - (0.10 + k * 0.03) * bp[k]);
				out += bp[k] * (k == 0 ? 1 : k == 1 ? 0.7 : 0.35);
			}
			s.b[a + i] += (float) (out * e * amp);
		}
		return s;
	}

	private static Synth voice(Synth s, double at, double len, double amp, double f0, double f1, double[] v, double breath) {
		return voice(s, at, len, amp, p -> f0 + (f1 - f0) * p, v, v, breath);
	}

	/** Blechbläser: Säge, deren Helligkeit beim Anblasen aufgeht. */
	private static Synth brass(Synth s, double at, double len, double f0, double f1, double amp, double vib) {
		double ph = 0, ph2 = 0;
		float lp = 0, lp2 = 0;
		int a = (int) (at * RATE), n = (int) (len * RATE);
		for (int i = 0; i < n && a + i < s.b.length; i++) {
			double t = i / (double) RATE, p = i / (double) n, e = Math.min(1, t / 0.03) * Math.min(1, (len - t) / 0.07);
			double f = (f0 + (f1 - f0) * p) * (1 + vib * Math.sin(TAU * 5.5 * t) * Math.min(1, t * 4)) * (1 - 0.03 * Math.exp(-t * 40));
			ph += f / RATE;
			ph2 += f * 1.004 / RATE;
			double v = (ph - Math.floor(ph)) + (ph2 - Math.floor(ph2)) - 1, open = 0.06 + 0.22 * Math.min(1, t / 0.07) * (1 - 0.35 * p);
			lp += (float) ((v - lp) * open);
			lp2 += (float) ((lp - lp2) * 0.5);
			s.b[a + i] += (float) (lp2 * e * amp);
		}
		return s;
	}

	private static Synth hold(Synth s, double at, double len, double amp, int wave, Curve hz) {
		double ph = 0;
		int a = (int) (at * RATE), n = (int) (len * RATE);
		for (int i = 0; i < n && a + i < s.b.length; i++) {
			double p = i / (double) n, e = Math.min(1, p * len / 0.008) * Math.min(1, (1 - p) * len / 0.02);
			ph += hz.at(p) / RATE;
			double q = ph - Math.floor(ph), v = wave == 1 ? (q < 0.5 ? 0.6 : -0.6) : wave == 2 ? q * 1.4 - 0.7 : wave == 3 ? Math.abs(q * 4 - 2) - 1 : Math.sin(TAU * q);
			s.b[a + i] += (float) (v * e * amp);
		}
		return s;
	}

	private static Synth clap(Synth s, double at, double f, double amp) {
		return s.noise(at, f, f * 0.8, 0.01, 0.45, amp, 0.0006, 0.009, false).noise(at + 0.009, f * 0.9, f * 0.7, 0.01, 0.5, amp * 0.6, 0.0006, 0.013, false);
	}

	/** Viele Hände: Dichte und Lautstärke folgen der Kurve. */
	private static Synth hands(Synth s, double at, double len, int n, Curve loud) {
		Random r = new Random(9);
		for (int i = 0; i < n; i++) {
			double p = r.nextDouble();
			if (r.nextDouble() > loud.at(p)) continue;
			clap(s, at + p * len, 900 + r.nextDouble() * 1700, 0.10 + 0.25 * r.nextDouble());
		}
		return s;
	}

	private static Synth crowd(Synth s, double at, double len, int n, double amp, Curve pitch, double[] v0, double[] v1, int seed) {
		Random r = new Random(seed);
		for (int i = 0; i < n; i++) {
			double k = (r.nextBoolean() ? 0.85 : 1.6) * (0.85 + 0.35 * r.nextDouble()), late = r.nextDouble() * 0.14, l = len * (0.75 + 0.25 * r.nextDouble());
			voice(s, at + late, l, amp * (0.5 + 0.5 * r.nextDouble()), p -> pitch.at(p) * k, v0, v1, 0.12);
		}
		return s;
	}

	private static Synth kick(Synth s, double at, double amp) {
		return s.tone(at, 185, 46, 0.026, amp, 0.001, 0.14, 0).noise(at, 3000, 1200, 0.01, 0.8, amp * 0.3, 0.0005, 0.004, false);
	}

	private static Synth snare(Synth s, double at, double amp) {
		return s.noise(at, 3200, 2200, 0.03, 0.9, amp, 0.0008, 0.07, false).tone(at, 230, 165, 0.02, amp * 0.6, 0.001, 0.05, 3);
	}

	private static Synth hat(Synth s, double at, double amp, double d) {
		return s.noise(at, 8600, 8600, 1, 0.5, amp, 0.0005, d, false);
	}

	private static Synth crash(Synth s, double at, double amp, double d) {
		return s.noise(at, 7600, 5200, 0.3, 0.8, amp, 0.001, d, false).bell(at, 417, amp * 0.18, d * 0.6, 1, 1.47, 2.09, 2.56, 3.93);
	}

	/** Langsame Lautstärke-Kurve über den ganzen Klang. */
	private static Synth shape(Synth s, Curve c) {
		for (int i = 0; i < s.b.length; i++) s.b[i] *= (float) c.at(i / (double) s.b.length);
		return s;
	}

	private static double bump(double p, double in, double out) {
		return Math.max(0, Math.min(1, p / in)) * Math.max(0, Math.min(1, (1 - p) / out));
	}

	private static Synth chord(Synth s, double at, double len, double amp, double vib, double... f) {
		for (double x : f) brass(s, at, len, x, x, amp, vib);
		return s;
	}

	/** Lachen aus einzelnen Silben. */
	private static Synth laugh(Synth s, double at, int n, double step, double f, double drop, double amp, double[] v) {
		for (int i = 0; i < n; i++) {
			double k = f * (1 + 0.28 * Math.exp(-i * 0.4)) * Math.pow(drop, i), t = at + i * step * (1 + 0.012 * i);
			s.noise(t - 0.012, 1900, 1500, 0.02, 0.7, amp * 0.14, 0.012, 0.02, false);
			voice(s, t, step * 0.62, amp * (1 - i * 0.05), k * 1.12, k * 0.86, v, 0.12);
		}
		return s;
	}

	private static Synth airhorn(Synth s, double at, double len) {
		for (double f : new double[]{466, 471, 587, 592, 698}) hold(s, at, len, 0.24, 2, p -> f * (1 - 0.05 * Math.exp(-p * len * 60)) * (1 + 0.004 * Math.sin(p * len * 200)));
		return s;
	}

	private static Synth ring(Synth s, double at, double len, double f, double rate, double amp) {
		for (double t = at; t < at + len; t += 1 / rate) s.bell(t, f, amp, 0.035, 1, 2.63, 4.1);
		return s;
	}

	private static Synth bits(double sec, double step, double... f) {
		Synth s = new Synth(sec);
		for (int i = 0; i < f.length; i++) if (f[i] > 0) s.tone(i * step, f[i], f[i], 1, 0.45, 0.002, i == f.length - 1 ? 0.22 : step * 0.8, 1);
		return s;
	}

	// ------------------------------------------------------------ Die Sounds

	static Synth build(String id) {
		switch (id) {
			// ---- Fail
			case "womp": {
				Synth s = new Synth(2.0);
				brass(s, 0, 0.42, 233, 226, 1, 0.01);
				brass(s, 0.46, 0.42, 220, 213, 1, 0.01);
				brass(s, 0.92, 0.95, 208, 150, 1.1, 0.045);
				return s.drive(1.3).room(0.2, 0.7);
			}
			case "buzzer": return hold(hold(new Synth(0.95), 0, 0.85, 0.6, 1, p -> 116), 0, 0.85, 0.5, 2, p -> 122.5).drive(1.8);
			case "fall": {
				Synth s = hold(new Synth(2.0), 0, 1.15, 0.5, 0, p -> 1900 * Math.pow(0.14, p) * (1 + 0.012 * Math.sin(p * 60)));
				crash(s, 1.2, 0.9, 0.22);
				return s.tone(1.2, 170, 45, 0.04, 1.2, 0.001, 0.16, 0).noise(1.2, 2400, 500, 0.05, 0.9, 0.9, 0.001, 0.08, false).room(0.2, 0.6);
			}
			case "crickets": {
				Synth s = new Synth(2.6);
				for (int k = 0; k < 4; k++) for (int i = 0; i < 4; i++) for (int j = 0; j < 3; j++) s.tone(k * 0.62 + i * 0.075 + j * 0.018, 4350 + k % 2 * 210, 4300, 1, 0.3, 0.004, 0.006, 0);
				return s.noise(0, 5200, 5200, 1, 0.3, 0.03, 0.3, 2, false).room(0.3, 0.8);
			}
			case "rimshot": {
				Synth s = new Synth(1.6);
				s.tone(0, 230, 130, 0.05, 1, 0.001, 0.12, 0).noise(0, 1800, 900, 0.02, 0.9, 0.4, 0.001, 0.02, false);
				s.tone(0.17, 170, 92, 0.05, 1.1, 0.001, 0.14, 0).noise(0.17, 1500, 800, 0.02, 0.9, 0.4, 0.001, 0.02, false);
				return crash(snare(s, 0.42, 0.7), 0.42, 0.8, 0.24).room(0.2, 0.6);
			}
			case "boo": return crowd(new Synth(2.4), 0, 2.1, 16, 0.3, p -> 150 - 34 * p, U, O, 3).room(0.35, 1.0);
			case "error": return new Synth(0.7).fm(0, 440, 1.5, 1.6, 0.6, 0.10).fm(0.17, 311, 1.5, 1.8, 0.7, 0.18);
			case "tires": {
				Synth s = hold(new Synth(1.7), 0, 1.25, 0.35, 2, p -> 1050 - 190 * p + 40 * Math.sin(p * 90));
				hold(s, 0, 1.25, 0.3, 1, p -> 1390 - 260 * p + 55 * Math.sin(p * 73));
				s.noise(0, 2600, 1900, 1, 0.3, 0.7, 0.05, 0.9, false);
				return crash(s, 1.25, 0.9, 0.15).tone(1.25, 150, 50, 0.04, 1.1, 0.001, 0.12, 0).drive(1.3);
			}
			case "scratch": {
				Synth s = new Synth(0.95);
				double[][] w = {{0, 0.10, 700, 2600}, {0.12, 0.13, 2800, 500}, {0.28, 0.08, 800, 3200}, {0.37, 0.34, 3400, 180}};
				for (double[] q : w) {
					hold(s, q[0], q[1], 0.35, 2, p -> q[2] + (q[3] - q[2]) * p);
					for (int i = 0; i < 12; i++) s.noise(q[0] + q[1] * i / 12, q[2] + (q[3] - q[2]) * i / 12, q[2] + (q[3] - q[2]) * (i + 1) / 12, 0.02, 0.3, 0.8, 0.002, q[1] / 14, false);
				}
				return s.drive(1.5);
			}
			case "aww": return crowd(new Synth(2.0), 0, 1.7, 14, 0.3, p -> 235 + 40 * Math.sin(Math.PI * Math.min(1, p * 2.2)) - 85 * p, A, O, 5).room(0.4, 1.0);
			case "glass": {
				Synth s = new Synth(1.3).noise(0, 6200, 4200, 0.04, 0.8, 1.1, 0.0005, 0.045, false);
				Random r = new Random(2);
				for (int i = 0; i < 34; i++) {
					double t = 0.01 + Math.pow(r.nextDouble(), 1.8) * 0.8;
					s.bell(t, 2300 + r.nextDouble() * 5200, 0.30 * (1 - t), 0.03 + r.nextDouble() * 0.06, 1, 1.71, 2.4);
				}
				return s.room(0.25, 0.6);
			}
			case "powerdown": return hold(hold(new Synth(1.7), 0, 1.6, 0.5, 2, p -> 620 * Math.pow(0.05, p)), 0, 1.6, 0.3, 0, p -> 1240 * Math.pow(0.04, p)).drive(1.3);
			case "pipe": {
				Synth s = new Synth(2.1);
				double[] t = {0, 0.36, 0.60, 0.76, 0.87, 0.95};
				for (int i = 0; i < t.length; i++) s.bell(t[i], 523 + i % 2 * 9, 0.7 * Math.pow(0.68, i), 0.42 - i * 0.04, 1, 2.71, 5.2, 8.4).noise(t[i], 5200, 3300, 0.01, 0.7, 0.8 * Math.pow(0.66, i), 0.0005, 0.008, false);
				return s.room(0.45, 1.3);
			}
			case "ouch": return voice(new Synth(0.75), 0, 0.55, 1, p -> 250 + 150 * Math.sin(Math.PI * Math.min(1, p * 1.5)) - 90 * p, A, U, 0.08).drive(1.3);
			// ---- Sieg
			case "victory": {
				Synth s = new Synth(2.4);
				double[][] n = {{0, 0.13, 392}, {0.15, 0.13, 392}, {0.30, 0.13, 392}, {0.45, 0.40, 523}, {0.90, 0.28, 466}, {1.20, 0.13, 523}, {1.36, 0.9, 587}};
				for (double[] q : n) chord(s, q[0], q[1], 0.5, 0.012, q[2], q[2] * 1.26, q[2] * 1.5);
				kick(s, 0.45, 0.6);
				return crash(s, 1.36, 0.5, 0.35).drive(1.2).room(0.3, 1.0);
			}
			case "tada": {
				Synth s = new Synth(1.8);
				chord(s, 0, 0.13, 0.5, 0, 262, 330, 392, 523);
				chord(s, 0.18, 1.2, 0.55, 0.012, 262, 330, 392, 523, 659);
				return crash(s, 0.18, 0.7, 0.35).room(0.35, 1.0);
			}
			case "applause": return hands(new Synth(3.2), 0, 3.1, 520, p -> bump(p, 0.12, 0.45)).room(0.3, 0.8);
			case "cheer": {
				Synth s = hands(new Synth(3.0), 0, 2.9, 260, p -> 0.7 * bump(p, 0.15, 0.4));
				crowd(s, 0, 2.5, 18, 0.24, p -> 260 + 130 * Math.sin(Math.PI * Math.min(1, p * 1.4)) - 30 * p, E, A, 8);
				for (int i = 0; i < 3; i++) {
					double f = 2100 + i * 260, at = 0.4 + i * 0.55;
					hold(s, at, 0.4, 0.13, 0, p -> f + 900 * Math.sin(Math.PI * p));
				}
				return s.noise(0, 1500, 1300, 1, 0.8, 0.25, 0.3, 1.1, false).room(0.4, 1.1);
			}
			case "cash": {
				Synth s = new Synth(1.2).noise(0, 3200, 1800, 0.02, 0.6, 0.9, 0.0005, 0.012, false).noise(0.07, 2600, 1500, 0.02, 0.6, 0.8, 0.0005, 0.02, false);
				ring(s, 0.15, 0.13, 2637, 28, 0.28);
				s.bell(0.17, 2093, 0.5, 0.26, 1, 1.5, 2.76);
				Random r = new Random(4);
				for (int i = 0; i < 9; i++) s.bell(0.32 + r.nextDouble() * 0.35, 4200 + r.nextDouble() * 2600, 0.14, 0.03, 1, 1.41);
				return s.room(0.15, 0.5);
			}
			case "coins": {
				Synth s = new Synth(2.0);
				Random r = new Random(6);
				for (int i = 0; i < 46; i++) s.bell(Math.pow(r.nextDouble(), 0.8) * 1.5, 3100 + r.nextDouble() * 3600, 0.28, 0.04 + r.nextDouble() * 0.05, 1, 1.34, 2.27);
				return s.room(0.2, 0.6);
			}
			case "choir": {
				Synth s = new Synth(2.7);
				for (double f : new double[]{262, 330, 392, 523, 659}) for (double d : new double[]{0.994, 1.006}) voice(s, 0, 2.3, 0.3, f * d, f * d, A, 0.05);
				return shape(s, p -> bump(p, 0.18, 0.35)).room(0.8, 1.9);
			}
			case "firework": {
				Synth s = hold(new Synth(2.5), 0, 0.75, 0.3, 0, p -> 700 + 1900 * p + 60 * Math.sin(p * 200));
				s.noise(0.85, 2600, 180, 0.06, 0.9, 1.6, 0.001, 0.18, true).tone(0.85, 130, 42, 0.05, 1.2, 0.001, 0.2, 0);
				Random r = new Random(7);
				for (int i = 0; i < 60; i++) s.noise(1.0 + Math.pow(r.nextDouble(), 1.4) * 1.1, 3000 + r.nextDouble() * 5000, 3000, 0.02, 0.4, 0.5 * r.nextDouble(), 0.0005, 0.007, false);
				return s.room(0.5, 1.3);
			}
			case "vuvuzela": return hold(hold(new Synth(1.6), 0, 1.45, 0.5, 2, p -> 233 * (1 + 0.006 * Math.sin(p * 55))), 0, 1.45, 0.3, 1, p -> 235).drive(1.7);
			case "record": {
				Synth s = bits(1.6, 0.09, 523, 659, 784, 1047, 784, 1047, 1319, 1568);
				return s.bell(0.72, 2093, 0.3, 0.3, 1, 2.01, 3).room(0.3, 0.9);
			}
			case "goal": {
				Synth s = brass(new Synth(3.0), 0, 1.3, 185, 185, 0.9, 0);
				brass(s, 0, 1.3, 233, 233, 0.8, 0);
				crowd(s, 0.5, 2.3, 16, 0.24, p -> 300 + 60 * Math.sin(p * 5) - 60 * p, O, A, 12);
				return s.noise(0.4, 1500, 1200, 1, 0.8, 0.3, 0.4, 1, false).drive(1.2).room(0.4, 1.2);
			}
			// ---- Stimmen
			case "laugh": return laugh(new Synth(1.9), 0.02, 9, 0.17, 190, 0.965, 1, A).room(0.15, 0.5);
			case "evil": return laugh(new Synth(3.0), 0.02, 9, 0.29, 104, 0.975, 1, O).drive(1.4).room(0.7, 1.8);
			case "giggle": return laugh(new Synth(1.3), 0.02, 9, 0.115, 420, 0.975, 0.9, I).room(0.15, 0.4);
			case "crowdlaugh": {
				Synth s = new Synth(2.8);
				Random r = new Random(13);
				for (int i = 0; i < 13; i++) laugh(s, r.nextDouble() * 0.45, 9 + r.nextInt(4), 0.14 + r.nextDouble() * 0.06, r.nextBoolean() ? 160 + r.nextInt(60) : 280 + r.nextInt(120), 0.97, 0.25, r.nextInt(3) == 0 ? E : A);
				return shape(s, p -> bump(p, 0.12, 0.3)).room(0.35, 0.9);
			}
			case "huh": return voice(new Synth(0.55), 0, 0.42, 1, p -> 140 + 170 * p * p, U, A, 0.15);
			case "wow": return voice(new Synth(1.0), 0, 0.85, 1, p -> 170 + 190 * Math.sin(Math.PI * Math.min(1, p * 1.15)), U, A, 0.1).room(0.15, 0.4);
			case "yay": return crowd(new Synth(1.8), 0, 1.4, 12, 0.32, p -> 330 + 120 * Math.sin(Math.PI * p), E, I, 21).room(0.3, 0.8);
			case "snore": {
				Synth s = new Synth(2.7);
				for (int i = (int) (0.05 * RATE); i < 1.1 * RATE; i++) {
					double t = i / (double) RATE, p = (t - 0.05) / 1.05, g = Math.pow(Math.max(0, Math.sin(TAU * (27 + 6 * p) * t)), 3);
					s.b[i] += (float) (s.rnd() * g * bump(p, 0.4, 0.15));
				}
				float lp = 0;
				for (int i = 0; i < s.b.length; i++) s.b[i] = lp += (s.b[i] - lp) * 0.16f;
				return s.noise(1.45, 1300, 700, 0.4, 0.35, 0.16, 0.25, 0.35, false);
			}
			case "burp": {
				Synth s = new Synth(1.0);
				voice(s, 0, 0.8, 1.1, p -> 92 - 24 * p + 12 * Math.sin(p * 47) + 7 * Math.sin(p * 131), A, O, 0.5);
				return s.drive(2.2);
			}
			case "sneeze": {
				Synth s = voice(new Synth(1.2), 0, 0.22, 0.5, 220, 330, A, 0.5);
				voice(s, 0.34, 0.16, 0.7, 340, 380, A, 0.3);
				return voice(s.noise(0.5, 4200, 2400, 0.08, 0.5, 1.5, 0.004, 0.09, false), 0.52, 0.32, 0.8, 330, 190, U, 0.4).room(0.15, 0.4);
			}
			case "robot": {
				Synth s = new Synth(1.6);
				double[][] v = {A, I, O, E, U, A};
				for (int i = 0; i < 6; i++) hold(voice(s, i * 0.22, 0.18, 0.9, i % 2 == 0 ? 110 : 147, i % 2 == 0 ? 110 : 147, v[i], 0), i * 0.22, 0.18, 0.12, 1, p -> 220);
				for (int i = 0; i < s.b.length; i++) s.b[i] *= (float) (0.6 + 0.4 * Math.signum(Math.sin(TAU * 55 * i / RATE)));
				return Synth.crush(s, 5, 20);
			}
			case "scream": return voice(new Synth(1.5), 0, 1.25, 1, p -> 520 + 240 * Math.sin(Math.PI * Math.min(1, p * 1.3)) + 18 * Math.sin(p * 120), A, E, 0.35).drive(2).room(0.4, 1.0);
			// ---- Kult
			case "airhorn": return airhorn(new Synth(1.1), 0, 0.95).drive(2.2);
			case "airhorn3": return airhorn(airhorn(airhorn(airhorn(new Synth(1.8), 0, 0.12), 0.17, 0.12), 0.34, 0.12), 0.55, 1.1).drive(2.2);
			case "boom": return new Synth(2.4).tone(0, 120, 31, 0.10, 1.4, 0.001, 0.55, 0).noise(0, 1700, 120, 0.09, 0.9, 1.3, 0.001, 0.22, true).drive(3).room(0.8, 2.0);
			case "dundun": {
				Synth s = new Synth(3.0);
				chord(s, 0, 0.32, 0.6, 0, 147, 175, 208, 294);
				chord(s, 0.45, 0.32, 0.6, 0, 139, 165, 196, 277);
				chord(s, 0.95, 1.6, 0.75, 0.02, 98, 147, 175, 208, 294);
				s.tone(0.95, 62, 52, 0.2, 1.1, 0.002, 0.5, 0);
				return s.drive(1.5).room(0.5, 1.5);
			}
			case "suspense": {
				Synth s = new Synth(3.0);
				for (int i = 0; i < 10; i++) {
					double at = i * 0.27 * (1 - i * 0.022);
					brass(s, at, 0.13, i % 2 == 0 ? 82 : 87, i % 2 == 0 ? 82 : 87, 0.5 + i * 0.07, 0);
				}
				return s.drive(1.3).room(0.3, 0.9);
			}
			case "censor": return hold(new Synth(0.95), 0, 0.9, 0.7, 0, p -> 1000);
			case "nope": return voice(new Synth(0.6), 0, 0.36, 1, p -> 175 - 45 * p, O, U, 0.05).noise(0.40, 1500, 900, 0.01, 0.8, 0.5, 0.001, 0.012, false);
			case "slideup": return hold(new Synth(0.95), 0, 0.85, 0.6, 0, p -> 300 * Math.pow(6.5, p) * (1 + 0.012 * Math.sin(p * 50)));
			case "slidedown": return hold(new Synth(0.95), 0, 0.85, 0.6, 0, p -> 1950 * Math.pow(0.155, p) * (1 + 0.012 * Math.sin(p * 50)));
			case "spring": return Synth.wobble(new Synth(1.3), 95, 130, 17, 0.6).drive(1.3);
			case "whip": return new Synth(0.5).noise(0, 500, 5200, 0.10, 0.4, 0.6, 0.13, 0.02, false).noise(0.17, 5200, 2800, 0.02, 0.9, 1.7, 0.0003, 0.018, false).room(0.3, 0.6);
			case "slap": return clap(new Synth(0.35), 0, 1500, 1.4).tone(0, 260, 120, 0.02, 0.5, 0.0005, 0.03, 0).drive(1.6);
			case "kazoo": {
				Synth s = new Synth(1.7);
				double[] f = {392, 392, 440, 494, 392, 494, 440};
				for (int i = 0; i < f.length; i++) {
					double q = f[i];
					hold(s, i * 0.2, i == 6 ? 0.42 : 0.18, 0.5, 1, p -> q * (1 + 0.01 * Math.sin(p * 30)));
					hold(s, i * 0.2, i == 6 ? 0.42 : 0.18, 0.4, 2, p -> q * 2.01);
				}
				return s.drive(1.4);
			}
			// ---- Alarm
			case "siren": return hold(new Synth(3.0), 0, 2.9, 0.6, 3, p -> 620 + 420 * Math.sin(Math.PI * p * 2 - Math.PI / 2)).drive(1.7).room(0.25, 0.9);
			case "police": {
				Synth s = new Synth(2.5);
				for (int i = 0; i < 6; i++) brass(s, i * 0.4, 0.39, i % 2 == 0 ? 435 : 580, i % 2 == 0 ? 435 : 580, 0.9, 0);
				return s.drive(1.6).room(0.2, 0.7);
			}
			case "yelp": return hold(new Synth(2.2), 0, 2.1, 0.6, 1, p -> 650 + 850 * ((p * 9) % 1)).drive(1.2).room(0.2, 0.7);
			case "clock": {
				Synth s = new Synth(2.0);
				for (int k = 0; k < 2; k++) ring(s, k * 0.95, 0.75, 2300, 22, 0.4);
				return s;
			}
			case "digital": {
				Synth s = new Synth(1.9);
				for (int k = 0; k < 2; k++) for (int i = 0; i < 4; i++) hold(s, k * 0.95 + i * 0.13, 0.07, 0.6, 1, p -> 2048);
				return s;
			}
			case "smoke": {
				Synth s = new Synth(1.7);
				for (int i = 0; i < 3; i++) hold(hold(s, i * 0.55, 0.42, 0.6, 0, p -> 3150), i * 0.55, 0.42, 0.25, 1, p -> 3150);
				return s;
			}
			case "reverse": {
				Synth s = new Synth(2.2);
				for (int i = 0; i < 3; i++) hold(s, i * 0.75, 0.38, 0.6, 1, p -> 1240);
				return s;
			}
			case "fog": return chord(new Synth(2.9), 0, 2.2, 0.9, 0, 87, 88, 131).drive(2).room(0.7, 2.0);
			case "redalert": {
				Synth s = new Synth(2.4);
				for (int i = 0; i < 3; i++) hold(s, i * 0.8, 0.6, 0.6, 2, p -> 330 + 430 * p);
				return s.drive(1.5).room(0.25, 0.8);
			}
			case "schoolbell": return ring(new Synth(2.0), 0, 1.6, 1420, 24, 0.5).room(0.35, 1.0);
			case "count": {
				Synth s = new Synth(3.6);
				for (int i = 0; i < 3; i++) hold(s, i * 0.8, 0.13, 0.6, 1, p -> 880);
				return hold(s, 2.4, 0.9, 0.7, 1, p -> 1760);
			}
			case "phone": {
				Synth s = new Synth(2.4);
				for (int k = 0; k < 2; k++) for (int i = 0; i < 16; i++) hold(s, k * 1.2 + i * 0.045, 0.044, 0.5, 3, p -> 1);
				for (int k = 0; k < 2; k++) for (int i = 0; i < 16; i++) {
					double f = i % 2 == 0 ? 1320 : 1056;
					hold(s, k * 1.2 + i * 0.045, 0.044, 0.5, 3, p -> f);
				}
				return s;
			}
			// ---- Bass
			case "wobble": {
				Synth s = new Synth(2.6);
				double ph = 0, ph2 = 0;
				float lp = 0, bp = 0;
				for (int i = 0; i < 2.45 * RATE; i++) {
					double t = i / (double) RATE, rate = t < 0.8 ? 4 : t < 1.6 ? 8 : t < 2.0 ? 12 : 3, cut = 0.015 + 0.20 * Math.pow(0.5 - 0.5 * Math.cos(TAU * rate * t), 2);
					ph += 55.0 / RATE;
					ph2 += 55.6 / RATE;
					double v = (ph - Math.floor(ph)) + (ph2 - Math.floor(ph2)) - 1;
					lp += (float) (cut * bp);
					bp += (float) (cut * (v - lp - 0.35 * bp));
					s.b[i] += lp * 1.1f;
				}
				return s.drive(2.6);
			}
			case "trap": {
				Synth s = new Synth(2.5);
				for (double t : new double[]{0, 0.45, 1.05, 1.35}) s.tone(t, 160, 49, 0.03, 1.2, 0.001, 0.30, 0);
				snare(clap(snare(clap(s, 0.6, 1400, 0.7), 0.6, 0.8), 1.8, 1400, 0.7), 1.8, 0.8);
				for (int i = 0; i < 16; i++) hat(s, i * 0.15, 0.3, 0.012);
				for (int i = 0; i < 8; i++) hat(s, 1.95 + i * 0.0375, 0.3, 0.01);
				return s.drive(1.7);
			}
			case "techno": {
				Synth s = new Synth(2.2);
				for (int i = 0; i < 4; i++) {
					hat(kick(s, i * 0.47, 1.1), i * 0.47 + 0.235, 0.4, 0.03);
					for (int k = 1; k < 4; k++) s.tone(i * 0.47 + k * 0.1175, k == 2 ? 110 : 55, k == 2 ? 110 : 55, 1, 0.45, 0.002, 0.045, 2);
				}
				return s.drive(1.6);
			}
			case "riser": {
				Synth s = hold(new Synth(3.1), 0, 2.3, 0.35, 2, p -> 110 * Math.pow(9, p * p));
				for (int i = 0; i < 30; i++) snare(s, 2.3 * (1 - Math.pow(1 - i / 30.0, 1.7)), 0.1 + i * 0.013);
				return s.tone(2.35, 220, 36, 0.06, 1.6, 0.001, 0.35, 0).noise(2.35, 2400, 200, 0.06, 0.9, 1.2, 0.001, 0.14, true).drive(2).room(0.3, 0.8);
			}
			case "sub": return hold(new Synth(2.0), 0, 1.9, 0.9, 0, p -> 62 - 26 * p).drive(1.4);
			case "fill": {
				Synth s = new Synth(1.7);
				double[] f = {260, 260, 210, 210, 165, 165, 125, 125};
				for (int i = 0; i < 8; i++) s.tone(i * 0.11, f[i] * 1.5, f[i] * 0.8, 0.04, 1, 0.001, 0.09, 0).noise(i * 0.11, 2200, 1100, 0.02, 0.9, 0.35, 0.0008, 0.015, false);
				return crash(kick(s, 0.9, 1.2), 0.9, 0.8, 0.28).drive(1.3).room(0.15, 0.5);
			}
			case "beatbox": {
				Synth s = new Synth(2.0);
				for (double t : new double[]{0, 0.63, 0.84}) s.tone(t, 170, 62, 0.02, 1.1, 0.002, 0.06, 0).noise(t, 700, 300, 0.02, 0.8, 0.4, 0.001, 0.02, false);
				for (double t : new double[]{0.42, 1.26}) s.noise(t, 2300, 1500, 0.02, 0.5, 1.4, 0.001, 0.035, false);
				for (double t : new double[]{0.21, 1.05, 1.47}) s.noise(t, 6800, 6300, 0.02, 0.4, 0.7, 0.002, 0.02, false);
				return s.drive(1.4);
			}
			case "guitar": {
				Synth s = Synth.pluck(2.3, 0.004, 82.4, 123.5, 164.8, 247);
				return s.drive(9).room(0.25, 0.8);
			}
			case "cowbell": return hold(hold(new Synth(0.5), 0, 0.02, 0.4, 1, p -> 562), 0, 0.02, 0.4, 1, p -> 845).tone(0, 562, 562, 1, 0.5, 0.001, 0.07, 1).tone(0, 845, 845, 1, 0.5, 0.001, 0.07, 1);
			case "maraca": {
				Synth s = new Synth(1.2);
				for (int i = 0; i < 8; i++) s.noise(i * 0.14, 7200, 6400, 0.02, 0.5, i % 2 == 0 ? 0.8 : 0.45, 0.012, 0.02, false);
				return s;
			}
			// ---- Gaming
			case "select": return bits(0.35, 0.05, 660, 990);
			case "pause": return bits(0.6, 0.07, 1319, 1047, 1319, 1047);
			case "life": return bits(0.95, 0.075, 659, 784, 1319, 1047, 1175, 1568);
			case "bosswarn": {
				Synth s = new Synth(2.4);
				for (int i = 0; i < 4; i++) hold(hold(s, i * 0.55, 0.36, 0.5, 1, p -> 185), i * 0.55, 0.36, 0.5, 2, p -> 262);
				return s.drive(1.8).room(0.2, 0.6);
			}
			case "respawn": return hold(new Synth(1.4), 0, 0.9, 0.3, 3, p -> 200 + 900 * p * p).fm(0.7, 1047, 2, 1.2, 0.4, 0.2).fm(0.78, 1568, 2, 1.2, 0.4, 0.25).room(0.5, 1.0);
			case "denied": return bits(0.6, 0.12, 196, 0, 147);
			case "secret": return Synth.chimes(1.9, 0.11, 784, 740, 622, 440, 415, 659, 831, 1047);
			case "reload": return new Synth(0.8).noise(0, 3200, 2000, 0.01, 0.5, 1, 0.0004, 0.008, false).bell(0, 900, 0.3, 0.02, 1, 2.7).noise(0.3, 1400, 3600, 0.05, 0.4, 0.5, 0.03, 0.02, false).noise(0.42, 2600, 1500, 0.01, 0.6, 1.3, 0.0004, 0.012, false).bell(0.42, 700, 0.4, 0.03, 1, 2.3, 3.9);
			// ---- Natur
			case "rain": {
				Synth s = new Synth(3.2).noise(0, 5200, 5200, 1, 1.2, 0.35, 0.3, 9, false);
				Random r = new Random(1);
				for (int i = 0; i < 90; i++) s.tone(r.nextDouble() * 3, 900 + r.nextDouble() * 1800, 2400, 0.01, 0.08 * r.nextDouble(), 0.001, 0.008, 0);
				return shape(s, p -> bump(p, 0.15, 0.2));
			}
			case "wind": {
				Synth s = new Synth(3.4);
				double lo = 0, bp = 0;
				for (int i = 0; i < s.b.length; i++) {
					double t = i / (double) RATE, f = 2 * Math.sin(Math.PI * (520 + 260 * Math.sin(t * 2.1) + 170 * Math.sin(t * 5.3 + 1)) / RATE);
					lo += f * bp;
					bp += f * (s.rnd() - lo - 0.09 * bp);
					s.b[i] = (float) (bp * (0.7 + 0.3 * Math.sin(t * 2.1)));
				}
				return shape(s, p -> bump(p, 0.2, 0.25)).room(0.3, 1.0);
			}
			case "waves": {
				Synth s = new Synth(4.0);
				for (int k = 0; k < 2; k++) s.noise(k * 1.7, 900, 2600, 0.6, 1.1, 0.8, 0.8, 0.55, false).noise(k * 1.7, 260, 180, 0.6, 1, 0.5, 0.7, 0.5, true);
				return s;
			}
			case "fireplace": {
				Synth s = new Synth(3.2).noise(0, 260, 240, 1, 0.9, 0.35, 0.2, 9, true);
				Random r = new Random(3);
				for (int i = 0; i < 55; i++) s.noise(r.nextDouble() * 3, 1200 + r.nextDouble() * 4200, 900, 0.01, 0.5, Math.pow(r.nextDouble(), 2) * 1.3, 0.0004, 0.004 + r.nextDouble() * 0.01, false);
				return shape(s, p -> bump(p, 0.1, 0.15));
			}
			case "birds": {
				Synth s = new Synth(2.8);
				Random r = new Random(17);
				for (int i = 0; i < 6; i++) {
					double at = i * 0.42 + r.nextDouble() * 0.1, f = 2600 + r.nextDouble() * 1900;
					int n = 2 + r.nextInt(4);
					for (int k = 0; k < n; k++) {
						double up = r.nextBoolean() ? 1.35 : 0.75;
						hold(s, at + k * 0.085, 0.06, 0.35, 0, p -> f * (1 + (up - 1) * p + 0.05 * Math.sin(p * 40)));
					}
				}
				return s.room(0.4, 1.1);
			}
			case "owl": {
				Synth s = new Synth(2.4);
				double[][] n = {{0, 0.18}, {0.42, 0.13}, {0.60, 0.13}, {0.88, 0.6}};
				for (double[] q : n) hold(s, q[0], q[1], 0.6, 0, p -> 375 + 25 * Math.sin(Math.PI * p));
				return s.room(0.7, 1.6);
			}
			case "drip": {
				Synth s = new Synth(2.0);
				for (int i = 0; i < 4; i++) s.tone(i * 0.42, 620 + i % 2 * 140, 1500, 0.03, 0.7, 0.002, 0.035, 0);
				return s.room(0.8, 1.6);
			}
			// ---- Grusel
			case "heart": {
				Synth s = new Synth(2.9);
				for (int i = 0; i < 3; i++) s.tone(i * 0.95, 82, 46, 0.03, 1.2, 0.004, 0.075, 0).tone(i * 0.95 + 0.24, 68, 42, 0.03, 0.95, 0.004, 0.085, 0);
				return s.drive(1.8);
			}
			case "creak": {
				Synth s = new Synth(2.2);
				double t = 0.02;
				Random r = new Random(5);
				while (t < 2.0) {
					double p = t / 2, f = 420 + 380 * Math.sin(p * 4.4) + 60 * r.nextDouble();
					s.noise(t, f * 2.6, f * 2.2, 0.01, 0.10, 0.8, 0.0006, 0.006, false).tone(t, f, f, 1, 0.3, 0.0006, 0.006, 2);
					t += 0.012 + 0.018 * Math.abs(Math.sin(p * 7)) + 0.006 * r.nextDouble();
				}
				return s.room(0.45, 1.2);
			}
			case "stab": {
				Synth s = new Synth(2.1);
				for (int i = 0; i < 6; i++) for (double f : new double[]{1245, 1319, 1397}) brass(s, i * 0.25, 0.17, f * 1.03, f, 0.5, 0);
				return s.drive(1.7).room(0.35, 0.9);
			}
			case "whisper": {
				Synth s = new Synth(2.4);
				double[][] v = {I, A, E, U, O, I, E, A};
				for (int i = 0; i < 8; i++) for (int k = 0; k < 2; k++) s.noise(i * 0.27 + k * 0.03, v[i][k + 1], v[(i + 1) % 8][k + 1], 0.08, 0.12, 0.6, 0.05, 0.05, false);
				return s.room(0.8, 1.6);
			}
			case "chains": {
				Synth s = new Synth(1.8);
				Random r = new Random(8);
				for (int i = 0; i < 32; i++) s.bell(Math.floor(r.nextDouble() * 4) * 0.4 + r.nextDouble() * 0.2, 1500 + r.nextDouble() * 2600, 0.35, 0.025, 1, 1.63, 2.87, 4.2);
				return s.room(0.4, 1.0);
			}
			case "steps": {
				Synth s = new Synth(2.5);
				for (int i = 0; i < 4; i++) s.tone(i * 0.58, 130, 70, 0.02, 0.9, 0.001, 0.05, 0).noise(i * 0.58, 1300, 600, 0.02, 0.8, 0.6, 0.001, 0.02, false).noise(i * 0.58 + 0.13, 1900, 1100, 0.02, 0.7, 0.3, 0.001, 0.015, false);
				return s.room(0.6, 1.4);
			}
			case "organ": {
				Synth s = new Synth(3.2);
				double[][] n = {{0, 0.14, 880}, {0.14, 0.14, 784}, {0.28, 1.0, 880}, {1.45, 1.5, 147}};
				for (double[] q : n) for (double h : new double[]{0.5, 1, 2, 3, 4}) hold(s, q[0], q[1], 0.35 / (1 + h * 0.4), 0, p -> q[2] * h);
				for (double f : new double[]{175, 208, 247, 294}) for (double h : new double[]{1, 2, 4}) hold(s, 1.6, 1.35, 0.2 / h, 0, p -> f * h);
				return s.room(0.8, 2.2);
			}
			case "wolf": return voice(new Synth(2.6), 0, 2.2, 1, p -> 290 + 330 * Math.sin(Math.PI * Math.min(1, 0.12 + p * 0.8)) + 5 * Math.sin(p * 80), U, O, 0.06).room(0.8, 1.9);
			// ---- Technik
			case "ufo": return hold(new Synth(2.4), 0, 2.3, 0.6, 0, p -> 620 + 210 * Math.sin(p * 2.3 * TAU * 5)).room(0.4, 1.0);
			case "modem": {
				Synth s = new Synth(2.8);
				double[] f = {941, 697, 852, 770, 941, 697};
				for (int i = 0; i < 6; i++) {
					double a = f[i], b = 1209 + i % 3 * 127;
					hold(hold(s, i * 0.1, 0.07, 0.3, 0, p -> a), i * 0.1, 0.07, 0.3, 0, p -> b);
				}
				hold(s, 0.75, 0.5, 0.5, 0, p -> 2100);
				hold(s, 1.3, 0.35, 0.4, 1, p -> 980 + 200 * Math.signum(Math.sin(p * 90)));
				return s.noise(1.7, 1900, 2300, 0.4, 0.5, 0.8, 0.02, 0.6, false);
			}
			case "ph_tap": return new Synth(0.09).tone(0, 1450, 900, 0.006, 0.42, 0.0006, 0.010, 0).noise(0, 5200, 3000, 0.004, 0.5, 0.16, 0.0004, 0.004, false);
			case "ph_open": return new Synth(0.3).tone(0, 420, 980, 0.05, 0.32, 0.004, 0.05, 0).tone(0.05, 840, 1480, 0.05, 0.16, 0.004, 0.06, 0);
			case "r_classic": {
				Synth s = new Synth(1.7);
				for (int i = 0; i < 24; i++) s.bell(i * 0.05, i % 2 == 0 ? 1180 : 1480, 0.26, 0.09, 1, 2.4);
				return s.room(0.12, 0.5);
			}
			case "r_melody": {
				Synth s = new Synth(1.8);
				double[] f = {659, 784, 988, 784, 1175, 988, 784};
				for (int i = 0; i < f.length; i++) s.fm(i * 0.17, f[i], 2, 0.7, 0.45, 0.22);
				return s.room(0.2, 0.7);
			}
			case "r_retro": return bits(1.3, 0.09, 784, 988, 1175, 1568, 1175, 988, 784, 988, 1175, 1568);
			case "r_calm": return new Synth(1.8).tone(0, 392, 392, 1, 0.34, 0.08, 0.5, 0).tone(0.35, 523, 523, 1, 0.34, 0.08, 0.5, 0).tone(0.7, 659, 659, 1, 0.34, 0.08, 0.6, 0).room(0.35, 1);
			case "r_beat": {
				Synth s = new Synth(1.7);
				for (int i = 0; i < 4; i++) {
					s.tone(i * 0.4, 150, 50, 0.03, 0.8, 0.002, 0.12, 0).noise(i * 0.4 + 0.2, 6000, 4000, 0.02, 0.6, 0.4, 0.001, 0.03, false);
					s.fm(i * 0.4 + 0.1, i % 2 == 0 ? 880 : 1109, 1, 1, 0.35, 0.1).fm(i * 0.4 + 0.3, 1319, 1, 1, 0.3, 0.1);
				}
				return s.room(0.12, 0.5);
			}
			case "h_beeps": return new Synth(0.75).tone(0, 425, 425, 1, 0.4, 0.005, 0.07, 0).tone(0.22, 425, 425, 1, 0.4, 0.005, 0.07, 0).tone(0.44, 425, 425, 1, 0.4, 0.005, 0.07, 0);
			case "h_down": return new Synth(0.7).fm(0, 784, 1, 0.5, 0.45, 0.12).fm(0.11, 587, 1, 0.5, 0.45, 0.12).fm(0.22, 392, 1, 0.5, 0.45, 0.2).room(0.15, 0.5);
			case "h_click": return new Synth(0.25).noise(0, 2600, 900, 0.01, 0.7, 0.9, 0.0005, 0.012, false).tone(0.002, 210, 90, 0.02, 0.6, 0.001, 0.04, 0).noise(0.07, 1800, 700, 0.01, 0.7, 0.5, 0.0005, 0.012, false);
			case "h_soft": return new Synth(1).tone(0, 659, 659, 1, 0.3, 0.02, 0.2, 0).tone(0.13, 440, 440, 1, 0.3, 0.02, 0.3, 0).room(0.25, 0.8);
			case "h_game": return bits(0.55, 0.09, 659, 523, 392, 262);
			case "ph_back": return new Synth(0.25).tone(0, 900, 430, 0.05, 0.32, 0.004, 0.045, 0);
			case "t_glass": return new Synth(1.3).bell(0, 1568, 0.45, 0.35, 1, 2.76, 5.4).bell(0.13, 2093, 0.4, 0.4, 1, 2.76, 5.4).room(0.2, 0.7);
			case "t_marimba": return new Synth(1.1).bell(0, 659, 0.6, 0.12, 1, 3.9).bell(0.11, 784, 0.6, 0.12, 1, 3.9).bell(0.22, 1047, 0.6, 0.2, 1, 3.9).room(0.15, 0.5);
			case "t_drop": return new Synth(0.7).tone(0, 480, 1500, 0.045, 0.55, 0.003, 0.07, 0).tone(0.16, 620, 1900, 0.04, 0.45, 0.003, 0.07, 0).room(0.25, 0.6);
			case "t_crystal": return new Synth(1.6).bell(0, 2093, 0.3, 0.3, 1, 2.1).bell(0.08, 2637, 0.3, 0.35, 1, 2.1).bell(0.16, 3136, 0.3, 0.45, 1, 2.1).room(0.35, 1);
			case "t_retro": return bits(0.4, 0.06, 988, 1319, 988, 1568);
			case "t_soft": return new Synth(1.4).tone(0, 523, 523, 1, 0.35, 0.05, 0.3, 0).tone(0.18, 784, 784, 1, 0.35, 0.05, 0.4, 0).room(0.3, 0.9);
			case "t_ping": return new Synth(1.1).fm(0, 1397, 2, 0.8, 0.55, 0.3).room(0.2, 0.7);
			case "t_harp": return Synth.pluck(1.4, 0.07, 523, 659, 784, 1047, 1319).room(0.25, 0.8);
			case "t_buzz": return new Synth(0.65).tone(0, 172, 172, 1, 0.5, 0.01, 0.16, 1).tone(0.3, 172, 172, 1, 0.5, 0.01, 0.16, 1);
			case "t_star": return new Synth(1.3).fm(0, 1760, 1, 0.4, 0.3, 0.12).fm(0.07, 2217, 1, 0.4, 0.3, 0.12).fm(0.14, 2637, 1, 0.4, 0.3, 0.12).fm(0.21, 3520, 1, 0.4, 0.3, 0.3).room(0.3, 0.9);
			case "camera": return new Synth(0.5).noise(0, 5200, 3400, 0.01, 0.5, 1, 0.0004, 0.007, false).noise(0.07, 3600, 2200, 0.02, 0.5, 0.9, 0.0008, 0.018, false).noise(0.16, 1800, 2600, 0.05, 0.4, 0.35, 0.03, 0.05, false);
			case "notify": return new Synth(0.9).fm(0, 1175, 1, 0.6, 0.5, 0.14).fm(0.11, 1760, 1, 0.6, 0.5, 0.24).room(0.2, 0.6);
			case "msg": return new Synth(0.5).tone(0, 520, 1050, 0.03, 0.6, 0.003, 0.05, 0).tone(0.09, 1050, 1400, 0.03, 0.5, 0.003, 0.08, 0);
			case "boot": return chord(new Synth(2.4), 0, 1.7, 0.2, 0, 131, 196, 330).fm(0.05, 523, 2, 1, 0.4, 0.5).fm(0.3, 659, 2, 1, 0.35, 0.5).fm(0.55, 988, 2, 1, 0.35, 0.6).room(0.7, 1.6);
			case "printer": {
				Synth s = new Synth(2.1);
				for (int k = 0; k < 4; k++) for (int i = 0; i < 18; i++) s.noise(k * 0.5 + i * 0.022, 2800 + k % 2 * 700, 2500, 0.01, 0.3, 0.6, 0.001, 0.007, false).tone(k * 0.5 + i * 0.022, 340 + k % 2 * 80, 340, 1, 0.25, 0.001, 0.008, 1);
				return s;
			}
			case "engine": {
				Synth s = new Synth(2.6);
				double ph = 0;
				float lp = 0;
				for (int i = 0; i < s.b.length; i++) {
					double p = i / (double) s.b.length, f = p < 0.18 ? 28 : 38 + 120 * Math.pow(Math.max(0, Math.sin((p - 0.18) * 8.5)), 2) * (0.5 + p * 0.5);
					ph += f / RATE;
					double q = ph - Math.floor(ph);
					lp += (float) (((q < 0.25 ? 1 : -0.3) + 0.5 * s.rnd() * (q < 0.35 ? 1 : 0.2) - lp) * 0.12);
					s.b[i] = lp;
				}
				return shape(s, p -> bump(p, 0.02, 0.12)).drive(2.6);
			}
			case "rocket": return shape(new Synth(3.0).noise(0, 300, 1500, 0.9, 0.9, 1.5, 0.5, 1.4, false).noise(0, 140, 110, 1, 0.8, 1.4, 0.3, 1.6, true), p -> bump(p, 0.12, 0.3)).drive(2.4).room(0.4, 1.4);
			case "heli": {
				Synth s = new Synth(2.6);
				for (int i = 0; i < 32; i++) s.noise(i * 0.078, 420, 150, 0.03, 0.7, 1, 0.006, 0.028, true).noise(i * 0.078, 1500, 700, 0.03, 0.6, 0.3, 0.006, 0.016, false);
				return shape(s, p -> bump(p, 0.35, 0.3)).drive(1.5);
			}
			case "teleport": return hold(new Synth(1.3), 0, 0.7, 0.4, 3, p -> 300 + 2600 * p * p + 160 * Math.sin(p * 90)).noise(0.55, 3000, 8000, 0.1, 0.4, 0.5, 0.06, 0.1, false).fm(0.68, 1568, 3, 2, 0.3, 0.18).room(0.6, 1.1);
			case "scan": return hold(hold(new Synth(1.5), 0, 0.7, 0.4, 0, p -> 500 + 1400 * p), 0.72, 0.7, 0.4, 0, p -> 1900 - 1400 * p).room(0.3, 0.7);
			default: return new Synth(0.05);
		}
	}
}
