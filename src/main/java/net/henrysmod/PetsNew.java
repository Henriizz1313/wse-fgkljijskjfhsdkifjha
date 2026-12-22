package net.henrysmod;

import net.henrysmod.PetModels.Box;
import net.henrysmod.PetModels.Pet;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Neue Pets nach Themen (Maße und Gruppen wie in PetModels). */
final class PetsNew {
	private static final int BLACK = 0xFF141418, WHITE = 0xFFF8F6F2, RED = 0xFFD8202E, GOLD = 0xFFFFC94A;

	private PetsNew() {
	}

	private static final class P {
		final List<Box> l = new ArrayList<>();
		String g = "body";

		P g(String n) {
			g = n;
			return this;
		}

		P b(double x0, double y0, double z0, double x1, double y1, double z1, int c) {
			l.add(new Box(g, (float) x0, (float) y0, (float) z0, (float) x1, (float) y1, (float) z1, c));
			return this;
		}

		/** Links und rechts gespiegelt. */
		P p(double x0, double y0, double z0, double x1, double y1, double z1, int c) {
			return b(x0, y0, z0, x1, y1, z1, c).b(-x1, y0, z0, -x0, y1, z1, c);
		}

		P legs(double x, double zf, double zb, double h, int c) {
			l.addAll(PetModels.legs((float) x, (float) zf, (float) zb, (float) h, c));
			return this;
		}

		P eyes(String style, double gap, double top, double z, double size, int c) {
			l.addAll(PetModels.eyes(style, (float) gap, (float) top, (float) z, (float) size, c));
			return this;
		}

		/** Kugel aus drei Quadern und Kern. */
		P ball(double x, double y, double z, double r, int c) {
			double a = r * 0.86, k = r * 0.62;
			return b(x - r, y - k, z - k, x + r, y + k, z + k, c).b(x - k, y - r, z - k, x + k, y + r, z + k, c).b(x - k, y - k, z - r, x + k, y + k, z + r, c)
				.b(x - a, y - a, z - k * 0.75, x + a, y + a, z + k * 0.75, c).b(x - a, y - k * 0.75, z - a, x + a, y + k * 0.75, z + a, c).b(x - k * 0.75, y - a, z - a, x + k * 0.75, y + a, z + a, c);
		}
	}

	private static float[] v(double x, double y, double z) {
		return new float[]{(float) x, (float) y, (float) z};
	}

	static Pet get(String id) {
		P b = new P();
		switch (id) {
			case "reindeer" -> {
				int c = 0xFF9A6236, l = 0xFFE8CDA8, a = 0xFF6A4424;
				b.b(-2, -7, -3, 2, -3, 4, c).b(-1.5, -4, -2.6, 1.5, -2.8, 3.4, l).legs(2, -2.6, 2.4, 3, a).b(-2.2, -8, -3.4, 2.2, -7, -1.6, RED).b(-0.5, -7.2, -3.9, 0.5, -6.2, -3.2, GOLD);
				b.g("tail").b(-0.8, -7, 3.8, 0.8, -5.4, 5.2, l);
				b.g("head").b(-2, -11.6, -6, 2, -7.6, -2.2, c).b(-1.4, -9.8, -7.8, 1.4, -7.7, -5.6, l).ball(0, -9.4, -8, 0.85, 0xFFFF2A3A).eyes("shiny", 1.3, -10.9, -6.02, 1.1, BLACK);
				for (int s = -1; s <= 1; s += 2) {
					b.b(s * 1.1 - 0.3, -14.6, -4, s * 1.1 + 0.3, -11.4, -3.4, a).b(s * 1.9 - 0.9, -14.2, -4, s * 1.9 + 0.9, -13.6, -3.4, a).b(s * 2.6 - 0.3, -16, -4, s * 2.6 + 0.3, -13.7, -3.4, a).b(s * 1.1 - 0.3, -16.2, -4, s * 1.1 + 0.3, -14.4, -3.4, a);
				}
				b.g("earL").b(-3.6, -11.2, -4, -1.9, -10.2, -3.2, c).g("earR").b(1.9, -11.2, -4, 3.6, -10.2, -3.2, c);
				return new Pet(b.l, Map.of("head", v(0, -8, -2.8), "tail", v(0, -6.4, 3.9), "earL", v(-1.9, -10.7, -3.6), "earR", v(1.9, -10.7, -3.6)), 6f);
			}
			case "snowman" -> {
				b.ball(0, -2.9, 0, 2.9, WHITE).ball(0, -6.9, 0, 2.2, WHITE);
				for (int i = 0; i < 3; i++) b.b(-0.3, -7.6 + i * 1.6, -2.35 - i * 0.28, 0.3, -7 + i * 1.6, -1.9 - i * 0.28, BLACK);
				for (int s = -1; s <= 1; s += 2) for (int i = 0; i < 4; i++) b.b(s * (2.3 + i * 0.7) - 0.4, -7.4 - i * 0.5, -0.2, s * (2.3 + i * 0.7) + 0.4, -6.9 - i * 0.5, 0.2, 0xFF6A4220);
				b.b(-1.9, -9, -1.9, 1.9, -8.1, 1.9, RED).b(0.6, -8.4, -2.3, 1.6, -5.6, -1.8, RED);
				b.g("head").ball(0, -10.6, 0, 1.95, WHITE).eyes("shiny", 0.8, -11.4, -1.9, 0.7, BLACK).b(-0.3, -10.6, -3.4, 0.3, -10, -1.8, 0xFFFF8A2A).b(-0.18, -10.45, -4, 0.18, -10.1, -3.3, 0xFFFF8A2A);
				b.b(-2.1, -12.7, -2.1, 2.1, -12.2, 2.1, BLACK).b(-1.4, -15, -1.4, 1.4, -12.6, 1.4, BLACK).b(-1.45, -13.4, -1.45, 1.45, -12.7, 1.45, RED);
				return new Pet(b.l, Map.of("head", v(0, -8.8, 0)), 2f);
			}
			case "polar_bear" -> {
				int c = 0xFFF4F6FA, d = 0xFFD8E0EC;
				b.b(-2.6, -6.8, -3, 2.6, -2, 4, c).legs(2.6, -2.8, 2.4, 2.4, d).b(-2.8, -7.4, -3.5, 2.8, -6.2, -2.2, 0xFF2A7AD8).b(1, -6.8, -3.9, 2, -4, -3.2, 0xFF2A7AD8);
				b.g("tail").b(-0.8, -6.2, 3.8, 0.8, -4.8, 5, c);
				b.g("head").b(-2.6, -11, -6.6, 2.6, -6.4, -2.4, c).b(-1.4, -8.8, -8.2, 1.4, -6.6, -6.2, d).b(-0.7, -9, -8.5, 0.7, -8.1, -7.8, BLACK).eyes("shiny", 1.5, -10, -6.62, 1, BLACK);
				b.p(1.5, -12.2, -4.6, 3, -10.7, -3.6, c).p(1.8, -11.9, -4.7, 2.7, -11, -4.4, 0xFFFFC0D0);
				return new Pet(b.l, Map.of("head", v(0, -7.4, -2.8), "tail", v(0, -5.6, 3.9)), 5f);
			}
			case "gingerbread" -> {
				int c = 0xFFB8692E;
				b.b(-1.9, -6.4, -0.8, 1.9, -1.8, 0.8, c).p(0.5, -2.2, -0.8, 2, 0, 0.8, c).p(1.6, -6.2, -0.8, 3.9, -4.6, 0.8, c);
				b.p(3, -6.25, -0.9, 3.4, -4.55, 0.9, WHITE).p(0.48, -0.9, -0.9, 2.05, -0.5, 0.9, WHITE).b(-0.4, -5.6, -1.1, 0.4, -4.8, -0.7, RED).b(-0.4, -3.8, -1.1, 0.4, -3, -0.7, 0xFF2FA052);
				b.g("head").b(-2.1, -10.6, -0.85, 2.1, -6.9, 0.85, c).b(-2.6, -10, -0.8, 2.6, -7.6, 0.8, c).b(-1.5, -11.1, -0.8, 1.5, -6.4, 0.8, c);
				b.eyes("shiny", 1, -9.6, -0.9, 0.9, BLACK).b(-0.8, -7.9, -1.05, 0.8, -7.5, -0.8, WHITE).p(0.8, -8.3, -1.05, 1.2, -7.8, -0.8, WHITE);
				b.b(-1.3, -6.9, -1.25, -0.2, -6.1, -0.7, RED).b(0.2, -6.9, -1.25, 1.3, -6.1, -0.7, RED).b(-0.3, -6.8, -1.3, 0.3, -6.2, -0.7, 0xFFFF6A70);
				return new Pet(b.l, Map.of("head", v(0, -6.6, 0)), 2f);
			}
			case "spider" -> {
				int c = 0xFF2E2438, l = 0xFF54406A;
				b.ball(0, -4.4, 2.6, 2.7, c);
				for (int i = 0; i < 3; i++) b.b(-1 + i * 0.35, -7.2 + i * 0.05, 1.6 + i * 0.9, 1 - i * 0.35, -6.8, 2.2 + i * 0.9, 0xFFFF3A4A);
				for (int s = -1; s <= 1; s += 2)
					for (int i = 0; i < 4; i++) {
						double z = -1.4 + i * 1, zz = z + (i - 1.5) * 1.1;
						for (int k = 0; k < 4; k++) b.b(s * (1.7 + k * 0.75) - 0.45, -4.6 - k * 0.7, z + (zz - z) * k / 4 - 0.28, s * (1.7 + k * 0.75) + 0.45, -4 - k * 0.7, z + (zz - z) * k / 4 + 0.28, l);
						b.b(s * 4.5 - 0.3, -7, zz - 0.28, s * 4.5 + 0.3, -3, zz + 0.28, c).b(s * 5 - 0.25, -3.2, zz - 0.25, s * 5 + 0.25, 0, zz + 0.25, c);
					}
				b.g("head").ball(0, -4.4, -1.7, 2, l).eyes("shiny", 0.85, -5.6, -3.65, 1.2, BLACK).p(1.5, -6.2, -3.2, 2, -5.7, -2.7, 0xFFFF3A4A).p(0.3, -3.6, -3.9, 0.8, -2.5, -3.4, WHITE);
				return new Pet(b.l, Map.of("head", v(0, -4.4, 0)), 3f);
			}
			case "pumpkin_pal" -> {
				int o = 0xFFF08A1E, d = 0xFFDC7412, g = 0xFFFFDC5A, gr = 0xFF4A7A22;
				b.b(-1.9, -1.4, -1.4, -0.7, 0, 0.8, gr).b(0.7, -1.4, -1.4, 1.9, 0, 0.8, gr);
				b.g("head").b(-3.4, -7, -1.5, 3.4, -1.2, 1.5, o).b(-1.5, -7, -3.4, 1.5, -1.2, 3.4, o).b(-2.7, -6.9, -2.7, 2.7, -1.3, 2.7, d);
				b.b(-0.5, -8.8, -0.5, 0.5, -6.8, 0.5, gr).b(0, -9.2, -0.45, 1.7, -8.5, 0.45, gr).b(-2, -7.6, -0.9, -0.3, -7.1, 0.9, 0xFF6AA83A);
				b.p(0.8, -5.4, -3.55, 2, -4.4, -2.6, g).p(1.1, -6, -3.55, 1.7, -5.2, -2.6, g).b(-1.6, -3.2, -3.55, 1.6, -2.5, -2.6, g).p(1.3, -3.8, -3.55, 2, -3, -2.6, g).b(-0.9, -3.3, -3.65, -0.3, -2.9, -3, d).b(0.3, -2.8, -3.65, 0.9, -2.4, -3, d);
				return new Pet(b.l, Map.of("head", v(0, -1.4, 0)), 2f);
			}
			case "shark" -> {
				int c = 0xFF5A86B8, l = 0xFFEAF2FA;
				b.b(-2, -5.8, -2.4, 2, -1.6, 3, c).b(-1.7, -3, -2.6, 1.7, -1.2, 2.6, l).b(-1.4, -5.2, 2.8, 1.4, -2.2, 5, c);
				b.b(-0.3, -7.2, 0, 0.3, -5.6, 2, c).b(-0.3, -8.4, 0.9, 0.3, -7, 2.3, c).p(1.8, -3, -0.8, 3.6, -2.4, 0.8, c).p(3.2, -2.7, -0.1, 4.4, -2.2, 1.1, c);
				b.g("tail").b(-0.5, -4.6, 4.8, 0.5, -3, 6.8, c).b(-0.3, -7, 6, 0.3, -3.8, 7.4, c).b(-0.3, -3.6, 6, 0.3, -1.6, 7.2, c);
				b.g("head").b(-2.1, -6.2, -6, 2.1, -3.2, -2, c).b(-1.4, -5.8, -7.2, 1.4, -3.6, -5.8, c).b(-1.8, -3.4, -5.8, 1.8, -1.8, -2, l).eyes("shiny", 1.6, -5.4, -6.02, 0.9, BLACK);
				for (int i = 0; i < 5; i++) b.b(-1.6 + i * 0.7, -3.4, -5.95, -1.2 + i * 0.7, -2.8, -5.6, 0xFFFFFFFF);
				return new Pet(b.l, Map.of("head", v(0, -4, -2.2), "tail", v(0, -3.8, 4.8)), 5f);
			}
			case "whale" -> {
				int c = 0xFF3A78D0, l = 0xFFDCEBFF;
				b.b(-3, -6, -3.4, 3, -1.4, 3, c).b(-2.4, -6.8, -2.6, 2.4, -5.6, 2.2, c).b(-2.7, -2.2, -3.6, 2.7, -0.8, 2.4, l).b(-2, -5.2, 2.8, 2, -1.8, 5, c).p(2.8, -3.2, -1, 4.6, -2.5, 1, c);
				for (int i = 0; i < 4; i++) b.b(-2.2 + i * 1.3, -2, -3.75, -1.7 + i * 1.3, -0.9, -3.4, 0xFF9ABCE8);
				b.l.addAll(eyesBody(2, -4.8, -3.42, 1.1));
				b.g("tail").b(-0.9, -4.6, 4.8, 0.9, -3, 6.6, c).p(0.3, -5.2, 6.2, 3, -4.5, 7.8, c);
				b.g("earL").b(-0.25, -9, -0.4, 0.25, -6.6, 0.1, 0xFF8AD8FF).b(-1.5, -9.6, -0.4, -0.2, -9, 0.1, 0xFFB8ECFF).b(-1.9, -9.2, -0.4, -1.4, -8.2, 0.1, 0xFFB8ECFF);
				b.g("earR").b(0.2, -9.6, -0.4, 1.5, -9, 0.1, 0xFFB8ECFF).b(1.4, -9.2, -0.4, 1.9, -8.2, 0.1, 0xFFB8ECFF);
				return new Pet(b.l, Map.of("tail", v(0, -3.8, 4.8), "earL", v(0, -6.8, 0), "earR", v(0, -6.8, 0)), 3f);
			}
			case "squirrel" -> {
				int c = 0xFFB85A24, l = 0xFFF6E2C4;
				b.b(-1.7, -5.8, -1.6, 1.7, -1, 1.8, c).b(-1.2, -5.2, -1.85, 1.2, -1.4, -1.4, l).p(0.4, -1.4, -2.2, 1.8, 0, 0.8, c).p(1.2, -4.6, -2.8, 2, -3.7, -1, c);
				b.b(-0.8, -4.6, -3.4, 0.8, -3.2, -2, 0xFF9A6A34).b(-0.95, -5.1, -3.5, 0.95, -4.4, -1.9, 0xFF6A4420);
				b.g("tail").b(-1.3, -4, 1.6, 1.3, -1, 3.6, c).b(-1.6, -8.4, 2.6, 1.6, -2.4, 4.8, c).b(-1.5, -10.8, 2.2, 1.5, -8, 4.6, c).b(-1.3, -11.2, 1.2, 1.3, -9.4, 3.2, 0xFFE08A48).b(-0.7, -9, 4.5, 0.7, -3.4, 5.1, 0xFFE08A48);
				b.g("head").b(-2, -10, -3.4, 2, -6, 0.4, c).b(-1.1, -7.8, -4.4, 1.1, -6.2, -3, l).b(-0.4, -8, -4.65, 0.4, -7.4, -4.2, BLACK).eyes("shiny", 1.2, -9.2, -3.42, 1, BLACK).p(0.9, -11.6, -1.8, 1.9, -9.8, -1, c).p(1.1, -12.4, -1.7, 1.6, -11.4, -1.1, 0xFF8A3E14);
				return new Pet(b.l, Map.of("head", v(0, -6, -1), "tail", v(0, -2.4, 1.8)), 2.4f);
			}
			case "lion" -> {
				int c = 0xFFE8B050, m = 0xFFA85A1E, l = 0xFFFFE6B4;
				b.b(-2, -6.4, -2.8, 2, -2.4, 4, c).legs(2, -2.6, 2.4, 2.6, c);
				b.g("tail").b(-0.4, -6, 3.8, 0.4, -5.2, 7.4, c).b(-0.9, -6.5, 7.2, 0.9, -4.7, 8.8, m);
				b.g("head");
				for (int i = 0; i < 12; i++) {
					double a = i * Math.PI / 6;
					b.b(Math.cos(a) * 2.9 - 1.15, -8.4 + Math.sin(a) * 2.9 - 1.15, -4.2, Math.cos(a) * 2.9 + 1.15, -8.4 + Math.sin(a) * 2.9 + 1.15, -2, i % 2 == 0 ? m : 0xFFC06E28);
				}
				b.b(-2.2, -10.6, -6.4, 2.2, -6.4, -2.6, c).b(-1.3, -8.2, -7.6, 1.3, -6.5, -6, l).b(-0.55, -8.5, -7.9, 0.55, -7.7, -7.3, 0xFF5A2A1A).eyes("shiny", 1.3, -9.9, -6.42, 1.1, BLACK).p(1.4, -12, -4.6, 2.6, -10.6, -3.8, c);
				return new Pet(b.l, Map.of("head", v(0, -7.4, -2.6), "tail", v(0, -5.6, 3.9)), 3f);
			}
			case "alien" -> {
				int c = 0xFF7AE05A, d = 0xFF4AA83A, s = 0xFF6A5AE0;
				b.b(-1.4, -5, -1, 1.4, -1.6, 1, s).p(0.3, -1.8, -0.8, 1.3, 0, 0.8, d).p(1.3, -4.8, -0.6, 2.2, -2.2, 0.6, c).b(-0.6, -4.2, -1.2, 0.6, -3, -0.9, 0xFFFFE06A);
				b.g("head").b(-2.9, -10.6, -2, 2.9, -6.4, 2, c).b(-2.2, -11.4, -1.8, 2.2, -5.4, 1.8, c).b(-2.1, -10.4, -2.5, 2.1, -6.4, 2.4, c);
				b.p(0.5, -9.4, -2.8, 2, -7.2, -2.2, BLACK).p(0.7, -9.1, -2.95, 1.2, -8.5, -2.7, 0xFFFFFFFF).b(-0.6, -6.2, -2.5, 0.6, -5.9, -1.8, d);
				b.p(1, -13, -0.2, 1.4, -11.2, 0.2, d).ball(1.2, -13.5, 0, 0.7, 0xFFFF6AD8).ball(-1.2, -13.5, 0, 0.7, 0xFFFF6AD8);
				return new Pet(b.l, Map.of("head", v(0, -5.4, 0)), 2f);
			}
			case "cactus_pal" -> {
				int g = 0xFF4AA04A, l = 0xFF7AD06A;
				b.b(-2.1, -2.6, -2.1, 2.1, 0, 2.1, 0xFFC8683A).b(-2.5, -3.4, -2.5, 2.5, -2.4, 2.5, 0xFFD87A48);
				b.g("head").b(-1.9, -10.4, -1.9, 1.9, -3, 1.9, g);
				for (int i = -1; i <= 1; i++) b.b(i * 1.2 - 0.18, -10.3, -2.02, i * 1.2 + 0.18, -3.4, 2.02, l);
				b.b(1.7, -6.4, -0.7, 3.8, -5.2, 0.7, g).b(2.8, -8.4, -0.7, 4, -5.4, 0.7, g).b(-3.6, -7.4, -0.7, -1.7, -6.2, 0.7, g).b(-3.8, -9, -0.7, -2.6, -6.4, 0.7, g);
				b.eyes("cute", 0.9, -8.2, -2.05, 1.1, BLACK).p(1, -6.7, -2.1, 1.6, -6.2, -1.9, 0xFFFF9AB0).b(-0.4, -6.6, -2.1, 0.4, -6.3, -1.9, 0xFF2A5A2A);
				b.b(-1.4, -11, -0.5, 1.4, -10.4, 0.5, 0xFFFF7AB8).b(-0.5, -11, -1.4, 0.5, -10.4, 1.4, 0xFFFF7AB8).b(-0.5, -11.4, -0.5, 0.5, -10.8, 0.5, 0xFFFFE07A);
				return new Pet(b.l, Map.of("head", v(0, -3, 0)), 2f);
			}
			default -> {
				return null;
			}
		}
	}

	private static List<Box> eyesBody(double gap, double top, double z, double size) {
		List<Box> out = new ArrayList<>();
		for (Box b : PetModels.eyes("shiny", (float) gap, (float) top, (float) z, (float) size, BLACK)) out.add(new Box("body", b.x0(), b.y0(), b.z0(), b.x1(), b.y1(), b.z1(), b.color()));
		return out;
	}
}
