package net.henrysmod;

import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.henrysmod.gui.Quads;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Treffer-Effekte (Schlag, Mace, Kill). Jeder Effekt ist eine reine Funktion aus Zeit und Zufallszahl; dieselben Formen
 * werden in der Welt in 3D gezeichnet (mit Tiefe, auch in F5) und im Menü als laufende Vorschau.
 */
public final class HitFx {
	public interface Painter {
		/** t = Sekunden seit dem Treffer, p = Fortschritt 0..1. */
		void paint(Draw d, float t, float p);
	}

	public record Def(String name, String info, int c1, int c2, float time, Painter fn) {}

	private static final float PI = (float) Math.PI, TAU = PI * 2;

	private HitFx() {
	}

	private static Identifier tex(String n) {
		return Identifier.of("henrysmod", "textures/fx/" + n + ".png");
	}

	public static final Identifier GLOW = tex("glow"), ORB = tex("orb"), FLARE = tex("flare"), RING = tex("ring"), WAVE = tex("wave"), SLASH = tex("slash"),
		CLAW = tex("claw"), SMOKE = tex("smoke"), FLAME = tex("flame"), BEAM = tex("beam"), PETAL = tex("petal"), FEATHER = tex("feather"),
		FLAKE = tex("flake"), HEART = tex("heart"), STAR = tex("star"), BUBBLE = tex("bubble"), CRACK = tex("crack"), RUNE = tex("rune"),
		LEAF = tex("leaf"), BLOSSOM = tex("blossom");

	public static final Def[] DEFS = {
		new Def("Katana-Schnitt", "Drei blitzschnelle Klingenbögen", 0xFFFF4D6D, 0xFFFFE3EA, 0.75f, HitFx::katana),
		new Def("Schattenklauen", "Vier Krallen reißen durch die Luft", 0xFF8A4DFF, 0xFFE6D8FF, 0.85f, HitFx::claws),
		new Def("Druckwelle", "Saubere Schallwelle über den Boden", 0xFFFFFFFF, 0xFFBFE3FF, 1.0f, HitFx::shock),
		new Def("Kristall-Splitter", "Leuchtende Kristalle zerspringen", 0xFFE86BFF, 0xFF9AE6FF, 1.2f, HitFx::shards),
		new Def("Phönix", "Feuerflügel steigen auf", 0xFFFF7A1A, 0xFFFFE07A, 1.5f, HitFx::phoenix),
		new Def("Gewitter", "Blitze schlagen vom Himmel ein", 0xFF7FB8FF, 0xFFFFFFFF, 0.9f, HitFx::storm),
		new Def("Runenkreis", "Magischer Kreis mit Lichtsäule", 0xFF9B5CFF, 0xFFE9D6FF, 1.8f, HitFx::runes),
		new Def("Schwarzes Loch", "Saugt alles ein und platzt", 0xFFFF8A3D, 0xFFFFE2B0, 1.7f, HitFx::hole),
		new Def("Supernova", "Heller Knall mit langen Strahlen", 0xFFFFB84D, 0xFFFFFFFF, 1.1f, HitFx::supernova),
		new Def("Kirschblüten", "Blütensturm um den Gegner", 0xFFFF9CC6, 0xFFFFE4EF, 1.8f, HitFx::sakura),
		new Def("Eisstacheln", "Eis bricht aus dem Boden", 0xFF7FD4FF, 0xFFF0FBFF, 1.4f, HitFx::ice),
		new Def("Seelenflug", "Geister kreisen nach oben", 0xFF3FE0E8, 0xFFD8FFFF, 1.7f, HitFx::souls),
		new Def("Herzklopfen", "Herzen ploppen im Takt auf", 0xFFFF4D7A, 0xFFFFC2D2, 1.4f, HitFx::hearts),
		new Def("Goldregen", "Fontäne aus Gold und Funkeln", 0xFFFFC83D, 0xFFFFF3C4, 1.5f, HitFx::gold),
		new Def("Pixel-Zerfall", "Löst sich in Würfel auf", 0xFF3DF08A, 0xFFC8FFE0, 1.5f, HitFx::voxels),
		new Def("Neon-Puls", "Ringe laufen den Körper hoch", 0xFF20E6FF, 0xFFFF3DD2, 1.2f, HitFx::neon),
		new Def("Erdriss", "Glühende Risse und fliegende Brocken", 0xFFFF6A1A, 0xFFFFD98A, 1.5f, HitFx::quake),
		new Def("Himmelsstrahl", "Lichtsäule aus den Wolken", 0xFFFFE9A8, 0xFFFFFFFF, 1.6f, HitFx::sky),
		new Def("Federkranz", "Federn schweben unter einem Ring", 0xFFFFF4D6, 0xFFFFFFFF, 2.0f, HitFx::feathers),
		new Def("Giftwolke", "Grüner Nebel mit Blasen", 0xFF7BE83A, 0xFFE0FFB8, 1.7f, HitFx::toxic),
		new Def("Sternenregen", "Sternschnuppen schlagen ein", 0xFF8FA8FF, 0xFFFFFFFF, 1.5f, HitFx::stars),
		new Def("Konfetti", "Bunte Kanone mit Sternen", 0xFFFF5CC0, 0xFFFFE066, 1.8f, HitFx::confetti),
		new Def("Klingenwirbel", "Klingen kreisen um den Gegner", 0xFFB8C8E0, 0xFFFFFFFF, 1.2f, HitFx::blades),
		new Def("Blutmond", "Roter Mond geht hinter ihm auf", 0xFFFF2A3D, 0xFFFFB0A0, 1.8f, HitFx::moon),
	};

	public static String nameOf(int idx) {
		return idx <= 0 || idx > DEFS.length ? "Aus" : DEFS[idx - 1].name();
	}

	// ================================================================ Zeichenfläche

	/** Sammelt Vierecke je Textur. Ursprung = Füße des Ziels, y nach oben, z vom Spieler weg. */
	public static final class Draw {
		private static final class Buf {
			float[] v = new float[20 * 32];
			int[] c = new int[4 * 32];
			int n;
		}

		private final Map<Identifier, Buf> bufs = new LinkedHashMap<>();
		/** Blickrichtung rechts / oben / nach vorn in den Koordinaten des Effekts. */
		private final float rx, ry, rz, ux, uy, uz, fx, fy, fz;
		private final float alpha, density;
		private final int seed;
		/** Größe des Ziels und Farben. */
		final float h;
		final int c1, c2;

		Draw(float[] cam, float h, int c1, int c2, float alpha, float density, int seed) {
			rx = cam[0];
			ry = cam[1];
			rz = cam[2];
			ux = cam[3];
			uy = cam[4];
			uz = cam[5];
			fx = cam[6];
			fy = cam[7];
			fz = cam[8];
			this.h = h;
			this.c1 = c1;
			this.c2 = c2;
			this.alpha = alpha;
			this.density = density;
			this.seed = seed;
		}

		/** Feste Zufallszahl 0..1 für Teilchen i, Eigenschaft k. */
		float r(int i, int k) {
			int n = seed + i * 7919 + k * 104729;
			n = (n << 13) ^ n;
			return ((n * (n * n * 15731 + 789221) + 1376312589) & 0x7FFFFFFF) / 2147483647f;
		}

		int n(int base) {
			return Math.max(1, Math.round(base * density));
		}

		private void quad(Identifier tex, float[] a, float[] b, float[] c, float[] d, int ca, int cb, int cc, int cd, float u0, float v0, float u1, float v1) {
			if ((ca | cb | cc | cd) >>> 24 == 0) return;
			Buf q = bufs.computeIfAbsent(tex, k -> new Buf());
			if ((q.n + 1) * 20 > q.v.length) {
				q.v = Arrays.copyOf(q.v, q.v.length * 2);
				q.c = Arrays.copyOf(q.c, q.c.length * 2);
			}
			float[][] p = {a, b, c, d};
			float[] uv = {u0, v0, u0, v1, u1, v1, u1, v0};
			int[] cs = {ca, cb, cc, cd};
			for (int i = 0; i < 4; i++) {
				int k = q.n * 20 + i * 5;
				q.v[k] = p[i][0];
				q.v[k + 1] = p[i][1];
				q.v[k + 2] = p[i][2];
				q.v[k + 3] = uv[i * 2];
				q.v[k + 4] = uv[i * 2 + 1];
				q.c[q.n * 4 + i] = cs[i];
			}
			q.n++;
		}

		private int al(int c, float a) {
			int v = Math.round((c >>> 24) * Math.max(0, Math.min(1, a)) * alpha);
			return v < 3 ? 0 : v << 24 | c & 0xFFFFFF;
		}

		/** Bild, das immer zur Kamera zeigt; w/h = halbe Breite/Höhe, rot im Uhrzeigersinn. */
		void sprite(Identifier tex, float x, float y, float z, float w, float hh, float rot, int col, float a) {
			int c = al(col, a);
			if (c == 0 || w <= 0 || hh <= 0) return;
			float co = (float) Math.cos(rot), si = (float) Math.sin(rot);
			float ax = (rx * co - ux * si) * w, ay = (ry * co - uy * si) * w, az = (rz * co - uz * si) * w;
			float bx = (rx * si + ux * co) * hh, by = (ry * si + uy * co) * hh, bz = (rz * si + uz * co) * hh;
			quad(tex, new float[]{x - ax + bx, y - ay + by, z - az + bz}, new float[]{x - ax - bx, y - ay - by, z - az - bz},
				new float[]{x + ax - bx, y + ay - by, z + az - bz}, new float[]{x + ax + bx, y + ay + by, z + az + bz}, c, c, c, c, 0, 0, 1, 1);
		}

		void sprite(Identifier tex, float x, float y, float z, float s, float rot, int col, float a) {
			sprite(tex, x, y, z, s, s, rot, col, a);
		}

		/** Punkt, vom Bild aus gesehen um r nach rechts und u nach oben verschoben. */
		float[] at(float x, float y, float z, float r, float u) {
			return new float[]{x + rx * r + ux * u, y + ry * r + uy * u, z + rz * r + uz * u};
		}

		/** Lichtpunkt: farbiger Schein und heller Kern. */
		void light(float x, float y, float z, float s, int col, float a) {
			sprite(GLOW, x, y, z, s * 2.4f, 0, col, a * 0.7f);
			sprite(ORB, x, y, z, s, 0, mix(col, 0xFFFFFFFF, 0.65f), a);
		}

		/** Fläche auf dem Boden. */
		void flat(Identifier tex, float x, float y, float z, float rad, float rot, int col, float a) {
			int c = al(col, a);
			if (c == 0 || rad <= 0) return;
			float co = (float) Math.cos(rot) * rad, si = (float) Math.sin(rot) * rad;
			quad(tex, new float[]{x - co + si, y, z - si - co}, new float[]{x - co - si, y, z - si + co}, new float[]{x + co - si, y, z + si + co}, new float[]{x + co + si, y, z + si - co},
				c, c, c, c, 0, 0, 1, 1);
		}

		/** Frei im Raum stehende Fläche: Mitte, halbe Achse nach rechts und nach oben. */
		void plane(Identifier tex, float x, float y, float z, float ax, float ay, float az, float bx, float by, float bz, int col, float a) {
			int c = al(col, a);
			if (c == 0) return;
			quad(tex, new float[]{x - ax + bx, y - ay + by, z - az + bz}, new float[]{x - ax - bx, y - ay - by, z - az - bz},
				new float[]{x + ax - bx, y + ay - by, z + az - bz}, new float[]{x + ax + bx, y + ay + by, z + az + bz}, c, c, c, c, 0, 0, 1, 1);
		}

		/** Leuchtende Linie von A nach B, zur Kamera gedreht; Deckkraft an beiden Enden getrennt. */
		void line(float x0, float y0, float z0, float x1, float y1, float z1, float w, int col, float a0, float a1) {
			float dx = x1 - x0, dy = y1 - y0, dz = z1 - z0;
			float sx = dy * fz - dz * fy, sy = dz * fx - dx * fz, sz = dx * fy - dy * fx, l = (float) Math.sqrt(sx * sx + sy * sy + sz * sz);
			if (l < 1e-5f) return;
			sx *= w / l;
			sy *= w / l;
			sz *= w / l;
			int c0 = al(col, a0), cc = al(col, a1);
			quad(BEAM, new float[]{x0 - sx, y0 - sy, z0 - sz}, new float[]{x1 - sx, y1 - sy, z1 - sz}, new float[]{x1 + sx, y1 + sy, z1 + sz}, new float[]{x0 + sx, y0 + sy, z0 + sz},
				c0, cc, cc, c0, 0, 0.4f, 1, 0.6f);
		}

		/** Linie mit Farbschein und hellem Kern. */
		void ray(float x0, float y0, float z0, float x1, float y1, float z1, float w, int col, float a0, float a1) {
			line(x0, y0, z0, x1, y1, z1, w * 2.6f, col, a0 * 0.55f, a1 * 0.55f);
			line(x0, y0, z0, x1, y1, z1, w, mix(col, 0xFFFFFFFF, 0.7f), a0, a1);
		}

		/**
		 * Durchgehendes Band entlang der Punkte (x, y, z, Alter 0..1). Im Spiel liegt die Kamera im Ursprung, im Menü zählt nur
		 * die Blickrichtung (flat). Die Farbe läuft von c0 (vorn) nach c1 (hinten), das Ende wird schmal und durchsichtig.
		 */
		void ribbon(float[][] p, float w, int c0, int c1, float a, boolean flat) {
			int n = p.length;
			if (n < 2) return;
			float[] lx = null, rx2 = null;
			int lc = 0;
			for (int i = 0; i < n; i++) {
				float[] q = p[i], b = p[Math.max(0, i - 1)], e = p[Math.min(n - 1, i + 1)];
				float dx = e[0] - b[0], dy = e[1] - b[1], dz = e[2] - b[2], vx = flat ? fx : q[0], vy = flat ? fy : q[1], vz = flat ? fz : q[2];
				float sx = dy * vz - dz * vy, sy = dz * vx - dx * vz, sz = dx * vy - dy * vx, l = (float) Math.sqrt(sx * sx + sy * sy + sz * sz);
				if (l < 1e-5f) continue;
				float k = w * (1 - 0.75f * q[3]) / l, fade = (1 - q[3]) * Math.min(1, i / 1.5f + 0.25f);
				sx *= k;
				sy *= k;
				sz *= k;
				float[] le = {q[0] - sx, q[1] - sy, q[2] - sz}, ri = {q[0] + sx, q[1] + sy, q[2] + sz};
				int c = al(mix(c0, c1, q[3]), a * fade);
				if (lx != null) quad(BEAM, lx, le, ri, rx2, lc, c, c, lc, 0, 0.4f, 1, 0.6f);
				lx = le;
				rx2 = ri;
				lc = c;
			}
		}

		/** Vorhang: Fläche von den Punkten nach oben, unten kräftig, oben durchsichtig. */
		void curtain(float[][] p, float h, int c0, int c1, float a) {
			for (int i = 1; i < p.length; i++) {
				float[] b = p[i - 1], q = p[i];
				float h0 = h * (0.6f + 0.4f * sin(b[4] * 1.7f)), h1 = h * (0.6f + 0.4f * sin(q[4] * 1.7f));
				int k0 = al(c0, a * (1 - b[3])), k1 = al(c0, a * (1 - q[3])), t0 = c1 & 0xFFFFFF | 0x01000000, t1 = t0;
				int m0 = al(c1, a * 0.55f * (1 - b[3])), m1 = al(c1, a * 0.55f * (1 - q[3]));
				float[] mb = {b[0], b[1] + h0 * 0.45f, b[2]}, mq = {q[0], q[1] + h1 * 0.45f, q[2]};
				quad(BEAM, mb, b, q, mq, m0, k0, k1, m1, 0.5f, 0.5f, 0.5f, 0.5f);
				quad(BEAM, new float[]{b[0], b[1] + h0, b[2]}, mb, mq, new float[]{q[0], q[1] + h1, q[2]}, t0, m0, m1, t1, 0.5f, 0.5f, 0.5f, 0.5f);
			}
		}

		/** Senkrechte Wand rund um das Ziel, unten und oben eigene Deckkraft. */
		void wall(float rad, float y0, float y1, int col, float a0, float a1) {
			int s = 28, c0 = al(col, a0), cc = al(col, a1);
			for (int i = 0; i < s; i++) {
				float a = TAU * i / s, b = TAU * (i + 1) / s;
				float xa = (float) Math.cos(a) * rad, za = (float) Math.sin(a) * rad, xb = (float) Math.cos(b) * rad, zb = (float) Math.sin(b) * rad;
				quad(BEAM, new float[]{xa, y1, za}, new float[]{xa, y0, za}, new float[]{xb, y0, zb}, new float[]{xb, y1, zb}, cc, c0, c0, cc, 0.5f, 0.5f, 0.5f, 0.5f);
			}
		}

		/** Einfarbiges Dreieck. */
		private void tri(float[] a, float[] b, float[] c, int col, float al) {
			int k = al(col, al);
			quad(BEAM, a, b, c, c, k, k, k, k, 0.5f, 0.5f, 0.5f, 0.5f);
		}

		/** Kristall: zwei Spitzen, vier Seiten; Achse (ax,ay,az) mit halber Länge len, Breite w. */
		void crystal(float x, float y, float z, float ax, float ay, float az, float len, float w, float spin, int col, float a) {
			float l = (float) Math.sqrt(ax * ax + ay * ay + az * az);
			ax /= l;
			ay /= l;
			az /= l;
			float hx = Math.abs(ay) > 0.9f ? 1 : 0, hy = hx > 0 ? 0 : 1;
			float sx = -az * hy, sy = az * hx, sz = ax * hy - ay * hx, sl = (float) Math.sqrt(sx * sx + sy * sy + sz * sz);
			sx /= sl;
			sy /= sl;
			sz /= sl;
			float tx = ay * sz - az * sy, ty = az * sx - ax * sz, tz = ax * sy - ay * sx;
			float[] top = {x + ax * len, y + ay * len, z + az * len}, bot = {x - ax * len, y - ay * len, z - az * len};
			float[][] m = new float[5][];
			for (int i = 0; i <= 4; i++) {
				float b = spin + i * PI / 2, co = (float) Math.cos(b) * w, si = (float) Math.sin(b) * w, k = len * 0.25f;
				m[i] = new float[]{x + sx * co + tx * si + ax * k, y + sy * co + ty * si + ay * k, z + sz * co + tz * si + az * k};
			}
			for (int i = 0; i < 4; i++) {
				float nx = m[i][0] + m[i + 1][0] - 2 * x, ny = m[i][1] + m[i + 1][1] - 2 * y, nz = m[i][2] + m[i + 1][2] - 2 * z;
				if (nx * fx + ny * fy + nz * fz > 0.0005f) continue; // Rückseite
				float s = 0.25f + 0.5f * ((i * 0.37f + spin * 0.16f) % 1f + 1f) % 1f;
				tri(top, m[i], m[i + 1], mix(col, 0xFFFFFFFF, s), a * 0.92f);
				tri(bot, m[i], m[i + 1], mix(col, 0xFF000000, 0.25f - s * 0.2f), a * 0.85f);
			}
		}

		/** Kleiner Würfel (nur die drei sichtbaren Seiten). */
		void cube(float x, float y, float z, float s, float rot, int col, float a) {
			float co = (float) Math.cos(rot) * s, si = (float) Math.sin(rot) * s;
			float[][] ax = {{co, 0, si}, {0, s, 0}, {-si, 0, co}};
			for (int k = 0; k < 3; k++) {
				float[] n = ax[k], u = ax[(k + 1) % 3], v = ax[(k + 2) % 3];
				float sg = n[0] * fx + n[1] * fy + n[2] * fz > 0 ? -1 : 1;
				int c = al(k == 1 ? mix(col, 0xFFFFFFFF, 0.35f) : mix(col, 0xFF000000, k == 0 ? 0.08f : 0.32f), a);
				float cx = x + n[0] * sg, cy = y + n[1] * sg, cz = z + n[2] * sg;
				quad(BEAM, new float[]{cx - u[0] + v[0], cy - u[1] + v[1], cz - u[2] + v[2]}, new float[]{cx - u[0] - v[0], cy - u[1] - v[1], cz - u[2] - v[2]},
					new float[]{cx + u[0] - v[0], cy + u[1] - v[1], cz + u[2] - v[2]}, new float[]{cx + u[0] + v[0], cy + u[1] + v[1], cz + u[2] + v[2]}, c, c, c, c, 0.5f, 0.5f, 0.5f, 0.5f);
			}
		}

		/** Blitz zwischen zwei Punkten; flackert über die Zahl step. */
		void bolt(int id, int step, float x0, float y0, float z0, float x1, float y1, float z1, float w, float jit, int col, float a) {
			int s = 9;
			float px = x0, py = y0, pz = z0;
			for (int i = 1; i <= s; i++) {
				float f = i / (float) s, j = i == s ? 0 : jit;
				float nx = x0 + (x1 - x0) * f + (r(id * 40 + i, step * 3) - 0.5f) * j, ny = y0 + (y1 - y0) * f + (r(id * 40 + i, step * 3 + 1) - 0.5f) * j * 0.4f, nz = z0 + (z1 - z0) * f + (r(id * 40 + i, step * 3 + 2) - 0.5f) * j;
				ray(px, py, pz, nx, ny, nz, w, col, a, a);
				if (i % 3 == 0 && i < s) ray(nx, ny, nz, nx + (r(id + i, step + 7) - 0.5f) * jit * 2.4f, ny - 0.5f, nz + (r(id + i, step + 8) - 0.5f) * jit * 2.4f, w * 0.5f, col, a * 0.8f, 0);
				px = nx;
				py = ny;
				pz = nz;
			}
		}

		/** In der Welt zeichnen; ox/oy/oz = Ursprung relativ zur Kamera, turn = Drehung um die Hochachse, k = Größe. */
		void world(WorldRenderContext ctx, MatrixStack m, float ox, float oy, float oz, float co, float si, float k) {
			for (var en : bufs.entrySet()) {
				Buf b = en.getValue();
				ctx.commandQueue().getBatchingQueue(1).submitCustom(m, RenderLayers.eyes(en.getKey()), (e, vc) -> {
					float[] p = new float[12];
					for (int q = 0; q < b.n; q++) {
						for (int i = 0; i < 4; i++) {
							int s = q * 20 + i * 5;
							float x = b.v[s] * k, z = b.v[s + 2] * k;
							p[i * 3] = ox + x * co - z * si;
							p[i * 3 + 1] = oy + b.v[s + 1] * k;
							p[i * 3 + 2] = oz + x * si + z * co;
						}
						// die Schicht zeigt nur Vorderseiten: Reihenfolge so wählen, dass sie zur Kamera zeigt
						float ax = p[3] - p[0], ay = p[4] - p[1], az = p[5] - p[2], bx = p[6] - p[0], by = p[7] - p[1], bz = p[8] - p[2];
						boolean front = (ay * bz - az * by) * p[0] + (az * bx - ax * bz) * p[1] + (ax * by - ay * bx) * p[2] < 0;
						for (int j = 0; j < 4; j++) {
							int i = front ? j : 3 - j, s = q * 20 + i * 5;
							vc.vertex(e, p[i * 3], p[i * 3 + 1], p[i * 3 + 2]).color(b.c[q * 4 + i]).texture(b.v[s + 3], b.v[s + 4])
								.overlay(OverlayTexture.DEFAULT_UV).light(0xF000F0).normal(e, 0, 1, 0);
						}
					}
				});
			}
		}

		/** Im Menü zeichnen (Parallelprojektion): half 0 = alles, 1 = hinter der Figur, 2 = davor. */
		public void menu(DrawContext c, float cx, float cy, float k, int half) {
			for (var en : bufs.entrySet()) {
				Buf b = en.getValue();
				Quads out = new Quads(c, en.getKey());
				float[] p = new float[8];
				for (int q = 0; q < b.n; q++) {
					float depth = 0;
					for (int i = 0; i < 4; i++) {
						int s = q * 20 + i * 5;
						float x = b.v[s], y = b.v[s + 1], z = b.v[s + 2];
						p[i * 2] = cx + (x * rx + y * ry + z * rz) * k;
						p[i * 2 + 1] = cy - (x * ux + y * uy + z * uz) * k;
						depth += x * fx + z * fz;
					}
					if (half == 1 && depth < 0 || half == 2 && depth >= 0) continue;
					int s = q * 20, o = q * 4;
					out.free(p[0], p[1], b.v[s + 3], b.v[s + 4], b.c[o], p[2], p[3], b.v[s + 8], b.v[s + 9], b.c[o + 1],
						p[4], p[5], b.v[s + 13], b.v[s + 14], b.c[o + 2], p[6], p[7], b.v[s + 18], b.v[s + 19], b.c[o + 3]);
				}
				out.draw();
			}
		}
	}

	static int mix(int a, int b, float t) {
		return a & 0xFF000000 | net.henrysmod.gui.Ui.lerp(a, b, t) & 0xFFFFFF;
	}

	// ================================================================ Kurven

	private static float sat(float v) {
		return Math.max(0, Math.min(1, v));
	}

	/** Schnell los, sanft aus. */
	private static float out(float p) {
		float q = 1 - sat(p);
		return 1 - q * q * q;
	}

	/** Weich auf- und abblenden: a = Einblendzeit, b = Beginn des Ausblendens (Anteil 0..1). */
	private static float fade(float p, float a, float b) {
		return sat(p / a) * sat((1 - p) / (1 - b));
	}

	/** Überschwingen beim Aufploppen. */
	private static float pop(float p) {
		float q = sat(p) - 1;
		return 1 + 2.7f * q * q * q + 1.7f * q * q;
	}

	private static float sin(float a) {
		return (float) Math.sin(a);
	}

	private static float cos(float a) {
		return (float) Math.cos(a);
	}

	// ================================================================ Die Effekte

	private static void flash(Draw d, float y, float size, float t, float dur, int col) {
		float p = t / dur;
		if (p >= 1) return;
		d.sprite(GLOW, 0, y, 0, size * (0.6f + p * 0.6f), 0, col, (1 - p) * 0.9f);
		d.sprite(FLARE, 0, y, 0, size * (1.1f + p * 0.5f), 0.2f, 0xFFFFFFFF, 1 - p);
	}

	private static void sparks(Draw d, int n, float y, float speed, float grav, float t, float dur, float w, int col) {
		n = d.n(n);
		for (int i = 0; i < n; i++) {
			float life = dur * (0.55f + 0.45f * d.r(i, 91)), p = t / life;
			if (p >= 1) continue;
			float a = d.r(i, 92) * TAU, b = (d.r(i, 93) - 0.35f) * 1.5f, sp = speed * (0.45f + 0.55f * d.r(i, 94));
			float dx = cos(a) * cos(b) * sp, dy = sin(b) * sp, dz = sin(a) * cos(b) * sp, dist = out(p) * life * 0.75f, d0 = out(sat(p - 0.10f)) * life * 0.75f;
			float g = grav * t * t, g0 = grav * (t - 0.05f) * (t - 0.05f);
			d.ray(dx * d0, y + dy * d0 - g0, dz * d0, dx * dist, y + dy * dist - g, dz * dist, w, col, 0, 1 - p * p);
		}
	}

	private static void katana(Draw d, float t, float p) {
		float y = d.h * 0.55f;
		float[][] cut = {{0.45f, 1f, 0f}, {-0.85f, -1f, 0.09f}, {0.05f, 1f, 0.18f}};
		for (int i = 0; i < 3; i++) {
			float q = (t - cut[i][2]) / 0.42f;
			if (q <= 0 || q >= 1) continue;
			float s = 1.25f + 0.25f * out(q), rot = cut[i][0] * 1.6f + cut[i][1] * (-1.2f + 1.9f * out(q)), a = fade(q, 0.12f, 0.35f);
			d.sprite(SLASH, 0, y, 0, s * 1.06f * cut[i][1], s * 1.06f, rot, d.c1, a);
			d.sprite(SLASH, 0, y, 0, s * cut[i][1], s, rot, d.c2, a);
		}
		if (t > 0.05f) flash(d, y, 1.0f, t - 0.05f, 0.25f, d.c1);
		sparks(d, 26, y, 6.5f, 2.2f, t, 0.6f, 0.028f, d.c1);
	}

	private static void claws(Draw d, float t, float p) {
		float y = d.h * 0.58f;
		for (int i = 0; i < 4; i++) {
			float q = (t - i * 0.035f) / 0.6f;
			if (q <= 0 || q >= 1) continue;
			float o = (i - 1.5f) * 0.30f, a = fade(q, 0.08f, 0.30f), len = 0.95f * out(q * 3), drop = (1 - out(q * 3)) * 0.7f;
			d.sprite(CLAW, o, y + drop - Math.abs(i - 1.5f) * 0.10f, -0.35f, 0.55f, len, 0.42f, d.c1, a);
			d.sprite(CLAW, o, y + drop - Math.abs(i - 1.5f) * 0.10f, -0.36f, 0.30f, len * 0.94f, 0.42f, d.c2, a);
		}
		for (int i = 0; i < d.n(12); i++) {
			float a = d.r(i, 1) * TAU, r = 0.4f + out(p) * (0.5f + d.r(i, 2) * 0.8f);
			d.sprite(SMOKE, cos(a) * r, y + (d.r(i, 3) - 0.5f) * 1.2f + p * 0.4f, sin(a) * r, 0.35f + p * 0.5f, d.r(i, 4) * TAU + t, mix(d.c1, 0xFF0A0614, 0.72f), fade(p, 0.1f, 0.2f) * 0.55f);
		}
		sparks(d, 14, y, 4.5f, 1.5f, t, 0.6f, 0.022f, d.c1);
	}

	private static void shock(Draw d, float t, float p) {
		float[][] w = {{0f, 4.4f, 1f}, {0.08f, 2.7f, 0.75f}, {0.18f, 3.6f, 0.55f}};
		for (float[] k : w) {
			float q = (t - k[0]) / (1f - k[0]);
			if (q <= 0 || q >= 1) continue;
			float r = k[1] * out(q), a = (1 - q) * (1 - q) * k[2];
			d.flat(WAVE, 0, 0.04f, 0, r, 0, d.c1, a * 0.85f);
			d.flat(RING, 0, 0.06f, 0, r * 1.13f, 0, d.c2, a);
			d.wall(r * 0.965f, 0.03f, 0.03f + 0.55f * (1 - q), d.c2, a * 0.42f, 0);
		}
		for (int i = 0; i < d.n(20); i++) {
			float a = TAU * i / d.n(20) + d.r(i, 1) * 0.3f, r = 0.5f + out(p) * (2.4f + d.r(i, 2));
			d.sprite(SMOKE, cos(a) * r, 0.18f + p * 0.35f * d.r(i, 3), sin(a) * r, 0.22f + p * 0.45f, d.r(i, 4) * TAU, mix(d.c1, 0xFFB8B8C4, 0.5f), fade(p, 0.08f, 0.1f) * 0.32f);
		}
		flash(d, d.h * 0.3f, 1.1f, t, 0.18f, d.c1);
	}

	private static void shards(Draw d, float t, float p) {
		float y = d.h * 0.55f;
		int n = d.n(26);
		for (int i = 0; i < n; i++) {
			float a = d.r(i, 1) * TAU, b = (d.r(i, 2) - 0.3f) * 1.7f, sp = 1.1f + d.r(i, 3) * 1.6f, o = out(p);
			float dx = cos(a) * cos(b), dy = sin(b), dz = sin(a) * cos(b), x = dx * sp * o, yy = y + dy * sp * o - 1.1f * p * p, z = dz * sp * o;
			if (yy < 0.08f) yy = 0.08f;
			d.crystal(x, yy, z, dx + sin(t * 4 + i) * 0.5f, dy + 0.3f, dz + cos(t * 4 + i) * 0.5f, 0.10f + 0.16f * d.r(i, 4), 0.045f + 0.05f * d.r(i, 5), t * 6 + i, i % 3 == 0 ? d.c2 : d.c1, fade(p, 0.03f, 0.6f));
			if (i % 2 == 0) d.sprite(FLARE, x, yy, z, 0.30f, 0, d.c2, fade(p, 0.05f, 0.4f) * (0.3f + 0.7f * Math.abs(sin(t * 13 + i))));
		}
		flash(d, y, 1.4f, t, 0.3f, d.c1);
		d.sprite(RING, 0, y, 0, 0.3f + 1.7f * out(t / 0.5f), 0, d.c2, sat(1 - t / 0.5f) * 0.8f);
	}

	private static void phoenix(Draw d, float t, float p) {
		float rise = out(p) * 0.9f, y = d.h * 0.45f + rise, open = pop(t / 0.45f), a = fade(p, 0.10f, 0.55f), flap = sin(t * 7) * 0.16f;
		for (int side = -1; side <= 1; side += 2)
			for (int i = 0; i < 9; i++) {
				float f = i / 8f, ang = (1.35f - f * 1.5f) + flap * (1 - f * 0.4f), len = (1.55f - f * 0.75f) * open;
				float bx = side * 0.12f, tx = side * cos(ang) * len, ty = sin(ang) * len;
				float fl = 0.92f + 0.08f * sin(t * 22 + i * 2);
				d.plane(FLAME, bx + tx * 0.5f, y + ty * 0.5f, 0.12f + 0.25f * cos(ang) * open, ty / len * 0.21f, -tx / len * 0.21f, 0, tx * 0.62f * fl, ty * 0.62f * fl, 0.10f * open, mix(d.c1, 0xFFFF2A10, f * 0.5f), a * 0.9f);
				d.plane(FLAME, bx + tx * 0.42f, y + ty * 0.42f, 0.10f + 0.2f * cos(ang) * open, ty / len * 0.10f, -tx / len * 0.10f, 0, tx * 0.45f * fl, ty * 0.45f * fl, 0.08f * open, d.c2, a);
			}
		d.sprite(GLOW, 0, y, 0, 1.6f, 0, d.c1, a * 0.45f);
		d.light(0, y + 0.55f * open, 0, 0.17f, d.c2, a);
		d.sprite(FLAME, 0, y + 0.05f, 0, 0.30f, 0.65f * open, 0, d.c2, a);
		for (int i = 0; i < d.n(26); i++) {
			float q = (t * (0.8f + d.r(i, 1) * 0.6f) + d.r(i, 2)) % 1f, an = d.r(i, 3) * TAU, r = 0.25f + 0.9f * d.r(i, 4);
			d.sprite(ORB, cos(an) * r + sin(t * 3 + i) * 0.1f, q * 2.4f, sin(an) * r, 0.05f, 0, i % 2 == 0 ? d.c1 : d.c2, fade(p, 0.1f, 0.6f) * (1 - q));
		}
		d.flat(WAVE, 0, 0.04f, 0, 1.6f * out(t / 0.6f), 0, d.c1, sat(1 - t / 0.9f) * 0.8f);
	}

	private static void storm(Draw d, float t, float p) {
		int step = (int) (t * 22);
		float a = (step % 3 == 2 ? 0.45f : 1f) * fade(p, 0.02f, 0.35f);
		for (int i = 0; i < 3; i++) {
			if (t < i * 0.10f) continue;
			float an = d.r(i, 1) * TAU, r = i == 0 ? 0 : 0.8f;
			d.bolt(i, step + i, cos(an) * 1.6f, 7.5f, sin(an) * 1.6f, cos(an) * r, 0.05f, sin(an) * r, i == 0 ? 0.075f : 0.04f, 0.75f, d.c1, a * (i == 0 ? 1 : 0.8f));
		}
		for (int i = 0; i < 6; i++) {
			float an = TAU * i / 6 + step, r = 0.5f + 1.3f * d.r(i, step + 5);
			d.bolt(10 + i, step, 0, 0.1f, 0, cos(an) * r, 0.08f, sin(an) * r, 0.022f, 0.30f, d.c1, a * 0.8f);
		}
		d.flat(CRACK, 0, 0.035f, 0, 1.3f, d.r(1, 9) * TAU, d.c1, fade(p, 0.02f, 0.3f));
		d.flat(GLOW, 0, 0.05f, 0, 2.6f, 0, d.c1, a * 0.6f);
		d.sprite(GLOW, 0, d.h * 0.5f, 0, 1.8f, 0, d.c1, a * 0.35f);
		sparks(d, 22, 0.2f, 5f, 4f, t, 0.8f, 0.022f, d.c1);
	}

	private static void runes(Draw d, float t, float p) {
		float a = fade(p, 0.12f, 0.7f), s = 1.75f * pop(t / 0.4f), y = d.h;
		d.flat(RUNE, 0, 0.05f, 0, s, t * 0.9f, d.c1, a);
		d.flat(RUNE, 0, 0.07f, 0, s * 0.98f, t * 0.9f, d.c2, a * 0.8f);
		d.flat(GLOW, 0, 0.04f, 0, s * 1.4f, 0, d.c1, a * 0.45f);
		float q = sat((t - 0.35f) / 0.35f);
		d.wall(s * 0.93f, 0.05f, 0.05f + 1.6f * q, d.c1, a * 0.38f, 0);
		if (q > 0) {
			d.flat(RUNE, 0, 0.35f + y * 0.9f * out(q), 0, 0.95f * q, -t * 1.6f, d.c2, a * 0.75f * q);
			d.sprite(BEAM, 0, 2.4f, 0, 0.55f * q, 2.6f, 0, d.c1, a * 0.30f);
		}
		for (int i = 0; i < d.n(30); i++) {
			float k = (t * (0.5f + 0.5f * d.r(i, 1)) + d.r(i, 2)) % 1f, an = d.r(i, 3) * TAU + t * 0.8f, r = s * (0.3f + 0.65f * d.r(i, 4));
			d.sprite(i % 4 == 0 ? FLARE : ORB, cos(an) * r, k * 2.5f, sin(an) * r, i % 4 == 0 ? 0.17f : 0.045f, 0, i % 2 == 0 ? d.c1 : d.c2, a * sin(k * PI));
		}
	}

	private static void hole(Draw d, float t, float p) {
		float y = d.h * 0.6f, g = out(t / 0.45f), shut = sat((p - 0.62f) / 0.12f), s = 0.52f * g * (1 - shut);
		if (shut < 1) {
			d.sprite(GLOW, 0, y, 0, 1.9f * g * (1 - shut * 0.5f), 0, d.c1, 0.55f);
			// Scheibe hinten, Kugel, Scheibe vorn
			for (int i = 0; i < 3; i++) {
				float r = (0.95f + i * 0.28f) * g * (1 - shut), w = t * (5 - i);
				d.plane(SLASH, 0, y, 0, cos(w) * r, sin(w) * r * 0.30f, sin(w) * r, -sin(w) * r, cos(w) * r * 0.30f, cos(w) * r, i == 0 ? d.c2 : d.c1, 0.95f - i * 0.2f);
				d.plane(SLASH, 0, y, 0, -cos(w) * r, -sin(w) * r * 0.30f, -sin(w) * r, sin(w) * r, -cos(w) * r * 0.30f, -cos(w) * r, i == 0 ? d.c2 : d.c1, 0.95f - i * 0.2f);
			}
			d.sprite(BUBBLE, 0, y, 0, s * 1.12f, 0, d.c2, 1);
			for (int i = 0; i < 5; i++) d.sprite(ORB, 0, y, 0, s * (2.35f - i * 0.05f), 0, 0xFF000000, 1);
			for (int i = 0; i < d.n(34); i++) {
				float q = (t * (0.9f + d.r(i, 1)) + d.r(i, 2)) % 1f, r = (1 - q) * 2.3f + 0.3f, an = d.r(i, 3) * TAU + q * q * 7, yy = (d.r(i, 4) - 0.5f) * 1.8f * (1 - q);
				d.ray(cos(an - 0.18f) * r * 1.05f, y + yy * 1.05f, sin(an - 0.18f) * r * 1.05f, cos(an) * r, y + yy, sin(an) * r, 0.022f, i % 3 == 0 ? d.c2 : d.c1, 0, q * sat((1 - q) * 6) * (1 - shut));
			}
		} else {
			float q = t - p * 0; // Zeit seit dem Platzen
			q = (p - 0.74f) / 0.26f;
			flash(d, y, 1.9f, q, 0.7f, d.c1);
			d.sprite(RING, 0, y, 0, 0.2f + 2.3f * out(q), 0, d.c2, 1 - q);
			d.flat(WAVE, 0, 0.05f, 0, 2.8f * out(q), 0, d.c1, (1 - q) * 0.8f);
			sparks(d, 24, y, 7f, 0, q * 0.5f, 0.6f, 0.03f, d.c1);
		}
	}

	private static void supernova(Draw d, float t, float p) {
		float y = d.h * 0.55f, a = (1 - p) * (1 - p);
		for (int i = 0; i < 14; i++) {
			float an = TAU * i / 14 + d.r(i, 1) * 0.3f, el = (d.r(i, 2) - 0.5f) * 2.2f, len = (1.4f + d.r(i, 3) * 1.8f) * out(p * 1.6f), i0 = len * sat(p * 1.5f - 0.15f);
			float dx = cos(an) * cos(el), dy = sin(el), dz = sin(an) * cos(el);
			d.ray(dx * i0, y + dy * i0, dz * i0, dx * len, y + dy * len, dz * len, 0.05f, d.c1, a, 0);
		}
		d.sprite(GLOW, 0, y, 0, 1.2f + 1.6f * out(p), 0, d.c1, a * 0.95f);
		d.sprite(GLOW, 0, y, 0, 0.8f + 0.6f * out(p), 0, d.c2, a);
		d.sprite(FLARE, 0, y, 0, 2.2f * (0.6f + 0.4f * out(p)), 0, d.c2, sat(1 - t / 0.55f));
		d.sprite(FLARE, 0, y, 0, 1.4f, PI / 4, d.c2, sat(1 - t / 0.4f));
		d.sprite(RING, 0, y, 0, 2.2f * out(p), 0, d.c2, a * 0.9f);
		d.flat(WAVE, 0, 0.05f, 0, 3.2f * out(p), 0, d.c1, a * 0.8f);
		d.plane(RING, 0, y, 0, 2.7f * out(p), 0.5f * out(p), 0, 0, 0.6f * out(p), 2.6f * out(p), d.c1, a * 0.8f);
		sparks(d, 34, y, 6f, 0.8f, t, 1f, 0.026f, d.c1);
	}

	private static void sakura(Draw d, float t, float p) {
		int n = d.n(60);
		for (int i = 0; i < n; i++) {
			float q = sat((t - d.r(i, 9) * 0.35f) / 1.4f);
			if (q <= 0 || q >= 1) continue;
			float an = d.r(i, 1) * TAU + out(q) * (2.6f + d.r(i, 6) * 1.6f), r = 0.35f + out(q) * (0.7f + d.r(i, 2) * 1.1f), y = 0.1f + d.r(i, 3) * 0.8f + out(q) * (1.0f + d.r(i, 4) * 1.1f) - q * q * 0.8f;
			float s = 0.075f + 0.05f * d.r(i, 5), fl = 0.3f + 0.7f * Math.abs(sin(t * 6 + i)), col = d.r(i, 7);
			d.sprite(PETAL, cos(an) * r, y, sin(an) * r, s * fl, s, t * 3 + i, col < 0.5f ? d.c1 : col < 0.8f ? d.c2 : mix(d.c1, 0xFFD0407A, 0.45f), fade(q, 0.08f, 0.65f));
		}
		d.sprite(GLOW, 0, d.h * 0.5f, 0, 1.5f, 0, d.c1, fade(p, 0.1f, 0.2f) * 0.35f);
		for (int k = 0; k < 2; k++) {
			float w = t * 5 + k * PI, r = 0.9f + p * 0.5f, a = fade(p, 0.1f, 0.35f) * 0.55f;
			d.plane(SLASH, 0, 0.5f + p * 0.9f + k * 0.35f, 0, cos(w) * r, 0.1f, sin(w) * r, -sin(w) * r, 0.1f, cos(w) * r, d.c2, a);
		}
		d.flat(RING, 0, 0.05f, 0, 1.7f * out(t / 0.7f), 0, d.c1, sat(1 - t / 0.9f) * 0.8f);
	}

	private static void ice(Draw d, float t, float p) {
		int n = 13;
		float a = fade(p, 0.02f, 0.72f);
		for (int i = 0; i < n; i++) {
			float an = TAU * i / n + d.r(i, 1) * 0.35f, ring = i % 3 == 0 ? 0.55f : 1.0f, delay = ring * 0.10f, up = pop((t - delay) / 0.26f);
			if (t < delay) continue;
			float len = (0.42f + 0.38f * d.r(i, 2)) * (i % 3 == 0 ? 1.35f : 1f) * up, lean = 0.35f + 0.3f * d.r(i, 3);
			float dx = cos(an) * lean, dz = sin(an) * lean, x = cos(an) * ring, z = sin(an) * ring;
			d.crystal(x + dx * len * 0.5f, len * 0.55f, z + dz * len * 0.5f, dx, 1, dz, len, 0.13f + 0.05f * d.r(i, 4), i * 0.7f, i % 2 == 0 ? d.c1 : mix(d.c1, d.c2, 0.5f), a);
			d.sprite(FLARE, x + dx * len * 1.5f, len * 1.5f, z + dz * len * 1.5f, 0.28f, 0, d.c2, a * (0.35f + 0.65f * Math.abs(sin(t * 5 + i * 2))));
		}
		d.flat(GLOW, 0, 0.04f, 0, 2.4f, 0, d.c1, a * 0.55f);
		d.flat(FLAKE, 0, 0.06f, 0, 1.5f * out(t / 0.35f), 0.3f, d.c2, a * 0.75f);
		for (int i = 0; i < d.n(22); i++) {
			float q = sat(t / (0.9f + 0.5f * d.r(i, 13))), an = d.r(i, 11) * TAU, r = 0.4f + out(q) * (0.8f + d.r(i, 12));
			d.sprite(FLAKE, cos(an) * r, 0.2f + out(q) * (0.7f + 1.2f * d.r(i, 14)) - q * q * 0.5f, sin(an) * r, 0.05f + 0.05f * d.r(i, 15), t * 2 + i, d.c2, fade(q, 0.08f, 0.5f));
		}
		for (int i = 0; i < d.n(10); i++) {
			float an = d.r(i, 21) * TAU, r = 0.6f + out(p) * 1.3f;
			d.sprite(SMOKE, cos(an) * r, 0.2f, sin(an) * r, 0.3f + p * 0.5f, i + t * 0.4f, d.c2, fade(p, 0.1f, 0.2f) * 0.28f);
		}
	}

	private static void souls(Draw d, float t, float p) {
		for (int i = 0; i < 5; i++) {
			float q = sat((t - i * 0.07f) / 1.35f);
			if (q <= 0 || q >= 1) continue;
			float a = fade(q, 0.1f, 0.7f), px = 0, py = 0, pz = 0;
			for (int k = 0; k <= 14; k++) {
				float qq = Math.max(0, q - k * 0.016f), an = TAU * i / 5 + qq * 6.5f, r = 0.95f - 0.45f * qq, x = cos(an) * r, y = 0.1f + qq * qq * 1.4f + qq * 1.5f, z = sin(an) * r;
				if (k > 0) d.ray(x, y, z, px, py, pz, 0.075f * (1 - k / 15f), d.c1, a * (1 - k / 14f), a * (1 - (k - 1) / 14f));
				px = x;
				py = y;
				pz = z;
			}
			float an = TAU * i / 5 + q * 6.5f, r = 0.95f - 0.45f * q;
			d.light(cos(an) * r, 0.1f + q * q * 1.4f + q * 1.5f, sin(an) * r, 0.17f, d.c1, a);
		}
		for (int i = 0; i < d.n(16); i++) {
			float q = (t * 0.7f + d.r(i, 1)) % 1f, an = d.r(i, 2) * TAU;
			d.sprite(FLAME, cos(an) * 0.9f, 0.15f + q * 0.3f, sin(an) * 0.9f, 0.11f, 0.24f * (1 - q * 0.5f), 0, d.c1, fade(p, 0.1f, 0.5f) * (1 - q));
		}
		d.flat(RING, 0, 0.05f, 0, 1.15f, 0, d.c1, fade(p, 0.1f, 0.5f) * 0.9f);
		d.flat(GLOW, 0, 0.04f, 0, 1.7f, 0, d.c1, fade(p, 0.1f, 0.5f) * 0.5f);
	}

	private static void hearts(Draw d, float t, float p) {
		float beat = 0;
		for (int k = 0; k < 3; k++) {
			float q = (t - k * 0.32f) / 0.55f;
			if (q <= 0 || q >= 1) continue;
			beat = Math.max(beat, 1 - q);
			d.sprite(RING, 0, d.h * 0.6f, 0, 0.35f + 1.35f * out(q), 0, d.c2, (1 - q) * 0.75f);
		}
		float s = 0.52f * pop(t / 0.3f) * (1 + 0.22f * beat), a = fade(p, 0.05f, 0.7f);
		d.sprite(GLOW, 0, d.h * 0.6f, 0, s * 2.7f, 0, d.c1, a * 0.55f);
		d.sprite(HEART, 0, d.h * 0.6f, -0.35f, s, 0, d.c1, a);
		for (int i = 0; i < d.n(16); i++) {
			float q = sat((t - 0.05f - d.r(i, 6) * 0.5f) / 0.9f);
			if (q <= 0 || q >= 1) continue;
			float an = d.r(i, 1) * TAU, r = out(q) * (0.7f + 0.9f * d.r(i, 2)), hs = (0.09f + 0.10f * d.r(i, 3)) * pop(q * 4);
			d.sprite(HEART, cos(an) * r, d.h * 0.5f + out(q) * (0.4f + d.r(i, 4)), sin(an) * r, hs, sin(t * 4 + i) * 0.35f, i % 3 == 0 ? d.c2 : d.c1, fade(q, 0.05f, 0.6f));
		}
	}

	private static void gold(Draw d, float t, float p) {
		int n = d.n(56);
		for (int i = 0; i < n; i++) {
			float t0 = d.r(i, 1) * 0.45f, q = (t - t0) / 1.0f;
			if (q <= 0 || q >= 1) continue;
			float an = d.r(i, 2) * TAU, sp = 0.5f + 1.0f * d.r(i, 3), up = 3.1f + 1.7f * d.r(i, 4), tt = t - t0;
			float x = cos(an) * sp * tt, z = sin(an) * sp * tt, y = 0.3f + up * tt - 4.3f * tt * tt;
			if (y < 0.06f) y = 0.06f + Math.abs(sin(tt * 9 + i)) * 0.12f * (1 - q);
			// Münze dreht sich
			float w = Math.abs(cos(t * 11 + i)), s = 0.075f;
			d.sprite(BUBBLE, x, y, z, s * Math.max(0.15f, w), s, 0, d.c2, fade(q, 0.03f, 0.75f));
			d.sprite(ORB, x, y, z, s * 2.05f * Math.max(0.15f, w), s * 2.05f, 0, d.c1, fade(q, 0.03f, 0.75f));
			if (i % 4 == 0) d.sprite(FLARE, x, y, z, 0.32f, 0, d.c2, fade(q, 0.05f, 0.5f) * Math.abs(sin(t * 9 + i)));
		}
		d.sprite(BEAM, 0, 1.2f, 0, 0.45f, 1.4f, 0, d.c1, fade(p, 0.08f, 0.2f) * 0.45f);
		d.flat(WAVE, 0, 0.05f, 0, 1.9f * out(t / 0.7f), 0, d.c1, sat(1 - t) * 0.85f);
		flash(d, 0.6f, 1.2f, t, 0.3f, d.c1);
	}

	private static void voxels(Draw d, float t, float p) {
		int nx = 5, ny = 11;
		for (int i = 0; i < nx * ny; i++) {
			if (d.r(i, 30) > d.density + 0.25f) continue;
			float gx = (i % nx - 2) * 0.17f, gy = (i / nx + 0.5f) / ny * d.h, start = 0.08f + gy / d.h * 0.40f + d.r(i, 1) * 0.22f, q = sat((t - start) / 0.85f);
			float an = d.r(i, 2) * TAU, r = out(q) * (0.35f + 0.8f * d.r(i, 3)), s = 0.082f * (1 - q * 0.75f) * sat(t / 0.08f);
			d.cube(gx + cos(an) * r, gy + q * q * 1.6f + q * 0.3f, sin(an) * r + (d.r(i, 5) - 0.5f) * 0.3f, s, q * 5 * (d.r(i, 4) - 0.5f), d.r(i, 6) < 0.3f ? d.c2 : mix(d.c1, 0xFF083018, d.r(i, 7) * 0.4f), (1 - q * q) * 0.95f);
		}
		float sc = sat(t / 0.55f);
		if (sc < 1) {
			d.flat(RING, 0, sc * d.h, 0, 0.85f, 0, d.c2, 1 - sc * 0.4f);
			d.wall(0.72f, sc * d.h - 0.35f, sc * d.h, d.c1, 0, 0.45f);
		}
		d.flat(GLOW, 0, 0.04f, 0, 1.7f, 0, d.c1, fade(p, 0.1f, 0.2f) * 0.6f);
	}

	private static void neon(Draw d, float t, float p) {
		for (int i = 0; i < 6; i++) {
			float q = (t - i * 0.085f) / 0.72f;
			if (q <= 0 || q >= 1) continue;
			float y = 0.05f + q * d.h * 1.15f, r = 0.78f + 0.24f * sin(q * PI), a = fade(q, 0.10f, 0.55f);
			int c = i % 2 == 0 ? d.c1 : d.c2;
			d.flat(RING, 0, y, 0, r * 1.15f, 0, c, a);
			d.flat(RING, 0, y, 0, r * 1.13f, 0, 0xFFFFFFFF, a * 0.5f);
			d.wall(r, y - 0.24f, y, c, 0, a * 0.42f);
		}
		for (int i = 0; i < 8; i++) {
			float an = TAU * i / 8 + t * 2, a = fade(p, 0.1f, 0.4f) * 0.7f;
			d.ray(cos(an) * 0.95f, 0.05f, sin(an) * 0.95f, cos(an) * 0.95f, 0.05f + d.h * out(p), sin(an) * 0.95f, 0.012f, i % 2 == 0 ? d.c1 : d.c2, a, 0);
		}
		float q = sat((t - 0.75f) / 0.4f);
		if (q > 0) d.sprite(RING, 0, d.h * 0.6f, 0, 0.3f + 1.7f * out(q), 0, d.c2, 1 - q);
		d.flat(WAVE, 0, 0.04f, 0, 2.0f * out(p), 0, d.c1, (1 - p) * 0.75f);
	}

	private static void quake(Draw d, float t, float p) {
		float a = fade(p, 0.02f, 0.55f), s = 2.0f * out(t / 0.22f);
		d.flat(GLOW, 0, 0.03f, 0, s * 1.2f, 0, d.c1, a * 0.6f);
		d.flat(CRACK, 0, 0.045f, 0, s * 1.03f, 0.4f, d.c1, a);
		d.flat(CRACK, 0, 0.06f, 0, s, 0.4f, d.c2, a * (0.7f + 0.3f * sin(t * 18)));
		for (int i = 0; i < d.n(22); i++) {
			float an = d.r(i, 1) * TAU, sp = 0.5f + 1.3f * d.r(i, 2), up = 2.2f + 2.4f * d.r(i, 3), y = 0.08f + up * t - 4.6f * t * t;
			if (y < 0.05f && t > 0.2f) continue;
			d.cube(cos(an) * (0.4f + sp * t), y, sin(an) * (0.4f + sp * t), 0.05f + 0.075f * d.r(i, 4), t * 5 + i, i % 4 == 0 ? mix(d.c1, 0xFF401000, 0.4f) : mix(0xFF4A4038, 0xFF1E1A18, d.r(i, 5)), 1);
		}
		for (int i = 0; i < 9; i++) {
			float an = TAU * i / 9 + 0.3f, r = 0.45f + 1.1f * d.r(i, 6), q = sat((t - 0.05f * d.r(i, 7)) / 0.8f);
			d.sprite(FLAME, cos(an) * r, 0.42f * sin(q * PI), sin(an) * r, 0.17f, 0.5f * sin(q * PI), 0, d.c1, (1 - q) * 0.9f);
		}
		for (int i = 0; i < d.n(14); i++) {
			float an = d.r(i, 11) * TAU, r = 0.6f + out(p) * 1.6f;
			d.sprite(SMOKE, cos(an) * r, 0.25f + p * 0.7f * d.r(i, 12), sin(an) * r, 0.35f + p * 0.6f, i + t * 0.5f, 0xFF6A5A50, fade(p, 0.08f, 0.15f) * 0.42f);
		}
	}

	private static void sky(Draw d, float t, float p) {
		float w = out(t / 0.22f) * (1 - sat((p - 0.7f) / 0.3f)), a = fade(p, 0.04f, 0.6f);
		for (int i = 0; i < 3; i++) d.wall((0.95f - i * 0.28f) * w, 0.02f, 9f, i == 2 ? d.c2 : d.c1, a * (0.20f + i * 0.14f), 0);
		d.sprite(BEAM, 0, 4.4f, 0, 0.95f * w, 4.6f, 0, d.c1, a * 0.65f);
		d.flat(RUNE, 0, 0.05f, 0, 1.5f * out(t / 0.3f), t * 0.7f, d.c1, a * 0.85f);
		d.flat(GLOW, 0, 0.04f, 0, 2.6f, 0, d.c1, a * 0.75f);
		for (int k = 0; k < 3; k++) {
			float q = (t - k * 0.2f) / 0.8f;
			if (q > 0 && q < 1) d.flat(RING, 0, 0.07f, 0, 2.8f * out(q), 0, d.c2, (1 - q) * 0.75f);
		}
		for (int i = 0; i < d.n(34); i++) {
			float q = (t * (0.6f + 0.7f * d.r(i, 1)) + d.r(i, 2)) % 1f, an = d.r(i, 3) * TAU + t, r = 0.2f + 0.8f * d.r(i, 4);
			d.sprite(i % 5 == 0 ? FLARE : ORB, cos(an) * r, q * 3.6f, sin(an) * r, i % 5 == 0 ? 0.2f : 0.04f, 0, d.c2, a * sin(q * PI));
		}
	}

	private static void feathers(Draw d, float t, float p) {
		float a = fade(p, 0.08f, 0.72f), y = d.h + 0.32f + 0.05f * sin(t * 3);
		float s = 0.46f * pop(t / 0.4f);
		d.plane(RING, 0, y, 0, s, 0.05f, 0, 0, 0.05f, s, d.c1, a);
		d.plane(RING, 0, y + 0.01f, 0, s * 0.97f, 0.05f, 0, 0, 0.05f, s * 0.97f, d.c2, a * 0.8f);
		d.sprite(GLOW, 0, y, 0, 0.95f, 0, d.c1, a * 0.45f);
		for (int i = 0; i < d.n(26); i++) {
			float q = sat((t - d.r(i, 1) * 0.4f) / 1.55f);
			if (q <= 0 || q >= 1) continue;
			float an = d.r(i, 2) * TAU + sin(t * 1.5f + i) * 0.3f, r = 0.3f + out(q * 2) * (0.5f + 0.95f * d.r(i, 3)), sw = sin(t * 3.2f + i * 1.7f);
			float yy = d.h * 0.6f + out(q * 2.2f) * (0.7f + 0.9f * d.r(i, 4)) - q * q * 1.7f, fs = 0.16f + 0.08f * d.r(i, 5);
			d.sprite(FEATHER, cos(an) * r + sw * 0.12f, Math.max(0.12f, yy), sin(an) * r, fs * 0.8f, fs, sw * 0.9f + i, i % 4 == 0 ? d.c1 : d.c2, fade(q, 0.05f, 0.75f));
		}
		for (int i = 0; i < 6; i++) {
			float an = TAU * i / 6 + 0.2f;
			d.ray(0, y, 0, sin(an) * 1.6f, y - 0.4f - Math.abs(cos(an)) * 1.7f, cos(an) * 0.7f, 0.05f, d.c1, a * 0.35f, 0);
		}
	}

	private static void toxic(Draw d, float t, float p) {
		for (int i = 0; i < d.n(26); i++) {
			float an = d.r(i, 1) * TAU + t * 0.5f, r = out(p * 1.4f) * (0.35f + 1.05f * d.r(i, 2));
			d.sprite(SMOKE, cos(an) * r, 0.25f + 1.4f * d.r(i, 3) * out(p), sin(an) * r, 0.42f + 0.45f * out(p), i + t * (d.r(i, 4) - 0.5f) * 1.4f, i % 3 == 0 ? mix(d.c1, 0xFF1A3A08, 0.55f) : d.c1, fade(p, 0.12f, 0.45f) * 0.42f);
		}
		for (int i = 0; i < d.n(24); i++) {
			float q = sat((t - d.r(i, 11) * 0.7f) / (0.6f + 0.4f * d.r(i, 12)));
			if (q <= 0 || q >= 1) continue;
			float an = d.r(i, 13) * TAU, r = 0.25f + 0.95f * d.r(i, 14), s = (0.06f + 0.10f * d.r(i, 15)) * (q > 0.9f ? 1 + (q - 0.9f) * 6 : 1);
			d.sprite(BUBBLE, cos(an) * r + sin(t * 5 + i) * 0.05f, 0.1f + q * 1.9f, sin(an) * r, s, 0, d.c2, sat((1 - q) * 10));
		}
		d.flat(GLOW, 0, 0.04f, 0, 2.2f, 0, d.c1, fade(p, 0.1f, 0.4f) * 0.8f);
		d.flat(WAVE, 0, 0.05f, 0, 2.0f * out(t / 0.8f), 0, d.c1, sat(1 - t / 1.1f) * 0.7f);
	}

	private static void stars(Draw d, float t, float p) {
		int n = d.n(14);
		for (int i = 0; i < n; i++) {
			float t0 = d.r(i, 1) * 0.65f, q = (t - t0) / 0.30f;
			if (q <= 0) continue;
			float an = d.r(i, 2) * TAU, r = i == 0 ? 0 : 0.3f + 1.4f * d.r(i, 3), x = cos(an) * r, z = sin(an) * r;
			if (q < 1) {
				float y = 5.2f * (1 - q), k = 1 - q;
				d.ray(x + 1.7f * Math.min(1.25f, k + 0.30f), 5.2f * Math.min(1.25f, k + 0.30f), z + 0.8f * Math.min(1.25f, k + 0.30f), x + 1.7f * k, y, z + 0.8f * k, 0.055f, d.c1, 0, 1);
				d.sprite(STAR, x + 1.7f * k, y, z + 0.8f * k, 0.20f, t * 9, d.c2, 1);
				d.sprite(GLOW, x + 1.7f * k, y, z + 0.8f * k, 0.55f, 0, d.c1, 0.8f);
			} else {
				float e = (t - t0 - 0.30f) / 0.45f;
				if (e >= 1) continue;
				d.sprite(FLARE, x, 0.15f, z, 0.9f * (0.5f + 0.5f * out(e)), 0, d.c2, 1 - e);
				d.flat(RING, x, 0.05f, z, 0.75f * out(e), 0, d.c1, 1 - e);
				for (int k = 0; k < 4; k++) {
					float b = d.r(i * 9 + k, 6) * TAU, l = out(e) * 0.55f;
					d.sprite(STAR, x + cos(b) * l, 0.1f + out(e) * 0.6f - e * e * 0.55f, z + sin(b) * l, 0.06f, e * 6 + k, d.c2, 1 - e);
				}
			}
		}
		d.flat(GLOW, 0, 0.04f, 0, 2.4f, 0, d.c1, fade(p, 0.2f, 0.5f) * 0.45f);
	}

	private static final int[] PARTY = {0xFFFF4D6D, 0xFFFFC83D, 0xFF3DDC84, 0xFF3DB7FF, 0xFFB46CFF, 0xFFFF8A3D};

	private static void confetti(Draw d, float t, float p) {
		int n = d.n(80);
		for (int i = 0; i < n; i++) {
			float an = d.r(i, 1) * TAU, sp = 0.5f + 1.7f * d.r(i, 2), up = 2.2f + 2.6f * d.r(i, 3), dr = 1 - (float) Math.exp(-t * 2.6f);
			float x = cos(an) * sp * dr, z = sin(an) * sp * dr, y = d.h * 0.45f + up * dr * 0.62f - Math.max(0, t - 0.25f) * 1.15f;
			if (y < 0.05f) y = 0.05f;
			float fl = cos(t * (7 + 5 * d.r(i, 4)) + i), s = 0.055f + 0.025f * d.r(i, 5), rot = t * 3 + i, a = fade(p, 0.02f, 0.75f);
			int c = PARTY[i % PARTY.length];
			if (i % 7 == 0) d.sprite(STAR, x, y, z, 0.11f, rot, c, a);
			else {
				float co = cos(rot), si = sin(rot);
				int cc = d.al(fl > 0 ? c : mix(c, 0xFF000000, 0.35f), a);
				float ax = co * s, az = si * s, bx = -si * s * 0.6f * fl, by = s * 0.9f * Math.max(0.2f, Math.abs(fl)), bz = co * s * 0.6f * fl;
				d.quad(BEAM, new float[]{x - ax + bx, y + by, z - az + bz}, new float[]{x - ax - bx, y - by, z - az - bz}, new float[]{x + ax - bx, y - by, z + az - bz}, new float[]{x + ax + bx, y + by, z + az + bz}, cc, cc, cc, cc, 0.5f, 0.5f, 0.5f, 0.5f);
			}
		}
		flash(d, d.h * 0.5f, 1.3f, t, 0.28f, d.c1);
		d.sprite(RING, 0, d.h * 0.5f, 0, 1.6f * out(t / 0.45f), 0, d.c2, sat(1 - t / 0.45f) * 0.8f);
	}

	private static void blades(Draw d, float t, float p) {
		float a = fade(p, 0.10f, 0.65f), spin = out(p * 1.1f) * 13;
		for (int i = 0; i < 6; i++) {
			float w = spin + i * TAU / 6, y = d.h * (0.25f + 0.5f * (i % 3) / 2f), r = 1.05f + 0.22f * (i % 2) + p * 0.25f, tilt = 0.25f * (i % 2 == 0 ? 1 : -1);
			d.plane(SLASH, 0, y, 0, cos(w) * r, tilt * cos(w), sin(w) * r, -sin(w) * r, -tilt * sin(w), cos(w) * r, d.c1, a * 0.9f);
			d.plane(SLASH, 0, y + 0.012f, 0, cos(w) * r * 0.985f, tilt * cos(w), sin(w) * r * 0.985f, -sin(w) * r * 0.985f, -tilt * sin(w), cos(w) * r * 0.985f, d.c2, a);
		}
		for (int i = 0; i < 6; i++) {
			float w = spin * 0.9f + i * TAU / 6, r = 1.15f;
			d.crystal(cos(w) * r, d.h * 0.5f, sin(w) * r, -sin(w), 0.12f, cos(w), 0.30f, 0.055f, w, d.c1, a);
		}
		float q = sat((p - 0.72f) / 0.28f);
		if (q > 0) sparks(d, 20, d.h * 0.5f, 5, 1, q * 0.4f, 0.45f, 0.024f, d.c2);
		d.flat(WAVE, 0, 0.05f, 0, 1.9f, spin * 0.3f, d.c1, a * 0.5f);
	}

	private static void moon(Draw d, float t, float p) {
		float a = fade(p, 0.12f, 0.70f), y = d.h * 0.55f + 0.75f * out(p * 1.3f), z = 0.9f, s = 1.05f * out(t / 0.45f);
		d.sprite(GLOW, 0, y, z, s * 2.3f, 0, d.c1, a * 0.75f);
		d.sprite(ORB, 0, y, z, s * 2.35f, 0, mix(d.c1, 0xFF50000A, 0.45f), a);
		d.sprite(BUBBLE, 0, y, z, s, 0, d.c2, a * 0.9f);
		float[][] cr = {{-0.35f, 0.25f, 0.20f}, {0.28f, 0.38f, 0.13f}, {0.10f, -0.20f, 0.26f}, {-0.30f, -0.42f, 0.12f}, {0.52f, -0.08f, 0.10f}};
		for (float[] k : cr) d.sprite(ORB, k[0] * s, y + k[1] * s, z - 0.02f, k[2] * s * 2, 0, mix(d.c1, 0xFF30000A, 0.75f), a * 0.7f);
		for (int i = 0; i < 9; i++) {
			// Fledermäuse aus zwei Krallen-Formen
			float q = sat((t - d.r(i, 1) * 0.35f) / 1.2f);
			if (q <= 0 || q >= 1) continue;
			float an = d.r(i, 2) * PI, r = 0.4f + out(q) * 1.9f, bx = cos(an) * r, by = y - 0.3f + sin(an) * r * 0.65f, fl = 0.55f + 0.45f * sin(t * 24 + i), b = fade(q, 0.1f, 0.6f);
			for (int sd = -1; sd <= 1; sd += 2) d.sprite(CLAW, bx + sd * 0.085f, by + 0.03f * fl, 0.3f, 0.13f * sd, 0.15f, sd * (1.1f + 0.5f * fl), 0xFF1A0308, b);
			d.sprite(ORB, bx, by, 0.29f, 0.07f, 0, 0xFF1A0308, b);
		}
		for (int i = 0; i < d.n(14); i++) {
			float an = d.r(i, 21) * TAU, r = 0.5f + 1.2f * d.r(i, 22);
			d.sprite(SMOKE, cos(an) * r, 0.2f + p * 0.35f, sin(an) * r, 0.5f + p * 0.3f, i + t * 0.4f, mix(d.c1, 0xFF20000A, 0.6f), a * 0.42f);
		}
		d.flat(GLOW, 0, 0.04f, 0, 2.2f, 0, d.c1, a * 0.65f);
	}

	// ================================================================ Abspielen

	private record Live(Def d, double x, double y, double z, float h, float turn, float size, long start, int seed) {}

	private static final List<Live> LIVE = new ArrayList<>();
	private static int counter;

	public static void spawn(int idx, Entity e, float mult) {
		MinecraftClient mc = MinecraftClient.getInstance();
		if (idx <= 0 || idx > DEFS.length || e == null || mc.world == null) return;
		spawnAt(idx, e.getX(), e.getY(), e.getZ(), e.getHeight(), mult);
	}

	/** Effekt an einer festen Stelle (das Ziel kann schon verschwunden sein). */
	public static void spawnAt(int idx, double x, double y, double z, float height, float mult) {
		MinecraftClient mc = MinecraftClient.getInstance();
		if (idx <= 0 || idx > DEFS.length || mc.world == null) return;
		double dx = 0, dz = 1;
		if (mc.player != null && mc.player.squaredDistanceTo(x, y, z) > 0.0001) {
			dx = x - mc.player.getX();
			dz = z - mc.player.getZ();
		}
		if (LIVE.size() >= 12) LIVE.removeFirst();
		LIVE.add(new Live(DEFS[idx - 1], x, y, z, Math.max(0.8f, Math.min(3f, height)), (float) Math.atan2(-dx, dz), mult, Util.getMeasuringTimeMs(), ++counter * 613));
	}

	private static float speed() {
		return Math.max(0.4f, Math.min(2f, Config.get().fxSpeed));
	}

	private static Draw make(Def d, float[] cam, float h, int seed) {
		Config c = Config.get();
		int c1 = d.c1(), c2 = d.c2();
		if (c.fxColor != 0) {
			c1 = 0xFF000000 | c.fxColor;
			c2 = mix(c1, 0xFFFFFFFF, 0.65f);
		}
		return new Draw(cam, h, c1, c2, Math.max(0.05f, Math.min(1f, c.fxAlpha)), Math.max(0.2f, Math.min(1f, c.fxDensity)), seed);
	}

	/** Blickrichtungen der Kamera (rechts, oben, nach vorn) für Zeichnungen mit der Kamera im Ursprung. */
	static float[] camAxes() {
		var q = MinecraftClient.getInstance().gameRenderer.getCamera().getRotation();
		org.joml.Vector3f r = new org.joml.Vector3f(1, 0, 0).rotate(q), u = new org.joml.Vector3f(0, 1, 0).rotate(q), f = new org.joml.Vector3f(0, 0, -1).rotate(q);
		return new float[]{r.x, r.y, r.z, u.x, u.y, u.z, f.x, f.y, f.z};
	}

	/** Zeichenfläche fürs Menü: gerade von vorn. */
	public static Draw flat(int c1, int c2, float alpha, float density, int seed) {
		return new Draw(new float[]{1, 0, 0, 0, 1, 0, 0, 0, -1}, 1.8f, c1, c2, alpha, density, seed);
	}

	/** Jeden Frame aus dem Welt-Rendering aufgerufen. */
	public static void render(WorldRenderContext ctx) {
		if (LIVE.isEmpty()) return;
		MinecraftClient mc = MinecraftClient.getInstance();
		long now = Util.getMeasuringTimeMs();
		var camera = mc.gameRenderer.getCamera();
		Vec3d cp = camera.getCameraPos();
		org.joml.Vector3f r = new org.joml.Vector3f(1, 0, 0).rotate(camera.getRotation()), u = new org.joml.Vector3f(0, 1, 0).rotate(camera.getRotation()), f = new org.joml.Vector3f(0, 0, -1).rotate(camera.getRotation());
		for (Iterator<Live> it = LIVE.iterator(); it.hasNext(); ) {
			Live l = it.next();
			float t = (now - l.start) / 1000f * speed();
			if (t >= l.d.time() || t < 0) {
				it.remove();
				continue;
			}
			float co = (float) Math.cos(l.turn), si = (float) Math.sin(l.turn), k = l.size * Math.max(0.4f, Math.min(2f, Config.get().fxSize));
			// Kamera-Achsen in das Koordinatensystem des Effekts drehen
			float[] cam = {r.x * co + r.z * si, r.y, -r.x * si + r.z * co, u.x * co + u.z * si, u.y, -u.x * si + u.z * co, f.x * co + f.z * si, f.y, -f.x * si + f.z * co};
			Draw d = make(l.d, cam, l.h / k, l.seed);
			l.d.fn().paint(d, t, t / l.d.time());
			d.world(ctx, ctx.matrices(), (float) (l.x - cp.x), (float) (l.y - cp.y), (float) (l.z - cp.z), co, si, k);
		}
	}

	private static float[] menuCam(float yaw) {
		float pitch = 0.24f, cy = cos(yaw), sy = sin(yaw), cp = cos(pitch), sp = sin(pitch);
		return new float[]{cy, 0, sy, -sy * sp, cp, cy * sp, -sy * cp, -sp, cy * cp};
	}

	/** Laufende Vorschau im Menü: cx/feet = Füße der Figur, unit = Bildpunkte pro Block, half siehe {@link Draw#menu}. */
	public static void preview(DrawContext c, int idx, float t, float cx, float feet, float unit, int half) {
		if (idx <= 0 || idx > DEFS.length) return;
		Def def = DEFS[idx - 1];
		if (t < 0 || t >= def.time()) return;
		float k = Math.max(0.4f, Math.min(2f, Config.get().fxSize));
		if (half == 0) k = 1;
		Draw d = make(def, menuCam(0.35f), 1.8f / k, idx * 977);
		def.fn().paint(d, t, t / def.time());
		d.menu(c, cx, feet, unit * k, half);
	}

	/** Zeit für eine Endlosschleife mit kurzer Pause. */
	public static float loop(int idx, double seconds, float pause) {
		if (idx <= 0 || idx > DEFS.length) return -1;
		return (float) (seconds * speed() % (DEFS[idx - 1].time() + pause));
	}
}
