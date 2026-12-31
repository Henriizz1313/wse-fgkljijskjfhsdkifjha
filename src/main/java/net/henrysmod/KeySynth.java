package net.henrysmod;

import java.util.Map;

/**
 * Klang der Tastaturen für {@link CreamyKeys}, berechnet wie bei einer echten Tastatur: ein weicher Stoß (Taste trifft auf die Platte)
 * bringt viele kleine, stark gedämpfte Schwingungen von Kappe, Platte und Gehäuse zum Klingen. Je breiter der Stoß, desto cremiger.
 */
final class KeySynth {
	private static final int RATE = Synth.RATE;

	/** f = tiefster Gehäuseton, n = Anzahl der Schwingungen, top = höchste davon (Vielfaches von f), tilt = wie viel leiser pro Oktave (dB),
	 * dec = Ausklang (ms), wide = Breite des Stoßes (ms), air = weiches Rauschen, lp = Höhengrenze (Hz), tick = feiner Kontakt, pop = runder Bauch, room = Raum. */
	private record Body(double f, int n, double top, double tilt, double dec, double wide, double air, double lp, double tick, double pop, double room) {}

	private static final Map<String, Body> BODY = Map.ofEntries(
		Map.entry("cream", new Body(275, 18, 7, 3.6, 17, 1.7, 0.32, 2700, 0.06, 0.55, 0.05)),
		Map.entry("butter", new Body(235, 14, 6, 6.5, 19, 2.5, 0.24, 1700, 0.02, 0.70, 0.04)),
		Map.entry("milk", new Body(320, 15, 6, 5.0, 15, 2.1, 0.26, 2100, 0.03, 0.85, 0.05)),
		Map.entry("marsh", new Body(190, 12, 6, 7.5, 21, 3.4, 0.22, 1200, 0.00, 0.80, 0.03)),
		Map.entry("silk", new Body(350, 16, 6, 4.5, 11, 1.7, 0.36, 2600, 0.05, 0.40, 0.03)),
		Map.entry("caramel", new Body(215, 18, 8, 5.0, 26, 2.1, 0.26, 2000, 0.04, 0.65, 0.09)),
		Map.entry("choco", new Body(170, 16, 8, 6.0, 25, 2.4, 0.26, 1600, 0.03, 0.75, 0.06)),
		Map.entry("thock", new Body(145, 16, 9, 5.5, 30, 2.0, 0.28, 1700, 0.05, 0.80, 0.10)),
		Map.entry("marble", new Body(430, 14, 5, 2.5, 13, 1.1, 0.22, 3800, 0.10, 0.35, 0.05)),
		Map.entry("linear", new Body(310, 16, 7, 4.0, 13, 1.5, 0.36, 2900, 0.08, 0.40, 0.03)),
		Map.entry("tactile", new Body(270, 16, 7, 4.5, 16, 1.7, 0.32, 2600, 0.14, 0.50, 0.04)),
		Map.entry("clicky", new Body(300, 16, 8, 3.5, 13, 1.2, 0.30, 4200, 0.45, 0.35, 0.04)),
		Map.entry("alu", new Body(290, 18, 9, 3.5, 24, 1.4, 0.26, 3400, 0.10, 0.40, 0.13)),
		Map.entry("wood", new Body(360, 8, 5, 5.0, 24, 1.6, 0.16, 2400, 0.04, 0.45, 0.07)),
		Map.entry("dome", new Body(180, 10, 5, 7.0, 16, 3.0, 0.34, 1400, 0.02, 1.00, 0.02)),
		Map.entry("silent", new Body(175, 12, 5, 8.0, 13, 3.6, 0.30, 950, 0.00, 0.50, 0.00)),
		Map.entry("office", new Body(330, 14, 7, 3.0, 9, 1.4, 0.55, 3000, 0.12, 0.25, 0.02)),
		Map.entry("typer", new Body(280, 14, 9, 2.5, 18, 1.0, 0.36, 4600, 0.35, 0.35, 0.06)));

	/** d = Taste, m = breite Taste (Enter, Shift), b = Leertaste, u / v = Loslassen einer normalen / breiten Taste. */
	static final String KINDS = "dmbuv";
	static final int[] COUNT = {6, 3, 3, 4, 2};
	/** Stufen des Reglers „Cremigkeit“. */
	static final int STEPS = 10;

	static String id(String board, char kind, int n, int cream) {
		return "ck_" + board + "_" + kind + n + "_" + cream;
	}

	/** id = "ck_" + Tastatur + "_" + Art + Nummer + "_" + Cremigkeit (0 bis STEPS). */
	static short[] pcm(String id) {
		String[] p = id.split("_");
		char kind = p[2].charAt(0);
		int n = Integer.parseInt(p[2].substring(1));
		// 0 = klackig, 1 = so gebaut wie oben, darüber noch weicher
		double soft = p.length > 3 ? Integer.parseInt(p[3]) / (double) STEPS * 1.6 : 1;
		Body k = BODY.get(p[1]);
		double open = Math.pow(2, 1.9 * (1 - soft));
		if (k == null) {
			Synth s = Synth.keyboard(p[1], kind == 'm' ? 'b' : kind == 'v' ? 'u' : kind, n);
			lowpass(s.b, 3600 * open);
			return finish(s.b);
		}
		boolean up = kind == 'u' || kind == 'v';
		double size = switch (kind) {
			case 'b' -> 0.72;
			case 'm' -> 0.86;
			case 'u' -> 1.38;
			case 'v' -> 1.18;
			default -> 1;
		};
		double len = up ? 0.6 : kind == 'b' ? 1.35 : kind == 'm' ? 1.15 : 1;
		Synth r = new Synth(0.001);
		r.seed(4001 + n * 7919 + kind * 131 + p[1].hashCode() % 1000);
		float[] x = new float[(int) (RATE * (0.10 + k.dec * len * 0.0085 + k.room))];
		double wide = k.wide * 0.42 * Math.pow(2, 2.0 * (soft - 1)) * (up ? 0.8 : kind == 'b' ? 1.25 : 1), f = k.f * size * (1 + 0.02 * r.rnd());

		// Anstoß: Hauptstoß, kurz danach ein kleiner zweiter (Platte federt zurück), breite Tasten setzen links und rechts leicht versetzt auf
		pulse(x, 0.0015, wide, 1);
		pulse(x, 0.0015 + wide * 0.001 + 0.0035 + 0.001 * r.rnd(), wide * 1.2, up ? 0.12 : 0.2);
		if (kind == 'b' || kind == 'm') pulse(x, 0.0085 + 0.002 * r.rnd(), wide * 1.3, 0.32);
		float[] air = new float[x.length];
		double lo = 0, sm = 0;
		for (int i = 0; i < air.length; i++) {
			double t = i / (double) RATE - 0.0008, e = t < 0 ? 0 : Math.min(1, t / (wide * 0.0012)) * Math.exp(-t / (0.0045 * len));
			lo += (r.rnd() - lo) * 0.22;
			sm += (lo - sm) * 0.22;
			air[i] = (float) (sm * e);
			// ein Teil des Rauschens stößt auch das Gehäuse an, so klingt kein Anschlag glatt oder künstlich
			x[i] += (float) (sm * e * 0.05 * k.air);
		}

		// Gehäuse: gedämpfte Schwingungen, unregelmäßig verteilt, hohe leiser und kürzer
		float[] o = new float[x.length];
		for (int m = 0; m < k.n; m++) {
			double q = Math.pow(k.top, m / (k.n - 1.0)) * (m == 0 ? 1 : 1 + 0.055 * r.rnd()), hz = f * q;
			double amp = Math.pow(10, -k.tilt * 0.55 * Math.log(q) / Math.log(2) / 20) * (m == 0 ? 1 : 0.75 + 0.35 * r.rnd()) * (m % 2 == 0 ? 1 : -0.8);
			ring(x, o, hz, k.dec * len * 0.001 * Math.pow(q, -0.55), amp);
		}
		// runder Bauch: tiefer Ton, der beim Aufsetzen ein Stück nach unten rutscht
		double ph = 0, pop = k.pop * (up ? 0.5 : 1) * (0.2 + 0.6 * soft);
		for (int i = 0; i < o.length; i++) {
			double t = i / (double) RATE - 0.0015;
			if (t < 0) continue;
			ph += f * (1.02 + 0.38 * Math.exp(-t / 0.007)) / RATE;
			double a = Math.min(1, t / 0.0018);
			o[i] += (float) (Math.sin(ph * Synth.TAU) * a * a * (3 - 2 * a) * Math.exp(-t / (k.dec * len * 0.00085)) * pop);
		}
		for (int i = 0; i < o.length; i++) o[i] += (float) (air[i] * k.air * 7);
		if (p[1].equals("alu")) for (double q : new double[]{4.1, 6.3}) ring(x, o, f * q, 0.030 * len, 0.30);
		if (p[1].equals("typer") && !up) for (double q : new double[]{5.2, 8.1}) ring(x, o, f * q, 0.016, 0.5);
		if (p[1].equals("typer") && kind == 'b') ring(x, o, 2100, 0.07, 0.5);

		lowpass(o, k.lp * open * (up ? 1.2 : kind == 'b' ? 0.85 : 1));
		// feiner Kontakt ganz am Anfang, damit es trotz Weichheit direkt wirkt
		double tick = k.tick * Math.max(0, 1.7 - soft * 0.7) * peak(o);
		if (tick > 0) {
			Synth s = new Synth(0.03);
			s.seed(99 + n * 31 + kind);
			double hz = 2700 * Math.pow(open, 0.4) * (1 + 0.05 * r.rnd());
			s.noise(p[1].equals("tactile") || p[1].equals("clicky") ? 0 : 0.0008, hz, hz * 0.8, 0.004, 0.7, 1, 0.0007, 0.0028, false);
			double g = tick / Math.max(1e-6, peak(s.b));
			for (int i = 0; i < s.b.length; i++) o[i] += (float) (s.b[i] * g);
		}
		if (k.room > 0) room(o, k.room);
		return finish(o);
	}

	private static double peak(float[] o) {
		double p = 0;
		for (float v : o) p = Math.max(p, Math.abs(v));
		return p;
	}

	/** Runder Stoß ohne Kanten; Fläche immer gleich, damit breite Stöße nur weicher und nicht lauter werden. */
	private static void pulse(float[] x, double at, double ms, double amp) {
		int a = (int) (at * RATE), n = Math.max(4, (int) (ms * 0.001 * RATE));
		for (int i = 0; i < n && a + i < x.length; i++) x[a + i] += (float) ((1 - Math.cos(Synth.TAU * (i + 0.5) / n)) / n * amp);
	}

	/** Eine gedämpfte Schwingung, angestoßen von x. */
	private static void ring(float[] x, float[] o, double hz, double dec, double amp) {
		if (hz > 9000) return;
		double w = Synth.TAU * hz / RATE, q = Math.exp(-1 / (dec * RATE)), a = 2 * q * Math.cos(w), b = q * q, g = Math.sin(w), y1 = 0, y2 = 0;
		for (int i = 0; i < x.length; i++) {
			double y = a * y1 - b * y2 + g * x[i];
			y2 = y1;
			y1 = y;
			o[i] += (float) (y * amp);
		}
	}

	/** Sanfte Höhengrenze (12 dB pro Oktave, ohne Überschwingen). */
	private static void lowpass(float[] o, double hz) {
		double g = 1 - Math.exp(-Synth.TAU * Math.min(16000, hz * 1.55) / RATE), a = 0, b = 0;
		for (int i = 0; i < o.length; i++) {
			a += (o[i] - a) * g;
			b += (a - b) * g;
			o[i] = (float) b;
		}
	}

	/** Kleiner, dunkler Raum: ein paar frühe Rückwürfe vom Tisch. */
	private static void room(float[] o, double mix) {
		int[] at = {331, 577, 863, 1201, 1613};
		float[] d = o.clone();
		double lp = 0;
		for (int i = 0; i < o.length; i++) {
			double s = 0;
			for (int k = 0; k < at.length; k++) if (i >= at[k]) s += d[i - at[k]] * (1 - k * 0.16) * (k % 2 == 0 ? 1 : -1);
			lp += (s - lp) * 0.16;
			o[i] += (float) (lp * mix * 2.4);
		}
	}

	/** Alle Tastaturen gleich laut fürs Ohr (Bässe zählen weniger), ohne Knacken am Anfang und Ende. */
	private static short[] finish(float[] o) {
		double hp = 0, px = 0, ear = 0, ex = 0;
		int win = RATE / 40, fade = Math.min(o.length / 3, RATE / 40);
		double[] e = new double[o.length];
		for (int i = 0; i < o.length; i++) {
			hp = 0.994 * (hp + o[i] - px);
			px = o[i];
			o[i] = (float) hp;
			if (o.length - i <= fade) o[i] *= (o.length - 1 - i) / (float) fade;
			ear = 0.94 * (ear + o[i] - ex);
			ex = o[i];
			e[i] = (i == 0 ? 0 : e[i - 1]) + ear * ear;
		}
		double loud = 1e-9;
		for (int i = win; i < o.length; i++) loud = Math.max(loud, Math.sqrt((e[i] - e[i - win]) / win));
		double g = Math.min(0.24 / loud, 1.5 / Math.max(1e-9, peak(o)));
		short[] s = new short[o.length];
		// weiche Grenze statt hartem Abschneiden, macht den Bauch etwas voller
		for (int i = 0; i < s.length; i++) s[i] = (short) Math.round(Math.tanh(o[i] * g) * 32000);
		return s;
	}
}
