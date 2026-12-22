package net.henrysmod;

/** Box mit runden Kanten und Ecken als Netz aus Vierecken, mit Normalen für weiche Schattierung. */
public final class RoundBox {
	public interface Sink {
		/** Eckpunkt: Position und Normale; vier hintereinander ergeben ein Viereck. */
		void vertex(float x, float y, float z, float nx, float ny, float nz);
	}

	private RoundBox() {
	}

	/** Passende Rundung: dünne Teile bleiben scharf. */
	public static float radius(float dx, float dy, float dz) {
		float min = Math.min(dx, Math.min(dy, dz));
		return min < 0.25f ? 0f : Math.min(0.85f, min * 0.27f);
	}

	public static void mesh(float x0, float y0, float z0, float x1, float y1, float z1, float r, int seg, Sink out) {
		float[] c = {(x0 + x1) / 2, (y0 + y1) / 2, (z0 + z1) / 2}, in = {(x1 - x0) / 2 - r, (y1 - y0) / 2 - r, (z1 - z0) / 2 - r};
		int n = r <= 0 ? 2 : 2 * (seg + 1);
		float[] a = new float[n], side = new float[n];
		for (int i = 0; i < n; i++) {
			int half = n / 2, k = i < half ? i : n - 1 - i;
			side[i] = i < half ? -1 : 1;
			a[i] = r <= 0 ? 0 : side[i] * (float) Math.tan(Math.PI / 4 * (1 - k / (double) seg));
		}
		float[] v = new float[3], d = new float[3];
		for (int axis = 0; axis < 3; axis++) {
			int u = (axis + 1) % 3, w = (axis + 2) % 3;
			for (int s = -1; s <= 1; s += 2)
				for (int i = 0; i + 1 < n; i++)
					for (int j = 0; j + 1 < n; j++)
						for (int n4 = 0; n4 < 4; n4++) {
							// Reihenfolge so, dass alle Flächen nach außen zeigen (manche Ebenen zeichnen nur Vorderseiten)
							int q = s > 0 ? n4 : 3 - n4;
							int iu = i + (q == 1 || q == 2 ? 1 : 0), iw = j + (q >= 2 ? 1 : 0);
							d[axis] = s;
							d[u] = a[iu];
							d[w] = a[iw];
							float l = 1f / (float) Math.sqrt(d[0] * d[0] + d[1] * d[1] + d[2] * d[2]);
							v[axis] = c[axis] + s * in[axis] + r * d[axis] * l;
							v[u] = c[u] + side[iu] * in[u] + r * d[u] * l;
							v[w] = c[w] + side[iw] * in[w] + r * d[w] * l;
							out.vertex(v[0], v[1], v[2], d[0] * l, d[1] * l, d[2] * l);
						}
		}
	}
}
