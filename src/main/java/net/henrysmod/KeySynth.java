package net.henrysmod;

import java.util.Map;

/**
 * Klang der Tastaturen für {@link CreamyKeys}. Jeder Anschlag besteht aus drei kurzen Stößen (Stift, Aufschlag, Rückprall), die viele
 * gedämpfte Schwingungen anstoßen. Wie laut welche Tonlage bei welchem Stoß ist, steht in {@link #BODY}. Gibt es eine eigene Aufnahme, kommt der Anschlag daraus.
 */
final class KeySynth {
	private static final int RATE = Synth.RATE;
	/** Grenzen der Tonlagen in Hz. */
	private static final double[] BAND = {150, 220, 320, 450, 630, 850, 1150, 1500, 2000, 2700, 3600, 4800, 6500, 8500, 11000, 15000};

	/** Je Tastatur sechs Zeilen: drei Stöße beim Drücken, drei beim Loslassen; Werte = Lautstärke der Tonlagen in dB. */
	private static final Map<String, int[][]> BODY = Map.ofEntries(
		Map.entry("creamy", new int[][]{{-9, -7, -5, 3, 8, 8, 5, 13, 12, 8, 1, -4, -7, -5, 0}, {-13, -13, -10, -1, 7, 8, 7, 12, 14, 6, -1, -6, -10, -11, -9}, {-13, -11, -8, -2, 6, 3, 5, 7, 9, 2, -2, -11, -16, -14, -15}, {-6, -6, -3, -4, 5, 6, 4, 11, 11, 5, -1, -8, -14, -16, -12}, {-6, -10, -9, -3, 6, 6, 0, 8, 8, -5, -12, -14, -16, -20, -20}, {-8, -15, -12, 1, 11, 11, 7, 12, 12, -5, -6, -11, -18, -15, -14}}),
		Map.entry("poppy", new int[][]{{-15, -15, -9, -6, -3, 1, 2, 10, 15, 11, 4, -2, -8, -4, 0}, {-16, -17, -11, -6, -4, 1, 3, 10, 15, 12, 4, 0, -9, -4, 2}, {-12, -13, -6, -3, -6, 1, 7, 8, 11, 6, -1, -1, -12, -10, -5}, {-8, -11, -5, 0, 4, 6, 6, 14, 17, 12, 5, 2, -8, -4, -1}, {-7, -5, -4, 0, 2, 4, 4, 10, 14, 7, 3, -2, -10, -8, -4}, {-12, -12, -11, -11, -10, -5, -9, 2, 8, 1, -5, -11, -19, -16, -12}}),
		Map.entry("clacky", new int[][]{{-10, -14, -12, -6, -2, 4, 5, 12, 15, 13, 9, 7, -1, 3, 5}, {-10, -10, -3, 1, -2, 6, 8, 9, 14, 7, 6, 7, -4, -4, -4}, {-13, -17, -18, -12, -12, -7, -5, 0, 4, 2, -3, -2, -16, -12, -9}, {-9, -9, -5, -1, -3, 4, 6, 8, 12, 11, 7, 4, -5, -1, 4}, {-16, -13, -11, -6, -4, 2, -3, 11, 13, 4, -3, -7, -14, -10, -8}, {-13, -17, -17, -14, -6, 0, -2, 6, 11, 10, 7, 1, -7, 1, 1}}),
		Map.entry("thocky", new int[][]{{-7, -15, -12, -6, 6, 9, 8, 10, 11, 2, -7, -8, -11, -18, -19}, {-13, -17, -13, -9, 1, 8, 8, 15, 15, 5, -2, -8, -14, -16, -19}, {-15, -18, -18, -13, -6, 3, 4, 9, 8, -2, -11, -17, -18, -18, -24}, {-12, -17, -12, -8, -4, 8, 9, 13, 13, 1, -8, -10, -13, -19, -20}, {-12, -14, -9, -9, 2, 11, 13, 14, 13, 4, -6, -12, -11, -14, -12}, {-13, -18, -8, -7, 0, 9, 9, 12, 9, 0, -12, -11, -12, -16, -16}}),
		Map.entry("clicky", new int[][]{{-19, -20, -18, -19, -18, -10, -5, 8, 8, 4, -2, 1, 12, 18, 16}, {-19, -21, -19, -21, -16, -9, 4, 12, 12, 8, 1, 3, 8, 13, 11}, {-15, -18, -13, -18, -17, -5, 1, 9, 9, 8, 0, 2, 9, 8, 6}, {-10, -15, -13, -15, -10, -5, 3, 16, 18, 7, -5, -1, 5, 11, 11}, {-17, -18, -14, -15, -10, -4, -1, 13, 16, 5, -3, -5, 2, 9, 11}, {-18, -19, -21, -22, -22, -16, -18, -9, -3, -15, -23, -21, -17, -12, -16}}),
		Map.entry("lego", new int[][]{{-18, -16, -16, -7, -8, -1, 9, 13, 13, 14, 7, 2, 1, -1, 0}, {-19, -23, -21, -17, -12, -4, 2, 3, 10, 10, 8, -3, -7, -5, -4}, {-18, -22, -20, -15, -10, -3, 2, 6, 11, 10, -2, -7, -5, -5, 1}, {-13, -17, -21, -19, -13, -8, -4, -4, 2, 5, -1, -9, -17, -16, -17}, {-12, -16, -17, -17, -18, -15, -13, -9, -6, -1, -9, -14, -21, -21, -24}, {-14, -18, -18, -21, -22, -19, -17, -17, -13, -10, -15, -21, -23, -18, -16}}));

	/** d = Taste, m = breite Taste (Enter, Shift), b = Leertaste, u / v = Loslassen einer normalen / breiten Taste. */
	static final String KINDS = "dmbuv";
	static final int[] COUNT = {10, 3, 2, 5, 2};
	/** Stufen des Reglers „Cremigkeit“; bei MID klingt es wie gebaut oder aufgenommen. */
	static final int STEPS = 10, MID = 6;

	private KeySynth() {
	}

	static String id(String board, char kind, int n, int cream) {
		return "ck_" + board + "_" + kind + n + "_" + cream + "_" + KeyTakes.version(board);
	}

	static short[] pcm(String id) {
		String[] p = id.split("_");
		char kind = p[2].charAt(0);
		int n = Integer.parseInt(p[2].substring(1)), cream = Integer.parseInt(p[3]);
		KeyTake.Strokes t = p.length > 4 && !p[4].equals("0") ? KeyTakes.get(p[1]) : null;
		float[] o = t != null ? take(t, kind, n) : build(p[1], kind, n);
		return finish(soft(o, cream));
	}

	private static float[] take(KeyTake.Strokes t, char kind, int n) {
		if (kind == 'u' || kind == 'v') return t.up().get(n % t.up().size()).clone();
		int size = t.down().size();
		// die tiefsten Anschläge sind für die breiten Tasten
		return t.down().get(kind == 'b' ? n % 2 : kind == 'm' ? (n + 1) % Math.min(4, size) : 1 + n % (size - 1)).clone();
	}

	private static float[] build(String board, char kind, int n) {
		int[][] k = BODY.getOrDefault(board, BODY.get("creamy"));
		boolean up = kind == 'u' || kind == 'v';
		double size = kind == 'b' ? 0.80 : kind == 'm' || kind == 'v' ? 0.91 : 1, len = kind == 'b' ? 1.3 : kind == 'm' ? 1.12 : up ? 0.85 : 1;
		// die Tonlagen sind Eigenschaften der Tastatur und bleiben gleich, jede Fassung verschiebt sie nur ein wenig
		Synth fix = new Synth(0.001), r = new Synth(0.001);
		fix.seed(board.hashCode() * 31 + (up ? 5 : 0));
		r.seed(9001 + n * 7919 + kind * 131 + board.hashCode());
		float[] o = new float[(int) (RATE * 0.13 * len)];
		double[] at = {0.0005, 0.0115 + 0.0025 * r.rnd(), 0.0225 + 0.003 * r.rnd()};
		double shift = size * (1 + 0.025 * r.rnd());
		for (int b = 0; b < BAND.length - 1; b++) {
			double lo = BAND[b], hi = BAND[b + 1], mid = Math.sqrt(lo * hi), dec = 0.0074 * Math.pow(mid / 1000, -0.24) * len;
			double near = 2.2 * r.rnd();
			for (int m = 0; m < 4; m++) {
				double hz = (lo + (hi - lo) * (m + 0.5 + 0.42 * fix.rnd()) / 4) * shift * (1 + 0.012 * r.rnd());
				for (int h = 0; h < 3; h++) {
					double db = k[(up ? 3 : 0) + h][b] + (h == 0 ? -2.5 : h == 1 ? -1.5 : 0.5) + near + 2 * r.rnd() + (kind == 'b' ? 3.5 : kind == 'm' ? 1.5 : 0) * (mid < 700 ? 1 : mid > 2500 ? -1 : 0);
					ring(o, at[h] + 0.0006 * r.rnd() * h, hz, dec, Math.pow(10, db / 20) / Math.sqrt(dec), r.rnd() > 0 ? 1 : -1);
				}
			}
		}
		return o;
	}

	/** Eine gedämpfte Schwingung ab der Zeit at, mit weichem Einsatz von einer halben Millisekunde. */
	private static void ring(float[] o, double at, double hz, double dec, double amp, double sign) {
		double w = Synth.TAU * hz / RATE, q = Math.exp(-1 / (dec * RATE)), c = 2 * q * Math.cos(w), d = q * q, y1 = 0, y2 = -Math.sin(w) / q * amp * sign;
		int a = Math.max(0, (int) (at * RATE)), in = 22, end = Math.min(o.length, a + (int) (dec * RATE * 9));
		for (int i = a; i < end; i++) {
			double y = i == a ? 0 : c * y1 - d * y2;
			y2 = i == a ? y2 : y1;
			y1 = y;
			o[i] += (float) (i - a < in ? y * (i - a) / in : y);
		}
	}

	/** Regler „Cremigkeit“: Höhen und obere Mitten weicher oder klarer. */
	private static float[] soft(float[] o, int cream) {
		if (cream == MID) return o;
		double hi = Math.pow(10, (MID - cream) * (cream > MID ? 1.9 : 0.8) / 20);
		for (double hz : new double[]{1100, 2600}) {
			double g = 1 - Math.exp(-Synth.TAU * hz / RATE), lp = 0;
			for (int i = 0; i < o.length; i++) {
				lp += (o[i] - lp) * g;
				o[i] = (float) (lp + (o[i] - lp) * hi);
			}
		}
		return o;
	}

	/** Alle Tastaturen gleich laut fürs Ohr (Bässe zählen weniger), ohne Knacken am Ende. */
	private static short[] finish(float[] o) {
		double ear = 0, ex = 0, peak = 1e-9, loud = 1e-9;
		int win = Math.min(o.length - 1, RATE / 40), fade = Math.min(o.length / 3, RATE / 50);
		double[] e = new double[o.length];
		for (int i = 0; i < o.length; i++) {
			if (o.length - i <= fade) o[i] *= (o.length - 1 - i) / (float) fade;
			ear = 0.94 * (ear + o[i] - ex);
			ex = o[i];
			e[i] = (i == 0 ? 0 : e[i - 1]) + ear * ear;
			peak = Math.max(peak, Math.abs(o[i]));
		}
		for (int i = win; i < o.length; i++) loud = Math.max(loud, Math.sqrt((e[i] - e[i - win]) / win));
		double g = Math.min(0.17 / loud, 1.1 / peak);
		short[] s = new short[o.length];
		// einzelne Spitzen rund begrenzen, alles darunter bleibt unverändert
		for (int i = 0; i < s.length; i++) {
			double x = o[i] * g, a = Math.abs(x);
			s[i] = (short) Math.round((a < 0.7 ? x : Math.signum(x) * (0.7 + 0.25 * Math.tanh((a - 0.7) / 0.25))) * 32000);
		}
		return s;
	}
}
