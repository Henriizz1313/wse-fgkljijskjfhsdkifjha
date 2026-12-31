package net.henrysmod;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Zerlegt eine Tipp-Aufnahme in einzelne Anschläge: laute werden zu Tastendrücken, leise zum Loslassen. */
final class KeyTake {
	private static final int RATE = Synth.RATE, HOP = 88;

	/** Fertige Anschläge; down nach Tonhöhe sortiert, der tiefste zuerst (passt zur Leertaste). */
	record Strokes(List<float[]> down, List<float[]> up) {}

	private record Hit(int at, int end, double loud, double bright) {}

	private KeyTake() {
	}

	/** null, wenn in der Aufnahme nicht getippt wird (zu kurz oder zu wenige Anschläge). */
	static Strokes cut(short[] pcm) {
		if (pcm.length < RATE * 2) return null;
		// Brummen und Rumpeln unter den Tasten weg (zweimal 6 dB pro Oktave ab 140 Hz)
		float[] v = new float[pcm.length];
		double a = 0, b = 0, xa = 0, xb = 0, k = Math.exp(-Synth.TAU * 140 / RATE);
		for (int i = 0; i < v.length; i++) {
			double x = pcm[i] / 32768.0;
			a = k * (a + x - xa);
			xa = x;
			b = k * (b + a - xb);
			xb = a;
			v[i] = (float) b;
		}
		int n = v.length / HOP;
		double[] e = new double[n];
		for (int i = 0; i < n; i++) {
			double s = 0;
			for (int j = i * HOP; j < (i + 1) * HOP; j++) s += v[j] * v[j];
			e[i] = Math.sqrt(s / HOP);
		}
		double[] sorted = e.clone();
		java.util.Arrays.sort(sorted);
		double quiet = sorted[n / 5], top = sorted[(int) (n * 0.985)];
		if (top < 0.004) return null;
		// Anfang eines Anschlags: plötzlich viel lauter als die 12 ms davor
		List<Integer> on = new ArrayList<>();
		for (int i = 7; i < n - 4; i++) {
			double before = 0, now = Math.max(e[i], e[i + 1]);
			for (int j = i - 6; j < i; j++) before += e[j] / 6;
			if (now < before * 2.2 + quiet * 0.5 || now < top * 0.1) continue;
			if (!on.isEmpty() && i - on.getLast() < 17) continue;
			on.add(i);
		}
		if (on.size() < 12) return null;
		List<Hit> hits = new ArrayList<>();
		for (int i = 0; i < on.size(); i++) {
			// genau an die Stelle, an der der Ton losgeht
			int at = on.get(i) * HOP, end = i + 1 < on.size() ? (on.get(i + 1) - 2) * HOP : v.length;
			double pk = 0;
			for (int j = at; j < Math.min(v.length, at + 2 * HOP); j++) pk = Math.max(pk, Math.abs(v[j]));
			while (at < v.length - 1 && Math.abs(v[at]) < pk * 0.12) at++;
			at = Math.max(0, at - 44);
			end = Math.min(end, at + RATE * 16 / 100);
			if (end - at < RATE * 45 / 1000) continue;
			double s = 0, d = 0;
			int w = Math.min(end - at, RATE / 25);
			for (int j = at + 1; j < at + w; j++) {
				s += v[j] * v[j];
				d += (v[j] - v[j - 1]) * (v[j] - v[j - 1]);
			}
			hits.add(new Hit(at, end, Math.sqrt(s / w), Math.sqrt(d / Math.max(1e-12, s))));
		}
		if (hits.size() < 8) return null;
		hits.sort(Comparator.comparingDouble(h -> -h.loud()));
		// die allerlautesten sind oft zwei Tasten zugleich
		int skip = hits.size() / 20, nd = Math.min(14, Math.max(4, hits.size() / 3)), nu = Math.min(6, Math.max(2, hits.size() / 6));
		List<Hit> top3 = new ArrayList<>(hits.subList(skip, Math.min(hits.size(), skip + Math.max(nd, hits.size() / 2))));
		// darunter die mit dem längsten freien Ausklang nehmen
		top3.sort(Comparator.comparingInt(h -> h.at() - h.end()));
		List<Hit> down = new ArrayList<>(top3.subList(0, Math.min(nd, top3.size())));
		down.sort(Comparator.comparingDouble(Hit::bright));
		List<Hit> low = new ArrayList<>(hits.subList(hits.size() * 6 / 10, hits.size() * 9 / 10 + 1));
		low.sort(Comparator.comparingInt(h -> h.at() - h.end()));
		return new Strokes(down.stream().map(h -> clip(v, h)).toList(), low.stream().limit(nu).map(h -> clip(v, h)).toList());
	}

	private static float[] clip(float[] v, Hit h) {
		float[] o = java.util.Arrays.copyOfRange(v, h.at(), h.end());
		int in = 30, out = o.length * 2 / 5;
		for (int i = 0; i < in; i++) o[i] *= i / (float) in;
		for (int i = 0; i < out; i++) {
			float q = i / (float) out;
			o[o.length - 1 - i] *= q * q * (3 - 2 * q);
		}
		return o;
	}
}
