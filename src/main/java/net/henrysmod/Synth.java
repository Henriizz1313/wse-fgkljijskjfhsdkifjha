package net.henrysmod;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Eigene Sounds, komplett berechnet (keine Dateien): Bässe, Klingen, Glocken, Retro-Töne und Klicks. */
public final class Synth {
	public static final int RATE = 44100;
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

	private static Synth build(String id) {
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
