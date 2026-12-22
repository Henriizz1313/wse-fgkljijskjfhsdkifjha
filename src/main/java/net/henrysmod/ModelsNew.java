package net.henrysmod;

import net.henrysmod.Models.Acc;
import net.henrysmod.Models.B;
import net.henrysmod.Models.Model;
import net.henrysmod.Models.Util;

/** Neue Cosmetics-Modelle nach Themen: Weihnachten, Halloween, Meer, Weltall, Essen ... (Maße wie in Models). */
final class ModelsNew {
	private static final int WHITE = 0xFFF8F6F2, BLACK = 0xFF15151A, GOLD = 0xFFFFC94A, RED = 0xFFD8202E, GREEN = 0xFF1F8A3E;

	private ModelsNew() {
	}

	/** Runde Scheibe mit Mitte (x, z). */
	private static void disc(B b, float x, float z, float r, float y0, float y1, int c) {
		float[] k = {1f, 0.9f, 0.7071f, 0.436f}, w = {0.436f, 0.7071f, 0.9f, 1f};
		for (int i = 0; i < 4; i++) b.b(x - r * k[i], y0, z - r * w[i], x + r * k[i], y1, z + r * w[i], c);
	}

	/** Kugel aus Schichten. */
	private static void ball(B b, float x, float y, float z, float r, int c) {
		int n = r < 1.3f ? 4 : 7;
		for (int i = 0; i < n; i++) {
			float a = -1f + 2f * i / n, e = -1f + 2f * (i + 1) / n, mid = (a + e) / 2;
			disc(b, x, z, r * (float) Math.sqrt(1 - mid * mid), y + a * r, y + e * r, c);
		}
	}

	/** Leuchtende kleine Kugel. */
	private static void bulb(B b, float x, float y, float z, float r, int c) {
		b.gl(x - r, y - r * 0.6f, z - r * 0.6f, x + r, y + r * 0.6f, z + r * 0.6f, c).gl(x - r * 0.6f, y - r, z - r * 0.6f, x + r * 0.6f, y + r, z + r * 0.6f, c).gl(x - r * 0.6f, y - r * 0.6f, z - r, x + r * 0.6f, y + r * 0.6f, z + r, c);
	}

	/** Fünfzackiger Stern in der x-y-Ebene. */
	private static void star(B b, float x, float y, float z, float r, int c) {
		for (int i = 0; i < 5; i++)
			for (int k = 0; k < 6; k++) {
				double a = -Math.PI / 2 + i * Math.PI * 2 / 5;
				float d = r * (0.12f + k * 0.15f), w = r * (0.27f - k * 0.04f), px = x + (float) Math.cos(a) * d, py = y + (float) Math.sin(a) * d;
				b.gl(px - w, py - w, z - r * 0.18f, px + w, py + w, z + r * 0.18f, c);
			}
	}

	/** Linie aus kleinen Quadern. */
	private static void line(B b, float x0, float y0, float z0, float x1, float y1, float z1, float w, int n, int c, boolean glow) {
		for (int i = 0; i < n; i++) {
			float f = (i + 0.5f) / n, h = 0.5f / n * 1.15f, x = x0 + (x1 - x0) * f, y = y0 + (y1 - y0) * f, z = z0 + (z1 - z0) * f;
			float dx = Math.abs(x1 - x0) * h + w, dy = Math.abs(y1 - y0) * h + w, dz = Math.abs(z1 - z0) * h + w;
			if (glow) b.gl(x - dx, y - dy, z - dz, x + dx, y + dy, z + dz, c);
			else b.b(x - dx, y - dy, z - dz, x + dx, y + dy, z + dz, c);
		}
	}

	/** Schneeflocke in der x-y-Ebene. */
	private static void flake(B b, float x, float y, float z, float r, float w, int c) {
		for (int k = 0; k < 6; k++) {
			double a = k * Math.PI / 3 + Math.PI / 6;
			float ex = (float) Math.cos(a), ey = (float) Math.sin(a);
			line(b, x, y, z, x + ex * r, y + ey * r, z, w, 6, c, true);
			for (int s = -1; s <= 1; s += 2) {
				double q = a + s * Math.PI / 3.4;
				line(b, x + ex * r * 0.58f, y + ey * r * 0.58f, z, x + ex * r * 0.58f + (float) Math.cos(q) * r * 0.36f, y + ey * r * 0.58f + (float) Math.sin(q) * r * 0.36f, z, w * 0.8f, 3, c, true);
			}
		}
	}

	private static void gift(B b, float x, float y1, float z, float r, float h, int paper, int band) {
		b.b(x - r, y1 - h, z - r, x + r, y1, z + r, paper);
		b.b(x - r * 1.1f, y1 - h - r * 0.12f, z - r * 1.1f, x + r * 1.1f, y1 - h + r * 0.35f, z + r * 1.1f, Util.mixColor(paper, 0xFFFFFFFF, 0.14f));
		b.b(x - r * 0.24f, y1 - h - r * 0.17f, z - r * 1.15f, x + r * 0.24f, y1 + 0.02f, z + r * 1.15f, band).b(x - r * 1.15f, y1 - h - r * 0.17f, z - r * 0.24f, x + r * 1.15f, y1 + 0.02f, z + r * 0.24f, band);
		float t = y1 - h - r * 0.15f;
		for (int s = -1; s <= 1; s += 2) {
			b.b(Math.min(x, x + s * r * 0.95f), t - r * 0.62f, z - r * 0.2f, Math.max(x, x + s * r * 0.95f), t - r * 0.1f, z + r * 0.2f, band);
			b.b(Math.min(x + s * r * 0.3f, x + s * r * 0.8f), t - r * 0.47f, z - r * 0.24f, Math.max(x + s * r * 0.3f, x + s * r * 0.8f), t - r * 0.25f, z + r * 0.24f, Util.mixColor(band, 0xFF000000, 0.3f));
		}
		b.b(x - r * 0.24f, t - r * 0.5f, z - r * 0.28f, x + r * 0.24f, t + r * 0.05f, z + r * 0.28f, Util.mixColor(band, 0xFFFFFFFF, 0.25f));
	}

	private static void pumpkin(B b, float x, float y1, float z, float r) {
		for (int i = 0; i < 4; i++) {
			double a = i * Math.PI / 4;
			float w = r * (0.42f + 0.58f * (float) Math.abs(Math.cos(a))), d = r * (0.42f + 0.58f * (float) Math.abs(Math.sin(a)));
			b.b(x - w, y1 - r * 1.55f, z - d, x + w, y1, z + d, i % 2 == 0 ? 0xFFF08A1E : 0xFFDC7412);
		}
		b.b(x - r * 0.16f, y1 - r * 2f, z - r * 0.16f, x + r * 0.16f, y1 - r * 1.5f, z + r * 0.16f, 0xFF4A7A22).b(x, y1 - r * 2.05f, z - r * 0.14f, x + r * 0.4f, y1 - r * 1.85f, z + r * 0.14f, 0xFF4A7A22);
		float f = z - r * 1.03f, u = r;
		int g = 0xFFFFDC5A;
		for (int s = -1; s <= 1; s += 2) b.gl(x + s * u * 0.4f - u * 0.2f, y1 - u * 1.05f, f, x + s * u * 0.4f + u * 0.2f, y1 - u * 0.8f, f + 0.15f, g).gl(x + s * u * 0.4f - u * 0.1f, y1 - u * 1.22f, f, x + s * u * 0.4f + u * 0.1f, y1 - u, f + 0.15f, g);
		b.gl(x - u * 0.38f, y1 - u * 0.5f, f, x + u * 0.38f, y1 - u * 0.3f, f + 0.15f, g).gl(x - u * 0.42f, y1 - u * 0.62f, f, x - u * 0.24f, y1 - u * 0.4f, f + 0.15f, g).gl(x + u * 0.24f, y1 - u * 0.62f, f, x + u * 0.42f, y1 - u * 0.4f, f + 0.15f, g);
	}

	private static void bat(B b, float x, float y, float z, float s) {
		int c = 0xFF3A2A52, l = 0xFF6A4A92;
		b.b(x - s * 0.4f, y - s * 0.5f, z - s * 0.35f, x + s * 0.4f, y + s * 0.45f, z + s * 0.35f, c);
		for (int k = -1; k <= 1; k += 2) {
			b.b(x + k * s * 0.25f - s * 0.12f, y - s * 0.85f, z - s * 0.12f, x + k * s * 0.25f + s * 0.12f, y - s * 0.4f, z + s * 0.12f, c);
			for (int i = 0; i < 4; i++) {
				float x0 = x + k * s * (0.35f + i * 0.4f), x1 = x + k * s * (0.78f + i * 0.4f), up = s * (i < 3 ? -0.15f - i * 0.16f : -0.42f);
				b.b(Math.min(x0, x1), y + up, z - s * 0.07f, Math.max(x0, x1), y + up + s * (0.75f - i * 0.12f - (i % 2) * 0.16f), z + s * 0.07f, i % 2 == 0 ? l : c);
			}
			b.gl(x + k * s * 0.18f - s * 0.09f, y - s * 0.2f, z - s * 0.42f, x + k * s * 0.18f + s * 0.09f, y - s * 0.02f, z - s * 0.33f, 0xFFFFD84A);
		}
	}

	private static void hatBand(B b, int c) {
		b.b(-4.4f, -8.7f, -0.7f, 4.4f, -8f, 0.7f, c).pair(4f, -8.6f, -0.7f, 4.7f, -4.5f, 0.7f, c, false);
	}

	/** Zwei Federn auf einem Haarreif, oben sitzt etwas drauf. */
	private static void springs(B b, int band, int spring, java.util.function.Consumer<float[]> top) {
		hatBand(b, band);
		for (int s = -1; s <= 1; s += 2) {
			b.grp(s < 0 ? "springL" : "springR", s * 2.4f, -8.6f, 0);
			for (int i = 0; i < 5; i++) b.b(s * (2.4f + i * 0.24f) - 0.35f, -9.6f - i * 0.95f, -0.35f, s * (2.4f + i * 0.24f) + 0.35f, -8.9f - i * 0.95f, 0.35f, spring);
			top.accept(new float[]{s * 3.8f, -14.6f, 0});
		}
		b.main();
	}

	static Model head(String id) {
		B b = new B();
		switch (id) {
			case "xmas_tree_hat" -> {
				disc(b, 0, 0, 1.2f, -9.4f, -8f, 0xFF7A4A24);
				float[][] t = {{4.9f, -9f, 2.6f}, {4f, -11.4f, 2.6f}, {3.1f, -13.8f, 2.4f}, {2.1f, -16f, 2.2f}};
				for (int i = 0; i < 4; i++) for (int k = 0; k < 4; k++) disc(b, 0, 0, t[i][0] * (1 - k * 0.2f), t[i][1] - t[i][2] * (k + 1) / 4 - 0.1f, t[i][1] - t[i][2] * k / 4, k == 0 ? 0xFF2FA052 : 0xFF1F8440);
				disc(b, 0, 0, 0.7f, -19f, -18f, 0xFF2FA052);
				int[] c = {RED, GOLD, 0xFF4AB4FF, 0xFFFF6AC0};
				for (int i = 0; i < 4; i++)
					for (int k = 0; k < 6 - i; k++) {
						double a = k * Math.PI * 2 / (6 - i) + i * 0.6 - 1.2;
						float r = t[i][0] * 0.93f;
						bulb(b, (float) Math.cos(a) * r, t[i][1] + 0.2f, (float) Math.sin(a) * r, 0.62f, c[(i + k) % 4]);
					}
				star(b, 0, -20.2f, 0, 1.9f, 0xFFFFE066);
			}
			case "gift_hat" -> gift(b, 0, -8f, 0, 4.4f, 5.6f, RED, GOLD);
			case "snowman_hat" -> {
				ball(b, 0, -10.6f, 0, 3.2f, WHITE);
				ball(b, 0, -15f, 0, 2.4f, WHITE);
				disc(b, 0, 0, 2.3f, -13.7f, -12.8f, RED);
				b.grp("swing", 1.4f, -13f, -2f).b(0.8f, -13.1f, -3.1f, 2f, -10f, -2.4f, RED).b(0.78f, -11f, -3.12f, 2.02f, -10.5f, -2.38f, WHITE).main();
				b.pair(0.55f, -16.2f, -2.4f, 1.15f, -15.4f, -2f, BLACK, false).b(-0.35f, -15.3f, -4.2f, 0.35f, -14.7f, -2f, 0xFFFF8A2A).b(-0.2f, -15.15f, -4.9f, 0.2f, -14.8f, -4f, 0xFFFF8A2A);
				for (int i = 0; i < 2; i++) b.b(-0.35f, -11.9f + i * 1.5f, -3.4f, 0.35f, -11.2f + i * 1.5f, -2.8f, BLACK);
				for (int s = -1; s <= 1; s += 2) line(b, s * 2.6f, -11.2f, 0, s * 5.8f, -13.8f, 0, 0.22f, 6, 0xFF6A4220, false);
				disc(b, 0, 0, 2.6f, -17.5f, -17f, BLACK);
				disc(b, 0, 0, 1.8f, -20f, -17.4f, BLACK);
				disc(b, 0, 0, 1.86f, -18.2f, -17.5f, RED);
			}
			case "elf_hat" -> {
				b.b(-4.8f, -9.2f, -4.8f, 4.8f, -7.4f, 4.8f, RED);
				for (int i = 0; i < 8; i++) {
					double a = i * Math.PI / 4;
					bulb(b, (float) Math.cos(a) * 5.6f, -7.2f, (float) Math.sin(a) * 5.6f, 0.6f, GOLD);
				}
				for (int i = 0; i < 6; i++) disc(b, 0, i * i * 0.13f, 4.4f - i * 0.62f, -10.4f - i * 1.25f, -9f - i * 1.25f, i % 2 == 0 ? 0xFF2A9A48 : 0xFF1F7E3A);
				b.grp("flopB", 0, -16.4f, 3.2f).b(-0.8f, -17.4f, 2.8f, 0.8f, -15.9f, 5.8f, 0xFF2A9A48);
				bulb(b, 0, -16f, 6.6f, 1.2f, GOLD);
				b.main();
				for (int s = -1; s <= 1; s += 2) for (int i = 0; i < 4; i++) {
					float x0 = s * (4f + i * 0.85f), x1 = s * (5f + i * 0.85f);
					b.b(Math.min(x0, x1), -5.4f - i * 0.55f, -0.6f, Math.max(x0, x1), -2.8f - i * 0.95f, 0.6f, 0xFFF0C09A);
				}
			}
			case "bauble_band" -> springs(b, GREEN, GOLD, p -> {
				ball(b, p[0], p[1], 0, 1.8f, p[0] < 0 ? RED : 0xFF2A6AE0);
				b.b(p[0] - 0.5f, p[1] - 2.3f, -0.5f, p[0] + 0.5f, p[1] - 1.6f, 0.5f, GOLD).gl(p[0] - 1f, p[1] - 1f, -1.65f, p[0] - 0.4f, p[1] - 0.4f, -1.45f, 0xFFFFFFFF);
				disc(b, p[0], 0, 1.86f, p[1] - 0.25f, p[1] + 0.25f, GOLD);
			});
			case "candle_crown" -> {
				for (int i = 0; i < 22; i++) {
					double a = i * Math.PI / 11;
					float r = 4.7f + (i % 2) * 0.35f, x = (float) Math.cos(a) * r, z = (float) Math.sin(a) * r;
					b.b(x - 0.95f, -9.6f - (i % 3) * 0.2f, z - 0.95f, x + 0.95f, -7.9f, z + 0.95f, i % 3 == 0 ? 0xFF3AAA5A : i % 3 == 1 ? 0xFF1F7E3A : 0xFF2A9448);
				}
				for (int i = 0; i < 8; i++) {
					double a = i * Math.PI / 4 + 0.39;
					bulb(b, (float) Math.cos(a) * 5.2f, -9.4f, (float) Math.sin(a) * 5.2f, 0.5f, i % 2 == 0 ? RED : GOLD);
				}
				for (int i = 0; i < 4; i++) {
					float x = i % 2 == 0 ? 0 : i == 1 ? 4.6f : -4.6f, z = i == 0 ? -4.6f : i == 2 ? 4.6f : 0;
					disc(b, x, z, 0.95f, -12.8f, -9.4f, RED);
					disc(b, x, z, 1f, -13f, -12.6f, 0xFFFF6A6A);
					b.gl(x - 0.42f, -14.6f, z - 0.42f, x + 0.42f, -13.2f, z + 0.42f, 0xFFFFC04A).gl(x - 0.2f, -15.4f, z - 0.2f, x + 0.2f, -14.4f, z + 0.2f, 0xFFFFF0A0);
				}
			}
			case "ski_goggles" -> {
				b.b(-4.5f, -5.3f, -4.2f, 4.5f, -3.7f, 4.5f, 0xFF24303F).b(-4.55f, -4.8f, -4.1f, 4.55f, -4.2f, 4.55f, 0xFFFF6A2A);
				b.b(-4.2f, -6.5f, -5.2f, 4.2f, -2.5f, -4f, 0xFFF4F6FA).b(-4.6f, -5.9f, -5.1f, 4.6f, -3.1f, -4f, 0xFFF4F6FA);
				for (int i = 0; i < 8; i++) b.gl(-3.8f + i * 0.95f, -6f + (i == 0 || i == 7 ? 0.4f : 0), -5.55f, -2.82f + i * 0.95f, -3f - (i == 0 || i == 7 ? 0.4f : i == 3 || i == 4 ? 0.5f : 0), -5f, Util.mixColor(0xFF2A6AF0, 0xFFFF5AC8, i / 7f));
				b.gl(-3.2f, -5.6f, -5.62f, -1.6f, -5.1f, -5.5f, 0xFFE8F8FF).gl(-3.2f, -5.1f, -5.62f, -2.6f, -4.6f, -5.5f, 0xFFE8F8FF);
			}
			case "skull_hat" -> {
				int c = 0xFFF4ECDC, d = 0xFFD8CCB4;
				b.b(-3f, -14f, -3.2f, 3f, -9.6f, 3f, c).b(-2.5f, -14.8f, -2.6f, 2.5f, -9.4f, 2.5f, c).b(-3.4f, -13.2f, -2.5f, 3.4f, -10.4f, 2.4f, c);
				b.b(-2f, -9.8f, -3.1f, 2f, -8f, 0.6f, d);
				for (int i = 0; i < 4; i++) b.b(-1.7f + i * 0.9f, -9.4f, -3.25f, -1f + i * 0.9f, -8.1f, -3f, WHITE);
				b.pair(0.5f, -12.8f, -3.35f, 2.3f, -10.8f, -3f, BLACK, false).pair(1.1f, -12.1f, -3.45f, 1.7f, -11.5f, -3.2f, 0xFFB06AFF, true).b(-0.35f, -10.9f, -3.35f, 0.35f, -10.2f, -3f, BLACK);
				disc(b, 0, 0, 1.1f, -17.6f, -14.6f, 0xFFF8F0E0);
				disc(b, 0, 0, 1.5f, -15.1f, -14.6f, 0xFFF8F0E0);
				b.b(0.8f, -16.6f, -0.4f, 1.3f, -14.6f, 0.3f, 0xFFF8F0E0).b(-1.2f, -16f, -0.7f, -0.7f, -14.6f, 0f, 0xFFF8F0E0);
				b.gl(-0.5f, -19.6f, -0.5f, 0.5f, -17.9f, 0.5f, 0xFFB06AFF).gl(-0.25f, -20.5f, -0.25f, 0.25f, -19.3f, 0.25f, 0xFFF0D8FF);
			}
			case "black_cat_hat" -> {
				int c = 0xFF221C2C, l = 0xFF3A3048;
				b.b(-2.4f, -11f, -2.2f, 2.4f, -8f, 3.6f, c).b(-2f, -11.6f, -1.4f, 2f, -10.6f, 3f, c).pair(0.9f, -9f, -3.6f, 2.2f, -8f, -1.4f, l, false);
				b.b(-2.2f, -14.8f, -4f, 2.2f, -10.8f, -0.4f, c).b(-1.8f, -15.2f, -3.6f, 1.8f, -10.6f, -0.8f, c);
				for (int i = 0; i < 3; i++) b.pair(0.7f + i * 0.2f, -15.6f - i * 0.6f, -2.7f, 2.1f - i * 0.35f, -14.7f - i * 0.6f, -1.9f, i == 2 ? l : c, false);
				b.pair(0.5f, -13.6f, -4.15f, 1.6f, -12.5f, -3.9f, 0xFFB8F04A, true).pair(0.9f, -13.6f, -4.25f, 1.2f, -12.5f, -4f, BLACK, false).b(-0.3f, -12.3f, -4.25f, 0.3f, -11.9f, -3.9f, 0xFFFF9AB0);
				b.pair(1.4f, -12.1f, -4.1f, 3.3f, -11.95f, -3.95f, 0xFFD8D0E0, false).pair(1.4f, -11.7f, -4.1f, 3.1f, -11.55f, -3.95f, 0xFFD8D0E0, false);
				b.b(-2.3f, -11.2f, -3.9f, 2.3f, -10.5f, -0.3f, 0xFFFF8A2A).gl(-0.5f, -10.8f, -4.4f, 0.5f, -9.8f, -3.7f, GOLD);
				b.grp("tail", 0, -9.4f, 3.4f);
				for (int i = 0; i < 6; i++) b.b(-0.5f, -10f - i * i * 0.28f, 3.3f + i * 0.75f - i * i * 0.05f, 0.5f, -8.9f - i * i * 0.28f, 4.3f + i * 0.75f - i * i * 0.05f, i == 5 ? l : c);
				b.main();
			}
			case "snowflake_halo" -> {
				b.spin = 40;
				b.lift = 2.5f;
				b.bob = 0.7f;
				flake(b, 0, -14f, 0, 4.6f, 0.36f, 0xFFD8F4FF);
				bulb(b, 0, -14f, 0, 0.9f, 0xFFFFFFFF);
			}
			case "gingerbread_hat" -> {
				int g = 0xFFB8692E, w = 0xFFFFF8F0;
				b.b(-2f, -12.6f, -0.8f, 2f, -8f, 0.8f, g).pair(1f, -9.4f, -0.8f, 2.8f, -7.9f, 0.8f, g, false).pair(1.6f, -12.4f, -0.8f, 4.2f, -10.6f, 0.8f, g, false);
				for (int i = 0; i < 5; i++) {
					float r = 2.5f * (float) Math.sqrt(1 - Math.pow((i - 2) / 2.6, 2));
					b.b(-r, -17.2f + i, -0.8f, r, -16.1f + i, 0.8f, g);
				}
				b.pair(0.6f, -15.9f, -1.05f, 1.3f, -15.2f, -0.75f, BLACK, false).b(-1f, -14f, -1.05f, 1f, -13.6f, -0.75f, w).pair(0.9f, -14.4f, -1.05f, 1.4f, -13.9f, -0.75f, w, false);
				b.pair(3.2f, -12.45f, -0.95f, 3.6f, -10.55f, 0.95f, w, false).pair(1f, -8.7f, -0.95f, 2.85f, -8.3f, 0.95f, w, false);
				b.b(-0.4f, -12f, -1.1f, 0.4f, -11.2f, -0.7f, RED).b(-0.4f, -10.4f, -1.1f, 0.4f, -9.6f, -0.7f, 0xFF2FA052);
				b.b(-1.3f, -13f, -1.2f, -0.2f, -12.3f, -0.7f, RED).b(0.2f, -13f, -1.2f, 1.3f, -12.3f, -0.7f, RED);
			}
			case "spider_hat" -> {
				int c = 0xFF2A2030, l = 0xFF4A3A58;
				ball(b, 0, -10.4f, 1.8f, 2.9f, c);
				ball(b, 0, -9.7f, -2.2f, 2f, l);
				for (int i = 0; i < 3; i++) b.gl(-0.9f + i * 0.35f, -13.45f + i * 0.1f, 0.9f + i * 0.7f, 0.9f - i * 0.35f, -13f + i * 0.1f, 1.5f + i * 0.7f, 0xFFFF3A4A);
				for (int s = -1; s <= 1; s += 2)
					for (int i = 0; i < 4; i++) {
						float z = -2f + i * 1.3f, zz = z + (i - 1.5f) * 1.3f;
						line(b, s * 1.6f, -10f, z, s * 4.6f, -12.4f, zz, 0.3f, 6, c, false);
						line(b, s * 4.6f, -12.4f, zz, s * 6f, -6.6f, zz * 1.2f, 0.26f, 8, c, false);
					}
				b.pair(0.4f, -10.6f, -4.35f, 1.3f, -9.7f, -4f, 0xFFFF3A4A, true).pair(1.3f, -11.2f, -3.9f, 1.8f, -10.7f, -3.5f, 0xFFFF3A4A, true);
			}
			case "ghost_hat" -> {
				b.lift = 0.6f;
				b.bob = 0.5f;
				int g = 0xFFEAF6FF;
				ball(b, 0, -13f, 0, 3.4f, g);
				disc(b, 0, 0, 3.4f, -13f, -9.4f, g);
				for (int i = 0; i < 6; i++) {
					double a = i * Math.PI / 3 + 0.3;
					disc(b, (float) Math.cos(a) * 2.3f, (float) Math.sin(a) * 2.3f, 1.05f, -9.6f, -8.2f - (i % 2) * 0.6f, g);
				}
				b.pair(0.7f, -14.2f, -3.6f, 1.8f, -12.4f, -3.1f, BLACK, false).b(-0.6f, -11.8f, -3.7f, 0.6f, -10.6f, -3.2f, BLACK).pair(2f, -12.3f, -3.35f, 2.8f, -11.7f, -2.6f, 0xFFFFA8C0, false);
				b.pair(3f, -12f, -1.6f, 4.9f, -10.9f, -0.4f, g, false);
			}
			case "cauldron_hat" -> {
				int k = 0xFF2C2C36;
				disc(b, 0, 0, 3.6f, -9f, -8f, k);
				disc(b, 0, 0, 4.6f, -12.4f, -8.8f, k);
				disc(b, 0, 0, 5f, -13.4f, -12.3f, 0xFF3C3C48);
				b.gl(-3.9f, -13.7f, -1.7f, 3.9f, -13.2f, 1.7f, 0xFF7AF03A).gl(-1.7f, -13.7f, -3.9f, 1.7f, -13.2f, 3.9f, 0xFF7AF03A).gl(-2.9f, -13.7f, -2.9f, 2.9f, -13.2f, 2.9f, 0xFF7AF03A);
				b.pair(4.4f, -12.2f, -0.5f, 5.8f, -11.2f, 0.5f, 0xFF5A5A68, false);
				b.grp("pom", 0, -13.6f, 0);
				bulb(b, -1.5f, -14.6f, 0.6f, 1f, 0xFFA8FF6A);
				bulb(b, 1.3f, -14.9f, -0.8f, 1.2f, 0xFF8AF04A);
				bulb(b, 0.4f, -16.8f, 1.2f, 0.6f, 0xFFC8FF9A);
				b.main();
			}
			case "bat_band" -> springs(b, 0xFF2A1E3A, 0xFFFF8A2A, p -> bat(b, p[0], p[1], 0, 1.7f));
			case "octopus_hat" -> {
				int c = 0xFFE05A8A, l = 0xFFFFA0C0;
				ball(b, 0, -12.4f, 0, 4.4f, c);
				disc(b, 0, 0, 4.7f, -10.4f, -8f, c);
				for (int i = 0; i < 8; i++) {
					double a = i * Math.PI / 4 + Math.PI / 8;
					float x = (float) Math.cos(a), z = (float) Math.sin(a);
					line(b, x * 4.2f, -8.6f, z * 4.2f, x * 5.8f, -4.8f, z * 5.8f, 0.7f, 5, c, false);
					line(b, x * 5.8f, -4.6f, z * 5.8f, x * 7.1f, -5.6f, z * 7.1f, 0.5f, 3, l, false);
				}
				Models.eyes(b.l, "main", "big", 1.8f, -12.8f, -4.45f, 1.9f, BLACK);
				b.b(-0.6f, -10.4f, -4.85f, 0.6f, -9.9f, -4.5f, 0xFF8A2A50);
			}
			case "snorkel" -> {
				b.b(-4.4f, -5.9f, -4.4f, 4.4f, -4.9f, 4.4f, 0xFF20242E);
				b.b(-3.8f, -7f, -5.4f, 3.8f, -3.2f, -4.1f, 0xFFFF7A2A).gl(-3.2f, -6.4f, -5.6f, 3.2f, -3.8f, -5.3f, 0xFF7AD8FF).gl(-2.7f, -6f, -5.7f, -1.7f, -4.7f, -5.58f, 0xFFFFFFFF).b(-0.6f, -4.4f, -5.8f, 0.6f, -2.8f, -4.2f, 0xFFFF7A2A);
				b.b(4.3f, -12f, -1.2f, 5.5f, -1.6f, 0f, 0xFFFFD84A).b(4.2f, -13.4f, -1.3f, 5.6f, -11.8f, 0.1f, 0xFFFF7A2A);
				line(b, 4.9f, -1.6f, -0.6f, 1f, -1.4f, -4.9f, 0.5f, 8, 0xFFFFD84A, false);
			}
			case "shell_crown" -> {
				b.b(-4.7f, -8.8f, -4.7f, 4.7f, -7.4f, 4.7f, 0xFF3AC0C8);
				for (int i = 0; i < 8; i++) {
					double a = i * Math.PI / 4 - Math.PI / 2;
					float k = i % 2 == 0 ? 4.8f : 6f, x = (float) Math.cos(a) * k, z = (float) Math.sin(a) * k;
					if (i % 2 == 0) {
						int c = i == 0 ? 0xFFFF9AC0 : 0xFFFFD8B8;
						boolean fx = Math.abs(x) < 1;
						for (int j = -2; j <= 2; j++) {
							float o = j * 0.75f, h = 3.4f - Math.abs(j) * 0.7f;
							b.b(x - 0.45f + (fx ? o : 0), -8.4f - h, z - 0.45f + (fx ? 0 : o), x + 0.45f + (fx ? o : 0), -7.4f, z + 0.45f + (fx ? 0 : o), j % 2 == 0 ? c : Util.mixColor(c, 0xFFFFFFFF, 0.4f));
						}
					} else ball(b, x, -9.2f, z, 0.95f, 0xFFFFFAF0);
				}
				bulb(b, 0, -7.6f, -5.4f, 0.8f, 0xFFFFFFFF);
			}
			case "saturn_hat" -> {
				b.spin = 24;
				b.lift = 2.4f;
				b.bob = 0.6f;
				float y = -13f;
				int[] c = {0xFFE8B070, 0xFFFFD8A0, 0xFFD89858, 0xFFFFE4B8, 0xFFE0A464, 0xFFFFD8A0, 0xFFD09050};
				for (int i = 0; i < 7; i++) {
					float m = (i - 3) / 3.5f;
					disc(b, 0, 0, 3.2f * (float) Math.sqrt(1 - m * m), y + (i - 3.5f) * 0.92f, y + (i - 2.5f) * 0.92f, c[i]);
				}
				for (int i = 0; i < 28; i++) {
					double a = i * Math.PI / 14;
					for (int r = 0; r < 2; r++) {
						float k = 5f + r * 1.1f, x = (float) Math.cos(a) * k, z = (float) Math.sin(a) * k, t = x * 0.32f;
						b.gl(x - 0.62f, y + t - 0.16f, z - 0.62f, x + 0.62f, y + t + 0.16f, z + 0.62f, r == 0 ? 0xFFC8A0FF : 0xFFFFC0E8);
					}
				}
			}
			case "rocket_hat" -> {
				b.lift = 1.2f;
				b.bob = 0.4f;
				disc(b, 0, 0, 2.2f, -16f, -10.4f, WHITE);
				disc(b, 0, 0, 1.8f, -17.4f, -15.9f, RED);
				disc(b, 0, 0, 1.2f, -18.8f, -17.3f, RED);
				disc(b, 0, 0, 0.5f, -19.8f, -18.7f, RED);
				disc(b, 0, 0, 2.26f, -11.6f, -11f, RED);
				b.gl(-0.9f, -15f, -2.4f, 0.9f, -13.2f, -2f, 0xFF6AD0FF).b(-1.15f, -15.25f, -2.3f, 1.15f, -12.95f, -2f, 0xFF9AA2B0);
				for (int i = 0; i < 3; i++) {
					b.pair(2f + i * 0.6f, -12.2f + i * 0.9f, -0.3f, 2.8f + i * 0.6f, -9.4f + i * 0.4f, 0.3f, RED, false);
					b.b(-0.3f, -12.2f + i * 0.9f, 2f + i * 0.6f, 0.3f, -9.4f + i * 0.4f, 2.8f + i * 0.6f, RED);
				}
				disc(b, 0, 0, 1.4f, -10.5f, -9.8f, 0xFF5A5A66);
				b.grp("flame", 0, -9.8f, 0).gl(-1.1f, -9.8f, -1.1f, 1.1f, -7.8f, 1.1f, 0xFFFF8A1A).gl(-0.6f, -9.8f, -0.6f, 0.6f, -6.6f, 0.6f, 0xFFFFE07A).main();
			}
			case "ice_cream" -> {
				int w = 0xFFE0A458;
				for (int i = 0; i < 4; i++) disc(b, 0, 0, 3.6f - i * 0.12f, -9f - i * 0.7f, -8f - i * 0.7f, i % 2 == 0 ? w : 0xFFC88A40);
				ball(b, -1.7f, -12.8f, -1f, 2.7f, 0xFFFFA8C8);
				ball(b, 1.8f, -12.8f, -0.6f, 2.7f, 0xFF9A6240);
				ball(b, 0, -12.9f, 1.9f, 2.7f, 0xFFB8F0D0);
				ball(b, 0, -16f, 0, 2.6f, 0xFFFFF4DC);
				disc(b, 0, 0, 2.2f, -18.4f, -17.2f, 0xFF6A3A20);
				for (int i = 0; i < 5; i++) {
					double a = i * Math.PI * 2 / 5;
					b.b((float) Math.cos(a) * 2.2f - 0.5f, -17.8f, (float) Math.sin(a) * 2.2f - 0.5f, (float) Math.cos(a) * 2.2f + 0.5f, -16.2f + (i % 2) * 0.6f, (float) Math.sin(a) * 2.2f + 0.5f, 0xFF6A3A20);
				}
				ball(b, 0, -19.2f, 0, 0.95f, 0xFFE0182E);
				line(b, 0, -20f, 0, 0.9f, -21.6f, 0, 0.14f, 4, 0xFF3A8A3A, false);
				b.b(2.2f, -19.4f, 1f, 3f, -14f, 1.8f, 0xFFE8B468);
			}
			case "popcorn" -> {
				for (int i = 0; i < 12; i++) {
					double a = i * Math.PI / 6;
					float x = (float) Math.cos(a) * 3.3f, z = (float) Math.sin(a) * 3.3f;
					b.b(x - 0.95f, -12.6f, z - 0.95f, x + 0.95f, -8f, z + 0.95f, i % 2 == 0 ? RED : WHITE);
				}
				for (int i = 0; i < 24; i++) {
					double a = i * 2.4;
					float r = (float) Math.sqrt(i / 24.0) * 3.6f, x = (float) Math.cos(a) * r, z = (float) Math.sin(a) * r, y = -15.6f + r * 0.6f;
					int c = i % 3 == 0 ? 0xFFFFE89A : 0xFFFFF8E0;
					b.b(x - 0.9f, y - 0.6f, z - 0.6f, x + 0.9f, y + 0.6f, z + 0.6f, c).b(x - 0.55f, y - 0.95f, z - 0.55f, x + 0.55f, y + 0.95f, z + 0.55f, c).b(x - 0.6f, y - 0.6f, z - 0.9f, x + 0.6f, y + 0.6f, z + 0.9f, c);
				}
				b.grp("pom", 0, -17f, 0).b(1.4f, -19.4f, 0f, 2.5f, -18.4f, 1.1f, 0xFFFFF8E0).b(-2.2f, -18.6f, -1f, -1.2f, -17.7f, 0f, 0xFFFFE89A).main();
			}
			case "pizza" -> {
				disc(b, 0, 0, 6.6f, -9.2f, -8.1f, 0xFFD89A4A);
				disc(b, 0, 0, 5.8f, -9.5f, -8.6f, 0xFFD8402A);
				disc(b, 0, 0, 5.5f, -9.75f, -9f, 0xFFFFD25A);
				for (int i = 0; i < 9; i++) {
					double a = i * 2.4 + 0.4;
					float r = i == 0 ? 0.6f : 2.2f + (i % 3) * 1.1f, x = (float) Math.cos(a) * r, z = (float) Math.sin(a) * r;
					disc(b, x, z, 0.95f, -10.1f, -9.6f, 0xFFB82A22);
				}
				for (int i = 0; i < 10; i++) {
					double a = i * 2.4 + 1.5;
					float r = 1.4f + (i % 4) * 1.15f, x = (float) Math.cos(a) * r, z = (float) Math.sin(a) * r;
					b.b(x - 0.5f, -10.05f, z - 0.2f, x + 0.5f, -9.65f, z + 0.2f, 0xFF3A9A42);
				}
				for (float[] p : new float[][]{{-4f, -3.6f}, {3.4f, -4.6f}, {4.8f, 2.4f}}) b.b(p[0] - 0.45f, -8.8f, p[1] - 0.45f, p[0] + 0.45f, -6.6f, p[1] + 0.45f, 0xFFFFD25A);
			}
			case "watermelon" -> {
				for (int i = 0; i < 6; i++) {
					float f = i / 6f, r = 5f * (float) Math.sqrt(1 - f * f * 0.92f);
					for (int k = 0; k < 8; k++) {
						double a = k * Math.PI / 4;
						float x = (float) Math.cos(a) * r * 0.72f, z = (float) Math.sin(a) * r * 0.72f, w = r * 0.32f;
						b.b(x - w, -7.4f - i, z - w, x + w, -6.3f - i, z + w, k % 2 == 0 ? 0xFF2A8A3A : 0xFF7AD05A);
					}
					disc(b, 0, 0, r * 0.8f, -7.5f - i, -6.4f - i, 0xFF3A9A46);
				}
				disc(b, 0, 0, 1.4f, -13f, -12.2f, 0xFF7AD05A);
				b.b(-0.25f, -14.2f, -0.25f, 0.25f, -12.6f, 0.25f, 0xFF5A7A2A).b(-0.25f, -14.4f, -0.25f, 1.3f, -13.9f, 0.25f, 0xFF5A7A2A);
				b.b(-4.7f, -6.5f, -4.7f, 4.7f, -5.7f, 4.7f, 0xFFFF5A64).b(-4.9f, -6.8f, -4.9f, 4.9f, -6.3f, 4.9f, 0xFFF0FFE0);
				for (int i = -1; i <= 1; i++) b.b(i * 2.4f - 0.25f, -6.35f, -4.85f, i * 2.4f + 0.25f, -5.85f, -4.6f, BLACK);
			}
			case "cupcake" -> {
				for (int i = 0; i < 14; i++) {
					double a = i * Math.PI / 7;
					float x = (float) Math.cos(a) * 3.3f, z = (float) Math.sin(a) * 3.3f;
					b.b(x - 0.75f, -11.4f, z - 0.75f, x + 0.75f, -8f, z + 0.75f, i % 2 == 0 ? 0xFF8A5AE0 : 0xFFC8A8FF);
				}
				for (int r = 0; r < 4; r++) for (int i = 0; i < 9 - r * 2; i++) {
					double a = i * Math.PI * 2 / (9 - r * 2) + r * 0.4;
					float k = 3.4f - r * 1.05f, x = (float) Math.cos(a) * k, z = (float) Math.sin(a) * k, w = 1.35f - r * 0.12f;
					b.b(x - w, -13.2f - r * 1.35f, z - w, x + w, -11.3f - r * 1.35f, z + w, r % 2 == 0 ? 0xFFFF9AC8 : 0xFFFFB8DA);
				}
				int[] sp = {0xFFFFF08A, 0xFF7AE0FF, 0xFFFFFFFF, 0xFF9AF08A};
				for (int i = 0; i < 16; i++) {
					double a = i * 2.4;
					float r = 1.6f + (i % 4) * 0.85f, x = (float) Math.cos(a) * r, z = (float) Math.sin(a) * r, y = -17.4f + r * 1.15f;
					b.gl(x - (i % 2 == 0 ? 0.45f : 0.16f), y - 0.2f, z - (i % 2 == 0 ? 0.16f : 0.45f), x + (i % 2 == 0 ? 0.45f : 0.16f), y + 0.2f, z + (i % 2 == 0 ? 0.16f : 0.45f), sp[i % 4]);
				}
				ball(b, 0, -18.4f, 0, 1.15f, 0xFFE0182E);
			}
			case "ladybug" -> {
				int r = 0xFFE02A2A;
				for (int i = 0; i < 5; i++) disc(b, 0, 0.4f, 4.7f * (float) Math.sqrt(1 - i * i / 27f), -9.4f - i * 0.95f, -8f - i * 0.95f, r);
				b.b(-0.18f, -13.05f, -3.6f, 0.18f, -8.4f, 5.2f, BLACK);
				for (float[] p : new float[][]{{2.6f, -10.9f, -1.4f}, {2.2f, -12.2f, 1.6f}, {3.8f, -9.7f, 1.9f}, {1.2f, -13f, -0.6f}}) b.pair(p[0] - 0.7f, p[1] - 0.55f, p[2] - 0.7f, p[0] + 0.7f, p[1] + 0.55f, p[2] + 0.7f, BLACK, false);
				ball(b, 0, -9.7f, -4.6f, 2f, BLACK);
				b.pair(0.5f, -10.9f, -6.6f, 1.4f, -9.9f, -6.1f, WHITE, false).pair(0.7f, -10.6f, -6.7f, 1.1f, -10.1f, -6.5f, BLACK, false);
				b.grp("earL", -0.8f, -11.4f, -5f);
				line(b, -0.8f, -11.4f, -5f, -2f, -13.8f, -5.6f, 0.15f, 5, BLACK, false);
				ball(b, -2f, -14f, -5.6f, 0.5f, BLACK);
				b.grp("earR", 0.8f, -11.4f, -5f);
				line(b, 0.8f, -11.4f, -5f, 2f, -13.8f, -5.6f, 0.15f, 5, BLACK, false);
				ball(b, 2f, -14f, -5.6f, 0.5f, BLACK);
				b.main();
			}
			case "sprout" -> {
				ball(b, 0, -8f, 0, 1.5f, 0xFF7A4E2A);
				b.grp("pom", 0, -8.6f, 0).b(-0.35f, -13f, -0.35f, 0.35f, -8.6f, 0.35f, 0xFF5AB84A);
				for (int s = -1; s <= 1; s += 2) for (int i = 0; i < 6; i++) {
					float x = s * (0.6f + i * 0.85f), w = 0.55f, d = (float) Math.sin((i + 0.8) / 6.2 * Math.PI) * 1.75f, y = -13f - (float) Math.sin(i / 5.0 * Math.PI) * 1.5f - i * 0.1f;
					b.b(x - w, y - 0.28f, -d, x + w, y + 0.28f, d, i % 2 == 0 ? 0xFF6AD04E : 0xFF7ADC5C).b(x - w, y - 0.36f, -0.14f, x + w, y - 0.2f, 0.14f, 0xFFB8F09A);
				}
				b.main();
			}
			case "volcano_hat" -> {
				for (int i = 0; i < 7; i++) disc(b, 0, 0, 5.4f - i * 0.5f, -9.1f - i, -8f - i, i % 2 == 0 ? 0xFF4A3A3A : 0xFF3A2C2E);
				b.gl(-1.9f, -15.4f, -0.9f, 1.9f, -14.8f, 0.9f, 0xFFFF7A1A).gl(-0.9f, -15.4f, -1.9f, 0.9f, -14.8f, 1.9f, 0xFFFF7A1A).gl(-1.4f, -15.5f, -1.4f, 1.4f, -14.8f, 1.4f, 0xFFFFB03A);
				for (int i = 0; i < 5; i++) {
					double a = i * Math.PI * 2 / 5 - Math.PI / 2;
					float x = (float) Math.cos(a), z = (float) Math.sin(a), e = i % 2 == 0 ? 5.3f : 4.1f;
					line(b, x * 2f, -15f, z * 2f, x * e, i % 2 == 0 ? -9f : -11.4f, z * e, 0.42f, 8, 0xFFFF5A14, true);
				}
				b.grp("flame", 0, -15f, 0).gl(-1f, -17.6f, -1f, 1f, -15f, 1f, 0xFFFF8A1A).gl(-0.55f, -19f, -0.55f, 0.55f, -15f, 0.55f, 0xFFFFE07A).main();
				b.grp("p1", 1.8f, -16f, 0.6f);
				bulb(b, 1.8f, -16f, 0.6f, 0.6f, 0xFFFF6A1A);
				b.grp("p2", -1.6f, -16f, -0.6f);
				bulb(b, -1.6f, -16f, -0.6f, 0.5f, 0xFFFFB03A);
				b.main();
			}
			case "disco_ball" -> {
				b.spin = 50;
				b.lift = 2.6f;
				b.bob = 0.4f;
				int[] c = {0xFFB8C4DC, 0xFFE8F0FF, 0xFFFF8AE0, 0xFF8AE0FF, 0xFF9AA8C8, 0xFFFFE08A, 0xFFD0DCF4};
				for (int r = 0; r < 7; r++) {
					double la = (r - 3) * Math.PI / 7.4;
					int n = Math.max(5, (int) Math.round(16 * Math.cos(la)));
					float k = 3.4f * (float) Math.cos(la), y = -13f + 3.4f * (float) Math.sin(la);
					disc(b, 0, 0, k, y - 0.6f, y + 0.6f, 0xFF6A7690);
					for (int i = 0; i < n; i++) {
						double a = i * Math.PI * 2 / n;
						float x = (float) Math.cos(a) * k, z = (float) Math.sin(a) * k;
						b.gl(x - 0.5f, y - 0.45f, z - 0.5f, x + 0.5f, y + 0.45f, z + 0.5f, c[(i * 3 + r * 5) % 7]);
					}
				}
				b.b(-0.5f, -17.2f, -0.5f, 0.5f, -16.2f, 0.5f, 0xFF8A92A8).b(-0.1f, -20f, -0.1f, 0.1f, -17.2f, 0.1f, 0xFFB8BEC8);
			}
			case "cyber_visor" -> {
				b.b(-4.6f, -6.6f, -4.6f, 4.6f, -5.8f, 4.6f, 0xFF1E222E).b(-4.7f, -5.9f, -5.3f, 4.7f, -2.9f, -4.1f, 0xFF1E222E).gl(-4.3f, -5.4f, -5.5f, 4.3f, -3.4f, -5.2f, 0xFF3AF0FF);
				for (int i = 0; i < 4; i++) b.gl(-3.9f + i * 2.1f, -5.1f, -5.6f, -2.9f + i * 2.1f, -4.8f, -5.48f, 0xFFFFFFFF);
				b.pair(4.2f, -7.4f, -2f, 5.6f, -2.6f, 2f, 0xFF2E3444, false).pair(5.5f, -6f, -1.1f, 5.9f, -4f, 1.1f, 0xFFFF4AD8, true);
				for (int i = 0; i < 4; i++) b.pair(5f + i * 0.35f, -8.8f - i * 1.3f, 0.2f + i * 0.4f, 5.6f + i * 0.35f, -7.2f - i * 1.3f, 1f + i * 0.4f, i == 3 ? 0xFFFF4AD8 : 0xFF2E3444, i == 3);
			}
			default -> {
				return null;
			}
		}
		return b.done();
	}

	static Acc acc(String id) {
		B b = new B();
		String anchor = "back";
		switch (id) {
			case "gift_sack" -> {
				int r = 0xFFB81E2C, d = 0xFF9A1624;
				for (int i = 0; i < 6; i++) {
					float f = (i - 3.4f) / 4.2f, w = 4.4f * (float) Math.sqrt(1 - f * f);
					b.b(-w, 0.6f + i * 1.55f, 2.2f, w, 2.3f + i * 1.55f, 2.4f + w * 1.05f, i % 2 == 0 ? r : d);
				}
				b.b(-2.4f, -0.6f, 2.3f, 2.4f, 1f, 5.4f, WHITE).b(-1.9f, 1f, 2.3f, 1.9f, 1.6f, 5f, GOLD);
				gift(b, -0.9f, -0.4f, 3.8f, 1.15f, 2f, GREEN, GOLD);
				gift(b, 1.4f, -0.4f, 3.6f, 0.85f, 1.4f, 0xFF3A7AE8, WHITE);
				star(b, 0, 5f, 7f, 1.5f, GOLD);
			}
			case "sled" -> {
				anchor = "diag";
				int w = 0xFFB8743A;
				for (int i = -1; i <= 1; i++) b.b(i * 1.9f - 0.8f, -6f, 3.4f, i * 1.9f + 0.8f, 9f, 4f, i == 0 ? 0xFFC8844A : w);
				for (float y : new float[]{-4.6f, 1.4f, 7f}) b.b(-2.8f, y, 2.9f, 2.8f, y + 0.8f, 3.5f, 0xFF8A5226);
				b.pair(2.3f, -7f, 2.1f, 2.9f, 10f, 2.8f, RED, false);
				for (int i = 0; i < 5; i++) {
					double a = i * Math.PI / 5;
					float z = 4.2f - (float) Math.cos(a) * 1.8f, y = -7.2f - (float) Math.sin(a) * 1.8f;
					b.pair(2.3f, y - 0.5f, z - 0.4f, 2.9f, y + 0.5f, z + 0.4f, RED, false);
				}
				line(b, -2.5f, -7.4f, 4.6f, 0f, -2.8f, 4.6f, 0.14f, 8, 0xFFF0E0C0, false);
				line(b, 2.5f, -7.4f, 4.6f, 0f, -2.8f, 4.6f, 0.14f, 8, 0xFFF0E0C0, false);
			}
			case "snowboard" -> {
				anchor = "diag";
				for (int i = 0; i < 13; i++) {
					float f = (i - 6) / 6.6f, w = Math.abs(i - 6) < 5 ? 2.2f : 2.4f * (float) Math.sqrt(1 - f * f) + 0.5f, y = -8.6f + i * 1.7f;
					b.b(-w, y, 2.6f, w, y + 1.75f, 3.3f, Util.mixColor(0xFF6A3AF0, 0xFF3AE0FF, i / 12f));
				}
				flake(b, 0, 2.2f, 3.4f, 1.8f, 0.16f, 0xFFFFFFFF);
				for (float y : new float[]{-3.6f, 6.4f}) b.b(-1.9f, y, 3.2f, 1.9f, y + 1.7f, 4f, 0xFF22222C).b(-1.6f, y + 0.4f, 3.9f, 1.6f, y + 1.2f, 4.6f, 0xFFFF5A8A);
			}
			case "xmas_wreath" -> {
				for (int i = 0; i < 26; i++) {
					double a = i * Math.PI / 13;
					float r = 4.1f + (i % 2) * 0.5f, x = (float) Math.cos(a) * r, y = 5f + (float) Math.sin(a) * r, w = 0.95f;
					b.b(x - w, y - w, 2.3f + (i % 3) * 0.2f, x + w, y + w, 3.9f + (i % 3) * 0.2f, i % 3 == 0 ? 0xFF3AAA5A : i % 3 == 1 ? 0xFF1F7E3A : 0xFF2A9448);
				}
				int[] c = {RED, GOLD, RED, 0xFFFFFFFF};
				for (int i = 0; i < 11; i++) {
					double a = i * Math.PI * 2 / 11 + 0.5;
					bulb(b, (float) Math.cos(a) * 4.3f, 5f + (float) Math.sin(a) * 4.3f, 4.4f, 0.6f, c[i % 4]);
				}
				b.b(-2.4f, 0f, 4f, -0.2f, 1.7f, 4.9f, RED).b(0.2f, 0f, 4f, 2.4f, 1.7f, 4.9f, RED).b(-0.55f, 0.3f, 3.9f, 0.55f, 1.4f, 5.1f, 0xFFFF5A64).b(-1.5f, 1.4f, 4f, -0.5f, 3.8f, 4.5f, RED).b(0.5f, 1.4f, 4f, 1.5f, 3.8f, 4.5f, RED);
			}
			case "toy_drum" -> {
				disc(b, 0, 5.4f, 3.2f, 2.2f, 8.4f, 0xFFD8242F);
				for (int i = 0; i < 12; i++) {
					double a = i * Math.PI / 6, e = (i + 1) * Math.PI / 6;
					line(b, (float) Math.cos(a) * 3.3f, i % 2 == 0 ? 2.8f : 7.8f, 5.4f + (float) Math.sin(a) * 3.3f, (float) Math.cos(e) * 3.3f, i % 2 == 0 ? 7.8f : 2.8f, 5.4f + (float) Math.sin(e) * 3.3f, 0.13f, 7, 0xFFFFF4D8, false);
				}
				disc(b, 0, 5.4f, 3.5f, 1.8f, 2.8f, GOLD);
				disc(b, 0, 5.4f, 3.5f, 7.8f, 8.8f, GOLD);
				disc(b, 0, 5.4f, 3.05f, 1.6f, 1.9f, WHITE);
				for (int s = -1; s <= 1; s += 2) {
					line(b, s * 0.4f, 1.3f, 4.2f, s * 4.2f, -1.6f, 6.4f, 0.24f, 9, 0xFFB8743A, false);
					ball(b, s * 0.3f, 1.2f, 4.1f, 0.6f, 0xFFF0D0A0);
				}
			}
			case "coffin" -> {
				int w = 0xFF6A4026, d = 0xFF4A2A18, l = 0xFF8A5A34;
				float[] ww = {2f, 2.7f, 3.4f, 4f, 3.8f, 3.5f, 3.2f, 2.9f, 2.6f, 2.3f};
				for (int i = 0; i < 10; i++) {
					float y = -2f + i * 1.5f;
					b.b(-ww[i], y, 2.3f, ww[i], y + 1.52f, 4.8f, d).b(-ww[i] + 0.45f, y + (i == 0 ? 0.45f : 0), 4.7f, ww[i] - 0.45f, y + (i == 9 ? 1.05f : 1.52f), 5.3f, i % 2 == 0 ? w : 0xFF724628);
					b.pair(ww[i] - 0.35f, y, 2.3f, ww[i] + 0.12f, y + 1.52f, 5f, l, false);
				}
				b.b(-0.5f, 0.6f, 5.2f, 0.5f, 7.6f, 5.7f, GOLD).b(-1.8f, 2.2f, 5.2f, 1.8f, 3.2f, 5.7f, GOLD);
				b.gl(-0.35f, 2.35f, 5.6f, 0.35f, 3.05f, 5.9f, 0xFFB06AFF);
				for (float y : new float[]{0.4f, 5.4f, 9.6f}) b.pair(2f, y, 5.2f, 2.5f, y + 0.5f, 5.5f, 0xFFB8B8C4, false);
			}
			case "sleigh_bells" -> {
				anchor = "belt";
				b.b(-4.5f, 10.3f, -2.4f, 4.5f, 11.3f, 2.4f, 0xFF8A1E22);
				for (int i = -2; i <= 2; i++) {
					float x = i * 1.8f;
					ball(b, x, 12f, -2.9f, 0.85f, GOLD);
					b.b(x - 0.5f, 12.2f, -3.8f, x + 0.5f, 12.4f, -3.6f, 0xFF6A4410);
					ball(b, x, 12f, 2.9f, 0.85f, GOLD);
				}
			}
			case "broom" -> {
				anchor = "diag";
				line(b, 0, -11f, 3.2f, 0, 4f, 3.2f, 0.5f, 10, 0xFF7A4E28, false);
				b.b(-1f, 3.6f, 2.2f, 1f, 5f, 4.2f, 0xFF7A2AC8);
				for (int i = 0; i < 9; i++) {
					double a = i * Math.PI * 2 / 9;
					float x = (float) Math.cos(a), z = (float) Math.sin(a);
					line(b, x * 0.5f, 4.8f, 3.2f + z * 0.5f, x * 2f, 11.6f + (i % 3) * 0.6f, 3.2f + z * 1.2f, 0.42f, 6, i % 2 == 0 ? 0xFFD8A048 : 0xFFB8822E, false);
				}
				line(b, 0, 5f, 3.2f, 0, 12.4f, 3.2f, 0.8f, 5, 0xFFC89038, false);
			}
			case "scythe" -> {
				anchor = "diag";
				line(b, 0, -9f, 3.2f, 0, 12f, 3.2f, 0.45f, 12, 0xFF3A2A34, false);
				b.b(-0.8f, -10.4f, 2.5f, 0.8f, -8.4f, 3.9f, 0xFF6A5A78);
				for (int i = 0; i < 12; i++) {
					float f = i / 11f, x = 0.6f + f * 8f, y = -9.8f + f * f * 5.2f, h = 1.7f * (1 - f * 0.85f);
					b.b(x - 0.45f, y - h * 0.4f, 3f, x + 0.45f, y + h * 0.5f, 3.5f, 0xFFA8B0C4).gl(x - 0.45f, y + h * 0.5f, 3.05f, x + 0.45f, y + h * 0.5f + 0.35f, 3.45f, 0xFFB070FF);
				}
				b.b(-0.65f, 1f, 2.6f, 0.65f, 3f, 3.8f, 0xFF6A2AA8);
			}
			case "pumpkin_bucket" -> {
				anchor = "belt";
				b.grp("swing", -5f, 10.5f, 0);
				b.b(-6.9f, 10.6f, -0.12f, -3.1f, 10.9f, 0.12f, BLACK).b(-7f, 10.7f, -0.12f, -6.7f, 13f, 0.12f, BLACK).b(-3.3f, 10.7f, -0.12f, -3f, 13f, 0.12f, BLACK);
				pumpkin(b, -5f, 15.8f, 0, 2f);
				b.b(-5.6f, 12.1f, 0.2f, -4.8f, 13f, 1f, 0xFFFF6AB0).b(-4.9f, 11.9f, -0.8f, -4.2f, 12.9f, -0.1f, 0xFF6AD8FF);
				b.main();
			}
			case "anchor" -> {
				anchor = "diag";
				int c = 0xFF5A6A80, l = 0xFF8A9AB0;
				b.b(-0.8f, -5f, 2.6f, 0.8f, 9f, 3.8f, c).b(-3.2f, -3.4f, 2.7f, 3.2f, -2f, 3.7f, l);
				for (int i = 0; i < 12; i++) {
					double a = i * Math.PI / 6;
					float x = (float) Math.cos(a) * 1.4f, y = -6.6f + (float) Math.sin(a) * 1.4f;
					b.b(x - 0.45f, y - 0.45f, 2.8f, x + 0.45f, y + 0.45f, 3.6f, l);
				}
				for (int i = 0; i <= 10; i++) {
					double a = Math.PI * i / 10;
					float x = (float) Math.cos(a) * 4.6f, y = 4.6f + (float) Math.sin(a) * 4.6f;
					b.b(x - 0.75f, y - 0.75f, 2.6f, x + 0.75f, y + 0.75f, 3.8f, c);
				}
				b.pair(3.4f, 2.8f, 2.6f, 5.9f, 4.2f, 3.8f, l, false).pair(4.1f, 1.8f, 2.7f, 5.2f, 3f, 3.7f, l, false);
				for (int i = 0; i < 9; i++) b.b((float) Math.sin(i * 0.9) * 1.3f - 0.4f, -4.4f + i * 1.3f, 3.7f, (float) Math.sin(i * 0.9) * 1.3f + 0.4f, -3f + i * 1.3f, 4.4f, 0xFFE0C090);
			}
			case "treasure_chest" -> {
				int w = 0xFF8A5426, d = 0xFF6A3E1A;
				b.b(-4.2f, 5f, 2.1f, 4.2f, 9.6f, 6.4f, w).b(-4.4f, 9f, 2f, 4.4f, 9.8f, 6.6f, GOLD).b(-4.4f, 4.6f, 2f, 4.4f, 5.4f, 6.6f, GOLD);
				for (int i = 0; i < 4; i++) b.b(-4.2f, 3.8f - i * 0.7f, 2.1f + i * 0.35f, 4.2f, 4.7f - i * 0.7f, 6.4f - i * 0.6f, i % 2 == 0 ? w : d);
				b.pair(3f, 1.4f, 2f, 3.9f, 9.7f, 6.55f, GOLD, false).b(-1f, 3.8f, 6.2f, 1f, 6.4f, 7f, GOLD).b(-0.3f, 4.8f, 6.9f, 0.3f, 5.8f, 7.1f, BLACK);
				for (int i = 0; i < 9; i++) bulb(b, -3.2f + i * 0.8f, 4.6f + (i % 2) * 0.2f, 6.5f, 0.42f, i % 4 == 1 ? 0xFFFF4A6A : i % 4 == 3 ? 0xFF4AC8FF : 0xFFFFE07A);
			}
			case "heart_balloon" -> {
				anchor = "belt";
				line(b, -4.6f, 11f, 0, -4.6f, -7f, 0, 0.08f, 8, 0xFFF0F0F0, false);
				b.grp("bobf", -4.6f, -11f, 0);
				Models.heart(b, -4.6f, -10.6f, 0.95f, 0xFFFF4A8A);
				b.gl(-6.7f, -13f, -1f, -5.8f, -12f, -0.75f, 0xFFFFFFFF);
				b.main();
			}
			case "hourglass" -> {
				int g = GOLD;
				b.b(-3.2f, 0f, 2.1f, 3.2f, 1.2f, 6.1f, g).b(-3.2f, 9.6f, 2.1f, 3.2f, 10.8f, 6.1f, g);
				for (int s = -1; s <= 1; s += 2) for (float z : new float[]{2.6f, 5.2f}) b.b(s * 2.7f - 0.3f, 1f, z, s * 2.7f + 0.3f, 9.8f, z + 0.5f, 0xFFC88A2A);
				for (int i = 0; i < 4; i++) {
					float r = 2f - i * 0.45f;
					b.b(-r, 1.2f + i, 4.1f - r * 0.85f, r, 2.25f + i, 4.1f + r * 0.85f, i > 1 ? 0xFFFFD88A : 0xFFD8F0FF).b(-r, 8.55f - i, 4.1f - r * 0.85f, r, 9.6f - i, 4.1f + r * 0.85f, i < 2 ? 0xFFFFD88A : 0xFFD8F0FF);
				}
				b.grp("drip", 0, 5.4f, 4.1f).gl(-0.25f, 4.8f, 3.85f, 0.25f, 7.4f, 4.35f, 0xFFFFE8A0).main();
			}
			case "lollipop" -> {
				anchor = "diag";
				line(b, 0, -2f, 3.2f, 0, 12f, 3.2f, 0.4f, 8, WHITE, false);
				int[] c = {0xFFFF5A9A, WHITE, 0xFF6AD8FF, WHITE, 0xFFFFD84A, WHITE};
				for (int i = 0; i < 5; i++) {
					float r = 4.4f - i * 0.9f;
					for (int k = 0; k < 7; k++) {
						double a = (k + 0.5) * Math.PI / 14;
						float w = r * (float) Math.cos(a), h = r * (float) Math.sin(a);
						b.b(-w, -6f - h, 2.6f - i * 0.12f, w, -6f + h, 3.8f + i * 0.12f, c[i]);
					}
				}
				b.b(-1.9f, -1.8f, 2.8f, -0.2f, -0.6f, 3.7f, RED).b(0.2f, -1.8f, 2.8f, 1.9f, -0.6f, 3.7f, RED);
			}
			case "snow_globe" -> {
				anchor = "float";
				b.grp("bobf", -9f, -1f, 0);
				disc(b, -9f, 0, 2.2f, 1.2f, 2.6f, 0xFF8A2A2E);
				disc(b, -9f, 0, 2.3f, 1f, 1.4f, GOLD);
				disc(b, -9f, 0, 1.9f, 0.4f, 1.1f, WHITE);
				for (int i = 0; i < 3; i++) disc(b, -9f, 0, 1.2f - i * 0.32f, -0.8f - i * 0.9f, 0.5f - i * 0.9f, 0xFF2A9A48);
				for (int i = 0; i < 10; i++) {
					double a = i * Math.PI / 5;
					b.gl(-9f + (float) Math.cos(a) * 2.2f - 0.12f, -1.2f + (float) Math.sin(a) * 2.2f - 0.12f, -0.12f, -9f + (float) Math.cos(a) * 2.2f + 0.12f, -1.2f + (float) Math.sin(a) * 2.2f + 0.12f, 0.12f, 0xFFBFEFFF);
					bulb(b, -9f + (float) Math.cos(i * 2.4) * 1.5f, -1.6f + (float) Math.sin(i * 1.7) * 1.6f, (float) Math.sin(i * 2.4) * 1.3f, 0.2f, 0xFFFFFFFF);
				}
				b.main();
			}
			default -> {
				return null;
			}
		}
		return new Acc(b.done(), anchor);
	}

	private static final java.util.Map<String, Model> MINI = new java.util.HashMap<>();

	/** Kleine Figuren für die 3D-Auren (Mitte bei 0, etwa 6 Pixel groß). */
	static Model mini(String id) {
		return MINI.computeIfAbsent(id, k -> {
			B b = new B();
			switch (k) {
				case "flake" -> flake(b, 0, 0, 0, 3f, 0.24f, 0xFFD8F4FF);
				case "gift0" -> gift(b, 0, 2f, 0, 2f, 3f, RED, GOLD);
				case "gift1" -> gift(b, 0, 2f, 0, 2f, 3f, GREEN, WHITE);
				case "gift2" -> gift(b, 0, 2f, 0, 2f, 3f, 0xFF3A7AE8, GOLD);
				case "pumpkin" -> pumpkin(b, 0, 2f, 0, 2.3f);
				case "bat" -> bat(b, 0, 0, 0, 1.8f);
				case "bauble0", "bauble1", "bauble2" -> {
					int c = k.equals("bauble0") ? RED : k.equals("bauble1") ? 0xFF3A7AE8 : GREEN;
					ball(b, 0, 0.4f, 0, 2.1f, c);
					disc(b, 0, 0, 2.18f, 0.1f, 0.7f, GOLD);
					disc(b, 0, 0, 0.6f, -2.2f, -1.6f, GOLD);
					b.b(-0.45f, -2.9f, -0.12f, 0.45f, -2.6f, 0.12f, GOLD).pair(0.3f, -2.8f, -0.12f, 0.5f, -2.1f, 0.12f, GOLD, false);
					for (int s = -1; s <= 1; s += 2) b.gl(-1f, -0.9f, s * 1.75f - 0.1f, -0.4f, -0.3f, s * 1.75f + 0.1f, 0xFFFFFFFF);
				}
				case "ghost" -> {
					int c = 0xFFF0FBFF;
					ball(b, 0, -0.9f, 0, 1.9f, c);
					disc(b, 0, 0, 1.9f, -0.9f, 1.7f, c);
					for (int i = 0; i < 6; i++) {
						double a = i * Math.PI / 3;
						disc(b, (float) Math.cos(a) * 1.3f, (float) Math.sin(a) * 1.3f, 0.55f, 1.6f, i % 2 == 0 ? 2.8f : 2.2f, 0xFFD0ECF8);
					}
					for (int s = -1; s <= 1; s += 2) {
						b.b(s * 0.75f - 0.32f, -1.7f, -2f, s * 0.75f + 0.32f, -0.8f, -1.6f, BLACK).b(s * 0.75f - 0.32f, -1.7f, 1.6f, s * 0.75f + 0.32f, -0.8f, 2f, BLACK);
						b.b(s * 2.1f - 0.5f, 0f, -0.4f, s * 2.1f + 0.5f, 0.8f, 0.4f, c);
					}
					b.b(-0.3f, -0.4f, -2f, 0.3f, 0.3f, -1.7f, BLACK).b(-0.3f, -0.4f, 1.7f, 0.3f, 0.3f, 2f, BLACK);
				}
				case "candy0", "candy1", "candy2" -> {
					int c = k.equals("candy0") ? 0xFFFF5A9A : k.equals("candy1") ? 0xFF5AC8FF : 0xFFFFB03A;
					ball(b, 0, 0, 0, 1.5f, c);
					b.b(-0.4f, -1.55f, -1.55f, 0.4f, 1.55f, 1.55f, WHITE);
					b.pair(1.3f, -0.5f, -0.2f, 2f, 0.5f, 0.2f, c, false).pair(1.9f, -1.1f, -0.2f, 2.9f, 1.1f, 0.2f, c, false);
				}
				case "fish0", "fish1" -> {
					int c = k.equals("fish0") ? 0xFFFF8A2A : 0xFF3AA8F0;
					for (int i = 0; i < 6; i++) {
						float h = 1.6f * (float) Math.sin((i + 1) / 7.0 * Math.PI);
						b.b(-2.4f + i * 0.8f, -h, -0.55f, -1.55f + i * 0.8f, h, 0.55f, i == 2 || i == 4 ? WHITE : c);
					}
					b.b(2.2f, -1.3f, -0.2f, 3.4f, 1.3f, 0.2f, c).b(-0.6f, -2.3f, -0.18f, 1.2f, -1.2f, 0.18f, c).b(-1.9f, -0.6f, -0.65f, -1.4f, -0.1f, 0.65f, BLACK);
				}
				case "shroom" -> {
					disc(b, 0, 0, 0.9f, -0.4f, 2.2f, 0xFFF8EEDC);
					for (int i = 0; i < 4; i++) disc(b, 0, 0, 2.5f * (float) Math.sqrt(1 - i * i / 18f), -1f - i * 0.55f, -0.2f - i * 0.55f, 0xFFE02A2E);
					for (int i = 0; i < 5; i++) {
						double a = i * Math.PI * 2 / 5;
						bulb(b, (float) Math.cos(a) * 1.8f, -1.6f, (float) Math.sin(a) * 1.8f, 0.45f, 0xFFFFFFFF);
					}
				}
				default -> star(b, 0, 0, 0, 2.4f, 0xFFFFE066);
			}
			return b.done();
		});
	}
}
