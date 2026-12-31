package net.henrysmod;

import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * Fertig ausgerechnete Cosmetic-Modelle: Rundungen und Farben werden einmal berechnet und dann behalten,
 * statt sie in jedem Bild für jede Box neu zu rechnen. Das Aussehen ist dasselbe.
 */
final class Baked {
	/** Eckpunkte: Position, Farbe und ob der Punkt zu einer Leucht-Box gehört. */
	static final class Mesh {
		float[] pos = new float[288];
		int[] col = new int[96];
		boolean[] lit = new boolean[96];
		int n;
		/** Nichts durchsichtig: Minecraft muss die Flächen nicht nach Entfernung sortieren. */
		boolean opaque = true;

		void add(float x, float y, float z, int c, boolean glow) {
			if (n == col.length) {
				pos = Arrays.copyOf(pos, n * 6);
				col = Arrays.copyOf(col, n * 2);
				lit = Arrays.copyOf(lit, n * 2);
				planes = Arrays.copyOf(planes, n * 4);
			}
			pos[n * 3] = x;
			pos[n * 3 + 1] = y;
			pos[n * 3 + 2] = z;
			col[n] = c;
			lit[n++] = glow;
			opaque &= c >>> 24 == 255;
			if (n % 4 == 0) {
				plane(n - 4, n - 3, n - 2, n * 2 - 8);
				plane(n - 2, n - 1, n - 4, n * 2 - 4);
			}
		}

		/** Je Viereck zwei Dreiecks-Ebenen (Richtung nach außen und Abstand), zum Weglassen der Rückseiten. */
		private float[] planes = new float[192];
		private float cx, cy, cz;
		/** Dasselbe Teil ohne Rundungen, für große Entfernung; round = größte Rundung. */
		Mesh sharp;
		float round;

		/** Mitte der nächsten Box: danach richtet sich, wo außen ist. */
		Mesh box(float x0, float y0, float z0, float x1, float y1, float z1) {
			cx = (x0 + x1) / 2;
			cy = (y0 + y1) / 2;
			cz = (z0 + z1) / 2;
			return this;
		}

		private void plane(int a, int b, int c, int o) {
			a *= 3;
			b *= 3;
			c *= 3;
			float ux = pos[b] - pos[a], uy = pos[b + 1] - pos[a + 1], uz = pos[b + 2] - pos[a + 2], vx = pos[c] - pos[a], vy = pos[c + 1] - pos[a + 1], vz = pos[c + 2] - pos[a + 2];
			float x = uy * vz - uz * vy, y = uz * vx - ux * vz, z = ux * vy - uy * vx, l = (float) Math.sqrt(x * x + y * y + z * z);
			if (l > 0) l = 1 / l;
			if (x * (pos[a] - cx) + y * (pos[a + 1] - cy) + z * (pos[a + 2] - cz) < 0) l = -l;
			planes[o] = x * l;
			planes[o + 1] = y * l;
			planes[o + 2] = z * l;
			planes[o + 3] = planes[o] * pos[a] + planes[o + 1] * pos[a + 1] + planes[o + 2] * pos[a + 2];
		}

		/**
		 * alpha -1 = Farben wie berechnet, sonst diese Deckkraft für alle.
		 * front: nur Flächen, die zum Auge zeigen. In der Welt sitzt es im Nullpunkt; Rückseiten liegen hinter der eigenen Box
		 * und sind nie zu sehen. Etwas Spielraum, weil die Kamera beim Laufen wackelt.
		 */
		void draw(VertexConsumer vc, MatrixStack.Entry e, float dir, int light, int alpha, boolean front) {
			draw(vc, e, dir, light, alpha, front, OverlayTexture.DEFAULT_UV);
		}

		void draw(VertexConsumer vc, MatrixStack.Entry e, float dir, int light, int alpha, boolean front, int over) {
			Matrix4f m = e.getPositionMatrix();
			float a0 = m.m00(), a1 = m.m01(), a2 = m.m02(), b0 = m.m10(), b1 = m.m11(), b2 = m.m12(), c0 = m.m20(), c1 = m.m21(), c2 = m.m22(), d0 = m.m30(), d1 = m.m31(), d2 = m.m32();
			float ex = 0, ey = 0, ez = 0, gap = 0;
			if (front) {
				Vector3f eye = m.invertAffine(new Matrix4f()).getTranslation(new Vector3f());
				ex = eye.x;
				ey = eye.y;
				ez = eye.z;
				gap = 0.2f / (float) Math.sqrt(a0 * a0 + a1 * a1 + a2 * a2);
			}
			float[] p = planes;
			for (int i = 0, k = 0; i < n; i++, k += 3) {
				if (front && (i & 3) == 0) {
					int o = i * 2;
					if (p[o] * ex + p[o + 1] * ey + p[o + 2] * ez + gap < p[o + 3] && p[o + 4] * ex + p[o + 5] * ey + p[o + 6] * ez + gap < p[o + 7]) {
						i += 3;
						k += 9;
						continue;
					}
				}
				float x = pos[k], y = pos[k + 1], z = pos[k + 2];
				vc.vertex(a0 * x + (b0 * y + (c0 * z + d0)), a1 * x + (b1 * y + (c1 * z + d1)), a2 * x + (b2 * y + (c2 * z + d2)),
					alpha < 0 ? col[i] : alpha << 24 | col[i], 0.5f, 0.5f, over, lit[i] ? FULL : light, 0f, dir, 0f);
			}
		}
	}

	/** Eine bewegliche Gruppe eines Modells; glow = Leucht-Hülle oder null. */
	record Part(String group, float[] pivot, Mesh body, Mesh glow) {}

	/** Bildpunkte je Block in einem Block Entfernung; wird einmal pro Bild gesetzt. */
	static float zoom = 1000;

	/**
	 * Mit oder ohne Rundungen? Wo die Rundung weniger als einen halben Bildpunkt wegnimmt, sieht man sie nicht,
	 * sie macht aber neunmal so viele Flächen. In der Welt zählt der Abstand, in Menüs nur die Größe.
	 */
	static Mesh pick(Mesh m, MatrixStack.Entry e, boolean menu, float limit) {
		if (m.sharp == null) return m;
		Matrix4f p = e.getPositionMatrix();
		float size = (float) Math.sqrt(p.m00() * p.m00() + p.m01() * p.m01() + p.m02() * p.m02());
		if (!menu) size *= zoom / Math.max(0.5f, (float) Math.sqrt(p.m30() * p.m30() + p.m31() * p.m31() + p.m32() * p.m32()) - 0.3f);
		return m.round * 0.42f * size < limit ? m.sharp : m;
	}

	static final int FULL = 0xF000F0;
	private static final Map<Object, Part[]> PARTS = new IdentityHashMap<>();
	private static final Map<String, Object> KEEP = new HashMap<>();
	private static final Object NONE = new Object();

	private Baked() {
	}

	/** Modell nur einmal bauen und danach immer dasselbe zurückgeben (auch „gibt es nicht“ wird gemerkt). */
	@SuppressWarnings("unchecked")
	static <T> T keep(String kind, String id, Function<String, T> make) {
		String k = kind + id;
		Object o = KEEP.get(k);
		if (o == null) {
			T made = make.apply(id);
			KEEP.put(k, o = made == null ? NONE : made);
		}
		return o == NONE ? null : (T) o;
	}

	static Part[] of(Models.Model m) {
		Part[] p = PARTS.get(m);
		if (p != null) return p;
		Map<String, List<Models.Box>> groups = new LinkedHashMap<>();
		for (Models.Box b : m.boxes()) groups.computeIfAbsent(b.group(), k -> new ArrayList<>()).add(b);
		p = new Part[groups.size()];
		int i = 0;
		for (var en : groups.entrySet()) {
			Mesh body = new Mesh(), glow = null;
			body.sharp = new Mesh();
			for (Models.Box b : en.getValue()) {
				clean(body, b.x0(), b.y0(), b.z0(), b.x1(), b.y1(), b.z1(), b.color(), b.glow());
				if (!b.glow()) continue;
				if (glow == null) (glow = new Mesh()).sharp = new Mesh();
				Mesh g = glow;
				float o = 0.12f, x0 = b.x0() - o, y0 = b.y0() - o, z0 = b.z0() - o, x1 = b.x1() + o, y1 = b.y1() + o, z1 = b.z1() + o;
				int c = b.color() & 0xFFFFFF;
				float r = RoundBox.radius(x1 - x0, y1 - y0, z1 - z0);
				g.round = Math.max(g.round, r);
				RoundBox.mesh(x0, y0, z0, x1, y1, z1, 0, 1, (x, y, z, nx, ny, nz) -> g.sharp.add(x, y, z, c, true));
				RoundBox.mesh(x0, y0, z0, x1, y1, z1, r, 1, (x, y, z, nx, ny, nz) -> g.add(x, y, z, c, true));
			}
			String g = en.getKey();
			p[i++] = new Part(g, g.equals("main") ? null : m.pivots().getOrDefault(g, new float[]{0, 0, 0}), body, glow);
		}
		// durchsichtige Teile brauchen beim Sortieren das ganze Modell
		boolean opaque = true;
		for (Part q : p) opaque &= q.body.opaque;
		for (Part q : p) q.body.opaque = q.body.sharp.opaque = opaque;
		PARTS.put(m, p);
		return p;
	}

	private static int petColor;

	static Part[] of(PetModels.Pet pet, int recolor) {
		// eigene Farbe geändert: neu ausrechnen (beim Ziehen am Farbregler nicht alles aufheben)
		if (recolor != petColor) {
			petColor = recolor;
			PARTS.keySet().removeIf(k -> k instanceof PetModels.Pet);
		}
		Part[] p = PARTS.get(pet);
		if (p != null) return p;
		Map<String, List<PetModels.Box>> groups = new LinkedHashMap<>();
		for (PetModels.Box b : pet.boxes()) groups.computeIfAbsent(b.group(), k -> new ArrayList<>()).add(b);
		p = new Part[groups.size()];
		int i = 0;
		boolean opaque = true;
		for (var en : groups.entrySet()) {
			Mesh body = new Mesh();
			body.sharp = new Mesh();
			for (PetModels.Box b : en.getValue()) clean(body, b.x0(), b.y0(), b.z0(), b.x1(), b.y1(), b.z1(), CosmeticFeature.recolor(b.color(), recolor), false);
			opaque &= body.opaque;
			p[i++] = new Part(en.getKey(), pet.pivots().get(en.getKey()), body, null);
		}
		for (Part q : p) q.body.opaque = q.body.sharp.opaque = opaque;
		PARTS.put(pet, p);
		return p;
	}

	/** Box mit runden Kanten: oben hell, Seiten mit weichem Verlauf, unten dunkel. */
	private static void clean(Mesh out, float x0, float y0, float z0, float x1, float y1, float z1, int col, boolean glow) {
		float h = Math.max(0.01f, y1 - y0);
		float r = RoundBox.radius(x1 - x0, h, z1 - z0);
		out.round = Math.max(out.round, r);
		clean(out.box(x0, y0, z0, x1, y1, z1), x0, y0, z0, x1, y1, z1, r, h, col, glow);
		clean(out.sharp.box(x0, y0, z0, x1, y1, z1), x0, y0, z0, x1, y1, z1, 0, h, col, glow);
	}

	private static void clean(Mesh out, float x0, float y0, float z0, float x1, float y1, float z1, float r, float h, int col, boolean glow) {
		RoundBox.mesh(x0, y0, z0, x1, y1, z1, r, 1, (x, y, z, nx, ny, nz) ->
			out.add(x, y, z, shade(col, 0.90f - 0.20f * ny - 0.10f * Math.abs(nx) + 0.06f * Math.abs(nz) - 0.14f * (y - y0) / h * (1 - Math.abs(ny))), glow));
	}

	static int shade(int col, float k) {
		int r = Math.min(255, Math.round(((col >> 16) & 255) * k)), g = Math.min(255, Math.round(((col >> 8) & 255) * k)), b = Math.min(255, Math.round((col & 255) * k));
		return (col & 0xFF000000) | (r << 16) | (g << 8) | b;
	}

	// ------------------------------------------------------------ Leuchtkugel
	private static float[] orb;
	/** Helligkeitsstufe je Eckpunkt und die Stufen selbst. */
	private static int[] orbK;
	private static float[] orbShade;

	/** Kleine Leuchtkugel mit Halbmesser r; soft = blendet durchsichtig aus statt dunkel zu werden. */
	static void orb(VertexConsumer vc, MatrixStack.Entry e, float x, float y, float z, float r, int col, boolean soft, float dir, boolean front) {
		if (orb == null) {
			List<Float> ks = new ArrayList<>();
			Mesh m = new Mesh();
			RoundBox.mesh(-1, -1, -1, 1, 1, 1, 0.98f, 2, (px, py, pz, ax, ay, az) -> {
				float k = 0.85f - 0.2f * ay;
				int i = ks.indexOf(k);
				if (i < 0) {
					i = ks.size();
					ks.add(k);
				}
				m.add(px, py, pz, i, true);
			});
			orbK = Arrays.copyOf(m.col, m.n);
			orbShade = new float[ks.size()];
			for (int i = 0; i < orbShade.length; i++) orbShade[i] = ks.get(i);
			orb = Arrays.copyOf(m.pos, m.n * 3);
		}
		int[] c = new int[orbShade.length];
		for (int i = 0; i < c.length; i++) c[i] = soft && orbShade[i] < 1f ? Math.round((col >>> 24) * orbShade[i]) << 24 | col & 0xFFFFFF : shade(col, orbShade[i]);
		Matrix4f m = e.getPositionMatrix();
		float d0 = m.m00() * x + m.m10() * y + m.m20() * z + m.m30(), d1 = m.m01() * x + m.m11() * y + m.m21() * z + m.m31(), d2 = m.m02() * x + m.m12() * y + m.m22() * z + m.m32();
		float a0 = m.m00() * r, a1 = m.m01() * r, a2 = m.m02() * r, b0 = m.m10() * r, b1 = m.m11() * r, b2 = m.m12() * r, c0 = m.m20() * r, c1 = m.m21() * r, c2 = m.m22() * r;
		for (int i = 0, k = 0; i < orbK.length; i++, k += 3) {
			if (front && (i & 3) == 0) {
				// Mitte des Vierecks = Richtung nach außen; zeigt es vom Auge weg, zeichnet die Grafikkarte es sowieso nicht
				float qx = orb[k] + orb[k + 6], qy = orb[k + 1] + orb[k + 7], qz = orb[k + 2] + orb[k + 8];
				float wx = a0 * qx + b0 * qy + c0 * qz, wy = a1 * qx + b1 * qy + c1 * qz, wz = a2 * qx + b2 * qy + c2 * qz;
				if (wx * d0 + wy * d1 + wz * d2 > 0.35f * (float) Math.sqrt(wx * wx + wy * wy + wz * wz)) {
					i += 3;
					k += 9;
					continue;
				}
			}
			float px = orb[k], py = orb[k + 1], pz = orb[k + 2];
			vc.vertex(a0 * px + b0 * py + c0 * pz + d0, a1 * px + b1 * py + c1 * pz + d1, a2 * px + b2 * py + c2 * pz + d2, c[orbK[i]], 0.5f, 0.5f, OverlayTexture.DEFAULT_UV, FULL, 0f, dir, 0f);
		}
	}
}
