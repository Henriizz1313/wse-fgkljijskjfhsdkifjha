package net.henrysmod;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Block-Modelle für Kopfbedeckungen und Schwerter. Einheit = 1 Pixel.
 * Kopf: x -4..4, y -8..0 (y negativ = oben), z -4..4, vorne = -z.
 * Schwert: liegt entlang +y (Griff bei 0, Spitze bei ~30).
 * flags: 1 = leuchtet, 2 = Pixel-Struktur (leichte Farbvariation wie Pixel-Art).
 */
public final class Models {
	public record Box(String group, float x0, float y0, float z0, float x1, float y1, float z1, int color, int flags) {
		public boolean glow() {
			return (flags & 1) != 0;
		}

		public boolean pixel() {
			return (flags & 2) != 0;
		}
	}

	/** spin = Grad pro Sekunde, lift = schwebt so viele Pixel höher, bob = Auf-und-Ab-Amplitude in Pixeln. */
	public record Model(List<Box> boxes, Map<String, float[]> pivots, float spin, float lift, float bob) {
		/** Schwebt über dem Kopf (Halos) statt fest auf dem Kopf zu sitzen. */
		public boolean floating() {
			return spin != 0 || lift > 0;
		}
	}

	private Models() {
	}

	// ------------------------------------------------------------ Baukasten
	static final class B {
		final List<Box> l = new ArrayList<>();
		final Map<String, float[]> piv = new HashMap<>();
		String g = "main";
		float spin = 0, lift = 0, bob = 0.25f;

		B grp(String name, float px, float py, float pz) {
			g = name;
			piv.put(name, new float[]{px, py, pz});
			return this;
		}

		B main() {
			g = "main";
			return this;
		}

		B b(float x0, float y0, float z0, float x1, float y1, float z1, int c) {
			l.add(new Box(g, x0, y0, z0, x1, y1, z1, c, 0));
			return this;
		}

		B flat(float x0, float y0, float z0, float x1, float y1, float z1, int c) {
			l.add(new Box(g, x0, y0, z0, x1, y1, z1, c, 0));
			return this;
		}

		B gl(float x0, float y0, float z0, float x1, float y1, float z1, int c) {
			l.add(new Box(g, x0, y0, z0, x1, y1, z1, c, 1));
			return this;
		}

		/** Gespiegelt links und rechts (x und -x). */
		B pair(float x0, float y0, float z0, float x1, float y1, float z1, int c, boolean glow) {
			l.add(new Box(g, x0, y0, z0, x1, y1, z1, c, glow ? 1 : 0));
			l.add(new Box(g, -x1, y0, z0, -x0, y1, z1, c, glow ? 1 : 0));
			return this;
		}

		Model done() {
			return new Model(l, piv, spin, lift, bob);
		}
	}

	private static final int BLACK = 0xFF15151A, WHITE = 0xFFF4F2EE, PINK = 0xFFF5A3B8;

	private static void beanie(B b, int main, int stripe, int cuff, int pom) {
		b.b(-4.6f, -9f, -4.6f, 4.6f, -6f, 4.6f, main);
		b.b(-3.8f, -9.8f, -3.8f, 3.8f, -9f, 3.8f, main);
		b.b(-4.68f, -7.8f, -4.68f, 4.68f, -7.1f, 4.68f, stripe);
		b.b(-4.9f, -6.3f, -4.9f, 4.9f, -4.7f, 4.9f, cuff);
		// Strickrippen am Bund
		for (int i = 0; i < 6; i++) {
			float x = -4.2f + i * 1.6f;
			b.flat(x, -6.2f, -4.95f, x + 0.5f, -4.8f, -4.9f, Util.mixColor(cuff, 0xFF000000, 0.18f));
		}
		if (pom != 0) {
			b.grp("pom", 0, -9.8f, 0).b(-1.6f, -12.6f, -1.6f, 1.6f, -9.6f, 1.6f, pom).main();
		}
	}

	/** Glattes Herz aus vielen schmalen Lagen; s = ein Siebtel der Breite. */
	static void heart(B b, float cx, float cy, float s, int col) {
		int rows = 22;
		float h = s * 6f / rows;
		for (int r = 0; r < rows; r++) {
			double y = 1.12 - (r + 0.5) * 2.1 / rows;
			// (x² + y² - 1)³ = x² y³, nach außen und innen abtasten
			double in = -1, out = -1;
			for (double x = 0; x < 1.3; x += 0.01) {
				double k = x * x + y * y - 1;
				if (k * k * k - x * x * y * y * y <= 0) {
					if (in < 0) in = x;
					out = x;
				}
			}
			if (out < 0) continue;
			float o = (float) (out / 1.14 * 3.5 * s), i = in < 0.03 ? 0 : (float) (in / 1.14 * 3.5 * s), y0 = cy - 3 * s + r * h, z = s * (0.35f + 0.65f * (float) Math.sqrt(Math.min(1, out)));
			if (i == 0) b.gl(cx - o, y0, -z, cx + o, y0 + h, z, col);
			else b.gl(cx - o, y0, -z, cx - i, y0 + h, z, col).gl(cx + i, y0, -z, cx + o, y0 + h, z, col);
		}
	}

	private static void letterZ(B b, float cx, float cy, float s, int col) {
		float w = 2.5f * s, t = 0.95f * s;
		b.gl(cx - w, cy - w, -s * 0.5f, cx + w, cy - w + t, s * 0.5f, col).gl(cx - w, cy + w - t, -s * 0.5f, cx + w, cy + w, s * 0.5f, col);
		int n = 12;
		for (int i = 0; i < n; i++) {
			float f = (i + 0.5f) / n, x = cx + w * 0.72f - f * w * 1.44f, y = cy - w + t + i * (2 * w - 2 * t) / n;
			b.gl(x - t * 0.62f, y, -s * 0.5f, x + t * 0.62f, y + (2 * w - 2 * t) / n + 0.01f, s * 0.5f, col);
		}
	}

	/** Runde Platte auf dem Rücken (Mitte bei x 0, y 5). */
	private static void shieldRing(B b, float r, float z0, float z1, int c) {
		int n = 9;
		for (int i = 0; i < n; i++) {
			double a = (i + 0.5) * Math.PI / 2 / n;
			float w = r * (float) Math.cos(a), h = r * (float) Math.sin(a);
			b.b(-w, 5f - h, z0, w, 5f + h, z1, c);
		}
	}

	/** Runde Scheibe oder Kuppelschicht aus drehsymmetrischen Quadern. */
	private static void disc(B b, float r, float y0, float y1, int c) {
		float[] k = {1f, 0.924f, 0.766f, 0.5f, 0.26f};
		float[] w = {0.26f, 0.5f, 0.766f, 0.924f, 1f};
		for (int i = 0; i < 5; i++) b.b(-r * k[i], y0, -r * w[i], r * k[i], y1, r * w[i], c);
	}

	private static void halo(B b, int c1, int c2) {
		b.spin = 45;
		b.lift = 3.5f;
		b.bob = 0.6f;
		float o = 5.6f, i = 4.2f, y0 = -10.6f, y1 = -9.4f;
		b.gl(-o, y0, -o, o, y1, -i, c1).gl(-o, y0, i, o, y1, o, c1).gl(-o, y0, -i, -i, y1, i, c2).gl(i, y0, -i, o, y1, i, c2);
		for (float sx : new float[]{-o, o - 1.4f})
			for (float sz : new float[]{-o, o - 1.4f})
				b.gl(sx, y0 - 0.3f, sz, sx + 1.4f, y1 + 0.3f, sz + 1.4f, 0xFFFFFFFF);
	}

	private static void horns(B b, int c1, int c2) {
		b.spin = 0;
		b.pair(2.2f, -9.4f, -1f, 4.2f, -7.6f, 1f, 0xFF1E1E26, false);
		b.pair(2.8f, -11f, -0.9f, 4.6f, -9.3f, 0.9f, 0xFF26262E, false);
		b.pair(3.4f, -12.6f, -0.8f, 5f, -10.9f, 0.8f, c1, true);
		b.pair(3.9f, -14.2f, -0.7f, 5.4f, -12.5f, 0.7f, Util.mixColor(c1, c2, 0.5f), true);
		b.pair(4.3f, -15.6f, -0.6f, 5.6f, -14.1f, 0.6f, c2, true);
		b.pair(4.6f, -16.6f, -0.4f, 5.6f, -15.5f, 0.4f, 0xFFFFFFFF, true);
	}

	public static Model head(String id) {
		B b = new B();
		switch (id) {
			case "beanie_red" -> beanie(b, 0xFFF0F0F0, 0xFF2E5AB8, 0xFFD23A3A, 0xFFF0F0F0);
			case "beanie_nordic" -> {
				beanie(b, 0xFF26457A, 0xFFF2F2F2, 0xFF1C3460, 0);
				for (int i = 0; i < 9; i++) b.flat(-4.4f + i, -8.8f, -4.7f, -3.8f + i, -8.2f, -4.62f, i % 2 == 0 ? WHITE : 0xFF26457A);
			}
			case "beanie_pine" -> {
				beanie(b, 0xFF4E7D3A, 0xFFB52A36, 0xFFF1E3D3, 0xFFF1E3D3);
				b.l.removeIf(x -> x.group().equals("pom"));
				b.grp("pom", 0, -9.8f, 0).b(-1f, -11f, -1f, 1f, -9.6f, 1f, 0xFF4E7D3A).b(-2f, -13.6f, -2f, 2f, -10.8f, 2f, 0xFFF1E3D3).main();
			}
			case "bear" -> {
				beanie(b, 0xFF8A5A3A, 0xFF8A5A3A, 0xFFE8D8C0, 0);
				b.grp("earL", -3.3f, -8.8f, 0).b(-4.6f, -11f, -1f, -2.2f, -8.8f, 1f, 0xFF8A5A3A).flat(-4f, -10.4f, -1.05f, -2.8f, -9.2f, -0.95f, PINK);
				b.grp("earR", 3.3f, -8.8f, 0).b(2.2f, -11f, -1f, 4.6f, -8.8f, 1f, 0xFF8A5A3A).flat(2.8f, -10.4f, -1.05f, 4f, -9.2f, -0.95f, PINK).main();
				b.b(-1.6f, -7.4f, -5.6f, 1.6f, -6f, -4.6f, 0xFFD9B48C).flat(-0.6f, -7.3f, -5.7f, 0.6f, -6.7f, -5.55f, BLACK);
				eyes(b.l, "main", "shiny", 2.5f, -8.6f, -4.6f, 1.2f, BLACK);
				b.pair(2.4f, -6.9f, -4.72f, 3.6f, -6.4f, -4.6f, PINK, false);
			}
			case "penguin" -> {
				beanie(b, 0xFF4E6A9A, 0xFF4E6A9A, 0xFF5CA8E8, 0xFFF4F4F4);
				b.flat(-3.4f, -8.8f, -4.75f, 3.4f, -6.3f, -4.6f, WHITE);
				eyes(b.l, "main", "cute", 2.1f, -8.5f, -4.75f, 1.5f, BLACK);
				b.b(-0.9f, -7.4f, -5.7f, 0.9f, -6.5f, -4.6f, 0xFFFF9E2A);
				b.pair(2.6f, -6.9f, -4.8f, 3.4f, -6.4f, -4.7f, PINK, false);
			}
			case "sheep" -> {
				b.b(-4.7f, -9.4f, -4.7f, 4.7f, -6f, 4.7f, WHITE);
				for (int i = 0; i < 6; i++) {
					float x = -4f + (i % 3) * 2.8f, z = i < 3 ? -3f : 1.4f;
					b.b(x, -10.4f, z, x + 2.4f, -9.2f, z + 2.4f, 0xFFFFFFFF);
				}
				b.b(-4.9f, -6.3f, -4.9f, 4.9f, -4.9f, 4.9f, 0xFFEDEDED);
				b.flat(-2.6f, -8.6f, -4.8f, 2.6f, -6.2f, -4.7f, 0xFFF0D9B5);
				eyes(b.l, "main", "happy", 1.4f, -7.8f, -4.75f, 1.2f, BLACK);
				b.pair(1.6f, -6.8f, -4.85f, 2.4f, -6.4f, -4.75f, PINK, false);
				b.pair(4.7f, -8.6f, -1.6f, 6f, -5.6f, 1.4f, 0xFFB07A4A, false).pair(5f, -6f, -2.8f, 6.2f, -4.8f, -1.4f, 0xFFB07A4A, false);
			}
			case "slime" -> {
				b.b(-4.7f, -10.4f, -4.7f, 4.7f, -8.4f, 4.7f, 0xFFB7F07A);
				b.b(-4.6f, -8.4f, -4.6f, 4.6f, -6.6f, 4.6f, 0xFF7FD45A);
				b.b(-4.9f, -6.6f, -4.9f, 4.9f, -4.8f, 4.9f, 0xFFB79BE6);
				for (int i = 0; i < 6; i++) b.flat(-4.4f + i * 1.6f, -6.5f, -4.95f, -3.8f + i * 1.6f, -4.9f, -4.9f, 0xFF9C80D4);
				eyes(b.l, "main", "big", 1.9f, -10f, -4.7f, 1.8f, 0xFF3AA86A);
				b.pair(2.4f, -8.2f, -4.8f, 3.6f, -7.7f, -4.7f, PINK, false);
				b.grp("drip", 0, -4.8f, 0).gl(-3f, -4.8f, -4.95f, -2.2f, -3.4f, -4.4f, 0xFF7FD45A).gl(1.6f, -4.8f, -4.95f, 2.3f, -3.9f, -4.4f, 0xFF7FD45A)
					.gl(4.4f, -4.8f, 0f, 4.95f, -3.6f, 0.8f, 0xFF7FD45A).main();
			}
			case "shark" -> {
				b.b(-3.6f, -11f, -3f, 3.6f, -8.4f, 5f, 0xFF6F92B8);
				b.b(-3.3f, -10.6f, -6.2f, 3.3f, -8.4f, -3f, 0xFF6F92B8);
				b.flat(-3.3f, -8.9f, -6.3f, 3.3f, -8.3f, 4f, 0xFFF0F0F0);
				eyes(b.l, "main", "angry", 2.1f, -10.3f, -6.2f, 1.6f, BLACK);
				for (int i = 0; i < 5; i++) b.flat(-2.6f + i * 1.2f, -8.4f, -6.25f, -2f + i * 1.2f, -7.6f, -6.1f, 0xFFFFFFFF);
				b.b(-0.5f, -14f, -0.5f, 0.5f, -11f, 2.6f, 0xFF5A7DA3);
				b.pair(3.6f, -9f, -1f, 5.6f, -8.5f, 1.6f, 0xFF5A7DA3, false);
				b.grp("tail", 0, -9.6f, 5f).b(-0.6f, -12.6f, 5f, 0.6f, -8.8f, 7.4f, 0xFF5A7DA3).main();
			}
			case "frog" -> {
				b.b(-4.7f, -9.2f, -4.7f, 4.7f, -6f, 4.7f, 0xFF52C44A);
				b.b(-4.9f, -6.2f, -4.9f, 4.9f, -4.8f, 4.9f, 0xFF2F8A33);
				b.pair(1f, -11.2f, -4.4f, 3.8f, -8.6f, -1.6f, 0xFF52C44A, false);
				eyes(b.l, "main", "big", 2.4f, -10.8f, -4.4f, 1.8f, 0xFF2A6A2A);
				b.flat(-3f, -7f, -4.8f, 3f, -6.6f, -4.7f, 0xFF2F8A33);
				b.pair(3.2f, -7.4f, -4.8f, 4f, -6.8f, -4.7f, PINK, false);
			}
			case "creeper" -> {
				beanie(b, 0xFF5CB84A, 0xFF3E9A33, 0xFF3E9A33, 0);
				b.flat(-3f, -8.8f, -4.75f, -1f, -7.6f, -4.66f, BLACK).flat(1f, -8.8f, -4.75f, 3f, -7.6f, -4.66f, BLACK);
				b.flat(-1f, -7.6f, -4.75f, 1f, -6.4f, -4.66f, BLACK).flat(-2f, -6.8f, -4.75f, -1f, -6.2f, -4.66f, BLACK).flat(1f, -6.8f, -4.75f, 2f, -6.2f, -4.66f, BLACK);
				b.grp("pom", 0, -9.8f, 0).b(-0.3f, -11.4f, -0.3f, 0.3f, -9.8f, 0.3f, 0xFF2F7A2A).b(-1.6f, -11.8f, -0.4f, -0.2f, -11f, 0.4f, 0xFF6FD35A)
					.b(0.2f, -12.2f, -0.4f, 1.6f, -11.4f, 0.4f, 0xFF6FD35A).main();
			}
			case "straw" -> {
				b.b(-4.6f, -10.2f, -4.6f, 4.6f, -7.4f, 4.6f, 0xFFE9C46A);
				b.b(-4.7f, -8.4f, -4.7f, 4.7f, -7.5f, 4.7f, 0xFF6B7A2E);
				b.b(-9f, -7.6f, -9f, 9f, -7f, 9f, 0xFFF0D48A);
			}
			case "cap" -> {
				b.b(-4.6f, -9.6f, -4.6f, 4.6f, -7f, 4.6f, 0xFF2D4F8C);
				b.b(-0.7f, -10.1f, -0.7f, 0.7f, -9.6f, 0.7f, 0xFF203A6A);
				b.b(-4.4f, -7.4f, -9f, 4.4f, -6.9f, -4.5f, 0xFF203A6A);
				b.flat(-1.6f, -9.2f, -4.72f, 1.6f, -7.8f, -4.62f, WHITE);
			}
			case "royal_crown" -> {
				b.b(-4.9f, -9f, -4.9f, 4.9f, -7.2f, 4.9f, 0xFFF7F7F7);
				for (int i = 0; i < 8; i++) {
					float x = -4.2f + (i % 4) * 2.4f;
					boolean front = i < 4;
					b.flat(x, -8.4f, front ? -4.98f : 4.9f, x + 0.8f, -7.8f, front ? -4.9f : 4.98f, BLACK);
				}
				b.b(-4.6f, -10.4f, -4.6f, 4.6f, -9f, 4.6f, 0xFFFFC21A);
				b.gl(-3.6f, -10.2f, -3.6f, 3.6f, -9.6f, 3.6f, 0xFFDDF4FF);
				for (float sx : new float[]{-4.6f, -0.8f, 3f})
					for (float sz : new float[]{-4.6f, 3f}) b.b(sx, -12.4f, sz, sx + 1.6f, -10.4f, sz + 1.6f, 0xFFFFD45A);
				b.pair(-4.6f, -12.4f, -0.8f, -3f, -10.4f, 0.8f, 0xFFFFD45A, false);
				b.gl(-0.6f, -10.2f, -4.8f, 0.6f, -9.2f, -4.6f, 0xFF5CE1FF);
			}
			case "amethyst_crown" -> {
				b.b(-5f, -10f, -5f, 5f, -8.8f, -3.8f, 0xFF2A1F3A).b(-5f, -10f, 3.8f, 5f, -8.8f, 5f, 0xFF2A1F3A)
					.b(-5f, -10f, -3.8f, -3.8f, -8.8f, 3.8f, 0xFF2A1F3A).b(3.8f, -10f, -3.8f, 5f, -8.8f, 3.8f, 0xFF2A1F3A);
				float[][] pos = {{-4.4f, -4.4f}, {0, -4.6f}, {4.4f, -4.4f}, {4.6f, 0}, {4.4f, 4.4f}, {0, 4.6f}, {-4.4f, 4.4f}, {-4.6f, 0}};
				for (int i = 0; i < pos.length; i++) {
					float x = pos[i][0], z = pos[i][1], h = 2.4f + (i % 3) * 1.1f;
					b.gl(x - 0.5f, -10f - h, z - 0.5f, x + 0.5f, -9.6f, z + 0.5f, 0xFFB98CFF);
					b.gl(x - 0.9f, -10f - h * 0.6f, z - 0.3f, x - 0.1f, -9.6f, z + 0.3f, 0xFF8A5AE6);
					b.gl(x + 0.1f, -10f - h * 0.45f, z - 0.3f, x + 0.8f, -9.6f, z + 0.3f, 0xFFE0C8FF);
				}
			}
			case "wreath_lotus", "wreath_sun" -> {
				boolean sun = id.equals("wreath_sun");
				for (int i = 0; i < 16; i++) {
					double a = i * Math.PI / 8;
					float x = (float) Math.cos(a) * 5.2f, z = (float) Math.sin(a) * 5.2f;
					b.b(x - 0.9f, -8.8f, z - 0.9f, x + 0.9f, -8f, z + 0.9f, i % 2 == 0 ? 0xFF4F8A3A : 0xFF6FAE4A);
				}
				for (int i = 0; i < 6; i++) {
					double a = i * Math.PI / 3 + 0.3;
					float x = (float) Math.cos(a) * 5.4f, z = (float) Math.sin(a) * 5.4f;
					int petal = sun ? 0xFFFFD21A : 0xFFFFC8DC;
					b.b(x - 1.4f, -9.4f, z - 1.4f, x + 1.4f, -8.8f, z + 1.4f, petal);
					b.gl(x - 0.6f, -9.7f, z - 0.6f, x + 0.6f, -9.3f, z + 0.6f, sun ? 0xFF3A2418 : 0xFFFFD84A);
				}
			}
			case "jester" -> {
				b.b(-4.8f, -8.6f, -4.8f, 4.8f, -7f, 4.8f, 0xFFF1E3C8);
				b.b(-4.6f, -10f, -4.6f, 4.6f, -8.6f, 4.6f, 0xFFC0392B);
				String[] g = {"flopL", "flopR", "flopB"};
				float[][] dir = {{-1, 0}, {1, 0}, {0, 1}};
				int[] cols = {0xFFC0392B, 0xFF1F8A8A, 0xFFC0392B};
				for (int k = 0; k < 3; k++) {
					b.grp(g[k], dir[k][0] * 2, -10f, dir[k][1] * 2);
					for (int s = 0; s < 4; s++) {
						float cx = dir[k][0] * (2 + s * 1.5f), cz = dir[k][1] * (2 + s * 1.5f), y = -10f - s * 1.4f + (s > 2 ? 1.2f : 0);
						float w = 2.2f - s * 0.4f;
						b.b(cx - w, y - 1.6f, cz - w, cx + w, y, cz + w, cols[k]);
					}
					float ex = dir[k][0] * 7.6f, ez = dir[k][1] * 7.6f;
					b.gl(ex - 0.8f, -13.4f, ez - 0.8f, ex + 0.8f, -11.8f, ez + 0.8f, 0xFFFFC21A);
				}
				b.main();
			}
			case "beret" -> {
				b.b(-5.4f, -9.4f, -5f, 4.6f, -8.4f, 5.4f, 0xFFD2503A);
				b.b(-4.4f, -8.6f, -4.4f, 4.4f, -7.6f, 4.4f, 0xFFB43E2C);
				b.b(-0.4f, -10.6f, -0.4f, 0.4f, -9.4f, 0.4f, 0xFF5A1A12);
			}
			case "pancakes" -> {
				int[] c = {0xFFE0A45A, 0xFFF0C27A, 0xFFE0A45A, 0xFFF0C27A, 0xFFE8B064};
				for (int i = 0; i < 5; i++) b.b(-4.3f, -9.2f - i * 1.2f, -4.3f, 4.3f, -8f - i * 1.2f, 4.3f, c[i]);
				b.b(-1.6f, -15.2f, -1.6f, 1.6f, -14.2f, 1.6f, 0xFFFFE680);
				b.flat(-4.35f, -14.2f, -2f, -4.3f, -11f, -0.8f, 0xFF8A4A1A).flat(1f, -14.2f, -4.35f, 2.2f, -12f, -4.3f, 0xFF8A4A1A);
				b.b(2f, -15f, 1.4f, 3f, -14.2f, 2.4f, 0xFF3A4A9A).b(-3f, -15f, -2.6f, -2f, -14.2f, -1.6f, 0xFF3A4A9A);
			}
			case "headphones" -> {
				beanie(b, 0xFF6FD6C4, 0xFF4DB5A5, 0xFFF2F2F2, 0xFFF5A8C8);
				b.b(-5f, -10.6f, -1f, 5f, -9.8f, 1f, 0xFFB8BCC8);
				b.pair(4.6f, -9.8f, -1f, 5.4f, -7f, 1f, 0xFFB8BCC8, false);
				b.pair(4.7f, -7.4f, -2f, 5.9f, -4.4f, 2f, 0xFFF5A8C8, false);
				b.pair(5.85f, -6.6f, -1f, 6f, -5.2f, 1f, 0xFFFFFFFF, true);
			}
			case "bunny_ears" -> {
				b.spin = 0;
				b.grp("earL", -2f, -8f, 0).b(-3.2f, -15f, -0.6f, -1.2f, -8f, 0.6f, WHITE).flat(-2.8f, -14.4f, -0.7f, -1.6f, -8.6f, -0.6f, PINK);
				b.grp("earR", 2f, -8f, 0).b(1.2f, -15f, -0.6f, 3.2f, -8f, 0.6f, WHITE).flat(1.6f, -14.4f, -0.7f, 2.8f, -8.6f, -0.6f, PINK).main();
			}
			case "eyeballs" -> {
				b.spin = 0;
				b.b(-4.7f, -8.4f, -1f, 4.7f, -7.6f, 1f, 0xFF8A3A9A);
				b.pair(4.6f, -8.4f, -1f, 5f, -5.6f, 1f, 0xFF8A3A9A, false);
				for (int s = -1; s <= 1; s += 2) {
					b.grp(s < 0 ? "springL" : "springR", s * 2.4f, -8.4f, 0);
					for (int k = 0; k < 4; k++) b.flat(s * 2.4f - 0.5f, -9.2f - k * 0.9f, -0.5f, s * 2.4f + 0.5f, -8.6f - k * 0.9f, 0.5f, 0xFFB8BCC8);
					float cx = s * 2.4f;
					b.b(cx - 1.6f, -15f, -1.6f, cx + 1.6f, -11.8f, 1.6f, WHITE);
					b.flat(cx - 1f, -14f, -1.7f, cx + 1f, -12.4f, -1.6f, 0xFF3AA86A);
					b.flat(cx - 0.4f, -13.6f, -1.75f, cx + 0.4f, -12.8f, -1.7f, BLACK);
				}
				b.main();
			}
			case "horns_malachit" -> horns(b, 0xFF2F9A4A, 0xFFA8FF9A);
			case "horns_rhodonit" -> horns(b, 0xFFC03A8A, 0xFFFFB8E0);
			case "horns_tansanit" -> horns(b, 0xFF5A4AD0, 0xFFC8C0FF);
			case "love" -> {
				b.spin = 0;
				for (int i = 0; i < 4; i++) {
					b.grp("p" + i, i % 2 == 0 ? -2.5f : 2.5f, -11f, 0);
					heart(b, (i % 2 == 0 ? -2.5f : 2.5f), -11f, 0.45f, i % 2 == 0 ? 0xFFFF7AB0 : 0xFFFFB0D0);
				}
				b.main();
			}
			case "zzz" -> {
				b.spin = 0;
				for (int i = 0; i < 3; i++) {
					b.grp("p" + i, 3f, -10f, 0);
					letterZ(b, 3f, -10f, 0.4f + i * 0.08f, 0xFF4FB4FF);
				}
				b.main();
			}
			default -> {
				return headMore(id);
			}
		}
		return b.done();
	}

	// ------------------------------------------------------------ Neue Köpfe
	/** Stufen-Kegel (Hexen-/Zauber-/Partyhut): von baseY nach oben, r = Radius unten, lean = Neigung nach hinten pro Stufe. */
	private static void cone(B b, float baseY, float r, float h, int steps, float lean, int[] cols) {
		for (int i = 0; i < steps; i++) {
			float f = i / (float) steps, rr = r * (1 - f * 0.85f), y0 = baseY - h * f, y1 = baseY - h * (i + 1) / steps;
			float z = lean * i;
			b.b(-rr, y1, -rr + z, rr, y0, rr + z, cols[i % cols.length]);
		}
	}

	private static void santa(B b, int col) {
		int fur = 0xFFF6F4F0;
		b.b(-4.9f, -9.6f, -4.9f, 4.9f, -7.4f, 4.9f, fur);
		b.b(-4.2f, -11.4f, -4.2f, 4.2f, -9.6f, 4.2f, col);
		b.b(-3.2f, -12.8f, -2.8f, 3.2f, -11.4f, 3.8f, col);
		b.grp("flopB", 0, -12.6f, 1.5f);
		b.b(-2.2f, -14f, -1f, 2.2f, -12.8f, 4.2f, col);
		b.b(-1.4f, -14.4f, 3.6f, 1.4f, -12.4f, 6.4f, col);
		b.b(-1.7f, -13.6f, 6f, 1.7f, -10.4f, 9.2f, fur);
		b.main();
	}

	private static void ears(B b, int col, int inner, int tip) {
		for (int s = -1; s <= 1; s += 2) {
			String g = s < 0 ? "earL" : "earR";
			b.grp(g, s * 2.8f, -8f, 0);
			float c = s * 2.8f;
			b.b(c - 1.6f, -9.4f, -0.6f, c + 1.6f, -7.9f, 0.6f, col);
			b.b(c - 1.2f, -10.7f, -0.55f, c + 1.2f, -9.4f, 0.55f, col);
			b.b(c - 0.7f, -11.8f, -0.5f, c + 0.7f, -10.7f, 0.5f, tip);
			b.flat(c - 0.9f, -10.4f, -0.68f, c + 0.9f, -8.4f, -0.6f, inner);
		}
		b.main();
	}

	private static Model headMore(String id) {
		B b = new B();
		int black = 0xFF16161C;
		switch (id) {
			case "santa_hat" -> santa(b, 0xFFD8202E);
			case "santa_green" -> santa(b, 0xFF1E8A3A);
			case "santa_blue" -> santa(b, 0xFF2A5AD8);
			case "top_hat" -> {
				b.b(-6.4f, -8.6f, -6.4f, 6.4f, -8f, 6.4f, black);
				b.b(-4.1f, -15f, -4.1f, 4.1f, -8.6f, 4.1f, black);
				b.b(-4.18f, -10.2f, -4.18f, 4.18f, -9f, 4.18f, 0xFFB01A2A);
				b.gl(-0.6f, -10f, -4.3f, 0.6f, -9.2f, -4.18f, 0xFFFFD04A);
			}
			case "witch_hat" -> {
				b.b(-7.2f, -8.6f, -7.2f, 7.2f, -8f, 7.2f, 0xFF2A1A3A);
				cone(b, -8.6f, 4.4f, 9f, 6, 0.5f, new int[]{0xFF3A2250, 0xFF34204A});
				b.b(-4.5f, -10f, -4.5f, 4.5f, -9f, 4.5f, 0xFF7A3ACF);
				b.gl(-1f, -10.1f, -4.62f, 1f, -8.9f, -4.5f, 0xFFFFD04A);
			}
			case "wizard_hat" -> {
				b.b(-6.6f, -8.6f, -6.6f, 6.6f, -8f, 6.6f, 0xFF1A2A6A);
				cone(b, -8.6f, 4.3f, 10f, 7, 0.35f, new int[]{0xFF243A8A, 0xFF2A42A0});
				float[][] st = {{-2.6f, -11f, -3.4f}, {2.2f, -13f, -2.4f}, {0.2f, -16f, -1.2f}, {-3f, -10f, 3.5f}};
				for (float[] p : st) b.gl(p[0] - 0.45f, p[1] - 0.45f, p[2] - 0.2f, p[0] + 0.45f, p[1] + 0.45f, p[2] + 0.2f, 0xFFFFE07A);
				b.gl(-0.5f, -18.8f, 1.8f, 0.5f, -17.8f, 2.8f, 0xFFFFE07A);
			}
			case "party_hat" -> {
				cone(b, -8f, 3.4f, 8f, 6, 0, new int[]{0xFFFF4A8A, 0xFF4AC8FF, 0xFFFFD04A});
				b.grp("pom", 0, -16f, 0).gl(-1.1f, -17.4f, -1.1f, 1.1f, -15.6f, 1.1f, 0xFFFFFFFF).main();
			}
			case "cowboy" -> {
				int br = 0xFF8A5A2A, dk = 0xFF6A4220;
				b.b(-7.6f, -8.4f, -7f, 7.6f, -7.8f, 7f, br);
				b.pair(6.4f, -9.8f, -7f, 7.8f, -8.4f, 7f, br, false);
				b.b(-4.4f, -12.6f, -4.4f, 4.4f, -8.4f, 4.4f, br);
				b.b(-4.45f, -9.6f, -4.45f, 4.45f, -8.6f, 4.45f, 0xFF2A1A10);
				b.b(-1.2f, -12.8f, -3f, 1.2f, -12.4f, 3f, dk);
			}
			case "viking" -> {
				int mt = 0xFF9AA0AA;
				b.b(-4.8f, -9.2f, -4.8f, 4.8f, -6.4f, 4.8f, mt);
				b.b(-4f, -10.6f, -4f, 4f, -9.2f, 4f, mt);
				b.b(-4.85f, -7.2f, -4.85f, 4.85f, -6.4f, 4.85f, 0xFF6A5030);
				b.flat(-0.6f, -6.4f, -4.95f, 0.6f, -3.6f, -4.8f, mt);
				b.pair(4.8f, -8.6f, -0.8f, 6.6f, -7.2f, 0.8f, 0xFFF0E6CC, false);
				b.pair(6f, -10.4f, -0.7f, 7.4f, -8.4f, 0.7f, 0xFFE8DCC0, false);
				b.pair(6.6f, -12.2f, -0.55f, 7.6f, -10.2f, 0.55f, 0xFFDCCCAA, false);
			}
			case "pirate" -> {
				b.b(-6.2f, -9f, -6.2f, 6.2f, -8.2f, 6.2f, black);
				b.b(-4.5f, -11.6f, -4.5f, 4.5f, -9f, 4.5f, black);
				b.b(-6.2f, -10.6f, -6.4f, 6.2f, -9f, -5.4f, black);
				b.flat(-1.1f, -11f, -6.5f, 1.1f, -9.4f, -6.4f, 0xFFF4F2EE);
				b.flat(-0.7f, -10.6f, -6.55f, -0.2f, -10.1f, -6.5f, black).flat(0.2f, -10.6f, -6.55f, 0.7f, -10.1f, -6.5f, black);
				b.b(-6.25f, -9.2f, -6.25f, 6.25f, -8.9f, 6.25f, 0xFFE0B04A);
			}
			case "chef" -> {
				b.b(-4.6f, -10f, -4.6f, 4.6f, -7.4f, 4.6f, 0xFFF8F8F8);
				b.b(-5.6f, -13.6f, -5.6f, 5.6f, -10f, 5.6f, 0xFFFFFFFF);
				b.b(-4.6f, -14.6f, -4.6f, 4.6f, -13.6f, 4.6f, 0xFFF4F4F4);
			}
			case "graduation" -> {
				b.b(-4.6f, -9.6f, -4.6f, 4.6f, -7.6f, 4.6f, black);
				b.b(-6.6f, -10.3f, -6.6f, 6.6f, -9.6f, 6.6f, 0xFF20202A);
				b.b(-0.6f, -10.7f, -0.6f, 0.6f, -10.3f, 0.6f, 0xFFFFC21A);
				b.grp("swing", 5.6f, -10f, -5.6f).b(5.4f, -10f, -5.8f, 5.8f, -6.4f, -5.4f, 0xFFFFC21A)
					.b(5.1f, -6.6f, -6.1f, 6.1f, -5f, -5.1f, 0xFFFFD84A).main();
			}
			case "cat_ears" -> ears(b, 0xFF2A2A30, 0xFFF5A3B8, 0xFF2A2A30);
			case "fox_ears" -> ears(b, 0xFFE37C30, 0xFFF4E4D4, 0xFF2A1A14);
			case "bunny_white" -> {
				for (int s = -1; s <= 1; s += 2) {
					b.grp(s < 0 ? "earL" : "earR", s * 2.2f, -8f, 0);
					b.b(s * 2.2f - 1f, -15f, -0.6f, s * 2.2f + 1f, -7.8f, 0.6f, 0xFFF8F6F8);
					b.flat(s * 2.2f - 0.5f, -14f, -0.68f, s * 2.2f + 0.5f, -8.6f, -0.6f, 0xFFF5A3B8);
				}
				b.main();
			}
			case "antlers" -> {
				int an = 0xFF7A5030;
				b.pair(2f, -10f, -0.6f, 3.2f, -7.8f, 0.6f, an, false);
				b.pair(2.6f, -13f, -0.5f, 3.6f, -10f, 0.5f, an, false);
				b.pair(3.6f, -11.8f, -0.5f, 6f, -11f, 0.5f, an, false);
				b.pair(5.2f, -13.6f, -0.45f, 6f, -11.8f, 0.45f, an, false);
				b.pair(1.2f, -14.8f, -0.45f, 3.2f, -14f, 0.45f, an, false);
				b.pair(2.6f, -15.8f, -0.45f, 3.4f, -13f, 0.45f, an, false);
				b.gl(-0.9f, -3.6f, -5f, 0.9f, -2f, -4.1f, 0xFFFF2A2A);
			}
			case "sunglasses" -> {
				b.flat(-4.4f, -5.6f, -4.75f, 4.4f, -5f, -4.5f, black);
				b.b(-3.9f, -5.1f, -4.8f, -0.5f, -3.4f, -4.5f, 0xFF101018).b(0.5f, -5.1f, -4.8f, 3.9f, -3.4f, -4.5f, 0xFF101018);
				b.gl(-3.4f, -4.9f, -4.85f, -2.4f, -4.5f, -4.8f, 0xFFB8D8FF).gl(1f, -4.9f, -4.85f, 2f, -4.5f, -4.8f, 0xFFB8D8FF);
				b.pair(4.25f, -5.6f, -4.5f, 4.6f, -5f, 0f, black, false);
			}
			case "heart_glasses" -> {
				for (int s = -1; s <= 1; s += 2) {
					float cx = s * 2.1f;
					b.gl(cx - 1.8f, -5.4f, -4.8f, cx - 0.1f, -4.4f, -4.5f, 0xFFFF3A8A);
					b.gl(cx + 0.1f, -5.4f, -4.8f, cx + 1.8f, -4.4f, -4.5f, 0xFFFF3A8A);
					b.gl(cx - 1.4f, -4.4f, -4.8f, cx + 1.4f, -3.6f, -4.5f, 0xFFFF3A8A);
					b.gl(cx - 0.6f, -3.6f, -4.8f, cx + 0.6f, -3f, -4.5f, 0xFFFF3A8A);
				}
				b.pair(4.25f, -5.4f, -4.5f, 4.6f, -4.9f, 0f, 0xFFFF8AC0, false);
			}
			case "mushroom" -> {
				b.b(-6f, -10.4f, -6f, 6f, -8f, 6f, 0xFFD8202E);
				b.b(-4.6f, -12f, -4.6f, 4.6f, -10.4f, 4.6f, 0xFFD8202E);
				float[][] sp = {{-3f, -2f}, {2.4f, -3f}, {0.2f, 2.4f}, {-2.6f, 3f}, {3.4f, 2f}};
				for (float[] p : sp) b.b(p[0] - 0.9f, -12.2f, p[1] - 0.9f, p[0] + 0.9f, -11.9f, p[1] + 0.9f, 0xFFF8F6F0);
				b.pair(-6.1f, -9.8f, -1f, -5.95f, -8.6f, 1f, 0xFFF8F6F0, false);
				b.b(-1f, -9.6f, -6.15f, 1f, -8.4f, -6f, 0xFFF8F6F0);
			}
			case "ufo" -> {
				b.spin = 70;
				b.lift = 4f;
				b.bob = 0.8f;
				b.b(-5.2f, -10.6f, -5.2f, 5.2f, -9.8f, 5.2f, 0xFFB8BEC8);
				b.b(-4f, -11f, -4f, 4f, -10.6f, 4f, 0xFF9AA0AA);
				b.gl(-2.4f, -12.8f, -2.4f, 2.4f, -11f, 2.4f, 0xFF8AF0FF);
				int[] lc = {0xFFFF4A4A, 0xFFFFD04A, 0xFF4AFF8A, 0xFF4AC8FF};
				for (int i = 0; i < 8; i++) {
					double a = i * Math.PI / 4;
					float x = (float) Math.cos(a) * 4.8f, z = (float) Math.sin(a) * 4.8f;
					b.gl(x - 0.4f, -10.4f, z - 0.4f, x + 0.4f, -9.8f, z + 0.4f, lc[i % 4]);
				}
			}
			case "rain_cloud" -> {
				b.lift = 5f;
				b.bob = 0.6f;
				int w = 0xFFE8ECF4, g = 0xFFC8D0DC;
				b.b(-5f, -12f, -3f, 5f, -10f, 3f, g);
				b.b(-3.6f, -13.6f, -2.6f, 1f, -12f, 2.6f, w).b(0f, -14.4f, -2.4f, 4f, -12f, 2.4f, w).b(-5.4f, -12.8f, -2f, -2.4f, -11.6f, 2f, w);
				for (int i = 0; i < 6; i++) {
					float x = -4f + i * 1.6f, z = (i % 2 == 0 ? -1f : 1f);
					b.grp("r" + i, x, -10f, z).gl(x - 0.15f, -10f, z - 0.15f, x + 0.15f, -9.2f, z + 0.15f, 0xFF6AB8FF);
				}
				b.main();
			}
			case "propeller" -> {
				int[] seg = {0xFFE0202E, 0xFFFFD04A, 0xFF2A6AD8, 0xFF3AA83A};
				b.b(-4.6f, -9.2f, -4.6f, 0f, -7.4f, 0f, seg[0]).b(0f, -9.2f, -4.6f, 4.6f, -7.4f, 0f, seg[1])
					.b(-4.6f, -9.2f, 0f, 0f, -7.4f, 4.6f, seg[2]).b(0f, -9.2f, 0f, 4.6f, -7.4f, 4.6f, seg[3]);
				b.b(-4.4f, -7.6f, -7.6f, 4.4f, -7.2f, -4.5f, seg[0]);
				b.b(-0.4f, -10.6f, -0.4f, 0.4f, -9.2f, 0.4f, 0xFF9AA0AA);
				b.grp("prop", 0, -10.8f, 0).b(-5f, -11.1f, -0.6f, 5f, -10.6f, 0.6f, 0xFFF0F0F0).b(-0.6f, -11.3f, -0.6f, 0.6f, -10.6f, 0.6f, seg[0]).main();
			}
			case "ice_crown" -> {
				b.gl(-4.8f, -9.4f, -4.8f, 4.8f, -8.2f, 4.8f, 0xFF8AE0FF);
				float[][] pos = {{-4.2f, -4.2f}, {0, -4.5f}, {4.2f, -4.2f}, {4.5f, 0}, {4.2f, 4.2f}, {0, 4.5f}, {-4.2f, 4.2f}, {-4.5f, 0}};
				for (int i = 0; i < pos.length; i++) {
					float x = pos[i][0], z = pos[i][1], h = i % 2 == 0 ? 4.2f : 2.6f;
					b.gl(x - 0.55f, -9.4f - h, z - 0.55f, x + 0.55f, -9.2f, z + 0.55f, i % 2 == 0 ? 0xFFE0F8FF : 0xFF6AC8FF);
				}
			}
			case "gamer_headset" -> {
				b.b(-5f, -10.4f, -1f, 5f, -9.6f, 1f, black);
				b.pair(4.4f, -9.6f, -0.8f, 5.2f, -7f, 0.8f, black, false);
				b.pair(4.5f, -7.4f, -2.2f, 6f, -3.6f, 2.2f, 0xFF22222A, false);
				b.pair(5.95f, -6.6f, -1.4f, 6.15f, -4.4f, 1.4f, 0xFF3AF0A0, true);
				b.b(-5.2f, -4.4f, -4.6f, -4.8f, -3.9f, -1.6f, black).gl(-4.9f, -4.4f, -5f, -3.6f, -3.6f, -4.4f, 0xFF3AF0A0);
			}
			case "earmuffs" -> {
				b.b(-5f, -10.4f, -0.8f, 5f, -9.6f, 0.8f, 0xFFF4F2EE);
				b.pair(4.4f, -9.6f, -0.6f, 5f, -6.6f, 0.6f, 0xFFF4F2EE, false);
				b.pair(4.4f, -7f, -2f, 6.6f, -2.8f, 2f, 0xFFFF8AB8, false);
			}
			case "flower_crown" -> {
				int[] fl = {0xFFFF8AB8, 0xFFFFE07A, 0xFFB98CFF, 0xFFFFFFFF, 0xFF8AC8FF};
				for (int i = 0; i < 16; i++) {
					double a = i * Math.PI * 2 / 16;
					float x = (float) Math.cos(a) * 4.6f, z = (float) Math.sin(a) * 4.6f;
					b.b(x - 0.6f, -8.6f, z - 0.6f, x + 0.6f, -8f, z + 0.6f, 0xFF4E8A3A);
					if (i % 2 == 0) {
						int col = fl[(i / 2) % fl.length];
						b.b(x - 0.9f, -9.4f, z - 0.9f, x + 0.9f, -8.6f, z + 0.9f, col);
						b.b(x - 0.35f, -9.5f, z - 0.35f, x + 0.35f, -9.3f, z + 0.35f, 0xFFFFD04A);
					}
				}
			}
			case "laurel" -> {
				for (int i = 0; i < 14; i++) {
					double a = Math.PI * 0.2 + i * Math.PI * 0.6 / 13;
					for (int side = -1; side <= 1; side += 2) {
						float x = side * (float) Math.cos(a - Math.PI / 2) * 4.5f, z = (float) Math.sin(a - Math.PI / 2) * -4.5f + 0.2f;
						x = side * (float) Math.sin(a) * 4.5f;
						z = (float) -Math.cos(a) * 4.5f;
						b.b(x - 0.5f, -8.4f - (i % 2) * 0.4f, z - 0.5f, x + 0.5f, -7.6f - (i % 2) * 0.4f, z + 0.5f, i % 3 == 0 ? 0xFFFFE07A : 0xFFE0B04A);
					}
				}
			}
			case "pirate_hat" -> {
				int hat = 0xFF1E1A22, trim = 0xFFD8B04A;
				b.b(-4.6f, -10.4f, -4.6f, 4.6f, -8f, 4.6f, hat);
				b.b(-6.6f, -11.6f, -5.4f, 6.6f, -9.6f, -4.4f, hat).b(-6.6f, -11.2f, -5.5f, 6.6f, -10.8f, -5.35f, trim);
				b.pair(4.4f, -11.2f, -4.4f, 5.4f, -9.4f, 4.4f, hat, false);
				b.b(-4.4f, -11.4f, 4.2f, 4.4f, -9.4f, 5.2f, hat);
				b.b(-1.2f, -11.2f, -5.7f, 1.2f, -9.8f, -5.5f, 0xFFF4F2EE);
				b.flat(-0.5f, -10.9f, -5.75f, 0.5f, -10.2f, -5.7f, hat);
			}
			case "chef_hat" -> {
				int w = 0xFFFBFAF6;
				b.b(-4.4f, -10f, -4.4f, 4.4f, -8f, 4.4f, w);
				b.b(-5.2f, -14.4f, -5.2f, 5.2f, -10f, 5.2f, w);
				for (int i = 0; i < 4; i++) {
					float x = -3.4f + (i % 2) * 3.4f, z = -3.4f + (i / 2) * 3.4f;
					b.b(x - 1.6f, -15.6f, z - 1.6f, x + 3.2f, -14f, z + 3.2f, 0xFFF4F2EE);
				}
				b.b(-4.45f, -8.9f, -4.45f, 4.45f, -8.5f, 4.45f, 0xFFE0E0E8);
			}
			case "knight_helm" -> {
				int st = 0xFFB8BEC8, dk = 0xFF6A707A;
				b.b(-4.7f, -9.2f, -4.7f, 4.7f, -2.4f, 4.7f, st);
				b.b(-4.8f, -6.2f, -4.85f, 4.8f, -5.6f, -4.7f, 0xFF15151A);
				for (int i = 0; i < 4; i++) b.flat(-3.6f + i * 2.2f, -4.6f, -4.8f, -3.1f + i * 2.2f, -3f, -4.72f, dk);
				b.b(-0.5f, -10.6f, -4.6f, 0.5f, -9.2f, 4.6f, 0xFFD8202E);
				b.b(-0.4f, -11.6f, 0f, 0.4f, -10.4f, 5.6f, 0xFFD8202E);
				b.flat(-4.8f, -9.25f, -4.8f, 4.8f, -8.9f, 4.8f, 0xFFD8DEE8);
			}
			case "star_tiara" -> {
				for (int i = 0; i < 9; i++) {
					float x = -4f + i;
					b.b(x - 0.3f, -8.5f, -4.75f, x + 0.3f, -8f, -4.55f, 0xFFE8E8F0);
				}
				b.gl(-0.9f, -11f, -4.85f, 0.9f, -9f, -4.65f, 0xFFFFF0A0).gl(-1.6f, -10.3f, -4.8f, 1.6f, -9.7f, -4.7f, 0xFFFFF0A0);
				b.gl(-0.4f, -11.6f, -4.8f, 0.4f, -8.4f, -4.7f, 0xFFFFFFFF);
				b.pair(2.4f, -9.8f, -4.75f, 3.4f, -8.5f, -4.6f, 0xFF8AE0FF, true);
			}
			case "bucket_hat" -> {
				int c1 = 0xFF6A8A5A, c2 = 0xFF4E6A42;
				b.b(-6.2f, -8.4f, -6.2f, 6.2f, -7.8f, 6.2f, c2);
				b.b(-4.6f, -11.4f, -4.6f, 4.6f, -8.4f, 4.6f, c1);
				b.b(-4.65f, -9.2f, -4.65f, 4.65f, -8.6f, 4.65f, 0xFF3A3A30);
			}
			case "wolf_ears" -> {
				int g = 0xFF8A8E96, in = 0xFFE8D8D0;
				b.grp("earL", -3f, -8f, 0).b(-4.4f, -11.4f, -1f, -1.6f, -8f, 1f, g).flat(-3.8f, -10.4f, -1.05f, -2.2f, -8.4f, -0.95f, in);
				b.grp("earR", 3f, -8f, 0).b(1.6f, -11.4f, -1f, 4.4f, -8f, 1f, g).flat(2.2f, -10.4f, -1.05f, 3.8f, -8.4f, -0.95f, in).main();
			}
			case "feather_cap" -> {
				b.b(-4.6f, -10.2f, -4.6f, 4.6f, -8f, 4.6f, 0xFF2A5A3A);
				b.b(-4.6f, -9f, -6.4f, 4.6f, -8.4f, -4.6f, 0xFF2A5A3A);
				b.b(-4.65f, -9f, -4.65f, 4.65f, -8.5f, 4.65f, 0xFFB01A2A);
				b.grp("feather", 4.6f, -9f, 1f);
				b.b(4.6f, -14f, 0.6f, 5.2f, -9f, 1.4f, 0xFFF4F2EE).b(4.7f, -16f, 0.8f, 5.1f, -14f, 1.2f, 0xFFD8202E);
				b.main();
			}
			case "viking_helm" -> {
				int st = 0xFF9AA0AA, br = 0xFF7A5A2A;
				b.b(-4.7f, -10.2f, -4.7f, 4.7f, -7f, 4.7f, st);
				b.b(-4.8f, -7.6f, -4.8f, 4.8f, -7f, 4.8f, br);
				b.b(-0.5f, -7.2f, -4.9f, 0.5f, -4.6f, -4.7f, st);
				b.pair(4.7f, -9.4f, -0.8f, 6.4f, -8.4f, 0.8f, 0xFFF0E8D8, false);
				b.pair(6f, -12.4f, -0.7f, 7f, -9.4f, 0.7f, 0xFFF0E8D8, false);
				b.pair(5.8f, -13.6f, -0.5f, 6.6f, -12.4f, 0.5f, 0xFFE0D8C8, false);
			}
			case "pumpkin_head" -> {
				b.b(-5f, -9.2f, -5f, 5f, 0.6f, 5f, 0xFFE8801A);
				for (float x : new float[]{-3f, 0f, 3f}) b.b(x - 0.3f, -9.25f, -5.05f, x + 0.3f, 0.6f, -4.95f, 0xFFC8640E);
				b.b(-0.8f, -10.8f, -0.8f, 0.8f, -9.2f, 0.8f, 0xFF4A6A1A);
				b.gl(-3.6f, -6.6f, -5.15f, -1.4f, -5f, -5f, 0xFFFFD84A).gl(1.4f, -6.6f, -5.15f, 3.6f, -5f, -5f, 0xFFFFD84A);
				b.gl(-3.2f, -3f, -5.15f, 3.2f, -1.8f, -5f, 0xFFFFD84A);
				b.flat(-2f, -3f, -5.2f, -1.2f, -2.4f, -5.15f, 0xFFE8801A).flat(1.2f, -2.4f, -5.2f, 2f, -1.8f, -5.15f, 0xFFE8801A);
			}
			case "samurai_helm" -> {
				int k = 0xFF2A2A34, r = 0xFFB8202E, g = 0xFFE8B84A;
				b.b(-4.7f, -8.8f, -4.7f, 4.7f, -5.6f, 4.7f, k).b(-3.6f, -10f, -3.6f, 3.6f, -8.6f, 3.6f, k).b(-0.9f, -10.7f, -0.9f, 0.9f, -9.8f, 0.9f, g);
				for (int i = -2; i <= 2; i++) b.b(i * 1.7f - 0.15f, -9f, -4.8f, i * 1.7f + 0.15f, -5.8f, 4.8f, 0xFF3C3C4A);
				b.b(-5.1f, -6f, -6.2f, 5.1f, -5.3f, -4.2f, r).b(-5.2f, -5.9f, -4.4f, 5.2f, -5.2f, 5.2f, g);
				for (int i = 0; i < 3; i++) b.pair(4.5f + i * 0.55f, -5.3f + i * 1.5f, -2.6f, 5.3f + i * 0.55f, -3.7f + i * 1.5f, 5.2f, i % 2 == 0 ? r : k, false).b(-5f - i * 0.3f, -5.3f + i * 1.5f, 4.6f + i * 0.5f, 5f + i * 0.3f, -3.7f + i * 1.5f, 5.4f + i * 0.5f, i % 2 == 0 ? r : k);
				for (int i = 0; i < 6; i++) b.pair(0.9f + i * 0.75f, -8f - i * 0.95f, -5.4f, 1.9f + i * 0.7f, -6.7f - i * 0.95f, -4.8f, g, false);
				b.b(-1.2f, -8f, -5.6f, 1.2f, -5.8f, -4.7f, g).b(-0.6f, -7.4f, -5.8f, 0.6f, -6.4f, -5.5f, r);
			}
			case "astronaut" -> {
				int w = 0xFFF2F4F8, d = 0xFF9AA2B0, o = 0xFFFF7A2A;
				b.b(-5f, -9.4f, -3.4f, 5f, 0.4f, 5.2f, w).b(-5.1f, -9.4f, -5f, 5.1f, -7.6f, -3f, w).b(-5.1f, -1.4f, -5f, 5.1f, 0.4f, -3f, w).pair(3.9f, -8f, -5f, 5.1f, -1f, -3f, w, false);
				b.b(-4f, -8f, -5.3f, 4f, -7.3f, -4.6f, d).b(-4f, -1.6f, -5.3f, 4f, -0.9f, -4.6f, d).pair(3.6f, -8f, -5.3f, 4.2f, -0.9f, -4.6f, d, false);
				b.pair(4.8f, -6f, -1.4f, 6f, -3f, 1.6f, o, false).b(-3f, -9.7f, -1f, 3f, -9.2f, 3f, o);
				b.b(4.9f, -11.6f, 0.2f, 5.3f, -5.8f, 0.6f, d).gl(4.7f, -12.4f, 0f, 5.5f, -11.6f, 0.8f, 0xFFFF3B3B);
				b.b(-5.2f, 0.2f, -5.2f, 5.2f, 1.1f, 5.4f, d);
			}
			case "unicorn_horn" -> {
				int[] rb = {0xFFFF8AC0, 0xFFFFC27A, 0xFFFFF08A, 0xFF9AF0A8, 0xFF8AD0FF, 0xFFC8A0FF};
				for (int i = 0; i < 9; i++) {
					float r = 1.25f - i * 0.125f, y = -8.4f - i * 0.95f;
					b.gl(-r, y - 1f, -3f - r, r, y, -3f + r, i % 2 == 0 ? 0xFFFFE9B0 : 0xFFFFD070);
				}
				ears(b, 0xFFF8F4FA, 0xFFFFC0DC, 0xFFF8F4FA);
				for (int i = 0; i < 6; i++) b.b(-1.1f + (i % 2) * 0.5f, -9.6f + i * 1.5f - (i < 2 ? 0.4f : 0), 0.4f + Math.min(4f, i * 1.7f), 0.6f + (i % 2) * 0.5f, -7f + i * 1.5f, 2.6f + Math.min(3.6f, i * 1.5f), rb[i]);
			}
			case "duck_hat" -> {
				int y = 0xFFFFDC4A, o = 0xFFFF9A2A;
				b.b(-4.7f, -9.4f, -4.7f, 4.7f, -5f, 4.7f, y).b(-3.4f, -10.6f, -3.4f, 3.4f, -9f, 3.4f, y).b(-1f, -11.8f, -0.8f, 0.6f, -10.3f, 0.8f, y).b(0.2f, -12.4f, -0.6f, 1.4f, -11.2f, 0.6f, y);
				b.b(-2.2f, -7f, -7.2f, 2.2f, -6.2f, -4.4f, o).b(-1.9f, -6.3f, -6.6f, 1.9f, -5.6f, -4.4f, 0xFFE8821A);
				eyes(b.l, "main", "shiny", 2.4f, -8.8f, -4.72f, 1.4f, BLACK);
				b.pair(2.9f, -6.9f, -4.85f, 4f, -6.2f, -4.6f, 0xFFFFA8A0, false);
			}
			case "cake" -> {
				disc(b, 4.4f, -10.6f, -8.1f, 0xFFE8B878);
				disc(b, 4.5f, -9.7f, -9.1f, 0xFFFF9AC0);
				disc(b, 4.6f, -11.6f, -10.5f, 0xFFFFF4F8);
				for (int i = 0; i < 10; i++) {
					double a = i * Math.PI / 5;
					float x = (float) Math.cos(a) * 4.1f, z = (float) Math.sin(a) * 4.1f;
					b.b(x - 0.7f, -11f, z - 0.7f, x + 0.7f, -9.6f - (i % 3) * 0.4f, z + 0.7f, 0xFFFFF4F8);
					if (i % 2 == 0) b.b(x * 0.82f - 0.6f, -12.4f, z * 0.82f - 0.6f, x * 0.82f + 0.6f, -11.3f, z * 0.82f + 0.6f, 0xFFE8283A);
				}
				int[] cc = {0xFF5AC8FF, 0xFFFF6AB0, 0xFFFFD84A};
				for (int i = 0; i < 3; i++) {
					double a = i * Math.PI * 2 / 3 + 0.5;
					float x = (float) Math.cos(a) * 1.5f, z = (float) Math.sin(a) * 1.5f;
					b.b(x - 0.35f, -14.4f, z - 0.35f, x + 0.35f, -11.4f, z + 0.35f, cc[i]);
				}
				b.grp("flame", 0, -14.4f, 0);
				for (int i = 0; i < 3; i++) {
					double a = i * Math.PI * 2 / 3 + 0.5;
					float x = (float) Math.cos(a) * 1.5f, z = (float) Math.sin(a) * 1.5f;
					b.gl(x - 0.35f, -15.6f, z - 0.35f, x + 0.35f, -14.4f, z + 0.35f, 0xFFFFC24A).gl(x - 0.18f, -16.2f, z - 0.18f, x + 0.18f, -15.5f, z + 0.18f, 0xFFFFF0A0);
				}
				b.main();
			}
			case "burger" -> {
				int bun = 0xFFE09A48;
				disc(b, 4.9f, -9.6f, -8.1f, bun);
				disc(b, 5.1f, -10.9f, -9.6f, 0xFF6A3A20);
				b.b(-4.9f, -11.3f, -4.9f, 4.9f, -10.8f, 4.9f, 0xFFFFC22A).b(-5.2f, -11.1f, -1.4f, 5.2f, -10f, 1.4f, 0xFFFFC22A).b(-1.4f, -11.1f, -5.2f, 1.4f, -9.9f, 5.2f, 0xFFFFC22A);
				disc(b, 4.8f, -12f, -11.2f, 0xFFE0382A);
				disc(b, 5.3f, -12.5f, -11.9f, 0xFF7ACB3A);
				disc(b, 5f, -14.2f, -12.4f, bun);
				disc(b, 4.2f, -15.3f, -13.9f, bun);
				disc(b, 2.6f, -15.9f, -15f, bun);
				for (int i = 0; i < 12; i++) {
					double a = i * 2.4;
					float r = 0.9f + (i % 4) * 0.95f, x = (float) Math.cos(a) * r, z = (float) Math.sin(a) * r, y = r < 2.2f ? -16.05f : -15.45f;
					b.b(x - 0.3f, y, z - 0.18f, x + 0.3f, y + 0.4f, z + 0.18f, 0xFFFFF0D0);
				}
			}
			case "cactus_hat" -> {
				int g = 0xFF4A9A3A, l = 0xFF6AC04E;
				disc(b, 3f, -9.6f, -8.1f, 0xFFC8683A);
				disc(b, 3.4f, -10.3f, -9.4f, 0xFFD87A48);
				b.b(-1.7f, -16.6f, -1.7f, 1.7f, -10f, 1.7f, g);
				for (int i = -1; i <= 1; i++) b.b(i * 1.05f - 0.2f, -16.4f, -1.85f, i * 1.05f + 0.2f, -10.4f, 1.85f, l);
				b.b(1.4f, -13.4f, -0.8f, 4f, -11.9f, 0.8f, g).b(2.7f, -15.6f, -0.8f, 4.2f, -12.2f, 0.8f, g).b(-3.6f, -12.6f, -0.8f, -1.4f, -11.2f, 0.8f, g).b(-3.8f, -14.4f, -0.8f, -2.4f, -11.5f, 0.8f, g);
				b.b(-0.9f, -17.6f, -0.9f, 0.9f, -16.4f, 0.9f, 0xFFFF7AB8).b(-1.6f, -17.2f, -0.45f, 1.6f, -16.5f, 0.45f, 0xFFFF9ACC).b(-0.45f, -17.2f, -1.6f, 0.45f, -16.5f, 1.6f, 0xFFFF9ACC).b(-0.4f, -17.9f, -0.4f, 0.4f, -17.3f, 0.4f, 0xFFFFE07A);
				eyes(b.l, "main", "cute", 0.9f, -14f, -1.9f, 0.9f, BLACK);
			}
			case "alien_antenna" -> {
				b.b(-4.5f, -8.7f, -0.7f, 4.5f, -8f, 0.7f, 0xFF3A3A48).pair(4f, -8.6f, -0.7f, 4.7f, -4.5f, 0.7f, 0xFF3A3A48, false);
				b.grp("springL", -2.4f, -8.6f, 0);
				for (int i = 0; i < 6; i++) b.b(-2.7f - i * 0.22f, -9.6f - i * 0.95f, -0.3f, -2.1f - i * 0.22f, -8.5f - i * 0.95f, 0.3f, 0xFF7ADB4A);
				b.gl(-4.9f, -16f, -1.1f, -2.7f, -13.8f, 1.1f, 0xFFB4FF5A);
				b.grp("springR", 2.4f, -8.6f, 0);
				for (int i = 0; i < 6; i++) b.b(2.1f + i * 0.22f, -9.6f - i * 0.95f, -0.3f, 2.7f + i * 0.22f, -8.5f - i * 0.95f, 0.3f, 0xFF7ADB4A);
				b.gl(2.7f, -16f, -1.1f, 4.9f, -13.8f, 1.1f, 0xFFB4FF5A).main();
			}
			case "sushi" -> {
				b.b(-3.4f, -10.8f, -4.4f, 3.4f, -8.1f, 4.4f, 0xFFFAF8F0);
				for (int i = 0; i < 16; i++) {
					double a = i * 2.4;
					float x = (float) Math.cos(a) * 3.1f, z = (float) Math.sin(a) * 4.1f, y = -10.2f + (i % 4) * 0.55f;
					b.b(x - 0.5f, y, z - 0.5f, x + 0.5f, y + 0.7f, z + 0.5f, 0xFFFFFFFF);
				}
				b.b(-3.7f, -12.3f, -5f, 3.7f, -10.5f, 5f, 0xFFFF7A42);
				for (int i = 0; i < 5; i++) b.b(-3.75f, -12.42f, -4.1f + i * 1.9f, 3.75f, -11f, -3.7f + i * 1.9f, 0xFFFFC8A8);
				b.b(-3.9f, -12.55f, -1f, 3.9f, -8.05f, 1f, 0xFF1E2E26);
				eyes(b.l, "main", "happy", 1.2f, -10.1f, -4.5f, 1f, BLACK);
			}
			case "axolotl_hat" -> {
				int p = 0xFFFFB0D0, d = 0xFFFF6A9A;
				b.b(-4.8f, -9.6f, -4.8f, 4.8f, -5f, 4.8f, p).b(-3.6f, -10.4f, -3.8f, 3.6f, -9.2f, 3.8f, p);
				b.grp("earL", -4.6f, -7.6f, 0);
				for (int i = 0; i < 3; i++) b.b(-7.6f - (i == 1 ? 0.7f : 0), -9.9f + i * 1.7f, -0.4f, -4.4f, -9f + i * 1.7f, 0.4f, d);
				b.grp("earR", 4.6f, -7.6f, 0);
				for (int i = 0; i < 3; i++) b.b(4.4f, -9.9f + i * 1.7f, -0.4f, 7.6f + (i == 1 ? 0.7f : 0), -9f + i * 1.7f, 0.4f, d);
				b.main();
				eyes(b.l, "main", "cute", 2.8f, -8.4f, -4.85f, 1.2f, BLACK);
				b.b(-1f, -6.6f, -4.95f, 1f, -6.3f, -4.7f, 0xFFB04A70).pair(2.4f, -6.9f, -4.95f, 3.6f, -6.2f, -4.7f, 0xFFFF8AB0, false);
			}
			case "ruby_crown" -> {
				int g = 0xFFF0BE4A, h = 0xFFFFE28A, r = 0xFFE8203A;
				b.b(-4.8f, -9f, -4.8f, 4.8f, -7.2f, 4.8f, g).b(-4.95f, -7.6f, -4.95f, 4.95f, -7f, 4.95f, h).b(-4.95f, -9.3f, -4.95f, 4.95f, -8.8f, 4.95f, h).b(-4.2f, -10.4f, -4.2f, 4.2f, -8.6f, 4.2f, 0xFF8A1024);
				for (int i = 0; i < 8; i++) {
					double a = i * Math.PI / 4;
					float k = i % 2 == 0 ? 4.5f : 5.9f, x = (float) Math.cos(a) * k, z = (float) Math.sin(a) * k, hh = i % 2 == 0 ? 3.4f : 2.4f;
					b.b(x - 0.65f, -9f - hh, z - 0.65f, x + 0.65f, -8.8f, z + 0.65f, g).b(x - 0.9f, -9.6f - hh, z - 0.9f, x + 0.9f, -8.6f - hh, z + 0.9f, h);
					if (i % 2 == 0) b.gl(x - 0.55f, -10.6f - hh, z - 0.55f, x + 0.55f, -9.5f - hh, z + 0.55f, r);
				}
				b.gl(-0.9f, -9f, -5.3f, 0.9f, -7.3f, -4.8f, r).pair(2.6f, -8.8f, -5.2f, 3.8f, -7.5f, -4.8f, 0xFF3A8AFF, true);
			}
			case "dragon_horns" -> {
				int d = 0xFF3A2A4A, l = 0xFFB89AE8;
				for (int i = 0; i < 9; i++) {
					float f = i / 8f, r = 1.15f - 0.85f * f, x = 3f + 2.6f * (float) Math.sin(f * 2.2f), y = -8f - 6.6f * f, z = -0.5f + 5.4f * f * f;
					b.pair(x - r, y - 1.1f, z - r, x + r, y + 0.2f, z + r, Util.mixColor(d, l, f), false);
				}
				for (int i = 0; i < 4; i++) b.b(-0.5f, -9.6f + i * 0.5f, -2.6f + i * 2f, 0.5f, -7.9f, -1.2f + i * 2f, 0xFF8A5AD0);
			}
			case "sombrero" -> {
				int s = 0xFFE8C070, r = 0xFFD8303A, g = 0xFF2A9A5A;
				disc(b, 9f, -8.8f, -8f, s);
				disc(b, 9.2f, -9.5f, -8.7f, r);
				disc(b, 8.3f, -9.55f, -8.65f, s);
				disc(b, 4.4f, -11.4f, -8.8f, s);
				disc(b, 4.5f, -10.6f, -9.7f, g);
				disc(b, 3.4f, -13.6f, -11.3f, s);
				disc(b, 2.2f, -15f, -13.4f, s);
				for (int i = 0; i < 12; i++) {
					double a = i * Math.PI / 6;
					float x = (float) Math.cos(a) * 8.7f, z = (float) Math.sin(a) * 8.7f;
					b.b(x - 0.45f, -8.4f, z - 0.45f, x + 0.45f, -7.2f, z + 0.45f, i % 2 == 0 ? 0xFFFFD84A : r);
				}
			}
			case "donut" -> {
				b.spin = 30;
				b.lift = 1.5f;
				b.bob = 0.6f;
				for (int i = 0; i < 20; i++) {
					double a = i * Math.PI / 10;
					float x = (float) Math.cos(a) * 3.6f, z = (float) Math.sin(a) * 3.6f;
					b.b(x - 1.5f, -12.4f, z - 1.5f, x + 1.5f, -9.6f, z + 1.5f, 0xFFE0A860).b(x - 1.35f, -13f, z - 1.35f, x + 1.35f, -11.2f - (i % 3) * 0.2f, z + 1.35f, 0xFFFF7AB8);
				}
				int[] sp = {0xFFFFF08A, 0xFF7AE0FF, 0xFFFFFFFF, 0xFF9AF08A, 0xFFC890FF};
				for (int i = 0; i < 22; i++) {
					double a = i * 2.4;
					float r = 2.9f + (i % 3) * 0.75f, x = (float) Math.cos(a) * r, z = (float) Math.sin(a) * r;
					b.b(x - (i % 2 == 0 ? 0.45f : 0.16f), -13.2f, z - (i % 2 == 0 ? 0.16f : 0.45f), x + (i % 2 == 0 ? 0.45f : 0.16f), -12.9f, z + (i % 2 == 0 ? 0.16f : 0.45f), sp[i % 5]);
				}
			}
			default -> {
				return ModelsNew.head(id);
			}
		}
		return b.done();
	}

	// ------------------------------------------------------------ Accessoires (Rumpf, Pixel; Rücken = +z, vorne = -z, y 0 = Schultern, 12 = Hüfte)
	/** anchor: back, diag (schräg auf dem Rücken), chest, belt, float. */
	public record Acc(Model model, String anchor) {}

	public static Acc acc(String id) {
		B b = new B();
		String anchor = "back";
		switch (id) {
			case "skateboard" -> {
				anchor = "diag";
				b.b(-2f, -7f, 2.6f, 2f, 9f, 3.3f, 0xFF2A2A34).b(-1.9f, -6.9f, 3.25f, 1.9f, 8.9f, 3.5f, 0xFFFF5A3A);
				b.b(-1.9f, -8.4f, 2.9f, 1.9f, -6.6f, 3.6f, 0xFFFF5A3A).b(-1.9f, 8.6f, 2.9f, 1.9f, 10.4f, 3.6f, 0xFFFF5A3A);
				b.b(-1.95f, -1f, 3.4f, 1.95f, 0f, 3.6f, 0xFFFFD84A).b(-1.95f, 1f, 3.4f, 1.95f, 2f, 3.6f, 0xFF3AC8FF);
				for (float y : new float[]{-4.6f, 6f}) b.b(-2f, y, 3.5f, 2f, y + 0.6f, 4.3f, 0xFFB8BEC8).pair(1.4f, y - 0.6f, 3.9f, 2.6f, y + 1.2f, 5.5f, 0xFFF4F2EE, false);
			}
			case "trident" -> {
				anchor = "diag";
				int t = 0xFF3AB8A8, l = 0xFF8AF0E0, g = 0xFFE8C05A;
				b.b(-0.5f, -7f, 2.8f, 0.5f, 14f, 3.8f, t);
				for (int i = 0; i < 5; i++) b.b(-0.65f, 1f + i * 0.9f, 2.65f, 0.65f, 1.4f + i * 0.9f, 3.95f, g);
				b.b(-3f, -8f, 2.7f, 3f, -6.8f, 3.9f, g).b(-0.6f, -14.4f, 2.7f, 0.6f, -7.6f, 3.9f, l).pair(2.2f, -13f, 2.7f, 3.2f, -7.4f, 3.9f, l, false);
				b.gl(-0.35f, -15.6f, 2.95f, 0.35f, -14.2f, 3.65f, 0xFFD8FFF8).l.addAll(java.util.List.of(new Box("main", 2.4f, -14.2f, 2.95f, 3f, -12.8f, 3.65f, 0xFFD8FFF8, 1), new Box("main", -3f, -14.2f, 2.95f, -2.4f, -12.8f, 3.65f, 0xFFD8FFF8, 1)));
				b.gl(-0.8f, -7.9f, 2.5f, 0.8f, -6.7f, 4.1f, 0xFF3AE0FF);
			}
			case "teddy" -> {
				int c = 0xFFB07A48, l = 0xFFE8C89A;
				b.b(-2.4f, 3.4f, 2.2f, 2.4f, 8.4f, 6f, c).b(-1.6f, 4.2f, 5.5f, 1.6f, 7.8f, 6.4f, l);
				b.b(-2.8f, -1.4f, 2.1f, 2.8f, 3.6f, 6.3f, c).pair(1.5f, -2.8f, 3.4f, 3.4f, -0.8f, 4.8f, c, false).pair(1.9f, -2.4f, 4.6f, 3f, -1.2f, 5f, l, false);
				b.b(-1.2f, 0.9f, 6f, 1.2f, 2.9f, 7.2f, l).b(-0.5f, 0.9f, 7f, 0.5f, 1.6f, 7.4f, BLACK).pair(1f, -0.2f, 6.1f, 1.8f, 0.7f, 6.6f, BLACK, false);
				b.pair(2.1f, 3.8f, 3f, 3.8f, 7f, 5f, c, false).pair(0.6f, 7.6f, 3.6f, 2.6f, 9.4f, 7f, c, false).b(-1.4f, 3.1f, 5.8f, 1.4f, 4f, 6.6f, 0xFFE8283A);
			}
			case "surfboard" -> {
				anchor = "diag";
				for (int i = 0; i < 13; i++) {
					float f = (i - 6) / 6.6f, w = 2.7f * (float) Math.sqrt(1 - f * f), y = -8.6f + i * 1.7f;
					b.b(-w, y, 2.5f, w, y + 1.75f, 3.5f, i >= 4 && i <= 6 ? 0xFFFF7A5A : i == 7 || i == 3 ? 0xFFFFE08A : 0xFF3AC8E0);
				}
				b.b(-0.18f, -9f, 3.4f, 0.18f, 13.4f, 3.65f, 0xFFF4F2EE).b(-0.25f, 9.6f, 3.4f, 0.25f, 12f, 5f, 0xFF2A3A5A);
			}
			case "boombox" -> {
				int k = 0xFF34343E;
				b.b(-4.6f, 2.4f, 2.2f, 4.6f, 8.4f, 5f, k).b(-4f, 1f, 3.1f, 4f, 1.7f, 4f, 0xFFB8BEC8).pair(3.4f, 1f, 3.1f, 4f, 2.8f, 4f, 0xFFB8BEC8, false);
				b.pair(1.3f, 4.2f, 4.8f, 4.3f, 7.8f, 5.4f, 0xFF1A1A20, false).pair(1.8f, 4.8f, 5.2f, 3.8f, 7.2f, 5.8f, 0xFFFF4A8A, true).b(-1f, 4.6f, 4.9f, 1f, 6.2f, 5.3f, 0xFF8AE0FF);
				for (int i = 0; i < 6; i++) b.gl(-3f + i * 1.05f, 2.9f, 4.9f, -2.3f + i * 1.05f, 3.6f, 5.3f, 0xFF000000 | java.awt.Color.HSBtoRGB(i / 6f, 0.7f, 1f));
			}
			case "rose_bouquet" -> {
				anchor = "diag";
				b.b(-1.6f, 1f, 2.4f, 1.6f, 7f, 5f, 0xFFF4EDE0).b(-2.4f, -1.4f, 2.1f, 2.4f, 1.4f, 5.4f, 0xFFF8F2E8).b(-1.8f, 4f, 2.3f, 1.8f, 5f, 5.1f, 0xFFE8283A).b(-0.8f, 6.6f, 3f, 0.8f, 10f, 4.4f, 0xFF3A8A3A);
				float[][] r = {{0, -4f, 3.7f}, {-2f, -2.8f, 3f}, {2f, -2.8f, 3f}, {-1.4f, -2.6f, 5f}, {1.4f, -2.6f, 5f}, {0, -2.6f, 2.2f}};
				for (int i = 0; i < r.length; i++) {
					float x = r[i][0], y = r[i][1], z = r[i][2];
					b.b(x - 1.15f, y - 1.1f, z - 1.15f, x + 1.15f, y + 0.8f, z + 1.15f, 0xFFD01A30).b(x - 0.7f, y - 1.6f, z - 0.7f, x + 0.7f, y - 0.4f, z + 0.7f, 0xFFF04058).b(x - 0.32f, y - 1.9f, z - 0.32f, x + 0.32f, y - 1.2f, z + 0.32f, 0xFFA0102A);
					b.b(x - 1.5f, y + 0.5f, z - 0.4f, x + 1.5f, y + 1f, z + 0.4f, 0xFF3A9A42);
				}
			}
			case "war_banner" -> {
				int p = 0xFF6A4220, r = 0xFFB01E30, g = 0xFFE8B84A;
				b.b(-0.5f, -20f, 2.8f, 0.5f, 10f, 3.8f, p).b(-4.4f, -18.4f, 2.7f, 4.4f, -17.6f, 3.5f, p).gl(-0.8f, -21.6f, 2.5f, 0.8f, -20f, 4.1f, g);
				b.grp("swing", 0, -17.8f, 3.6f).b(-4f, -17.8f, 3.6f, 4f, -7.4f, 4f, r).b(-4f, -8f, 3.55f, -1.4f, -5.4f, 4.05f, r).b(1.4f, -8f, 3.55f, 4f, -5.4f, 4.05f, r).b(-4.1f, -17.6f, 3.55f, -3.4f, -6f, 4.1f, g).b(3.4f, -17.6f, 3.55f, 4.1f, -6f, 4.1f, g);
				b.b(-1.6f, -14.6f, 3.9f, 1.6f, -13f, 4.3f, g).b(-0.6f, -15.6f, 3.9f, 0.6f, -9.4f, 4.3f, g).b(-1.1f, -10.4f, 3.9f, 1.1f, -9.6f, 4.3f, g).main();
			}
			case "star_wand" -> {
				anchor = "diag";
				b.b(-0.45f, -4f, 2.8f, 0.45f, 11f, 3.7f, 0xFFFFC0E0).b(-0.6f, 9.6f, 2.65f, 0.6f, 11.6f, 3.85f, 0xFFFFE08A).b(-0.6f, -4.4f, 2.65f, 0.6f, -3.4f, 3.85f, 0xFFFFE08A);
				for (int i = 0; i < 5; i++)
					for (int k = 0; k < 6; k++) {
						double a = -Math.PI / 2 + i * Math.PI * 2 / 5;
						float d = 0.7f + k * 0.55f, w = 1.05f - k * 0.16f, x = (float) Math.cos(a) * d, y = -7.6f + (float) Math.sin(a) * d;
						b.gl(x - w, y - w, 3.25f - 0.75f + k * 0.08f, x + w, y + w, 3.25f + 0.75f - k * 0.08f, k < 2 ? 0xFFFFF2A8 : 0xFFFFD84A);
					}
				b.b(-2.2f, -3.6f, 3f, -0.4f, -2.4f, 3.5f, 0xFFFF7AB8).b(0.4f, -3.6f, 3f, 2.2f, -2.4f, 3.5f, 0xFFFF7AB8);
			}
			case "backpack" -> {
				int c1 = 0xFF8A5A2A, c2 = 0xFF6A4220;
				b.b(-3.4f, 1f, 2f, 3.4f, 9.6f, 5f, c1);
				b.b(-3.6f, 0.6f, 1.9f, 3.6f, 4f, 5.3f, c2);
				b.b(-2.4f, 5.6f, 5f, 2.4f, 8.6f, 6f, c2);
				b.b(-0.5f, 3.6f, 5.3f, 0.5f, 4.6f, 5.5f, 0xFFE0B04A);
				b.pair(2f, -0.3f, -2.25f, 3.2f, 0.4f, 2.1f, c2, false);
				b.pair(2f, 0f, -2.3f, 3.2f, 7f, -2.05f, c2, false);
			}
			case "guitar" -> {
				anchor = "diag";
				int body = 0xFFC8782A, dk = 0xFF3A2010;
				b.b(-3f, 3f, 2.3f, 3f, 8.5f, 3.9f, body).b(-2.3f, -0.6f, 2.3f, 2.3f, 3f, 3.9f, body);
				b.flat(-1.1f, 1.6f, 3.9f, 1.1f, 3.6f, 4f, dk);
				b.b(-0.6f, -11f, 2.9f, 0.6f, -0.6f, 3.6f, 0xFF5A3418);
				b.b(-1f, -13.6f, 2.7f, 1f, -11f, 3.7f, dk);
				for (float x : new float[]{-0.35f, 0f, 0.35f}) b.flat(x - 0.06f, -11f, 3.62f, x + 0.06f, 7f, 3.68f, 0xFFE0E0E8);
				b.b(-1.4f, 6f, 3.9f, 1.4f, 6.6f, 4.1f, dk);
			}
			case "round_shield" -> {
				int wd = 0xFF8A5A2A, mt = 0xFFA8AEB8;
				shieldRing(b, 5.5f, 2.3f, 3.0f, mt);
				shieldRing(b, 5f, 2.25f, 3.3f, wd);
				for (int i = -2; i <= 2; i++) b.flat(i * 1.8f - 0.08f, 5f - (float) Math.sqrt(24 - i * i * 3.24f), 3.2f, i * 1.8f + 0.08f, 5f + (float) Math.sqrt(24 - i * i * 3.24f), 3.36f, 0xFF5E3A18);
				b.b(-4.9f, 4.6f, 3.2f, 4.9f, 5.4f, 3.6f, mt).b(-0.4f, 0.1f, 3.2f, 0.4f, 9.9f, 3.6f, mt);
				shieldRing(b, 1.8f, 3.3f, 4.1f, 0xFFD0D4DC);
				shieldRing(b, 1.1f, 3.9f, 4.7f, 0xFFE8ECF2);
			}
			case "quiver" -> {
				anchor = "diag";
				b.b(-1.5f, -1f, 2.3f, 1.5f, 9f, 5.1f, 0xFF7A4A24);
				b.b(-1.6f, -1.4f, 2.2f, 1.6f, -0.6f, 5.2f, 0xFF5A3418).b(-1.6f, 7f, 2.2f, 1.6f, 7.6f, 5.2f, 0xFF5A3418);
				int[] fc = {0xFFE0202E, 0xFFF4F2EE, 0xFF2A6AD8};
				for (int i = 0; i < 3; i++) {
					float x = -0.8f + i * 0.8f, z = 3.2f + (i % 2) * 0.8f;
					b.b(x - 0.15f, -5f, z - 0.15f, x + 0.15f, -1f, z + 0.15f, 0xFFD8B27A);
					b.b(x - 0.45f, -5.6f, z - 0.1f, x + 0.45f, -3.8f, z + 0.1f, fc[i]);
				}
			}
			case "jetpack" -> {
				int s = 0xFFB8BEC8;
				b.pair(0.4f, 0.5f, 2.2f, 3.6f, 9f, 5.2f, s, false);
				b.pair(0.6f, -0.4f, 2.4f, 3.4f, 0.5f, 5f, 0xFFE0202E, false);
				b.pair(1f, 9f, 2.8f, 3f, 10.2f, 4.6f, 0xFF5A5A62, false);
				b.grp("flame", 0, 10.2f, 3.7f);
				b.pair(1.3f, 10.2f, 3.1f, 2.7f, 13f, 4.3f, 0xFFFF8A1A, true);
				b.pair(1.6f, 10.2f, 3.4f, 2.4f, 11.6f, 4f, 0xFFFFE07A, true);
				b.main();
			}
			case "scarf" -> {
				anchor = "chest";
				int r = 0xFFD8202E, w = 0xFFF4F2EE;
				b.b(-4.6f, -0.8f, -2.6f, 4.6f, 1.4f, 2.6f, r);
				b.b(-4.65f, 0.2f, -2.65f, 4.65f, 0.6f, 2.65f, w);
				b.grp("swing", 1.8f, 1.4f, -2.6f).b(0.8f, 1.4f, -3f, 2.8f, 7.4f, -2.4f, r).b(0.75f, 6.2f, -3.05f, 2.85f, 6.6f, -2.35f, w).main();
			}
			case "amulet" -> {
				anchor = "chest";
				for (int i = 0; i < 7; i++) {
					float x = -3f + i, y = Math.abs(i - 3) == 3 ? 0f : 0.6f + (3 - Math.abs(i - 3)) * 0.7f;
					b.b(x - 0.2f, y, -2.35f, x + 0.2f, y + 0.4f, -2.15f, 0xFFE0B04A);
				}
				b.b(-1f, 3.2f, -2.5f, 1f, 5.4f, -2.2f, 0xFFE0B04A);
				b.gl(-0.6f, 3.6f, -2.65f, 0.6f, 5f, -2.45f, 0xFF3AE0FF);
			}
			case "lantern" -> {
				anchor = "belt";
				b.grp("swing", -4.6f, 10.5f, 0);
				b.b(-4.75f, 10.5f, -0.15f, -4.45f, 12.2f, 0.15f, 0xFF3A3A40);
				b.b(-5.8f, 12.2f, -1.1f, -3.4f, 12.8f, 1.1f, 0xFF2A2A30);
				b.gl(-5.4f, 12.8f, -0.8f, -3.8f, 15f, 0.8f, 0xFFFFC84A);
				b.b(-5.8f, 15f, -1.1f, -3.4f, 15.6f, 1.1f, 0xFF2A2A30);
				b.main();
			}
			case "balloon" -> {
				anchor = "belt";
				b.b(-4.7f, -8f, -0.05f, -4.6f, 11f, 0.05f, 0xFFF0F0F0);
				b.grp("bobf", -4.6f, -11f, 0);
				b.b(-7f, -15f, -2.2f, -2.2f, -9f, 2.2f, 0xFFE8203A);
				b.b(-6.2f, -16f, -1.6f, -3f, -15f, 1.6f, 0xFFE8203A).b(-5.4f, -9f, -1f, -3.8f, -8f, 1f, 0xFFC0182E);
				b.gl(-6.4f, -14.2f, -2.3f, -5.4f, -13f, -2.2f, 0xFFFFFFFF);
				b.main();
			}
			case "magic_orb" -> {
				anchor = "float";
				b.grp("orbit", 0, 4f, 0);
				b.gl(8f, 1f, -1.2f, 10.4f, 3.4f, 1.2f, 0xFFB07AFF);
				b.gl(8.6f, 1.6f, -0.6f, 9.8f, 2.8f, 0.6f, 0xFFFFFFFF);
				b.gl(6.6f, 2f, -0.4f, 7.4f, 2.8f, 0.4f, 0xFF8A4AE0);
				b.main();
			}
			case "spellbook" -> {
				anchor = "float";
				b.grp("bobf", 8f, -2f, 0);
				b.b(6f, -4f, -2.2f, 10f, -3.4f, 2.2f, 0xFF5A2A8A);
				b.b(6.2f, -3.4f, -2f, 9.8f, -2.6f, 2f, 0xFFF4ECD8);
				b.b(6f, -2.6f, -2.2f, 10f, -2f, 2.2f, 0xFF5A2A8A);
				b.gl(7.4f, -4.15f, -0.8f, 8.6f, -4f, 0.8f, 0xFFFFD04A);
				b.main();
			}
			case "bow_tie" -> {
				anchor = "chest";
				b.b(-0.6f, 0.4f, -2.5f, 0.6f, 1.6f, -2.1f, 0xFFB01A2A);
				b.pair(0.6f, 0f, -2.45f, 2.2f, 2f, -2.15f, 0xFFD8202E, false);
			}
			case "tie" -> {
				anchor = "chest";
				b.b(-0.7f, 0.2f, -2.45f, 0.7f, 1.4f, -2.1f, 0xFF1A2A6A);
				b.b(-0.9f, 1.4f, -2.35f, 0.9f, 7.6f, -2.1f, 0xFF2A42A0);
				b.b(-0.5f, 7.6f, -2.35f, 0.5f, 8.4f, -2.1f, 0xFF2A42A0);
				for (int i = 0; i < 3; i++) b.flat(-0.9f, 2.4f + i * 2f, -2.4f, 0.9f, 2.9f + i * 2f, -2.35f, 0xFFE0B04A);
			}
			case "pickaxe" -> {
				anchor = "diag";
				b.b(-0.5f, -6f, 2.4f, 0.5f, 10f, 3.4f, 0xFF7A5030);
				b.b(-5f, -8f, 2.3f, 5f, -6f, 3.5f, 0xFF3AE0D8);
				b.b(-5.6f, -7.6f, 2.4f, -5f, -5.6f, 3.4f, 0xFF2AB8B0).b(5f, -7.6f, 2.4f, 5.6f, -5.6f, 3.4f, 0xFF2AB8B0);
				b.flat(-4f, -7.8f, 3.5f, 4f, -7.4f, 3.55f, 0xFFB8FFF8);
			}
			case "satchel" -> {
				anchor = "belt";
				b.b(3.9f, 8f, -2.2f, 5.6f, 11.6f, 2.2f, 0xFF8A5A2A);
				b.b(3.8f, 7.6f, -2.3f, 5.7f, 9.4f, 2.3f, 0xFF6A4220);
				b.b(5.6f, 8.6f, -0.5f, 5.8f, 9.4f, 0.5f, 0xFFE0B04A);
			}
			case "umbrella" -> {
				anchor = "diag";
				b.b(-0.3f, -12f, 2.8f, 0.3f, 8f, 3.4f, 0xFF3A2A20);
				b.b(-0.8f, 8f, 2.6f, 1.6f, 8.8f, 3.6f, 0xFF3A2A20);
				for (int i = 0; i < 6; i++) b.b(-0.9f - i * 0.1f, -12f + i, 2.2f - i * 0.25f, 0.9f + i * 0.1f, -11f + i, 4f + i * 0.25f, i % 2 == 0 ? 0xFF2A6AD8 : 0xFF1A4AA8);
			}
			case "violin" -> {
				anchor = "diag";
				int wd = 0xFFA8501A, dk = 0xFF3A1A0A;
				b.b(-2.2f, 3f, 2.3f, 2.2f, 7.6f, 3.7f, wd).b(-1.6f, 0f, 2.3f, 1.6f, 3f, 3.7f, wd).b(-1.2f, 2.6f, 2.3f, 1.2f, 3.6f, 3.7f, wd);
				b.b(-0.4f, -6f, 2.8f, 0.4f, 0f, 3.5f, dk).b(-0.7f, -7.6f, 2.6f, 0.7f, -6f, 3.6f, dk);
				b.flat(-0.6f, 4.6f, 3.7f, -0.3f, 6f, 3.75f, dk).flat(0.3f, 4.6f, 3.7f, 0.6f, 6f, 3.75f, dk);
				b.b(-3.4f, -4f, 3.9f, -3.2f, 9f, 4.1f, 0xFF6A4A2A);
			}
			case "longbow" -> {
				anchor = "diag";
				for (int i = 0; i < 12; i++) {
					float y = -10f + i * 1.8f, x = (float) Math.sin(i / 11.0 * Math.PI) * 1.6f;
					b.b(x - 0.35f, y, 2.6f, x + 0.35f, y + 1.9f, 3.3f, i == 5 || i == 6 ? 0xFF3A2A20 : 0xFF8A5A2A);
				}
				b.b(-0.06f, -10f, 2.9f, 0.06f, 11.6f, 3f, 0xFFE8E0D0);
			}
			case "kite_shield" -> {
				int c1 = 0xFF1A3A8A, tr = 0xFFD8B04A;
				for (int i = 0; i < 10; i++) {
					float w = 4f - Math.max(0, i - 4) * 0.62f;
					b.b(-w, -0.4f + i * 1.1f, 2.3f, w, 0.7f + i * 1.1f, 3f, c1);
				}
				b.b(-0.4f, 0f, 3f, 0.4f, 9.6f, 3.2f, tr).b(-3.4f, 2.6f, 3f, 3.4f, 3.4f, 3.2f, tr);
				b.gl(-0.8f, 2.2f, 3.15f, 0.8f, 3.8f, 3.3f, 0xFFFFE07A);
			}
			case "wizard_staff" -> {
				anchor = "diag";
				b.b(-0.4f, -10f, 2.8f, 0.4f, 12f, 3.6f, 0xFF5A3A20);
				b.b(-1f, -11f, 2.5f, 1f, -10f, 3.9f, 0xFF3A2A18);
				b.grp("orbit", 0, -12.4f, 3.2f).gl(-1.2f, -13.8f, 2f, 1.2f, -11.4f, 4.4f, 0xFF6AD8FF).gl(-0.6f, -13.2f, 2.6f, 0.6f, -12f, 3.8f, 0xFFFFFFFF).main();
			}
			case "medal" -> {
				anchor = "chest";
				b.b(-1.8f, 0f, -2.35f, -0.6f, 3.4f, -2.15f, 0xFF2A5AD8).b(0.6f, 0f, -2.35f, 1.8f, 3.4f, -2.15f, 0xFFD8202E);
				b.b(-1.4f, 3.2f, -2.5f, 1.4f, 6f, -2.2f, 0xFFE0B04A);
				b.gl(-0.6f, 4f, -2.6f, 0.6f, 5.2f, -2.45f, 0xFFFFF0A0);
			}
			case "belt_pouch" -> {
				anchor = "belt";
				b.b(-4.6f, 10.4f, -2.4f, 4.6f, 11.2f, 2.4f, 0xFF3A2414);
				b.b(-0.6f, 10.3f, -2.5f, 0.6f, 11.3f, -2.35f, 0xFFD8B04A);
				b.b(-3.6f, 11f, -2.9f, -1.4f, 13.2f, -2.3f, 0xFF7A4A24).b(-3.7f, 10.8f, -3f, -1.3f, 11.6f, -2.2f, 0xFF5A3418);
			}
			case "compass" -> {
				anchor = "belt";
				b.grp("swing", 4.6f, 10.5f, 0);
				b.b(4.5f, 10.5f, -0.1f, 4.7f, 12f, 0.1f, 0xFFD8B04A);
				b.b(3.6f, 12f, -1f, 5.6f, 14f, 0.4f, 0xFFD8B04A);
				b.b(3.9f, 12.3f, -1.1f, 5.3f, 13.7f, -0.95f, 0xFFF4F0E0);
				b.flat(4.55f, 12.5f, -1.15f, 4.65f, 13.1f, -1.1f, 0xFFD8202E);
				b.main();
			}
			case "fairy" -> {
				anchor = "float";
				b.grp("orbit", 0, 2f, 0);
				b.gl(8.4f, 0.4f, -0.6f, 9.6f, 2.2f, 0.6f, 0xFFFFF0C8);
				b.gl(7.2f, -0.6f, -0.1f, 8.4f, 1.4f, 0.1f, 0xFFB8F0FF).gl(9.6f, -0.6f, -0.1f, 10.8f, 1.4f, 0.1f, 0xFFB8F0FF);
				b.gl(8.7f, 2.2f, -0.3f, 9.3f, 3.2f, 0.3f, 0xFFFF8AC8);
				b.main();
			}
			case "crystal_shard" -> {
				anchor = "float";
				b.grp("bobf", -8.5f, -1f, 0);
				b.gl(-9.4f, -3f, -0.9f, -7.6f, 1f, 0.9f, 0xFFC890FF);
				b.gl(-9f, -4.4f, -0.5f, -8f, -3f, 0.5f, 0xFFE8D0FF).gl(-9f, 1f, -0.5f, -8f, 2.2f, 0.5f, 0xFF9A6AE0);
				b.main();
			}
			case "candy_cane" -> {
				anchor = "diag";
				for (int i = 0; i < 14; i++) b.b(-0.7f, -6f + i, 2.4f, 0.7f, -5f + i, 3.8f, i % 2 == 0 ? 0xFFE0202E : 0xFFF8F6F2);
				for (int i = 0; i < 4; i++) {
					double a = Math.PI + i * Math.PI / 4;
					float x = 1.8f + (float) Math.cos(a) * 1.8f, y = -6f + (float) Math.sin(a) * 1.8f;
					b.b(x - 0.7f, y - 0.7f, 2.4f, x + 0.7f, y + 0.7f, 3.8f, i % 2 == 0 ? 0xFFF8F6F2 : 0xFFE0202E);
				}
			}
			default -> {
				return ModelsNew.acc(id);
			}
		}
		return new Acc(b.done(), anchor);
	}

	// ------------------------------------------------------------ Schwerter
	public record Sword(Model model, int particle, boolean flames) {}

	private static Sword katana(int handle, int wrap, int guard, int bladeA, int bladeB, int edge, int particle, boolean fx, boolean slim) {
		B b = new B();
		b.spin = 0;
		float hw = slim ? 0.6f : 0.75f;
		b.b(-hw, -0.6f, -hw, hw, 0f, hw, guard);
		for (int i = 0; i < 7; i++) b.b(-hw, i, -hw, hw, i + 1, hw, i % 2 == 0 ? handle : wrap);
		if (slim) {
			b.b(-1.6f, 7f, -0.4f, 1.6f, 7.6f, 0.4f, guard);
			b.pair(1.2f, 6.2f, -0.4f, 2f, 7f, 0.4f, guard, false);
		} else {
			b.b(-1.8f, 7f, -1.8f, 1.8f, 7.8f, 1.8f, guard);
			b.gl(-0.5f, 7.1f, -1.85f, 0.5f, 7.7f, -1.8f, particle);
		}
		float bw = slim ? 0.55f : 0.7f;
		int n = shortBlade ? 10 : slim ? 22 : 20;
		for (int i = 0; i < n; i++) {
			float y0 = 7.8f + i, y1 = y0 + 1;
			float f = i / (float) n;
			int c = Util.mixColor(bladeA, bladeB, f);
			b.b(-bw, y0, -0.25f, bw - 0.3f, y1, 0.25f, c);
			b.gl(bw - 0.3f, y0, -0.2f, bw, y1, 0.2f, edge);
		}
		float tip = 7.8f + n;
		b.gl(-bw, tip, -0.2f, bw - 0.3f, tip + 0.8f, 0.2f, edge);
		b.gl(-bw * 0.4f, tip + 0.8f, -0.15f, bw - 0.4f, tip + 1.4f, 0.15f, 0xFFFFFFFF);
		return new Sword(b.done(), particle, fx);
	}

	/** Schwertscheide um die Klinge (für das Schwert an der Seite). */
	public static Model sheath(Sword sw) {
		float top = 7.8f, len = 0;
		for (Box b : sw.model().boxes()) len = Math.max(len, b.y1());
		B b = new B();
		int dark = 0xFF1C1C24, acc = sw.particle();
		b.b(-1.05f, top, -0.55f, 1.05f, len + 0.4f, 0.55f, dark);
		b.b(-1.2f, top - 0.2f, -0.7f, 1.2f, top + 1.2f, 0.7f, 0xFF2A2A34);
		b.gl(-1.12f, top + 1.2f, -0.62f, 1.12f, top + 1.6f, 0.62f, acc);
		b.gl(-1.12f, top + (len - top) * 0.55f, -0.62f, 1.12f, top + (len - top) * 0.55f + 0.4f, 0.62f, acc);
		b.b(-0.9f, len + 0.4f, -0.45f, 0.9f, len + 1.2f, 0.45f, 0xFF2A2A34);
		return b.done();
	}

	/** Kurze Klinge (Schwert an der Seite). */
	private static boolean shortBlade;

	public static Sword sword(String id, boolean side) {
		shortBlade = side;
		try {
			return sword(id);
		} finally {
			shortBlade = false;
		}
	}

	public static Sword sword(String id) {
		return switch (id) {
			case "katana_frost" -> katana(0xFF1A1E2A, 0xFF3A7ACF, 0xFF2A2E3A, 0xFF1E3E7A, 0xFF5AB8FF, 0xFFCFF0FF, 0xFF6FCBFF, true, false);
			case "katana_ember" -> katana(0xFF1A1A1E, 0xFFB8321E, 0xFF2A2A30, 0xFF3A1414, 0xFFFF5A1A, 0xFFFFD08A, 0xFFFF7A2A, true, false);
			case "katana_violet" -> katana(0xFF1A1A1E, 0xFF7A3ACF, 0xFF2A2A30, 0xFF2A1440, 0xFFB86AFF, 0xFFEAD0FF, 0xFFB86AFF, true, false);
			case "katana_jade" -> katana(0xFF20262A, 0xFF2FA88A, 0xFFB8C0C8, 0xFF1E6A5A, 0xFFBFF5E6, 0xFFFFFFFF, 0xFF5CFFC8, true, false);
			case "katana_crimson" -> katana(0xFF2A1A1A, 0xFFE0B04A, 0xFFE0A030, 0xFF8A1A2A, 0xFFFFC8C8, 0xFFFFFFFF, 0xFFFF5A6A, true, false);
			case "sword_moon" -> katana(0xFF1E2A4A, 0xFFB8C0D0, 0xFFC8D0E0, 0xFFD8DCE6, 0xFFFFFFFF, 0xFFA8D8FF, 0xFFA8D8FF, false, false);
			case "katana_malachit" -> katana(0xFF1A1E1A, 0xFF4AAA5A, 0xFF1E2A1E, 0xFF1E6A2A, 0xFF7FE07A, 0xFFB8FFB0, 0xFF5CFF7A, false, true);
			case "katana_rhodonit" -> katana(0xFF1E1A1E, 0xFFB04A8A, 0xFF2A1E2A, 0xFF6A1E4A, 0xFFE07AB8, 0xFFFFC0E6, 0xFFFF5CC0, false, true);
			case "katana_tansanit" -> katana(0xFF1A1A22, 0xFF6A5AD0, 0xFF1E1E2A, 0xFF3A2E8A, 0xFF9A8CFF, 0xFFD8D0FF, 0xFF8C7CFF, false, true);
			case "katana_candy" -> katana(0xFFD8202E, 0xFFF8F6F2, 0xFF1F8A3E, 0xFFE0303E, 0xFFFFF4F4, 0xFFFFFFFF, 0xFFFF8A9A, true, false);
			case "katana_pumpkin" -> katana(0xFF1E1628, 0xFFFF8A1E, 0xFF4A7A22, 0xFF5A2A08, 0xFFFF9A2A, 0xFFFFE08A, 0xFFFF9A2A, true, false);
			case "katana_gold" -> katana(0xFF2A1E12, 0xFFFFD25A, 0xFFE0A030, 0xFFB87A1A, 0xFFFFE89A, 0xFFFFFFFF, 0xFFFFD84A, false, false);
			case "katana_ocean" -> katana(0xFF10283A, 0xFF2AC0C8, 0xFFF0E0C0, 0xFF0A4A7A, 0xFF5AE8E0, 0xFFE0FFFF, 0xFF4AD8F0, true, false);
			default -> null;
		};
	}

	// ------------------------------------------------------------ Augen
	/** Augen-Arten als kleine Pixel-Raster (rechtes Auge; das linke wird gespiegelt).
	 *  k schwarz, w weiß, h Glanzpunkt, a Akzentfarbe, g leuchtende Akzentfarbe, p rosa, y leuchtend gelb, r leuchtend rot, 0 leer. */
	private static final Map<String, String[]> EYE = new HashMap<>();

	static {
		EYE.put("shiny", new String[]{"hk", "kk"});
		EYE.put("cute", new String[]{"hk", "kk", "kk"});
		EYE.put("happy", new String[]{"0k0", "k0k"});
		EYE.put("sleepy", new String[]{"kkk", "k00"});
		EYE.put("closed", new String[]{"kkk"});
		EYE.put("angry", new String[]{"k000", "0kk0", "0hkk", "0kkk"});
		EYE.put("big", new String[]{"wwww", "wahw", "wakw", "wwww"});
		EYE.put("heart", new String[]{"p0p", "ppp", "0p0"});
		EYE.put("star", new String[]{"0y0", "yyy", "0y0"});
		EYE.put("glow", new String[]{"gg", "gg"});
		EYE.put("slit", new String[]{"0g0", "gkg", "0g0"});
		EYE.put("ghost", new String[]{"ggg", "ggg", "ggg"});
		EYE.put("evil", new String[]{"r000", "0rr0", "0rrr"});
	}

	/** Fügt ein Augenpaar hinzu. gap = Abstand der Augenmitte zur Mitte, top = Oberkante, z = Vorderfläche, size = Größe des Auges. */
	public static void eyes(List<Box> out, String g, String style, float gap, float top, float z, float size, int accent) {
		String[] grid = EYE.getOrDefault(style, EYE.get("shiny"));
		int gw = 0;
		for (String r : grid) gw = Math.max(gw, r.length());
		float px = size / Math.max(gw, grid.length);
		for (int side = -1; side <= 1; side += 2) {
			float cx = side * gap;
			for (int row = 0; row < grid.length; row++) {
				for (int col = 0; col < grid[row].length(); col++) {
					char ch = grid[row].charAt(side > 0 ? col : grid[row].length() - 1 - col);
					if (ch == '0') continue;
					int c = switch (ch) {
						case 'k' -> BLACK;
						case 'w' -> 0xFFFFFFFF;
						case 'h' -> 0xFFFFFFFF;
						case 'p' -> 0xFFFF5A9A;
						case 'y' -> 0xFFFFE066;
						case 'r' -> 0xFFFF2A2A;
						default -> accent;
					};
					boolean glow = ch == 'g' || ch == 'y' || ch == 'r' || ch == 'p';
					float x0 = cx + (col - gw / 2f) * px, y0 = top + row * px;
					out.add(new Box(g, x0, y0, z - 0.14f, x0 + px, y0 + px, z + 0.02f, c, glow ? 1 : 0));
				}
			}
		}
	}

	/** Augen für deinen Skin (Tab "Augen"), animiert. Kopf: Vorderseite bei z = -4, Augen auf Höhe y = -4. */
	public static List<Box> playerEyes(String id, double t, int accent) {
		List<Box> o = new ArrayList<>();
		final float z = -4.56f, gap = 2f, top = -4.3f, size = 2f;
		boolean blink = (t % 4.2) < 0.13;
		if (blink && !id.equals("laser") && !id.equals("hypno")) {
			eyes(o, "main", "closed", gap, top + 0.7f, z, size, accent);
			return o;
		}
		switch (id) {
			case "anime" -> eyes(o, "main", "big", gap, top - 0.3f, z, 2.4f, accent);
			case "hearts" -> {
				float k = 1f + 0.18f * (float) Math.abs(Math.sin(t * 4));
				eyes(o, "main", "heart", gap, top - (k - 1), z, size * k, accent);
			}
			case "stars" -> eyes(o, "main", ((int) (t * 3)) % 2 == 0 ? "star" : "glow", gap, top, z, size, 0xFFFFE066);
			case "angry" -> eyes(o, "main", "evil", gap, top - 0.4f, z, 2.4f, accent);
			case "cyber" -> {
				eyes(o, "main", "glow", gap, top, z, size, accent);
				float ly = top + (float) ((t * 1.5) % 1.0) * size;
				for (int s = -1; s <= 1; s += 2)
					o.add(new Box("main", s * gap - 1.2f, ly, z - 0.2f, s * gap + 1.2f, ly + 0.3f, z - 0.1f, 0xFFFFFFFF, 1));
			}
			case "fire" -> {
				eyes(o, "main", "glow", gap, top, z, size, 0xFFFF7A1A);
				for (int s = -1; s <= 1; s += 2)
					for (int i = 0; i < 3; i++) {
						double cyc = (t * 1.6 + i / 3.0) % 1.0;
						float fx = s * gap + (i - 1) * 0.6f, fy = top - (float) cyc * 2.2f, w = 0.35f * (float) Math.sin(cyc * Math.PI) + 0.05f;
						o.add(new Box("main", fx - w, fy - w, z - 0.2f, fx + w, fy + w, z - 0.05f, i == 1 ? 0xFFFFE066 : 0xFFFF5A1A, 1));
					}
			}
			case "ender" -> {
				eyes(o, "main", "slit", gap, top, z, size, 0xFFD07AFF);
				for (int i = 0; i < 4; i++) {
					double cyc = (t * 0.7 + i / 4.0) % 1.0;
					float fx = (i % 2 == 0 ? -1 : 1) * (gap + 1.5f + (float) cyc * 1.5f), fy = top + 1 - (float) cyc * 3;
					o.add(new Box("main", fx - 0.2f, fy - 0.2f, z - 0.3f, fx + 0.2f, fy + 0.2f, z - 0.1f, 0xFFB86AFF, 1));
				}
			}
			case "hypno" -> {
				int n = 5;
				float px = 2.5f / n;
				for (int s = -1; s <= 1; s += 2)
					for (int r = 0; r < n; r++)
						for (int c = 0; c < n; c++) {
							int ring = Math.max(Math.abs(r - 2), Math.abs(c - 2));
							boolean on = ((ring + (int) (t * 4)) % 2) == 0;
							float x0 = s * gap + (c - n / 2f) * px, y0 = top - 0.25f + r * px;
							o.add(new Box("main", x0, y0, z - 0.14f, x0 + px, y0 + px, z + 0.02f, on ? accent : 0xFFFFFFFF, on ? 1 : 0));
						}
			}
			case "sleepy" -> eyes(o, "main", "sleepy", gap, top + 0.6f, z, size, accent);
			case "tears" -> {
				eyes(o, "main", "cute", gap, top - 0.4f, z, 2.2f, accent);
				for (int s = -1; s <= 1; s += 2) {
					double cyc = (t * 0.8 + (s > 0 ? 0.5 : 0)) % 1.0;
					float fy = top + 2 + (float) cyc * 3.5f, fx = s * (gap + 0.6f);
					o.add(new Box("main", fx - 0.3f, fy, z - 0.2f, fx + 0.3f, fy + 0.7f, z - 0.05f, 0xFF6FCBFF, 1));
				}
			}
			case "rainbow" -> eyes(o, "main", "glow", gap, top, z, size, 0xFF000000 | java.awt.Color.HSBtoRGB((float) ((t * 0.25) % 1.0), 0.8f, 1f));
			case "laser" -> {
				eyes(o, "main", "glow", gap, top, z, size, 0xFFFF2A2A);
				float len = 10 + 6 * (float) Math.abs(Math.sin(t * 3));
				for (int s = -1; s <= 1; s += 2)
					o.add(new Box("main", s * gap - 0.3f, top + 0.7f, z - len, s * gap + 0.3f, top + 1.3f, z - 0.1f, 0xFFFF3A3A, 1));
			}
			case "galaxy" -> {
				eyes(o, "main", "glow", gap, top, z, size, 0xFF6A3ACF);
				for (int s = -1; s <= 1; s += 2)
					if (Math.sin(t * 5 + s) > 0.2) o.add(new Box("main", s * gap - 0.6f, top + 0.3f, z - 0.2f, s * gap - 0.2f, top + 0.7f, z - 0.1f, 0xFFFFFFFF, 1));
			}
			case "cat" -> eyes(o, "main", "slit", gap, top - 0.3f, z, 2.4f, 0xFFFFD21A);
			case "ghost" -> eyes(o, "main", "ghost", gap, top, z, size, 0xFFE8F8FF);
			case "wink" -> {
				List<Box> a = new ArrayList<>(), b = new ArrayList<>();
				eyes(a, "main", "shiny", gap, top, z, size, accent);
				eyes(b, "main", "happy", gap, top + 0.3f, z, size, accent);
				for (Box x : a) if (x.x0() < 0) o.add(x);
				for (Box x : b) if (x.x0() >= 0) o.add(x);
			}
			default -> eyes(o, "main", "glow", gap, top, z, size, accent);
		}
		return o;
	}

	// ------------------------------------------------------------ Bewegung einzelner Gruppen
	/** {dx, dy, dz, yaw, pitch, roll, scale}: Verschiebung in Pixeln, Winkel in Grad. */
	public static float[] pose(String g, double t) {
		float s = (float) Math.sin(t * 3), c = (float) Math.cos(t * 2.2);
		if (g.startsWith("r") && g.length() == 2 && Character.isDigit(g.charAt(1))) {
			int i = g.charAt(1) - '0';
			double cyc = (t * 1.3 + i / 3.7) % 1.0;
			return new float[]{0, (float) (cyc * 9), 0, 0, 0, 0, (float) (1 - cyc * 0.6)};
		}
		if (g.startsWith("p") && g.length() == 2 && Character.isDigit(g.charAt(1))) {
			int i = g.charAt(1) - '0';
			double cyc = (t * 0.45 + i / 3.3) % 1.0;
			float sc = (float) Math.sin(cyc * Math.PI);
			return new float[]{(float) Math.sin(t * 2 + i) * 1.2f, (float) (-cyc * 7), 0, (float) Math.sin(t + i) * 20, 0, 0, Math.max(0.05f, sc)};
		}
		return switch (g) {
			case "pom" -> new float[]{0, Math.abs(s) * -0.4f, 0, 0, 0, s * 8, 1};
			case "tail" -> new float[]{0, 0, 0, (float) Math.sin(t * 5) * 22, 0, 0, 1};
			case "earL" -> new float[]{0, 0, 0, 0, 0, -6 + s * 9, 1};
			case "earR" -> new float[]{0, 0, 0, 0, 0, 6 - s * 9, 1};
			case "springL" -> new float[]{0, (float) Math.sin(t * 6) * 0.6f, 0, 0, 0, c * 12, 1};
			case "springR" -> new float[]{0, (float) Math.sin(t * 6 + 1.3) * 0.6f, 0, 0, 0, -c * 12, 1};
			case "flopL" -> new float[]{0, 0, 0, 0, 0, s * 10, 1};
			case "flopR" -> new float[]{0, 0, 0, 0, 0, -s * 10, 1};
			case "flopB" -> new float[]{0, 0, 0, 0, s * 10, 0, 1};
			case "drip" -> new float[]{0, (float) ((t * 0.6) % 1.0) * 0.8f, 0, 0, 0, 0, 1};
			case "swing" -> new float[]{0, 0, 0, 0, (float) Math.sin(t * 1.7) * 6, (float) Math.sin(t * 2.1) * 9, 1};
			case "bobf" -> new float[]{0, (float) Math.sin(t * 2) * 0.8f, 0, (float) Math.sin(t * 0.8) * 12, 0, 0, 1};
			case "orbit" -> new float[]{0, (float) Math.sin(t * 1.5) * 1.5f, 0, (float) (t * 90 % 360), 0, 0, 1};
			case "flame" -> new float[]{0, 0, 0, 0, 0, 0, 0.75f + 0.3f * (float) Math.abs(Math.sin(t * 23)) * (float) Math.abs(Math.cos(t * 7))};
			case "prop" -> new float[]{0, 0, 0, (float) (t * 900 % 360), 0, 0, 1};
			default -> new float[]{0, 0, 0, 0, 0, 0, 1};
		};
	}

	/** Kleine Helfer für Farben. */
	public static final class Util {
		public static int mixColor(int a, int b, float t) {
			int r = Math.round(((a >> 16) & 255) + (((b >> 16) & 255) - ((a >> 16) & 255)) * t);
			int g = Math.round(((a >> 8) & 255) + (((b >> 8) & 255) - ((a >> 8) & 255)) * t);
			int bl = Math.round((a & 255) + ((b & 255) - (a & 255)) * t);
			return 0xFF000000 | (r << 16) | (g << 8) | bl;
		}

		/** Leichte, feste Farbvariation pro Pixel-Zelle (Pixel-Art-Struktur). */
		public static int jitter(int col, int x, int y, int z) {
			int h = x * 73856093 ^ y * 19349663 ^ z * 83492791;
			h = (h ^ (h >>> 13)) * 0x5bd1e995;
			float k = 0.9f + ((h >>> 8) & 255) / 255f * 0.16f;
			int r = Math.min(255, Math.round(((col >> 16) & 255) * k));
			int g = Math.min(255, Math.round(((col >> 8) & 255) * k));
			int b = Math.min(255, Math.round((col & 255) * k));
			return (col & 0xFF000000) | (r << 16) | (g << 8) | b;
		}
	}
}
