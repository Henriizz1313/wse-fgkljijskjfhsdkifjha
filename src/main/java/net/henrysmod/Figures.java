package net.henrysmod;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import net.henrysmod.Models.Util;

/**
 * Eigene 3D-Figuren, die den Skin ersetzen. Jede Figur besteht aus sechs Teilen, die sich wie der normale Körper bewegen.
 * Maße in Pixeln: Kopf x -4..4, y -8..0; Körper y 0..12; Arme und Beine um ihre Mitte; vorne = -z, oben = -y.
 */
public final class Figures {
	public static final String[] PARTS = {"head", "body", "rarm", "larm", "rleg", "lleg"};

	public record Theme(String id, String name, int color) {}

	public static final Theme[] THEMES = {
		new Theme("held", "Helden", 0xFFFFC83A), new Theme("crew", "Weltraum-Crew", 0xFF6FD6FF), new Theme("schurke", "Schurken", 0xFFB46BFF),
		new Theme("robo", "Roboter", 0xFF9FB4C8), new Theme("tier", "Tiere", 0xFFFF9A5A), new Theme("fantasy", "Fantasy", 0xFF6BE08A), new Theme("lustig", "Lustig", 0xFFFF7AC0), new Theme("grusel", "Grusel", 0xFF8CFF9A)};

	/** Eine Figur; gebaut wird sie erst, wenn sie gebraucht wird. */
	public static final class Figure {
		public final String id, name, theme;
		private final Consumer<F> maker;
		private Map<String, Models.Model> parts;

		private Figure(String id, String name, String theme, Consumer<F> maker) {
			this.id = id;
			this.name = name;
			this.theme = theme;
			this.maker = maker;
		}

		synchronized Map<String, Models.Model> parts() {
			if (parts == null) {
				F f = new F();
				maker.accept(f);
				Map<String, Models.Model> m = new LinkedHashMap<>();
				for (String p : PARTS) if (f.p.containsKey(p)) m.put(p, f.p.get(p).done());
				parts = m;
			}
			return parts;
		}

		/** Alle Teile zusammengesetzt (für Vorschau-Bilder ohne Welt). */
		public List<Models.Box> boxes() {
			List<Models.Box> l = new ArrayList<>();
			parts().forEach((p, m) -> {
				float x = p.equals("rarm") ? -5 : p.equals("larm") ? 5 : p.equals("rleg") ? -2 : p.equals("lleg") ? 2 : 0, y = p.endsWith("arm") ? 2 : p.endsWith("leg") ? 12 : 0;
				for (Models.Box b : m.boxes()) l.add(new Models.Box("main", b.x0() + x, b.y0() + y, b.z0(), b.x1() + x, b.y1() + y, b.z1(), b.color(), b.flags()));
			});
			return l;
		}
	}

	private static final Map<String, Figure> ALL = new LinkedHashMap<>();

	private Figures() {
	}

	public static List<Figure> all() {
		return new ArrayList<>(ALL.values());
	}

	public static Figure find(String id) {
		return id == null ? null : ALL.get(id);
	}

	// ============================================================ Baukasten
	/** Ein Arm oder Bein: x zählt von der Mitte, negativ = außen; wird für die andere Seite gespiegelt. */
	private record L(Models.B b, float off, int m) {
		L b(double x0, double y0, double z0, double x1, double y1, double z1, int c) {
			return put(x0, y0, z0, x1, y1, z1, c, false);
		}

		L gl(double x0, double y0, double z0, double x1, double y1, double z1, int c) {
			return put(x0, y0, z0, x1, y1, z1, c, true);
		}

		private L put(double x0, double y0, double z0, double x1, double y1, double z1, int c, boolean glow) {
			float a = (float) (m > 0 ? x0 : -x1) + off, e = (float) (m > 0 ? x1 : -x0) + off;
			if (glow) b.gl(a, (float) y0, (float) z0, e, (float) y1, (float) z1, col(c));
			else b.b(a, (float) y0, (float) z0, e, (float) y1, (float) z1, col(c));
			return this;
		}
	}

	private static int col(int c) {
		return 0xFF000000 | c;
	}

	/** Dunkler (k kleiner 0) oder heller (k größer 0). */
	private static int sh(int c, double k) {
		return Util.mixColor(col(c), k < 0 ? 0xFF000000 : 0xFFFFFFFF, (float) Math.abs(k));
	}

	private static final int DARK = 0x23232C, WHITE = 0xF4F2EE, GOLD = 0xF2B93B, STEEL = 0xAEB7C4, SKIN = 0xE8B48C, TAN = 0xB97F56, BROWN = 0x6B4429;

	private static final class F {
		final Map<String, Models.B> p = new LinkedHashMap<>();
		String part = "head";

		Models.B at(String n) {
			part = n;
			return p.computeIfAbsent(n, k -> new Models.B());
		}

		F on(String n) {
			at(n).main();
			return this;
		}

		F grp(String g, double x, double y, double z) {
			at(part).grp(g, (float) x, (float) y, (float) z);
			return this;
		}

		F b(double x0, double y0, double z0, double x1, double y1, double z1, int c) {
			at(part).b((float) x0, (float) y0, (float) z0, (float) x1, (float) y1, (float) z1, col(c));
			return this;
		}

		F gl(double x0, double y0, double z0, double x1, double y1, double z1, int c) {
			at(part).gl((float) x0, (float) y0, (float) z0, (float) x1, (float) y1, (float) z1, col(c));
			return this;
		}

		F pair(double x0, double y0, double z0, double x1, double y1, double z1, int c) {
			return b(x0, y0, z0, x1, y1, z1, c).b(-x1, y0, z0, -x0, y1, z1, c);
		}

		F gpair(double x0, double y0, double z0, double x1, double y1, double z1, int c) {
			return gl(x0, y0, z0, x1, y1, z1, c).gl(-x1, y0, z0, -x0, y1, z1, c);
		}

		F arms(Consumer<L> f) {
			f.accept(new L(at("rarm").main(), -1, 1));
			f.accept(new L(at("larm").main(), 1, -1));
			return this;
		}

		F legs(Consumer<L> f) {
			f.accept(new L(at("rleg").main(), 0, 1));
			f.accept(new L(at("lleg").main(), 0, -1));
			return this;
		}

		/** Muster aus Zeichen auf eine Vorderseite legen; pal = Zeichen und Farbe im Wechsel, Großbuchstaben leuchten. */
		F pix(double cx, double cy, double z, double s, String rows, Object... pal) {
			String[] r = rows.split("/");
			double x0 = cx - r[0].length() * s / 2, y0 = cy - r.length * s / 2;
			for (int j = 0; j < r.length; j++) for (int i = 0; i < r[j].length(); ) {
				char ch = r[j].charAt(i);
				int e = i;
				while (e < r[j].length() && r[j].charAt(e) == ch) e++;
				for (int k = 0; k < pal.length; k += 2) if ((char) pal[k] == ch) {
					int c = (int) pal[k + 1];
					if (Character.isUpperCase(ch)) gl(x0 + i * s, y0 + j * s, z - 0.24, x0 + e * s, y0 + (j + 1) * s, z, c);
					else b(x0 + i * s, y0 + j * s, z - 0.24, x0 + e * s, y0 + (j + 1) * s, z, c);
				}
				i = e;
			}
			return this;
		}

		// ---------------- Körper
		F skull(int c) {
			return on("head").b(-4, -8, -4, 4, 0, 4, c);
		}

		F torso(int main, int side) {
			on("body").b(-4, 0, -2, 4, 12, 2, main);
			return b(-4.2, 0.6, -2.2, -2.4, 9, 2.2, side).b(2.4, 0.6, -2.2, 4.2, 9, 2.2, side);
		}

		/** Muskeln und Brust: gibt der Figur Tiefe. */
		F chest(int c) {
			on("body");
			return pair(0.15, 0.9, -2.75, 3.7, 4.4, -1.6, c).pair(0.2, 5, -2.4, 2.1, 6.8, -1.6, sh(c, -.08)).pair(0.2, 7.1, -2.4, 2, 8.9, -1.6, sh(c, -.08));
		}

		F belt(int c, int buckle) {
			on("body");
			return b(-4.3, 9.6, -2.35, 4.3, 11.2, 2.35, c).b(-1.3, 9.3, -2.8, 1.3, 11.5, -2.2, buckle);
		}

		F arm(int up, int glove) {
			return arms(l -> l.b(-2, -2, -2, 2, 6.4, 2, up).b(-2.2, 6.2, -2.2, 2.2, 10.1, 2.2, glove).b(-2.45, 5.6, -2.45, 2.45, 6.6, 2.45, sh(glove, .18)));
		}

		F leg(int up, int boot) {
			return legs(l -> l.b(-2, 0, -2, 2, 8, 2, up).b(-2.15, 7.4, -2.2, 2.15, 12, 2.2, boot).b(-2.15, 10.4, -3, 2.15, 12, -1.8, boot).b(-2.4, 7, -2.4, 2.4, 8, 2.4, sh(boot, .18)));
		}

		F pads(int c, int edge) {
			return arms(l -> l.b(-2.9, -3, -2.6, 2.1, -0.4, 2.6, c).b(-3.1, -0.7, -2.8, 2.2, 0.2, 2.8, edge));
		}

		/** Weich hinterher wehender Umhang; verschwindet, wenn ein Cape oder eine Elytra getragen wird. */
		F cape(int c, int lining, double len) {
			on("body").b(-4.3, -0.4, 1.6, 4.3, 0.9, 2.7, sh(c, .12)).grp("cape", 0, 0.4, 2.3);
			int n = 5;
			for (int i = 0; i < n; i++) {
				double y0 = 0.4 + len * i / n, y1 = 0.4 + len * (i + 1) / n, w = 4.1 + i * 0.28;
				b(-w, y0, 2.35, w, y1 + 0.2, 2.8, sh(c, i % 2 * -.05)).b(-w + 0.3, y0, 2.15, w - 0.3, y1, 2.4, lining);
			}
			return this;
		}

		// ---------------- Gesicht
		/** Zwei Augen: weiß mit Pupille. */
		F eyes(int iris) {
			return on("head").pair(1, -4.4, -4.25, 3, -2.8, -3.9, 0xFFFFFF).pair(1, -4.4, -4.36, 2, -2.8, -4.2, iris);
		}

		F bigEyes(int iris) {
			return on("head").pair(0.9, -5, -4.3, 3.2, -2.4, -3.9, 0xFFFFFF).pair(1, -4.6, -4.45, 2.4, -2.6, -4.2, iris).pair(1.2, -4.5, -4.55, 1.7, -3.9, -4.4, 0xFFFFFF);
		}

		F glowEyes(int c) {
			return on("head").gpair(1, -4.5, -4.4, 3.2, -3.1, -3.9, c);
		}

		F mouth(int c, double w) {
			return on("head").b(-w / 2, -1.6, -4.2, w / 2, -1, -3.9, c);
		}

		F brows(int c) {
			return on("head").pair(0.8, -5.4, -4.35, 3.2, -4.8, -3.9, c);
		}

		F nose(int c) {
			return on("head").b(-0.6, -3, -4.7, 0.6, -1.9, -3.9, c);
		}

		F hair(int c, String art) {
			on("head");
			int d = sh(c, -.14), h = sh(c, .14);
			b(-4.35, -8.7, -4.3, 4.35, -6.4, 4.35, c).b(-4.35, -6.8, 0, 4.35, -2.6, 4.4, d);
			switch (art) {
				case "zacken" -> {
					for (int i = 0; i < 5; i++) b(-4 + i * 1.7, -10.6 - (i % 2) * 1.1, -3.6 + i % 2, -2.6 + i * 1.7, -8, 0.4 + i % 2, i % 2 == 0 ? h : c);
					for (int i = 0; i < 4; i++) b(-3.4 + i * 1.8, -10 - (i % 2), 0.6, -1.9 + i * 1.8, -8, 3.6, d);
					b(-4.5, -7.4, -4.7, -1.4, -5.6, -4, c).b(0.6, -7.2, -4.7, 4.4, -6, -4, h);
				}
				case "lang" -> b(-4.6, -6.8, -2, -3.8, 1.5, 4.2, c).b(3.8, -6.8, -2, 4.6, 1.5, 4.2, c).b(-4.2, -4, 3.6, 4.2, 3.5, 4.8, d).b(-4.5, -7.2, -4.7, 1.2, -5.7, -4, h).b(2, -7.2, -4.7, 4.5, -5.2, -4, c);
				case "zopf" -> {
					b(-4.5, -7.3, -4.7, 4.5, -6, -4, h).b(-1.4, -7.2, 4, 1.4, -5, 6, c).grp("tail", 0, -6, 5);
					b(-1.2, -6, 4.8, 1.2, -1, 6.6, c).b(-1, -1.2, 5, 1, 2.6, 6.4, d);
					on("head");
				}
				case "kamm" -> {
					for (int i = 0; i < 6; i++) b(-0.9, -11.6 + Math.abs(i - 2) * .7, -4 + i * 1.5, 0.9, -8, -2.6 + i * 1.5, i % 2 == 0 ? c : h);
				}
				default -> b(-4.5, -7.4, -4.7, 4.5, -6.1, -4, c).b(-4.5, -6.5, -4.2, -3.8, -4, 1, c).b(3.8, -6.5, -4.2, 4.5, -4, 1, c);
			}
			return this;
		}

		/** Augenmaske. */
		F mask(int c, int eye) {
			return on("head").b(-4.25, -5.3, -4.3, 4.25, -2.6, 0.5, c).gpair(1, -4.6, -4.5, 3.1, -3.4, -4, eye);
		}

		F hood(int c, int in) {
			on("head").b(-4.8, -9, -4.2, 4.8, -7.4, 4.8, c).b(-4.8, -8, -4.4, -3.8, 0.4, 4.8, c).b(3.8, -8, -4.4, 4.8, 0.4, 4.8, c).b(-4.6, -8, 3.8, 4.6, 0.6, 5, sh(c, -.1));
			return b(-4.9, -9.1, -4.9, 4.9, -7.2, -3.9, sh(c, .1)).b(-2, -10, 0, 2, -8.6, 4.6, sh(c, -.06)).b(-3.9, -7.3, -4.12, 3.9, -5.9, -3.9, in);
		}

		F horns(int c, double up) {
			on("head");
			return pair(3.6, -8.4, -1.4, 5.6, -6.6, 0.6, c).pair(4.9, -8.6 - up * .5, -1.2, 6.3, -7.2, 0.4, sh(c, .08)).pair(5.3, -8.6 - up, -1, 6.3, -8 - up * .4, 0.2, sh(c, .2));
		}

		/** Ohren: spitz (Fuchs, Katze), rund (Bär) oder lang (Hase). */
		F ears(int c, int in, String art) {
			on("head");
			return switch (art) {
				case "rund" -> pair(2.4, -10.4, -1.2, 5, -7.4, 0.8, c).pair(3, -9.7, -1.5, 4.4, -8, -1, in);
				case "lang" -> pair(1, -15, -0.8, 3.4, -7.6, 0.9, c).pair(1.6, -14, -1.1, 2.8, -8.4, -0.6, in);
				default -> pair(1.7, -9.6, -1.3, 4.3, -7.6, 0.5, c).pair(2.3, -11, -1.1, 3.9, -9.4, 0.3, c).pair(2.8, -12, -0.9, 3.7, -10.8, 0.1, sh(c, -.2)).pair(2.4, -10, -1.6, 3.6, -8.2, -1.1, in);
			};
		}

		F snout(int c, int nose, double w, double len) {
			return on("head").b(-w / 2, -3.4, -4 - len, w / 2, -0.4, -3.6, c).b(-0.9, -3.8, -4.4 - len, 0.9, -2.5, -3.4 - len, nose);
		}

		/** Schwanz aus n Gliedern. */
		F tail(int c, int tip, int n, double thick, double up) {
			on("body").grp("tail", 0, 10, 2);
			for (int i = 0; i < n; i++) {
				double k = i / (double) Math.max(1, n - 1), t = thick * (0.72 + 0.5 * Math.sin(Math.PI * Math.min(1, k + .15))), y = 10 - up * i, z = 1.8 + i * thick * 0.8;
				b(-t / 2, y - t / 2, z, t / 2, y + t / 2, z + thick, i >= n - Math.max(1, n / 3) ? tip : c);
			}
			return on("body");
		}

		/** Flügel aus Federn oder Haut. */
		F wings(int c, int c2, boolean glow) {
			for (int side = -1; side <= 1; side += 2) {
				on("body").grp(side < 0 ? "wingR" : "wingL", side * 1.5, 2.5, 2.2);
				for (int i = 0; i < 6; i++) {
					double x = side * (1.6 + i * 1.75), y = 1.6 - i * 0.9, len = 9.5 - i * 0.7, a = Math.min(x, x + side * 1.8), e = Math.max(x, x + side * 1.8);
					b(a, y, 2.2, e, y + 2.2, 3.1, c);
					if (glow) gl(a + .1, y + 2, 2.4, e - .1, y + len, 2.9, i % 2 == 0 ? c2 : sh(c2, .18));
					else b(a + .1, y + 2, 2.4, e - .1, y + len, 2.9, i % 2 == 0 ? c2 : sh(c2, .12));
				}
			}
			return on("body");
		}

		/** Tierkörper: Bauch heller, Pfoten. */
		F fur(int c, int belly, int paw) {
			on("body").b(-4, 0, -2, 4, 12, 2, c).b(-2.7, 1.4, -2.4, 2.7, 11, -1.8, belly);
			arms(l -> l.b(-2, -2, -2, 2, 7.4, 2, c).b(-2.15, 7, -2.15, 2.15, 10.1, 2.15, paw));
			return legs(l -> l.b(-2, 0, -2, 2, 9, 2, c).b(-2.15, 9, -2.9, 2.15, 12, 2.15, paw));
		}
	}

	private static void add(String theme, String id, String name, Consumer<F> f) {
		ALL.put(id, new Figure(id, name, theme, f));
	}

	// ============================================================ Helden (alles eigene Entwürfe)
	private static F hero(F f, int main, int second, int glove, int boot, int trim) {
		return f.torso(main, second).chest(sh(main, .06)).belt(trim, sh(trim, .3)).arm(main, glove).leg(second, boot);
	}

	static {
		add("held", "blitzfaust", "Blitzfaust", f -> {
			hero(f, 0x2B3A8C, 0x1D2559, GOLD, GOLD, GOLD).skull(SKIN).mask(0x2B3A8C, 0xFFF27A).mouth(0x8A4B3A, 2.4).hair(0xFFE04A, "zacken");
			f.on("body").pix(0, 4.4, -2.75, .72, "...yy/..yy./.yyyy/..yy./.yy../yy...", 'y', 0xFFE04A);
			f.arms(l -> l.gl(-2.5, 7.2, -2.5, 2.5, 7.8, 2.5, 0x8FE8FF).gl(-2.5, 8.6, -2.5, 2.5, 9.1, 2.5, 0x8FE8FF)).legs(l -> l.gl(-2.35, 9, -2.4, 2.35, 9.5, 2.4, 0x8FE8FF));
		});
		add("held", "frostwaechterin", "Frostwächterin", f -> {
			hero(f, 0xBFE6F7, 0x5AA6D6, 0xE9F8FF, 0x3F7FB8, 0x3F7FB8).skull(0xF0CDB4).eyes(0x2E8FD0).mouth(0xC06A6A, 1.8).hair(0x2B3558, "kurz").cape(0x7CC4EA, 0xDDF3FF, 15);
			f.on("head").b(-4.6, -7, -4.6, 4.6, -6, 4.6, 0x3F7FB8);
			for (int i = 0; i < 5; i++) f.gl(-3.4 + i * 1.5, -9.6 - (i == 2 ? 2 : i % 2), -4.8, -2.5 + i * 1.5, -6.6, -4, 0x9BE8FF);
			f.arms(l -> l.b(-2.8, -2.8, -2.4, 1.6, 0, 2.4, 0x9ED8F2).gl(-3.8, -5.4, -0.8, -2.4, -1, 0.8, 0x9BE8FF).gl(-2.4, -4.6, -1.8, -1.2, -2, -0.4, 0xC9F4FF));
		});
		add("held", "magmaris", "Magmaris", f -> {
			f.torso(0x3A2A2A, 0x2A1E20).chest(0x4A3432).belt(0x1E1618, 0xFF8A2A).arm(0x3A2A2A, 0x2A1E20).leg(0x3A2A2A, 0x2A1E20).skull(0x3A2A2A).glowEyes(0xFFD24A);
			f.on("head").pix(0, -4, -4, 1, "O..O..O./..O..O../......../......../...OO.../.O.OO.O./..O..O..", 'O', 0xFF6A1A);
			for (int i = 0; i < 7; i++) f.gl(-3.6 + i * 1.1, -9 - (i * 5 % 4), -2 + i % 3 * 1.6, -2.6 + i * 1.1, -7.8, -.8 + i % 3 * 1.6, i % 2 == 0 ? 0xFF6A1A : 0xFFC23A);
			f.on("body").pix(0, 4.6, -2.8, .8, "O......O/.OO..OO./...OO.../..O..O../.O...OO./O...O...", 'O', 0xFF6A1A);
			f.pads(0x2A1E20, 0xFF7A1F).arms(l -> l.gl(-2.35, 2, -2.35, 2.2, 2.6, 2.2, 0xFF6A1A).gl(-2.4, 7.6, -2.4, 0.4, 8.3, 0, 0xFFA02A)).legs(l -> l.gl(-2.2, 3, -2.2, 2.2, 3.5, 1, 0xFF6A1A));
		});
		add("held", "sturmfalke", "Sturmfalke", f -> {
			hero(f, 0xB8432F, 0x3B2A24, 0x3B2A24, 0xF0C060, 0xF0C060).skull(TAN).eyes(0x3A2A1A).mouth(0x7A3B2A, 2).hair(0x3A241A, "kurz").wings(0x8A2F22, 0xE8A03C, false);
			f.on("head").b(-4.4, -6.6, -4.5, 4.4, -5.2, 4.5, 0x3B2A24).pair(.5, -7.5, -5, 3.6, -5, -4.2, GOLD).pair(1, -7, -5.2, 3.1, -5.5, -4.9, 0x9BE0FF);
			f.on("body").pix(0, 3.8, -2.8, .8, "w.....w/ww...ww/.wwwww./..www../...w...", 'w', 0xF0C060);
		});
		add("held", "kometa", "Kapitän Komet", f -> {
			hero(f, 0xF1EFF7, 0x6A3FC0, 0x6A3FC0, 0x6A3FC0, GOLD).skull(0xF1EFF7).cape(0x4B2A94, 0xFF9FD8, 16);
			f.on("head").b(-4.3, -8.4, -4.2, 4.3, -5.6, 4.4, 0x6A3FC0).gl(-3.6, -5.4, -4.5, 3.6, -3, -3.9, 0xFFD6F2).b(-.7, -10.4, -4.4, .7, -7, 4, GOLD).pair(4, -5.4, -1.4, 5, -2.6, 1.4, GOLD);
			f.on("body").pix(0, 4, -2.8, .7, "...G.../..GGG../GGGGGGG/.GGGGG./.GG.GG./G.....G", 'G', 0xFFD94A);
			f.pads(0x6A3FC0, GOLD);
		});
		add("held", "schattenpfote", "Schattenpfote", f -> {
			hero(f, 0x2C2740, 0x1C1828, 0x4A3F70, 0x1C1828, 0x7E5BD6).skull(0x1C1828).hood(0x3A3158, 0x14111E).glowEyes(0xC79BFF).cape(0x2A2342, 0x5A4696, 13);
			f.on("body").b(-4.5, -0.6, -2.7, 4.5, 1.2, 2.7, 0x4A3F70).pix(0, 5, -2.8, .7, "V.V.V/V.V.V/...../.VVV./VVVVV/.VVV.", 'V', 0xA06BFF);
			f.arms(l -> l.gl(-1.8, 9.8, -2.2, -1.2, 12.4, -1.4, 0xC79BFF).gl(-.3, 9.8, -2.2, .3, 12.8, -1.4, 0xC79BFF).gl(1.2, 9.8, -2.2, 1.8, 12.4, -1.4, 0xC79BFF));
		});
		add("held", "waldhueter", "Waldhüter", f -> {
			hero(f, 0x3F7A3A, 0x6B4A2B, 0x6B4A2B, 0x4A331E, 0x8A5E34).skull(0x9CCB7A).eyes(0x2F5A22).mouth(0x4F7A3A, 2.2).nose(0x86B566);
			f.on("head").b(-4.4, -8.8, -4.4, 4.4, -6.6, 4.4, 0x3F7A3A);
			for (int i = 0; i < 9; i++) f.b(-4.6 + i * 1.05, -10.4 - i * 7 % 3, -3.6 + i * 5 % 7, -2.8 + i * 1.05, -8.2, -1.8 + i * 5 % 7, i % 3 == 0 ? 0x5FA84A : i % 3 == 1 ? 0x3F7A3A : 0x82C75E);
			f.gl(2.6, -10.2, -4.8, 4.2, -8.6, -3.4, 0xFFB3D9).on("body").pix(0, 4, -2.8, .7, "...l.../..lll../.lllll./.llbll./..lbl../...b...", 'l', 0x9BE06A, 'b', 0x4A331E);
			f.pads(0x5FA84A, 0x3F7A3A).cape(0x4F8F45, 0x8CCB62, 12);
		});
		add("held", "titanfaust", "Titanfaust", f -> {
			f.torso(0x9C3B4A, 0x5C2230).chest(0xB14A58).belt(0x2B2B34, STEEL).leg(0x5C2230, 0x2B2B34).skull(TAN).hair(0x2A1B16, "kamm").mask(0x5C2230, 0xFFFFFF).mouth(0x6B3324, 2.6);
			f.arms(l -> l.b(-2.2, -2, -2.1, 2.1, 4, 2.1, TAN).b(-3.1, 3.4, -3, 2.7, 10.6, 3, STEEL).b(-3.4, 4.4, -3.3, 3, 5.6, 3.3, 0x5C6470).b(-3.4, 8.6, -3.3, 3, 9.4, 3.3, 0x5C6470).gl(-1.5, 6, -3.4, 1.3, 8.2, -2.9, 0xFF6A5A).b(-3, -3, -2.7, 2.2, -.2, 2.7, 0x9C3B4A));
		});
		add("held", "prisma", "Prisma", f -> {
			hero(f, 0xF6F2FF, 0xD9CCF2, 0xF6F2FF, 0xD9CCF2, 0xE59BE8).skull(0xF2C8B0).bigEyes(0x9A4FD0).mouth(0xD06A8A, 1.8).hair(0xFF8AC0, "lang");
			int[] r = {0xFF6B6B, 0xFFB04A, 0xFFE85A, 0x6BE08A, 0x5AB8FF, 0xA77BFF};
			for (int i = 0; i < 6; i++) {
				int c = r[i];
				double y = 1.4 + i * .95;
				f.on("body").gl(-3.4 + i * .5, y, -2.95, 3.4 - i * .5, y + .8, -2.6, c);
				double q = 1 + i * 1.3;
				f.arms(l -> l.gl(-2.2, q, -2.2, -1.8, q + .9, 2.2, c)).legs(l -> l.gl(-2.2, q, -2.2, -1.8, q + .9, 2.2, c));
			}
			f.on("head").gl(-.8, -11, -4.6, .8, -7.4, -3.4, 0xFFFFFF).gpair(1.6, -9.8, -4.5, 2.7, -7.2, -3.5, 0xBFE8FF);
		});
		add("held", "aqualis", "Aqualis", f -> {
			hero(f, 0x1F8C8C, 0x13575F, 0xF0A05A, 0x13575F, 0xF0D08A).skull(0x8FD6C4).eyes(0x0F4A52).mouth(0x3F8F86, 2);
			f.on("head").b(-4.4, -8.6, -4.4, 4.4, -6, 4.4, 0x13575F).b(-.5, -12, -3, .5, -8, 4, 0xF0A05A).b(-.5, -10, 3.6, .5, -3, 6, 0xF0A05A).pair(4, -6, -.8, 6.2, -1.6, .2, 0xF0A05A).pair(5.4, -5, -.6, 7, -2.8, 0, 0xFFC78A);
			f.on("body").pix(0, 4.4, -2.8, .7, ".C...C./C.C.C.C/......./.C...C./C.C.C.C", 'C', 0x8FF5F0);
			f.arms(l -> l.b(-3.4, 2, -.3, -2, 8, .6, 0xF0A05A)).legs(l -> l.b(-2.6, 10.8, -5, 2.6, 12, -2, 0xF0A05A).b(-.3, 3, 2, .3, 9, 3.6, 0xF0A05A));
		});
		add("held", "gluthfeder", "Glutfeder", f -> {
			hero(f, 0xD8452A, 0x8C1F24, 0xFFB53A, 0xFFB53A, 0xFFB53A).skull(0xF0C09A).mask(0x8C1F24, 0xFFE98A).mouth(0xA84A3A, 2).hair(0xFF7A2A, "zacken").wings(0xD8452A, 0xFFA52A, true);
			f.on("body").pix(0, 4.2, -2.8, .7, "...Y.../..YY.../.YYYY../.YYOYY./YYOOYY./.YOOY..", 'Y', 0xFFC23A, 'O', 0xFF7A2A);
		});
		add("held", "bueffel", "Donnerbüffel", f -> {
			hero(f, 0x4A6FA8, 0x2E4670, BROWN, BROWN, 0xE8D9B8).skull(0x7A5236).horns(0xEFE3C8, 3).eyes(0x2A1B12).snout(0x9A7050, 0x2A1B12, 5.6, 1.6).pads(0x5A3A24, 0xE8D9B8);
			f.on("head").b(-4.6, -9.2, -4.6, 4.6, -6, 4.8, 0x4A2F1E).b(-2, -9.8, -5, 2, -5.6, -4, 0x5A3A24).b(-4.8, -7, 1, 4.8, 0, 5, 0x4A2F1E).b(-2, -.8, -5, 2, 1.8, -3, 0x4A2F1E);
			f.on("body").pix(0, 4, -2.8, .7, "..yyy/.yyy./yyyyy/..yy./.yy../.y...", 'y', 0xFFE04A);
		});

		// ======================================================== Schurken
		add("schurke", "doktorruss", "Doktor Ruß", f -> {
			f.torso(0x3F4A3A, 0x2C342A).belt(0x1E211C, 0xB4E04A).arm(0x3F4A3A, 0x1E211C).leg(0x2C342A, 0x1E211C).skull(0x8C9A80).cape(0x2C342A, 0x4F5F46, 17);
			f.on("head").b(-4.5, -9, -4.5, 4.5, -6.4, 4.5, 0x1E211C).b(-3.4, -12.4, -3.4, 3.4, -8.6, 3.4, 0x1E211C).b(-3.6, -9.6, -3.6, 3.6, -8.8, 3.6, 0xB4E04A).gpair(.7, -5.6, -4.8, 3.4, -3, -4, 0xC8FF5A);
			f.b(-2.4, -2.8, -5.8, 2.4, .2, -3.8, 0x2C342A).pair(1.6, -2.4, -6.8, 3.6, -.4, -4.8, STEEL).on("body").pair(1.4, 1.4, -2.7, 3.4, 5, -2, 0x55624E).gl(-.5, 1, -2.6, .5, 8.8, -2, 0xB4E04A);
		});
		add("schurke", "frostbaron", "Frostbaron", f -> {
			hero(f, 0x2E4668, 0x1B2A42, 0xCFE9F7, 0x1B2A42, 0xCFE9F7).skull(0xA9CFE4).glowEyes(0x5AF0FF).brows(0xF2FAFF).cape(0x1B2A42, 0x8FD0F0, 17);
			f.on("head").b(-3, -1.8, -4.9, 3, 1.6, -3.7, 0xF2FAFF).b(-2, 1.2, -4.7, 2, 3.4, -3.6, 0xDCEFF8).b(-4.4, -8.4, -4.4, 4.4, -6.8, 4.4, 0xCFE9F7);
			for (int i = 0; i < 4; i++) f.gl(-4 + i * 2.2, -10.6 - i % 2, -4.4, -2.8 + i * 2.2, -8, -3.4, 0x8FE8FF);
			f.pads(0xF2FAFF, 0xA9CFE4).arms(l -> l.gl(-3.2, -5, -1, -2, -2.4, 0, 0x8FE8FF));
		});
		add("schurke", "leerenlord", "Leerenlord", f -> {
			hero(f, 0x1E1630, 0x120D1E, 0x3A2A60, 0x120D1E, 0xE04AFF).skull(0x120D1E).horns(0x3A2A60, 4).cape(0x1E1630, 0x7A2AB0, 17).pads(0x3A2A60, 0xE04AFF);
			f.on("head").pix(0, -4, -4, 1, "......../......../M......M/MMM..MMM/.MM..MM./......../..M..M../.M.MM.M.", 'M', 0xF07AFF);
			f.on("body").pix(0, 4.6, -2.8, .7, "..MMM../.M...M./M..M..M/M.MMM.M/M..M..M/.M...M./..MMM..", 'M', 0xE04AFF);
		});
		add("schurke", "toxina", "Toxina", f -> {
			hero(f, 0x4A2A5A, 0x2E1A3A, 0x8FE04A, 0x2E1A3A, 0x8FE04A).skull(0xB8D8A0).eyes(0x7A2AB0).mouth(0x4A2A5A, 2.4).brows(0x2E1A3A).hair(0x6FC02A, "lang");
			f.on("body").pair(3, 10, -2.9, 4.6, 12.6, -1.4, 0xD8F0E0).gpair(3.2, 11, -3, 4.4, 12.4, -2.8, 0x8FFF4A).pix(0, 4, -2.8, .7, ".GGG./G.G.G/GGGGG/.GGG./.G.G.", 'G', 0xA8FF5A);
			f.arms(l -> l.b(-2.9, 1, -1.4, -2, 5, 1.4, 0xD8F0E0).gl(-3.05, 2, -1.2, -2.7, 4.8, 1.2, 0x8FFF4A));
		});
		add("schurke", "uhrwerkgraf", "Uhrwerk-Graf", f -> {
			f.torso(0x5A2F2F, 0x3C2020).belt(0x2A1A14, GOLD).arm(0x5A2F2F, WHITE).leg(0x2A2228, 0x1C161A).skull(0xE6D3BC).eyes(0x7A5A2A).cape(0x3C2020, 0xC08A2A, 15);
			f.on("head").pair(.2, -2, -4.5, 3, -1.3, -3.9, 0x3A2A22).b(-5.4, -8.6, -5.4, 5.4, -7.6, 5.4, 0x2A1A1E).b(-3.6, -13, -3.6, 3.6, -8, 3.6, 0x2A1A1E).b(-3.8, -9.4, -3.8, 3.8, -8.4, 3.8, GOLD).b(.6, -5.2, -4.8, 3.6, -2.2, -4.2, GOLD).gl(1.1, -4.7, -4.95, 3.1, -2.7, -4.6, 0xFFE8A0);
			f.grp("gear", 0, -11, -4).b(-1.8, -11.3, -4.4, 1.8, -10.7, -3.6, GOLD).b(-.3, -12.8, -4.4, .3, -9.2, -3.6, GOLD).b(-1.2, -12.2, -4.3, 1.2, -9.8, -3.7, 0xB4822A);
			f.on("body").b(-1.2, .4, -2.7, 1.2, 4, -2, WHITE).b(-1.6, .2, -2.95, 1.6, 1.4, -2.4, 0xC03A3A).b(2, 6, -2.6, 3.6, 7.6, -2.2, GOLD);
		});
		add("schurke", "knochenkoenig", "Knochenkönig", f -> {
			f.on("body").b(-1, 0, -.6, 1, 12, 1.2, 0xD8D0BC).skull(0xE8E2D0);
			for (int i = 0; i < 4; i++) f.on("body").b(-3.8 + i * .25, 1 + i * 2.1, -1.9, 3.8 - i * .25, 2.2 + i * 2.1, 1.7, 0xE8E2D0);
			f.b(-3.4, 10, -1.6, 3.4, 12, 1.6, 0xD8D0BC).arms(l -> l.b(-1.1, -1.8, -1.1, 1.1, 9.8, 1.1, 0xE8E2D0).b(-1.5, 3.4, -1.5, 1.5, 4.8, 1.5, 0xD8D0BC).b(-1.4, 8.4, -1.6, 1.4, 10.4, 1.4, 0xF2EDDF)).legs(l -> l.b(-1.1, 0, -1.1, 1.1, 11, 1.1, 0xE8E2D0).b(-1.5, 5, -1.5, 1.5, 6.4, 1.5, 0xD8D0BC).b(-1.5, 10.6, -2.8, 1.5, 12, 1.4, 0xF2EDDF));
			f.on("head").pix(0, -3.5, -4, 1, "......../.dd..dd./.dR..Rd./......../...dd.../.d.dd.d.", 'd', 0x2A2420, 'R', 0xFF5A3A).b(-4.4, -9, -4.4, 4.4, -7.4, 4.4, GOLD);
			for (int i = 0; i < 4; i++) f.b(-4.4 + i * 2.45, -10.8, -4.4, -3 + i * 2.45, -8.8, -3.6, GOLD);
			f.pair(3.6, -10.8, 2.8, 4.4, -8.8, 4.4, GOLD).gl(-.7, -8.8, -4.7, .7, -7.6, -4.3, 0xFF4A6A).cape(0x7A1F35, 0x4A1220, 17).pads(0x7A1F35, GOLD);
		});

		// ======================================================== Roboter
		add("robo", "schrauber", "Schrauber", f -> robot(f, 0xF0A030, 0x3A3F4A, 0x6BE8FF, 0));
		add("robo", "retrobot", "Retro-TV", f -> {
			robot(f, 0xC8B48A, 0x5A4632, 0x7CFFB0, 1);
			f.on("head").pix(0, -4.2, -4.9, .9, ".G...G./.G...G./......./G.....G/.GGGGG.", 'G', 0x7CFFB0);
		});
		add("robo", "dampfkessel", "Dampfkessel", f -> {
			robot(f, 0xB0703A, 0x5A3A22, 0xFFB04A, 2);
			f.on("body").pair(1.6, -4, 2, 3.4, 5, 3.8, 0x8A5228).pair(1.4, -4.8, 1.8, 3.6, -3.8, 4, GOLD).grp("puff", 0, -6, 3).pair(1.6, -7, 2, 3.4, -5.4, 3.8, 0xE8E4DC).pair(2, -9, 2.4, 3.6, -7.6, 4, 0xF4F2EE);
		});
		add("robo", "eisenwolf", "Eisenwolf", f -> {
			robot(f, 0x707C8C, 0x2E343E, 0xFF4A4A, 3);
			f.ears(0x707C8C, 0x2E343E, "spitz").snout(0x8C98A8, 0x1E2228, 4.4, 2.8).tail(0x707C8C, 0xFF4A4A, 6, 2, .6);
		});
		add("robo", "mechatitan", "Mecha-Titan", f -> {
			robot(f, 0xE8ECF2, 0x2A4AA8, 0x5AE0FF, 3).pads(0x2A4AA8, 0xE0483A).on("head").b(-.6, -12, -4.4, .6, -7.6, 0, 0xE0483A).pair(.6, -10.4, -4.7, 1.8, -7.6, -3.8, GOLD).pair(1.8, -11.6, -4.7, 3, -9.2, -3.8, GOLD);
			f.on("body").pair(1, .6, 2, 3.8, 8, 4.4, 0x2A4AA8).gpair(1.4, 7.6, 2.4, 3.4, 9.4, 4, 0x5AE0FF);
		});
		add("robo", "toaster", "Toasti", f -> {
			robot(f, 0xD9DEE6, 0xE06A5A, 0xFF9A4A, 1);
			f.on("head").pix(0, -3.6, -4.9, .8, ".G...G./.G...G./......./.G...G./..GGG..", 'G', 0xFF9A4A).grp("hop", 0, -8, 0).b(-3, -12, -2, 3, -7.4, -.6, 0xE8B870).b(-3.3, -12.3, -2.2, 3.3, -11, -.4, 0xA8703A).b(-3, -11.4, .8, 3, -7.4, 2.2, 0xE8B870).b(-3.3, -11.7, .6, 3.3, -10.4, 2.4, 0xA8703A);
		});
		add("robo", "neonik", "Neonik", f -> {
			robot(f, 0x1E2030, 0x12131E, 0xFF4AD0, 0);
			f.arms(l -> l.gl(-2.5, -1.6, -2.5, -2.1, 6, 2.5, 0x4AF0FF)).legs(l -> l.gl(-2.5, .6, -2.5, -2.1, 11, 2.4, 0x4AF0FF));
		});
		add("robo", "minenbot", "Minenbot", f -> {
			robot(f, 0xE0C030, 0x4A4438, 0xFFF0A0, 2);
			f.on("head").b(-5, -9.4, -5.2, 5, -7.6, 4.8, 0xE0C030).b(-1.6, -10.4, -5.8, 1.6, -7.4, -4.8, 0x4A4438).gl(-1.1, -10, -6.1, 1.1, -7.9, -5.7, 0xFFF6C0);
			f.arms(l -> l.b(-1.6, 9.8, -1.6, 1.6, 11.4, 1.6, STEEL).b(-1, 11.2, -1, 1, 12.8, 1, 0x8C98A8).b(-.4, 12.6, -.4, .4, 14, .4, 0x707C8C));
		});

		// ======================================================== Tiere
		add("tier", "fuchs", "Fuchs", f -> {
			f.fur(0xE8782E, WHITE, 0x3A2A28).skull(0xE8782E).ears(0xE8782E, 0x3A2A28, "spitz").snout(WHITE, DARK, 3.6, 2.4).eyes(0x3A2A1A).tail(0xE8782E, WHITE, 7, 3.4, .9);
			f.on("head").pair(2, -3, -4.4, 4.4, 0, -2, WHITE).on("body").b(-4.4, -.4, -2.7, 4.4, 1.6, 2.7, 0x3F8F5A).b(1, 1.2, -3.1, 2.8, 5.4, -2.3, 0x3F8F5A);
		});
		add("tier", "panda", "Panda", f -> {
			f.fur(WHITE, 0xFFFFFF, DARK).skull(WHITE).ears(DARK, 0x4A4A55, "rund").snout(0xFFFFFF, DARK, 3.6, 1.2);
			f.on("head").pair(.9, -5.6, -4.3, 3.6, -2.4, -3.9, DARK).pair(1.4, -4.6, -4.5, 2.7, -3.3, -4.2, 0xFFFFFF).pair(1.4, -4.4, -4.6, 2, -3.5, -4.4, 0x15151A);
			f.on("body").b(-4.2, 0, -2.2, 4.2, 3.6, 2.2, DARK).arms(l -> l.b(-2.2, -2.2, -2.2, 2.2, 7.4, 2.2, DARK)).on("larm").b(.4, 7, -6, 1.6, 8.4, 5, 0x6FB04A).b(.2, 6.8, -5.4, 1.8, 8.6, -5, 0x4F8A32).b(.6, 6, -7, 3, 7, -5.4, 0x8FD06A);
		});
		add("tier", "katze", "Samtpfote", f -> {
			f.fur(0x8C8F9C, 0xE8E4E0, WHITE).skull(0x8C8F9C).ears(0x8C8F9C, 0xF5A3B8, "spitz").snout(0xE8E4E0, 0xF08AA0, 3.6, .9).bigEyes(0x4FB06A).tail(0x8C8F9C, 0x5A5D6A, 8, 1.7, 1.1);
			f.on("head").b(-.7, -8.2, -4.2, .7, -5.6, -1, 0x5A5D6A).pair(1.6, -8.2, -4.2, 2.6, -6.4, -1, 0x5A5D6A).pair(3, -2.4, -4.8, 6.4, -2.1, -4.5, WHITE).pair(3, -1.3, -4.8, 6, -1, -4.5, WHITE).on("body").b(-4.3, -.3, -2.5, 4.3, .9, 2.5, 0xD0405A).gl(-.8, .5, -3.2, .8, 2.1, -2.3, GOLD);
		});
		add("tier", "hai", "Haifreund", f -> {
			f.fur(0x4F7FA8, 0xDDEAF2, 0x3C6488).skull(0x4F7FA8).on("head").b(-3.8, -3.4, -5.8, 3.8, -1.2, -3.6, 0x4F7FA8).b(-3.4, -1.4, -5.4, 3.4, .2, -3.6, 0xDDEAF2).pix(0, -1.1, -5.8, .55, "wdwdwdwdwdw/dwdwdwdwdwd", 'w', 0xFFFFFF, 'd', 0x7A2A35);
			f.pair(2.4, -5.6, -4.3, 3.8, -4.2, -3.8, 0x15151A).b(-.6, -12, -1, .6, -7.8, 3.6, 0x3C6488).b(-.5, -13, 1.4, .5, -11.6, 4, 0x3C6488).tail(0x4F7FA8, 0x3C6488, 5, 2.4, 0);
			f.grp("tail", 0, 10, 2).b(-.5, 5.6, 10, .5, 14, 12.4, 0x3C6488).arms(l -> l.b(-3.8, 3, -.4, -1.8, 7.6, 1.8, 0x3C6488)).on("body").b(-.5, 1.6, 1.8, .5, 6.4, 5, 0x3C6488);
		});
		add("tier", "frosch", "Quaki", f -> {
			f.fur(0x5FB04A, 0xE4F0B0, 0x8FD06A).skull(0x5FB04A).on("head").pair(1, -10.4, -4, 4.4, -7, -.8, 0x5FB04A).pair(1.5, -10, -4.5, 3.9, -7.6, -3.8, 0xFFFFFF).pair(2, -9.4, -4.7, 3.2, -7.8, -4.4, 0x15151A).b(-3.4, -2.6, -4.3, 3.4, -2, -3.9, 0x2F6A28).b(-3, -1.8, -4.2, 3, 0, -3.8, 0xE4F0B0).pair(3, -3.4, -4.3, 3.8, -2.4, -3.9, 0x2F6A28);
			f.on("body").b(-4.2, 9, -2.2, 4.2, 12, 2.2, 0xE05A4A).legs(l -> l.b(-2.2, 0, -2.2, 2.2, 3, 2.2, 0xE05A4A).b(-3, 11, -4.4, 2.6, 12, -2, 0x8FD06A));
		});
		add("tier", "pinguin", "Pingo", f -> {
			f.fur(0x2A3448, WHITE, 0xF0A030).skull(0x2A3448).on("head").b(-3.2, -5.4, -4.2, 3.2, 0, -3.9, WHITE).b(-1.4, -3, -6, 1.4, -1.6, -3.8, 0xF0A030).pair(1, -4.6, -4.5, 2.2, -3.2, -4.1, 0x15151A).b(-4.3, -8.8, -4.3, 4.3, -6.4, 4.3, 0xC03A4A).b(-4.6, -7, -4.6, 4.6, -5.6, 4.6, WHITE).b(-1.2, -11, -1.2, 1.2, -8.6, 1.2, WHITE);
			f.on("body").b(-4.5, 0, -2.8, 4.5, 2, 2.8, 0xC03A4A).b(1, 1.6, -3.2, 3, 7, -2.3, 0xC03A4A).b(1, 6, -3.3, 3, 7, -2.2, WHITE).arms(l -> l.b(-2.3, -1.6, -2.2, 0, 9, 2.2, 0x1E2636));
		});
		add("tier", "loewe", "Löwenherz", f -> {
			f.fur(0xE0A850, 0xF2D9A0, 0xC88A3A).skull(0xE0A850).on("head").b(-6, -10, -1.4, 6, 1.6, 3.4, 0x9A5226).b(-5.2, -9.4, -2.6, 5.2, .8, -1, 0xB8662E).b(-5, -9, 3, 5, 1, 5.4, 0x7F421E);
			f.ears(0xE0A850, 0x9A5226, "rund").snout(0xF2D9A0, 0x3A241A, 4, 1.6).eyes(0x7A4A1A).brows(0x9A5226).tail(0xE0A850, 0x9A5226, 7, 1.5, .7);
		});
		add("tier", "hase", "Hoppel", f -> {
			f.fur(0xF2E6DA, 0xFFFFFF, 0xF2E6DA).skull(0xF2E6DA).ears(0xF2E6DA, 0xF5A3B8, "lang").bigEyes(0x7A3A4A).snout(0xFFFFFF, 0xF08AA0, 3.2, .8).on("head").b(-.8, -.8, -4.7, .8, .4, -4, 0xFFFFFF).on("body").b(-1.8, 9, 1.8, 1.8, 12, 4.8, 0xFFFFFF).b(-4.2, 6, -2.3, 4.2, 12, 2.3, 0x5A8AD0).pair(1.6, 0, -2.5, 3, 6.4, 2.4, 0x5A8AD0);
			f.legs(l -> l.b(-2.2, 0, -2.2, 2.2, 7, 2.2, 0x5A8AD0).b(-2.3, 10, -4.4, 2.3, 12, 2, 0xF2E6DA)).on("rarm").b(-1.8, 7, -5, -.2, 8.8, 1, 0xF08A30).b(-1.6, 6.8, 1, -.4, 9, 3, 0x6FB04A);
		});
		add("tier", "axolotl", "Lotti", f -> {
			f.fur(0xF7A8C4, 0xFFD6E4, 0xF08AB0).skull(0xF7A8C4).on("head").pair(2, -4, -4.3, 3.4, -2.8, -3.9, 0x2A1B22).b(-1.6, -1.8, -4.2, 1.6, -1.3, -3.9, 0xC05A80);
			for (int i = 0; i < 3; i++) f.pair(3.8, -7 + i * 2.4, 0, 7.4 - i % 2, -6 + i * 2.4, 1.2, 0xE0487A).pair(6.4 - i % 2, -8 + i * 2.4, .1, 7.6 - i % 2, -5.8 + i * 2.4, 1.1, 0xFF7AA0);
			f.tail(0xF7A8C4, 0xF08AB0, 6, 2.2, .1).grp("tail", 0, 10, 2).b(-.4, 7, 3, .4, 13, 10, 0xFFC0D6);
		});
		add("tier", "eule", "Professor Uhu", f -> {
			f.fur(0x8A6242, 0xE0C8A0, 0xE0A030).skull(0x8A6242).on("head").pair(.3, -6, -4.5, 3.8, -2.2, -3.9, 0xE0C8A0).pair(.9, -5.4, -4.7, 3.2, -2.8, -4.3, 0xFFC23A).pair(1.4, -4.9, -4.85, 2.6, -3.4, -4.6, 0x15151A).b(-.7, -3, -5.6, .7, -1, -4, 0xE0A030).pair(2.6, -10.6, -1.4, 4.4, -7.6, .4, 0x6B4830).b(-5, -9, -5, 5, -8.2, 5, 0x23283A).b(-3, -8.6, -3, 3, -7.6, 3, 0x23283A).b(3.6, -8.4, -4.4, 4.2, -4.6, -3.8, GOLD);
			f.arms(l -> l.b(-3, -1.6, -1.8, -1.4, 9, 3, 0x6B4830)).on("body");
			for (int j = 0; j < 3; j++) for (int i = 0; i < 3; i++) f.b(-2.2 + i * 1.6 + j % 2 * .4, 3 + j * 2.4, -2.6, -1.2 + i * 1.6 + j % 2 * .4, 4.2 + j * 2.4, -2.2, 0x8A6242);
		});
		add("tier", "krokodil", "Kroko", f -> {
			f.fur(0x4F8A4A, 0xD0DCA0, 0x3F7040).skull(0x4F8A4A).on("head").b(-3, -3.6, -9.6, 3, -1.8, -3.6, 0x4F8A4A).b(-2.8, -1.5, -9.2, 2.8, 0, -3.6, 0xD0DCA0).pair(1, -4.4, -9.4, 2.2, -3.4, -8.2, 0x3F7040).pair(1.4, -9, -3.6, 3.8, -6.8, -1.4, 0x4F8A4A).pair(1.9, -8.6, -3.9, 3.3, -7.2, -3.4, 0xFFE04A);
			for (int i = 0; i < 6; i++) f.pair(2.5, -1.9, -9 + i * .95, 3.05, -1, -8.5 + i * .95, 0xFFFFFF);
			f.tail(0x4F8A4A, 0x3F7040, 8, 2.8, -.1).on("body");
			for (int i = 0; i < 4; i++) f.b(-.7, 1 + i * 2.6, 1.8, .7, 2.6 + i * 2.6, 3.2, 0x3F7040);
		});
		add("tier", "baer", "Honigbär", f -> {
			f.fur(0x8A5A34, 0xD8B080, 0x6B4226).skull(0x8A5A34).ears(0x8A5A34, 0xD8B080, "rund").snout(0xD8B080, 0x2A1B12, 4, 1.8).eyes(0x2A1B12).on("larm").b(-.6, 7.6, -5.4, 3.6, 11.4, -1.6, 0xC8783A).b(-1, 6.8, -5.8, 4, 8, -1.2, 0xE09A50).gl(-.3, 6.4, -5.1, 3.3, 7, -1.9, 0xFFC23A);
		});

		// ======================================================== Fantasy
		add("fantasy", "drachenritter", "Drachenritter", f -> {
			hero(f, 0x8C2A2A, 0x4A1A20, 0x4A1A20, 0x4A1A20, GOLD).skull(0x8C2A2A).horns(GOLD, 3.4).wings(0x4A1A20, 0xC0483A, false).pads(0x8C2A2A, GOLD).tail(0x8C2A2A, GOLD, 7, 2.2, -.2);
			f.on("head").b(-4.3, -8.4, -4.4, 4.3, -5.4, 4.4, 0x4A1A20).gpair(.8, -4.8, -4.5, 3.6, -3.4, -4, 0xFFC23A).b(-3, -2.8, -5.4, 3, 0, -3.8, 0x6B2024).b(-.6, -10, -3, .6, -8, 4, GOLD).on("body").pix(0, 4.6, -2.8, .7, "g.....g/gg.g.gg/.ggggg./..ggg../...g...", 'g', GOLD);
		});
		add("fantasy", "magier", "Sternenmagier", f -> {
			f.torso(0x33408C, 0x252E66).belt(0x8A5E34, GOLD).arm(0x33408C, SKIN).leg(0x252E66, 0x4A331E).skull(SKIN).eyes(0x3A6AD0).brows(WHITE).nose(0xDDA47C).cape(0x252E66, 0x6A7AE0, 16);
			f.on("head").b(-3.6, -2, -5, 3.6, 2.6, -3.7, WHITE).b(-2.6, 2, -4.8, 2.6, 6, -3.7, 0xE4E2DE).b(-6.4, -8, -6.4, 6.4, -7, 6.4, 0x33408C).b(-3.8, -10.4, -3.8, 3.8, -7.6, 3.8, 0x33408C).b(-2.8, -13, -2.2, 2.8, -10, 3.4, 0x2E3A80).b(-1.6, -15.4, -.4, 1.6, -12.6, 3.4, 0x33408C).b(-3.95, -8.8, -3.95, 3.95, -7.8, 3.95, GOLD).gl(-2.4, -11.6, -2.6, -1, -10.2, -2, 0xFFE98A).gl(.8, -13, -1, 1.8, -12, -.2, 0xFFE98A);
			f.on("body").pix(0, 4.6, -2.3, .8, "Y....Y/......./..YY../.YYYY./..YY../Y.....Y".replace("/......./", "/....../").replace("Y.....Y", "Y....Y"), 'Y', 0xFFE98A).b(-4.4, 8, -2.6, 4.4, 14, 2.6, 0x33408C).arms(l -> l.b(-2.8, 3.4, -2.8, 2.8, 7.4, 2.8, 0x252E66));
			f.on("rarm").b(-1.6, 7.4, -9, -.4, 8.6, 9, 0x6B4429).gl(-2.4, 6.6, -11.4, .4, 9.4, -8.8, 0x8FE0FF);
		});
		add("fantasy", "ork", "Ork-Krieger", f -> {
			f.torso(0x6A8F4A, 0x5A7A3E).chest(0x7AA056).belt(0x4A331E, STEEL).arm(0x6A8F4A, 0x5A3A24).leg(0x5A3A24, 0x3A2618).skull(0x7AA056).eyes(0xC0402A).brows(0x2A2018).nose(0x6A8F4A).hair(0x2A2018, "kamm");
			f.on("head").b(-3, -2, -4.7, 3, .4, -3.8, 0x6A8F4A).pair(1.6, -3.2, -5, 2.6, -1, -4.4, 0xF2EAD0).pair(4, -5, -1, 6, -3.4, .6, 0x7AA056).on("rarm").b(-3.2, -3, -2.8, 1.6, 0, 2.8, STEEL).b(-3.8, -4.6, -.6, -2.4, -2.4, .6, 0xF2EAD0).on("body").b(-4.3, 1, -2.7, -2, 3, 2.5, 0x4A331E).b(-2.4, 2.8, -2.9, 0, 5, -2.4, 0x4A331E).b(-.4, 4.8, -2.9, 2.2, 7, -2.4, 0x4A331E).b(1.6, 6.8, -2.9, 4.3, 9.6, 2.4, 0x4A331E);
		});
		add("fantasy", "elfe", "Mondelfe", f -> {
			hero(f, 0xE4EAF2, 0x5F8FA0, 0x5F8FA0, 0x4A6F80, 0xC8D4E0).skull(0xF0D2BC).bigEyes(0x4A9AB0).mouth(0xC87A7A, 1.6).hair(0xDDE4F0, "lang").cape(0x4A6F80, 0xA8D0DC, 16);
			f.on("head").pair(4, -5, -.6, 6.4, -3.6, .6, 0xF0D2BC).pair(6, -5.8, -.4, 7.6, -4.6, .4, 0xF0D2BC).b(-4.6, -7.2, -4.8, 4.6, -6.5, 4.6, 0xC8D4E0).gl(-.8, -7.8, -5.1, .8, -6, -4.5, 0x9BE8FF);
		});
		add("fantasy", "ritter", "Silberritter", f -> {
			f.torso(STEEL, 0x8892A0).chest(0xC4CCD8).belt(0x3A4450, GOLD).arm(0x8892A0, STEEL).leg(0x8892A0, STEEL).skull(0xC4CCD8).pads(0xC4CCD8, 0x8892A0);
			f.on("head").b(-4.4, -8.6, -4.4, 4.4, -5.2, 4.4, STEEL).b(-3.8, -4.9, -4.3, 3.8, -3.6, -3.9, DARK).gpair(1.2, -4.6, -4.4, 2.6, -3.9, -4.1, 0x9BE0FF).b(-.5, -5.4, -4.9, .5, 0, -3.9, GOLD).pix(0, -1.8, -4, .7, "d.d.d.d/......./d.d.d.d", 'd', DARK).grp("tail", 0, -8, 0).b(-.8, -11.6, -2.6, .8, -8.4, 2, 0xC03A4A).b(-.7, -10.6, 1.6, .7, -4, 5.4, 0xA82F40);
			f.on("body").b(-2.8, 1, -3.1, 2.8, 13.6, -2.5, 0x2F5AA8).pix(0, 5, -3.1, .75, "g.g.g/ggggg/.ggg./..g..", 'g', GOLD);
		});
		add("fantasy", "ninja", "Nachtninja", f -> {
			f.torso(0x23283A, 0x1A1E2C).belt(0xC03A4A, 0xC03A4A).arm(0x23283A, 0x3A4058).leg(0x23283A, 0x1A1E2C).skull(0x23283A);
			f.on("head").b(-3.6, -5, -4.15, 3.6, -3, -3.9, SKIN).eyes(0x2A1B12).b(-4.3, -6.6, -4.4, 4.3, -5.2, 4.3, 0xC03A4A).b(-1.6, -6.9, -4.7, 1.6, -4.9, -4.2, STEEL).grp("tail", 0, -6, 4).b(-2, -6.4, 4, -.4, .4, 4.8, 0xC03A4A).b(.6, -6.4, 4, 2, 2, 4.8, 0xA82F40);
			f.on("body").b(-4.3, 1.4, -2.4, -1.4, 3.2, 2.4, 0x3A4058).b(-2.4, 3, -2.5, .8, 5, -1.9, 0x3A4058).b(0, 4.8, -2.5, 3.4, 7, -1.9, 0x3A4058).b(-1, -3, 2.2, .4, 11, 3, 0x15151A).b(-2, -.6, 2, 1.4, 0, 3.2, GOLD).b(-.9, -5, 2.2, .3, -.6, 3, 0xC03A4A);
		});
		add("fantasy", "samurai", "Kirschblüten-Samurai", f -> {
			f.torso(0xB03A50, 0x3A2A34).belt(WHITE, GOLD).arm(0x3A2A34, 0xB03A50).leg(0x3A2A34, 0x2A1E26).skull(0xEBC09C).brows(0x2A1B1A).eyes(0x2A1B1A);
			f.on("head").b(-3.4, -2.6, -4.7, 3.4, .2, -3.8, 0x2A1E26).pix(0, -1.4, -4.7, .7, "w.w.w.w", 'w', WHITE).b(-4.6, -9.4, -4.6, 4.6, -6.4, 4.6, 0xB03A50).b(-5.8, -6.8, -4, -4.2, -2, 5, 0x8C2A40).b(4.2, -6.8, -4, 5.8, -2, 5, 0x8C2A40).b(-5.6, -6.8, 4, 5.6, -1.6, 5.4, 0x8C2A40).pair(.8, -12, -5, 1.8, -8, -4.3, GOLD).pair(1.6, -13.6, -5, 2.6, -11, -4.3, GOLD).gl(-1, -9.6, -5.2, 1, -7.6, -4.5, 0xFFC0D8);
			f.arms(l -> l.b(-3.4, -2.6, -2.8, 1.8, -.6, 2.8, 0xB03A50).b(-3.6, -.8, -2.9, 1.8, 1.4, 2.9, 0x8C2A40).b(-3.4, 1.2, -2.8, 1.8, 3.2, 2.8, 0xB03A50)).on("body");
			for (int i = 0; i < 4; i++) f.b(-3.6, 1.2 + i * 2, -2.7, 3.6, 2.8 + i * 2, -2, i % 2 == 0 ? 0xB03A50 : 0x8C2A40);
			f.pair(.4, 10.8, -2.9, 4.2, 15.6, -2.2, 0x8C2A40);
		});
		add("fantasy", "pirat", "Käpt'n Säbelzahn", f -> {
			f.torso(0x7A2A2A, 0x5A1E20).belt(0x3A2618, GOLD).arm(0x7A2A2A, SKIN).leg(0x3A3444, 0x2A1E18).skull(SKIN).mouth(0x8A4B3A, 2.6).nose(0xDDA47C);
			f.on("head").pair(1, -4.4, -4.25, 3, -2.8, -3.9, 0xFFFFFF).b(1, -4.4, -4.36, 2, -2.8, -4.2, 0x3A2618).b(-3.4, -5, -4.5, -.7, -2.4, -4, 0x15151A).b(-4.2, -5.8, -4.4, 4.2, -5.2, 4.2, 0x15151A).b(-3, -1, -4.8, 3, 1.8, -3.6, 0x3A2418).b(-6.4, -9.8, -3.4, 6.4, -7.2, -2.2, 0x23202A).b(-5.4, -9.8, 2, 5.4, -7.2, 4.6, 0x23202A).b(-4.2, -10.8, -3, 4.2, -7.2, 3, 0x2E2A36).b(-6.5, -10, -3.6, 6.5, -9.3, -2, GOLD).pix(0, -8.4, -3.4, .5, ".www./w.w.w/.www.", 'w', WHITE);
			f.on("body").b(-1.6, .4, -2.5, 1.6, 9.6, -1.9, WHITE).pair(1.4, .4, -2.8, 2.2, 9.6, -2.2, GOLD).on("larm").b(-.6, 9.6, -.8, 2.6, 10.8, .8, STEEL).b(.6, 10.6, -.5, 1.4, 13, .5, STEEL).b(-.8, 12.4, -.5, 1.4, 13.2, .5, STEEL);
		});
		add("fantasy", "wikinger", "Nordmann", f -> {
			f.torso(0x5A6F8C, 0x3F4F66).belt(0x5A3A24, STEEL).arm(0x5A6F8C, 0x5A3A24).leg(0x5A3A24, 0x3A2618).skull(SKIN).eyes(0x3A7AB0).nose(0xDDA47C).pads(0xC8B8A0, 0xA8987F).cape(0x7A5A3A, 0xA8987F, 12);
			f.on("head").b(-4.4, -8.8, -4.4, 4.4, -5.8, 4.4, 0x7C8694).b(-4.6, -6.4, -4.6, 4.6, -5.4, 4.6, 0xB4822A).b(-.6, -10, -4.5, .6, -6, 4.5, 0xB4822A).b(-4.2, -2.4, -4.8, 4.2, 1, -3.6, 0xC8702A).b(-3.2, .6, -4.6, 3.2, 3.4, -3.6, 0xB4602A).pair(1, 3, -4.4, 2.2, 6, -3.7, 0xC8702A).b(-2, -1.6, -5, 2, -1, -4.6, 0x7A3A2A);
		});
		add("fantasy", "engel", "Lichtengel", f -> {
			f.torso(WHITE, 0xE4DCC8).belt(GOLD, 0xFFE98A).arm(WHITE, 0xF2CDB0).leg(0xE4DCC8, GOLD).skull(0xF2CDB0).bigEyes(0x4A8AE0).mouth(0xC87A7A, 1.8).hair(0xF2D27A, "lang").wings(WHITE, 0xFFF6DC, false);
			f.on("head").grp("float", 0, -11, 0).gl(-3.4, -11.4, -3.4, 3.4, -10.8, -2.5, 0xFFE98A).gl(-3.4, -11.4, 2.5, 3.4, -10.8, 3.4, 0xFFE98A).gl(-3.4, -11.4, -2.6, -2.5, -10.8, 2.6, 0xFFE98A).gl(2.5, -11.4, -2.6, 3.4, -10.8, 2.6, 0xFFE98A);
			f.on("body").b(-4.3, 10, -2.5, 4.3, 15, 2.5, WHITE);
		});
		add("fantasy", "daemon", "Glutdämon", f -> {
			f.torso(0xB03030, 0x8C2228).chest(0xC23E3A).belt(0x2A1A1E, 0xFFB03A).arm(0xB03030, 0x2A1A1E).leg(0x2A1A1E, 0x15101A).skull(0xB03030).horns(0x2A1A1E, 4).glowEyes(0xFFD24A).brows(0x5A1218).wings(0x2A1A1E, 0x6B1A22, false).tail(0xB03030, 0x2A1A1E, 8, 1.4, .3);
			f.on("head").pix(0, -1.5, -4, .7, "w......w/dwdwdwdd".replace("dwdwdwdd", "dwddddwd"), 'w', WHITE, 'd', 0x3A0F16);
		});

		// ======================================================== Lustig
		add("lustig", "banane", "Banani", f -> {
			food(f, 0xFFDA4A, 0xE8BE30).on("head").b(-3.6, -11, -3.4, 3.6, -7.4, 3.6, 0xFFDA4A).b(-2.4, -13.4, -2, 2.4, -10.6, 3, 0xFFDA4A).b(-1, -15.4, -.6, 1, -13, 1.6, 0x7A5A2A).b(-4.2, -7, 3, 4.2, 0, 5, 0xE8BE30);
			f.on("body").b(-3.8, 0, 1.6, 3.8, 9, 4.4, 0xE8BE30).b(-.4, 0, -2.5, .4, 11, -1.9, 0xE8BE30);
		});
		add("lustig", "donut", "Donni Donut", f -> {
			food(f, 0xF2C48A, 0xE0A868).on("head").b(-6, -10, -3, 6, 1, 2.6, 0xE8B070).b(-6.2, -10.2, -3.5, 6.2, -7, 1.6, 0xFF8AC0).b(-6.2, -7.6, -3.5, -3.6, -1.6, 1.6, 0xFF8AC0).b(3.6, -7.6, -3.5, 6.2, -2.6, 1.6, 0xFF8AC0);
			int[] c = {0xFFE04A, 0x5AD0FF, 0x7CE87A, 0xFFFFFF};
			for (int i = 0; i < 12; i++) f.b(-5.4 + i * 37 % 100 / 9.5, -9.6 + i * 13 % 10 / 4.5, -3.9, -4.3 + i * 37 % 100 / 9.5, -9.1 + i * 13 % 10 / 4.5, -3.3, c[i % 4]);
			f.on("body").b(-4.2, 0, -2.2, 4.2, 3, 2.2, 0xFF8AC0).b(-3, 2.8, -2.3, -1.4, 4.6, 0, 0xFF8AC0).b(1, 2.8, -2.3, 3, 5.6, 0, 0xFF8AC0);
		});
		add("lustig", "pizza", "Pizzastück", f -> {
			food(f, 0xF7CE6A, 0xE8B04A).on("head").b(-6, -10.4, -2.4, 6, -7.4, 3, 0xC8813A).b(-5, -7.6, -3, 5, -4.6, 2, 0xF7CE6A).pair(2.6, -7.2, -4.5, 4.4, -5.4, -2.8, 0xC8402E);
			f.on("body").b(-3.4, 1.6, -2.7, -1, 4, -1.9, 0xC8402E).b(.8, 4.4, -2.7, 3.2, 6.8, -1.9, 0xC8402E).b(-2.6, 7.6, -2.7, -.6, 9.6, -1.9, 0xC8402E).b(1.4, 1.2, -2.6, 2.6, 2.2, -1.9, 0x5FA84A).b(-1, 5.4, -2.6, 0, 6.6, -1.9, 0x5FA84A);
		});
		add("lustig", "burger", "Burgerboss", f -> {
			food(f, 0xD8924A, 0xC07A38).on("head").b(-5.4, -10.6, -5.2, 5.4, -6.6, 5.2, 0xD8924A).b(-4.2, -11.8, -4, 4.2, -10, 4, 0xE0A05A).b(-5.8, -6.8, -5.6, 5.8, -5.8, 5.6, 0x6FC04A).b(-5.5, -1.8, -5.3, 5.5, 0, 5.3, 0x5A3320).b(-5.7, -2.4, -5.5, 5.7, -1.6, 5.5, 0xFFC83A);
			for (int i = 0; i < 8; i++) f.b(-3.6 + i * 1, -12.1 + i % 2 * .2, -3 + i * 3 % 7, -2.9 + i * 1, -11.6, -2.4 + i * 3 % 7, 0xFFF0D0);
			f.on("body").b(-4.3, 2.4, -2.4, 4.3, 4, 2.4, 0x6FC04A).b(-4.3, 4, -2.4, 4.3, 6.4, 2.4, 0x5A3320).b(-4.3, 6.4, -2.4, 4.3, 7.6, 2.4, 0xE04A3A);
		});
		add("lustig", "pilz", "Pilzling", f -> {
			food(f, 0xF2E6D0, 0xE0D0B4).on("head").b(-6.4, -10, -6.4, 6.4, -6, 6.4, 0x4A7AD0).b(-5, -12.4, -5, 5, -9.6, 5, 0x5A8AE0).b(-3, -13.6, -3, 3, -12, 3, 0x6A9AF0).b(-4.6, -11, -5.4, -2, -9, -4.6, 0xE8F4FF).b(1.6, -12, -5.4, 4, -9.8, -4.6, 0xE8F4FF).b(-1.4, -9, -6.8, 1.2, -7, -6, 0xE8F4FF).pair(5.8, -9, -1.6, 6.8, -7, 1.2, 0xE8F4FF).b(-1.4, -14, -1.4, 1.4, -13, 1.4, 0xE8F4FF);
			f.on("body").b(-4.3, 8.8, -2.4, 4.3, 12, 2.4, 0x4A7AD0);
		});
		add("lustig", "kaktus", "Piks der Kaktus", f -> {
			food(f, 0x4F9A4A, 0x3F823E).on("head").b(-2, -11, -2, 2, -8, 2, 0xFF8AC0).b(-1, -12, -1, 1, -10, 1, 0xFFD24A);
			for (int i = 0; i < 4; i++) f.on("head").b(-3.4 + i * 2, -8.4, -4.3, -3 + i * 2, -5.4, 4.3, 0x6FBA62);
			for (int j = 0; j < 4; j++) for (int i = 0; i < 3; i++) f.on("body").b(-2.8 + i * 2.6, 1.4 + j * 2.6, -2.9, -2.5 + i * 2.6, 1.8 + j * 2.6, -1.9, 0xF2EED8);
			f.arms(l -> l.b(-2.9, 1, -.2, -1.9, 1.4, .2, 0xF2EED8).b(-2.9, 5, .8, -1.9, 5.4, 1.2, 0xF2EED8)).legs(l -> l.b(-2.4, 7.6, -2.4, 2.4, 12, 2.4, 0xC8703A).b(-2.7, 7, -2.7, 2.7, 8.4, 2.7, 0xD8844A));
		});
		add("lustig", "schneemann", "Frostinator", f -> {
			food(f, 0xF6FAFF, 0xDCE8F2).on("head").b(-.6, -3.4, -7.4, .6, -2.2, -3.8, 0xF08A30).b(-5.4, -8.6, -5.4, 5.4, -7.6, 5.4, 0x23232C).b(-3.6, -13, -3.6, 3.6, -8, 3.6, 0x23232C).b(-3.8, -9.8, -3.8, 3.8, -8.4, 3.8, 0xC03A4A);
			f.on("body").b(-4.5, -.2, -2.8, 4.5, 1.8, 2.8, 0xC03A4A).b(-3, 1.6, -3.2, -1, 7, -2.3, 0xC03A4A).b(-.6, 3.4, -2.6, .6, 4.6, -1.8, DARK).b(-.6, 6, -2.6, .6, 7.2, -1.8, DARK).b(-.6, 8.6, -2.6, .6, 9.8, -1.8, DARK).arms(l -> l.b(-2.4, 6.6, -2.4, 2.4, 10.2, 2.4, 0x3F8F5A));
		});
		add("lustig", "kuerbis", "Kürbiskopf", f -> {
			f.torso(0x3A3444, 0x2A2632).belt(0x5A3A24, 0xF08A30).arm(0x3A3444, 0xF08A30).leg(0x2A2632, 0x5A3A24).skull(0xE87A24).cape(0x2A2632, 0xF08A30, 15);
			f.on("head").b(-4.8, -8.6, -4.8, -1.8, .4, 4.8, 0xF08A30).b(1.8, -8.6, -4.8, 4.8, .4, 4.8, 0xF08A30).b(-1.6, -8.8, -4.6, 1.6, .5, 4.6, 0xE87A24).b(-.8, -11.4, -.8, .8, -8.4, .8, 0x4F7A3A).pix(0, -3.6, -4.8, .9, ".Y....Y./YYY..YYY/......../Y.YYYY.Y/YYY..YYY/.YYYYYY.", 'Y', 0xFFE04A);
		});
		add("lustig", "geist", "Buhu", f -> {
			f.on("body").b(-4.4, 0, -2.4, 4.4, 13, 2.4, 0xEEF2FA).pair(0, 12, -2.2, 1.6, 17, 2.2, 0xDDE4F2).pair(2.6, 12, -2.2, 4.4, 15, 2.2, 0xEEF2FA).arms(l -> l.b(-1.8, -2, -1.8, 1.8, 7, 1.8, 0xEEF2FA).b(-1.3, 6.6, -1.3, 1.3, 9.4, 1.3, 0xDDE4F2)).skull(0xF4F7FF);
			f.on("head").b(-3.4, -9, -3.4, 3.4, -7.6, 3.4, 0xF4F7FF).pair(1, -5.4, -4.25, 2.8, -2.8, -3.9, 0x23283A).b(-.9, -2, -4.25, .9, -.4, -3.9, 0x23283A).pair(2.6, -2.6, -4.25, 3.8, -2, -3.9, 0xF5A3B8);
		});
		add("lustig", "eis", "Eis am Stiel", f -> {
			food(f, 0xFF9AC0, 0xE87AA8).on("head").b(-3.6, -11, -3.6, 3.6, -7.6, 3.6, 0xFF9AC0).b(-3.8, -11.4, -3.8, 3.8, -8.4, 3.8, 0x6B3A24).b(-3.9, -8.8, -3.9, -2, -6.6, -2, 0x6B3A24).b(.4, -8.8, -4.1, 2.2, -5.8, -2, 0x6B3A24);
			f.legs(l -> l.b(-1.5, 0, -1.5, 1.5, 12, 1.5, 0xE8C890)).on("body").pair(1, 1.4, -2.5, 2, 9.6, -1.9, 0xFFC0D8);
		});
		add("lustig", "grinsekiste", "Grinsekiste", f -> {
			f.torso(0xA8703A, 0x8A5628).belt(0x5A3A24, STEEL).arm(0xA8703A, 0x8A5628).leg(0x8A5628, 0x5A3A24).skull(0xA8703A);
			f.on("head").pair(4, -8.4, -4.4, 4.6, .4, 4.4, STEEL).b(-4.6, -8.6, -4.4, 4.6, -7.6, 4.4, STEEL).b(-3.6, -2.6, -4.5, 3.6, -1, -3.8, 0x3A1F1A).pix(0, -1.8, -4.4, .8, "w.w.w.w.w/.w.w.w.w.", 'w', WHITE).bigEyes(0xE0A030);
		});
	}

	// ============================================================ Grusel: eigene Wald- und Nachtgestalten
	static {
		add("grusel", "moorwicht", "Moorwicht", f -> {
			f.torso(0x3F5236, 0x2E3D28).chest(0x4F6643).belt(0x5A4228, 0x8A6A3E).arm(0x3F5236, 0x5A4228).leg(0x2E3D28, 0x5A4228).skull(0x5F7A4A).cape(0x36482E, 0x5F7A4A, 14);
			f.gpair(.8, -5, -4.5, 3.4, -3, -3.9, 0xFFB43A).on("head").b(-4.4, -9, -4.4, 4.4, -7.2, 4.4, 0x4F6643).b(-3, -1.8, -4.3, 3, -.8, -3.9, 0x1E2A18);
			for (int side = -1; side <= 1; side += 2) f.b(side * 3.2 - .6, -13, -.6, side * 3.2 + .6, -8, .6, 0x5A4228).b(Math.min(side * 3.2, side * 6), -11.4, -.5, Math.max(side * 3.2, side * 6), -10.4, .5, 0x5A4228).b(side * 5.6 - .5, -14, -.5, side * 5.6 + .5, -10.4, .5, 0x6B5030).gl(side * 5.6 - .6, -9.6, -.6, side * 5.6 + .6, -8.2, .6, 0xFFD06A);
			for (int i = 0; i < 5; i++) f.on("head").grp("sway" + i, 0, 0, 0).b(-4 + i * 1.7, -.6, -4.5, -3.2 + i * 1.7, 2.6 + i * 3 % 4, -3.7, i % 2 == 0 ? 0x4F6643 : 0x6F8F55);
		});
		add("grusel", "vogelscheuche", "Krähenschreck", f -> {
			f.torso(0x7A4A3A, 0x5F382C).belt(0xC8A860, 0xC8A860).arm(0x7A4A3A, 0xD8BE78).leg(0x3F4A66, 0xD8BE78).skull(0xD2B27A);
			f.on("head").pix(0, -3.8, -4, 1, "......../.x.xx.x./..x..x../.x.xx.x./......../d.d..d.d/.dddddd.", 'x', 0x3A2418, 'd', 0x3A2418).b(-6, -8.6, -6, 6, -7.6, 6, 0x5F4630).b(-3.6, -11, -3.6, 3.6, -8, 3.6, 0x6B5038).b(-2, -13.4, -1.6, 2.4, -10.6, 2.6, 0x5F4630).b(-3.8, -9.4, -3.8, 3.8, -8.4, 3.8, 0xB03A3A);
			f.on("larm").b(-1, -5.4, -2, 2.4, -2.2, 2.4, 0x1E1E2A).b(-.2, -7, -3, 1.8, -4.8, -.8, 0x1E1E2A).b(.4, -6.2, -4.4, 1.2, -5.6, -2.8, 0xE0A030).gl(-.4, -6.5, -2.4, 0, -6, -1.9, 0xFF5A4A);
			f.on("body").b(-3.6, 5.6, -2.4, -1, 8.4, -1.9, 0xC8A860).b(1.2, 1.4, -2.4, 3.4, 3.6, -1.9, 0x4F6A8A);
		});
		add("grusel", "mottenfrau", "Mondmotte", f -> {
			f.torso(0x4A4458, 0x353044).belt(0x8A7FA8, 0xD8CCF0).arm(0x4A4458, 0x6A6284).leg(0x353044, 0x6A6284).skull(0x5A5470).wings(0x6A6284, 0xB8A8D8, false).gpair(.7, -5.8, -4.6, 3.8, -2.6, -3.9, 0xFF6A7A);
			f.on("body").b(-4.8, -1, -3, 4.8, 1.8, 3, 0xD8D0E4).b(-4, 1.4, -2.7, 4, 3, 2.7, 0xC4BAD4).on("head").pair(1.4, -11, -3, 2, -8, -2.4, 0x8A7FA8).pair(1.8, -13, -3.6, 3.8, -10.6, -2.8, 0xB8A8D8).pair(3.4, -14, -3.6, 5, -12.4, -2.8, 0xD8CCF0);
		});
		add("grusel", "laternengeist", "Laternenwächter", f -> {
			f.torso(0x2A3A44, 0x1E2A32).belt(0x16202A, 0x7CFFD0).arm(0x2A3A44, 0x9FC8C0).leg(0x1E2A32, 0x16202A).skull(0x9FC8C0).hood(0x2A3A44, 0x0E161C).glowEyes(0x7CFFD0).cape(0x1E2A32, 0x3F6A6A, 17);
			f.on("larm").b(-.2, 9, -5, .6, 9.8, 1, 0x7A6A4A).b(-1.6, 9.8, -6.6, 2, 10.6, -3, 0x7A6A4A).gl(-1.1, 10.6, -6.1, 1.5, 13.6, -3.5, 0x7CFFD0).b(-1.6, 13.4, -6.6, 2, 14.2, -3, 0x7A6A4A);
		});
		add("grusel", "schattenwolf", "Vollmondwolf", f -> {
			f.fur(0x3A3A48, 0x5A5A6C, 0x24242E).skull(0x3A3A48).ears(0x3A3A48, 0x5A4A58, "spitz").snout(0x4A4A5A, 0x15151A, 4.2, 3).glowEyes(0xFFE04A).tail(0x3A3A48, 0x24242E, 6, 2.8, .4).on("head").pair(1.2, -.9, -6.9, 1.8, .4, -6.3, WHITE).pair(3.6, -5, -2, 5.4, .8, 2, 0x4A4A5A);
			f.on("body").b(-4.6, -.8, -2.8, 4.6, 2.6, 2.8, 0x4A4A5A).b(-4.2, 9, -2.4, 4.2, 12, 2.4, 0x5A3A34).legs(l -> l.b(-2.2, 0, -2.2, 2.2, 4.4, 2.2, 0x5A3A34)).arms(l -> l.b(-1.7, 9.8, -2.3, -1.1, 11.4, -1.6, WHITE).b(-.3, 9.8, -2.3, .3, 11.6, -1.6, WHITE).b(1.1, 9.8, -2.3, 1.7, 11.4, -1.6, WHITE));
		});
		add("grusel", "puppe", "Knopfpuppe", f -> {
			f.torso(0x8A5A8A, 0x6A3F6E).belt(0xF2E6D0, 0xE05A6A).arm(0x8A5A8A, 0xE8D4B8).leg(0xE8D4B8, 0x3A2A3A).skull(0xE8D4B8).hair(0xB0503A, "lang");
			f.on("head").b(1, -5, -4.5, 3.4, -2.6, -3.9, 0x23232C).b(-3.2, -4.8, -4.5, -1, -2.8, -3.9, 0x4A7AB0).pix(2.2, -3.8, -4.5, .5, "w.w/.../w.w", 'w', WHITE).pix(-2.1, -3.8, -4.5, .5, "w.w/.../w.w", 'w', WHITE).pix(0, -1.2, -4, .6, "x.x.x.x.x/xxxxxxxxx/x.x.x.x.x", 'x', 0x5A2A34);
			f.on("body").b(-4.4, 9.6, -2.6, 4.4, 14, 2.6, 0x8A5A8A).b(-4.5, 13.4, -2.7, 4.5, 14.4, 2.7, 0xF2E6D0).pix(0, 4.6, -2.2, .7, ".h.h./hhhhh/.hhh./..h..", 'h', 0xE05A6A);
		});
		add("grusel", "tiefsee", "Tiefseeschreck", f -> {
			f.torso(0x16303E, 0x0F2230).belt(0x0F2230, 0x4AF0E0).arm(0x16303E, 0x1E4454).leg(0x0F2230, 0x1E4454).skull(0x1E4454).glowEyes(0xD8FFF8).on("head").b(-4.3, -2.4, -5.2, 4.3, .8, -3.6, 0x16303E).pix(0, -2.5, -5, .6, "w.w.w.w.w.w.w/w...w...w...w", 'w', 0xDFF8F0).b(-.3, -11.4, -3, .3, -7.8, -2.4, 0x1E4454).b(-.3, -11.6, -7, .3, -11, -2.6, 0x1E4454).gl(-1, -11.8, -8.6, 1, -9.8, -6.6, 0x4AF0E0).pair(3.8, -6, 0, 6.4, -2, .7, 0x2A6A74);
			f.on("body").gpair(3, 2, -2.5, 3.7, 2.8, -2.1, 0x4AF0E0).gpair(3, 4.6, -2.5, 3.7, 5.4, -2.1, 0x4AF0E0).gpair(3, 7.2, -2.5, 3.7, 8, -2.1, 0x4AF0E0).b(-.4, 0, 2, .4, 9, 4.6, 0x2A6A74);
		});
		add("grusel", "mumie", "Bandagenprinz", f -> {
			f.torso(0xD8CCA8, 0xC4B890).belt(0x2A6A8A, GOLD).arm(0xD8CCA8, 0xC4B890).leg(0xC4B890, 0xD8CCA8).skull(0xD8CCA8);
			for (int i = 0; i < 4; i++) f.on("body").b(-4.3, .8 + i * 2.2, -2.35, 4.3, 1.6 + i * 2.2, 2.35, i % 2 == 0 ? 0xEDE3C4 : 0xB0A47C);
			f.arms(l -> l.b(-2.25, 1, -2.25, 2.25, 1.8, 2.25, 0xB0A47C).b(-2.25, 3.6, -2.25, 2.25, 4.4, 2.25, 0xEDE3C4)).on("head").b(-3.8, -5.2, -4.15, 3.8, -3, -3.9, 0x2A2420).gpair(1, -4.8, -4.4, 2.6, -3.4, -4.1, 0x5AF0C0).b(-4.6, -8.8, -4.6, 4.6, -6.4, 4.6, 0x2A6A8A).pair(4, -7.4, -3, 5.4, 1.4, 3, 0x2A6A8A).pair(4.1, -5, -3.2, 5.5, -4, 3.1, GOLD).pair(4.1, -2, -3.2, 5.5, -1, 3.1, GOLD).b(-.8, -10.4, -5.2, .8, -7, -4.4, GOLD).grp("sway1", 2, 4, 3).b(1, 3, 2.4, 2.4, 9, 3, 0xEDE3C4);
		});
	}

	/** Runder kleiner Astronaut mit Glaskugel-Helm, Gesicht und Raketenrucksack. */
	private static void knubbel(String id, String name, int suit, int trim, int skin, int iris, Consumer<F> extra) {
		add("crew", id, name, f -> {
			int d = sh(suit, -.18), h = sh(suit, .16);
			f.on("body").b(-4.4, .4, -3.2, 4.4, 15.6, 3.2, suit).b(-5.2, 2, -3.7, 5.2, 14.6, 3.7, suit).b(-5.8, 6.6, -3.2, 5.8, 13.4, 3.2, suit).b(-4.2, 3.4, -4.6, 4.2, 13.4, -3.4, h).b(-6, 9.4, -3.5, 6, 10.6, 3.9, trim).b(-4.5, 9.4, -4.8, 4.5, 10.6, -3.4, trim).b(-3, -.6, -3, 3, .9, 3, trim);
			f.b(-2, 5, -5, 2, 8, -4.4, d).gl(-1.5, 5.5, -5.2, -.3, 6.7, -4.9, 0x7CF0FF).gl(.4, 5.5, -5.2, 1.5, 6, -4.9, 0xFFD04A).gl(.4, 6.6, -5.2, 1.5, 7.1, -4.9, 0xFF7AB0);
			f.pair(.5, 1.6, 3.2, 3, 8.4, 5.6, 0xD8DCE6).pair(.8, .6, 3.6, 2.7, 1.8, 5.2, trim).pair(.8, 8.2, 3.6, 2.7, 9.2, 5.2, 0x5A6070).gpair(1.1, 9.1, 3.9, 2.4, 10, 4.9, 0xFFB03A);
			f.arms(l -> l.b(-2.2, -1.6, -2.2, 2.2, 6.4, 2.2, suit).b(-2.5, 2, -2.5, 2.5, 3, 2.5, trim).b(-2.5, 6.2, -2.5, 2.5, 9.6, 2.5, WHITE));
			f.legs(l -> l.b(-2.1, 0, -2.3, 2.1, 9, 2.3, suit).b(-2.3, 8.2, -3.2, 2.3, 12, 2.5, WHITE).b(-2.4, 11.2, -3.4, 2.4, 12, 2.6, trim));
			f.on("head").b(-3.2, -7, -3.2, 3.2, -.6, 3.2, skin).pair(.8, -4.8, -3.5, 2.5, -2.7, -3.1, 0xFFFFFF).pair(.9, -4.5, -3.65, 1.9, -2.9, -3.4, iris).b(-.9, -1.9, -3.4, .9, -1.4, -3.1, 0x8A3A3A);
			// Glaskugel: nur Ringe und Glanz, damit man das Gesicht sieht
			f.b(-4.6, -1, -4.6, 4.6, .4, 4.6, trim).b(-3.6, -9.4, -3.6, 3.6, -8.4, 3.6, 0xD4F4FF).b(-4.6, -8.6, 3.4, 4.6, -.8, 4.6, 0xBFE6F6).pair(4, -8.6, -3.8, 4.7, -7.6, 3.8, 0xD4F4FF).pair(4, -8, 1.4, 4.7, -.8, 4, 0xBFE6F6).b(-4, -8.7, -4.6, 4, -7.9, -3.4, 0xD4F4FF).pair(4, -8, -4.6, 4.6, -.8, -4, 0xBFE6F6).b(2.6, -7.6, -4.7, 3.5, -5.8, -4.4, 0xFFFFFF);
			extra.accept(f);
		});
	}

	static {
		knubbel("pummel", "Pummel", 0x2FA8A0, 0xFFC24A, SKIN, 0x3A6AD0, f -> f.on("head").b(-.3, -12, -.3, .3, -9, .3, 0x8A90A0).gl(-1, -13.6, -1, 1, -11.8, 1, 0xFFC24A));
		knubbel("moppel", "Moppel", 0xF08A3A, 0x6A4AC8, 0x9AE07A, 0x5A2A8A, f -> f.on("head").pair(1.6, -11.6, -.4, 2.3, -9, .4, 0x9AE07A).gpair(1.2, -13, -.9, 2.8, -11.4, .9, 0xE8FF8A));
		knubbel("kruemel", "Krümel", 0xF2A0C8, 0x5AC8F0, 0xC88A5E, 0x4A2A1A, f -> f.on("head").pair(.4, -11.2, -.6, 3, -9.2, .6, 0x5AC8F0).b(-.6, -10.8, -.8, .6, -9.4, .8, 0xFFFFFF));
		knubbel("brocken", "Brocken", 0x5A78D8, 0xF0F0F8, 0xA8A0B8, 0xE07A2A, f -> f.on("head").b(-2.6, -10.4, -.7, 2.6, -9.2, .7, 0xF0F0F8).b(-.7, -12, -.7, .7, -10, .7, 0xE05A5A));

		// Sage aus Venezuela und Kolumbien: der Pfeifer mit dem Knochensack, eigener Entwurf
		add("grusel", "silbon", "El Silbón", f -> {
			int hemd = 0xCDBB94, hose = 0x33485A, haut = 0x7F8F86, stroh = 0xC9A050, sack = 0x8C7A58, kno = 0xEDE6D0;
			f.on("body").b(-3.4, 0, -1.8, 3.4, 12, 1.8, hemd).b(-3.7, 9.6, -2.1, 3.7, 10.8, 2.1, 0x6A4A30).b(-.35, .6, -2.05, .35, 9.4, -1.7, sh(hemd, -.25)).b(1, 6.4, -2.1, 3, 8.6, -1.7, 0x4F7A6A);
			// Poncho über den Schultern
			f.b(-4.6, -.4, -2.7, 4.6, 2.2, 2.7, 0x2F6B62).b(-3.8, 2, -2.6, 3.8, 3.6, 2.5, 0x2F6B62).b(-2.4, 3.4, -2.5, 2.4, 4.8, 2.4, 0x2F6B62).b(-4.7, 1.2, -2.8, 4.7, 1.8, 2.8, 0xE0B04A).b(-3.9, 2.8, -2.7, 3.9, 3.2, 2.6, 0xC85A3A);
			// Sack voller Knochen
			f.b(-3.6, 1, 2.4, 4.4, 10.6, 7.6, sack).b(-4.4, 3.4, 2.8, 5.2, 9.6, 7, sack).b(-2.6, 2.6, 7.4, 3.4, 9.4, 8.4, sh(sack, -.08)).b(-2.4, -.4, 3, 3.2, 1.4, 6.6, sh(sack, -.14)).b(-2.8, .6, 2.8, 3.6, 1.3, 6.9, 0x5A4630).b(.4, 5, 8.2, 2.6, 7.2, 8.7, 0x5F7A6A);
			f.b(-1.6, -4.6, 3.8, -.8, 0, 4.6, kno).b(-2.1, -5.4, 3.6, -.3, -4.4, 4.8, kno).b(1.2, -3.4, 5, 2, 0, 5.8, kno).b(.7, -4.2, 4.8, 2.5, -3.2, 6, kno).b(2.6, -2.2, 3.6, 3.2, 0, 4.2, kno).b(-.3, -2.4, 5.4, .3, 0, 6, kno);
			f.arms(l -> l.b(-1.5, -1.8, -1.6, 1.5, 6.4, 1.6, hemd).b(-1.8, 5.6, -1.9, 1.8, 6.8, 1.9, sh(hemd, -.2)).b(-1.2, 6.6, -1.3, 1.2, 11, 1.3, haut).b(-1.4, 10.8, -1.4, -.7, 12.6, -.6, haut).b(-.35, 10.8, -1.4, .35, 13, -.6, haut).b(.7, 10.8, -1.4, 1.4, 12.6, -.6, haut));
			f.legs(l -> l.b(-1.7, 0, -1.7, 1.7, 7.6, 1.7, hose).b(-1.8, 7.4, -1.8, -.6, 8.8, 1.8, hose).b(.4, 7.4, -1.8, 1.8, 8.4, 1.8, hose).b(-1.2, 7.4, -1.2, 1.2, 12, 1.2, haut).b(-1.6, 11, -2.8, 1.6, 12, 1.4, haut));
			f.skull(haut).on("head").pair(.8, -5, -4.2, 3.2, -2.8, -3.9, 0x26302C).gpair(1.4, -4.4, -4.45, 2.6, -3.3, -4.1, 0xFFC65A).b(-.5, -2.9, -4.3, .5, -2.1, -3.9, 0x26302C).b(-1, -1.7, -4.7, 1, -.2, -3.9, sh(haut, -.12)).b(-.45, -1.3, -4.9, .45, -.5, -4.6, 0x15100E);
			// ausgefranster Strohhut
			f.b(-7, -7.4, -7, 7, -6.6, 7, stroh).b(-5.4, -7.6, -8, 3.6, -6.7, 8, sh(stroh, -.08)).b(-8.2, -7.5, -4, 8, -6.8, 3, sh(stroh, .07)).b(-3.8, -10.6, -3.8, 3.8, -7.2, 3.8, stroh).b(-2.6, -11.8, -2.6, 2.6, -10.4, 2.6, sh(stroh, .08)).b(-4, -8.5, -4, 4, -7.5, 4, 0x2F6B62);
			// die gepfiffene Melodie schwebt um ihn herum
			f.grp("float", 0, -4, 0);
			for (int i = 0; i < 4; i++) {
				double q = i * Math.PI / 2 + .5, x = Math.cos(q) * 10, z = Math.sin(q) * 10, y = -12.5 + i % 2 * 2.5;
				f.gl(x - .9, y, z - .5, x + .5, y + 1.1, z + .5, 0x9CF0D0).gl(x + .2, y - 3, z - .2, x + .6, y + .6, z + .2, 0x9CF0D0).gl(x + .2, y - 3, z - .2, x + 1.6, y - 2.4, z + .2, 0x9CF0D0);
			}
		});

		// Große, dünne Nachtgestalt mit Mondkopf und Sternenmantel
		add("grusel", "mondwandler", "Mondwandler", f -> {
			int m = 0x26305E, d = 0x1A2146, sil = 0xAEB8E8, mond = 0xFFE9A8, ast = 0x3E3A66;
			f.on("body").b(-3.2, -2, -1.8, 3.2, 12, 1.8, m).b(-3.6, -2.6, -2.2, 3.6, -.8, 2.2, sil).b(-.4, -.8, -2.1, .4, 12, -1.7, sil).b(-3.5, 8, -2, 3.5, 9, 2, sil).b(-1, -5.4, -1, 1, -2, 1, ast);
			for (double[] s : new double[][]{{-2.4, 1.4}, {1.6, 3}, {-1.8, 5.4}, {2.2, 6.6}, {-2.6, 10}}) f.gl(s[0] - .3, s[1], -2.05, s[0] + .3, s[1] + .6, -1.75, 0xDDE6FF);
			f.arms(l -> l.b(-1.3, -2.2, -1.4, 1.3, 9, 1.4, m).b(-1.8, 7.6, -1.9, 1.8, 9.4, 1.9, sil).b(-.8, 9, -.8, .8, 13, .8, ast).b(-1.3, 12.6, -.9, -.7, 17, -.3, ast).b(-.3, 12.6, -1.1, .3, 18, -.5, ast).b(.7, 12.6, -.9, 1.3, 17, -.3, ast));
			f.legs(l -> l.b(-1.4, 0, -1.4, 1.4, 11, 1.4, d).b(-2, -.4, -1.9, 2, 4.6, 1.9, m).b(-1.7, 10.6, -2.8, 1.7, 12, 1.6, sil));
			// Mondsichel als Kopf: rechts dick, links offen, mit Auge und Lächeln
			f.on("head").gl(-1.6, -14.4, -1.4, 3, -13, 1.4, mond).gl(1, -13.2, -1.6, 4.4, -11.6, 1.6, mond).gl(1.8, -11.8, -1.8, 5.2, -7.4, 1.8, mond).gl(1, -7.6, -1.6, 4.4, -6, 1.6, mond).gl(-1.6, -6.2, -1.4, 3, -4.8, 1.4, mond).gl(-3, -14, -1, -1.4, -13.2, 1, mond).gl(-3, -6, -1, -1.4, -5.2, 1, mond);
			f.b(2.6, -10.8, -2.1, 3.8, -9.6, -1.7, 0x2A2A4A).b(1.4, -7.4, -1.9, 3, -6.9, -1.5, 0x2A2A4A).b(.6, -9, -.8, 2, -8, .8, 0xE8CC80);
			f.grp("float", 0, -9.6, 0).gl(-1.4, -10.4, -.7, 0, -9, .7, 0xBFD4FF);
			// Schattenranken am Rücken
			for (int i = 0; i < 4; i++) {
				int q = i % 2 == 0 ? 1 : -1;
				double y = i < 2 ? 2 : 6, up = i < 2 ? 2.2 : .4;
				f.on("body").grp("sway" + i, q * 1.5, (float) y, 2);
				for (int k = 0; k < 16; k++) {
					double j = k * .375, x = q * (1.5 + j * 1.9), yy = y - j * up + Math.sin(j * 1.3) * .8, w = 1.15 - j * .11;
					f.b(Math.min(x, x + q * 1.1), yy - w, 2.2, Math.max(x, x + q * 1.1), yy + w, 2.2 + w * 1.6, k % 4 < 2 ? ast : sh(ast, .07));
				}
				double x = q * 13.4, yy = y - 6 * up + Math.sin(7.8) * .8;
				f.gl(x - .7, yy - .7, 2.1, x + .7, yy + .7, 3.5, 0x9FB4FF);
			}
		});
	}

	private static F food(F f, int c, int d) {
		f.on("body").b(-4, 0, -2, 4, 12, 2, c).skull(c).bigEyes(0x3A2A22).mouth(0x7A3A32, 2.4).pair(2.8, -2.4, -4.2, 3.8, -1.7, -3.9, 0xFF9A9A);
		f.arms(l -> l.b(-2, -2, -2, 2, 7.6, 2, c).b(-2.3, 7, -2.3, 2.3, 10.2, 2.3, WHITE));
		return f.legs(l -> l.b(-2, 0, -2, 2, 9, 2, d).b(-2.2, 8.8, -3, 2.2, 12, 2.2, 0xE04A3A).b(-2.3, 11.2, -3.2, 2.3, 12, 2.3, WHITE)).on("head");
	}

	/** Roboter-Grundform; kopf: 0 = rund mit Antenne, 1 = Kasten mit Bildschirm, 2 = Kessel, 3 = Helm mit Sehschlitz. */
	private static F robot(F f, int c, int d, int g, int kopf) {
		f.on("body").b(-4.3, 0, -2.5, 4.3, 8, 2.5, c).b(-2.6, 7.6, -1.8, 2.6, 10, 1.8, d).b(-3.8, 9.6, -2.2, 3.8, 12, 2.2, c).b(-3, 1.2, -2.9, 3, 5.6, -2.3, d).gl(-1.2, 2.2, -3.1, 1.2, 4.6, -2.7, g).pair(1.8, 2, -3.05, 2.5, 2.7, -2.8, STEEL).pair(1.8, 4, -3.05, 2.5, 4.7, -2.8, STEEL);
		f.arms(l -> l.b(-2.6, -2.6, -2.4, 2, 1, 2.4, c).b(-1.3, .8, -1.3, 1.3, 5, 1.3, d).b(-2.2, 4.4, -2.2, 2.2, 8.6, 2.2, c).b(-2, 8.4, -1.6, -.6, 10.6, 1.6, d).b(.6, 8.4, -1.6, 2, 10.6, 1.6, d).gl(-2.4, 5.4, -1.2, -2, 6, 1.2, g));
		f.legs(l -> l.b(-1.5, 0, -1.5, 1.5, 6, 1.5, d).b(-2.1, 1, -2.1, 2.1, 4.2, 2.1, c).b(-2.2, 5.6, -2.3, 2.2, 10.6, 2.3, c).b(-2.4, 10.2, -3.2, 2.4, 12, 2.6, d).gl(-.8, 6.6, -2.5, .8, 7.4, -2.1, g));
		f.on("head");
		switch (kopf) {
			case 1 -> f.b(-4.6, -8.4, -4.2, 4.6, 0, 4.4, c).b(-4, -7.6, -4.9, 4, -.8, -4, 0x15201C).pair(1.4, -11.6, -.4, 1.9, -8, .2, STEEL).pair(1, -12.4, -.8, 2.3, -11.2, .6, d);
			case 2 -> f.b(-4.2, -7.4, -4.2, 4.2, 0, 4.2, c).b(-3.4, -9, -3.4, 3.4, -7, 3.4, d).gpair(.8, -5.4, -4.6, 3.2, -3, -4, g).pair(.5, -5.7, -4.4, 3.5, -2.7, -3.9, d).pix(0, -1.4, -4.2, .7, "d.d.d.d/d.d.d.d", 'd', d).pair(4, -5, -1.2, 5, -2.6, 1.2, STEEL);
			case 3 -> f.b(-4.2, -8.2, -4.2, 4.2, 0, 4.2, c).b(-4.4, -8.6, -4.5, 4.4, -5.4, 4.4, d).b(-3.8, -5.2, -4.35, 3.8, -3, -4, DARK).gpair(.8, -4.7, -4.6, 3.3, -3.6, -4.2, g).pair(3.8, -5.2, -1.6, 5, -1.6, 1.6, d);
			default -> f.b(-4, -8, -4, 4, 0, 4, c).b(-4.3, -5.8, -4.4, 4.3, -2.4, 1, d).gl(-3.2, -5, -4.65, 3.2, -3.2, -4.2, g).b(-.3, -11, -.3, .3, -7.8, .3, STEEL).gl(-.9, -12.4, -.9, .9, -10.8, .9, g).pair(3.8, -5.4, -1.4, 5, -2.8, 1.4, STEEL).b(-1.8, -1.8, -4.3, 1.8, -1.1, -3.9, d);
		}
		return f;
	}

	// ============================================================ Weltraum-Crew: eigene Wesen von eigenen Planeten
	/**
	 * Raumanzug aus Stoff und Platten mit Kragen, Schulter-Ringen und Anzeige auf der Brust.
	 * helm: 0 = Kapuze offen, 1 = offener Helm-Rahmen, 2 = nur Kopfhörer, 3 = Fliegerbrille.
	 */
	private static F crew(F f, int suit, int trim, int skin, int light, int helm) {
		int d = sh(suit, -.22);
		f.on("body").b(-4.3, 0, -2.4, 4.3, 12, 2.4, suit).b(-3.6, 1.6, -2.9, 3.6, 6.4, -2.2, trim).gl(-2.8, 2.4, -3.1, -.4, 4.2, -2.8, light).gl(.6, 2.4, -3.1, 1.4, 3.2, -2.8, 0xFF7A6A).gl(2, 2.4, -3.1, 2.8, 3.2, -2.8, 0x8CFF9A).b(-2.8, 4.8, -3.1, 2.8, 5.4, -2.8, d);
		f.b(-4.6, 9.4, -2.7, 4.6, 11, 2.7, d).pair(2, 9, -3.2, 3.8, 11.4, -2.4, trim).b(-4.4, -.8, -3, 4.4, 1, 3, trim).b(-3.9, 7, -2.6, 3.9, 7.7, -2.2, d);
		f.arms(l -> l.b(-2, -2, -2, 2, 7, 2, suit).b(-2.7, -2.7, -2.5, 2, -.6, 2.5, trim).b(-2.3, 3, -2.3, 2.3, 3.9, 2.3, d).b(-2.3, 6.2, -2.3, 2.3, 10.1, 2.3, trim).gl(-2.5, 6.8, -.9, -2.1, 8, .9, light));
		f.legs(l -> l.b(-2, 0, -2, 2, 9, 2, suit).b(-2.3, 4, -2.5, 2.3, 5.6, 2.2, d).b(-2.35, 8, -2.6, 2.35, 12, 2.4, trim).b(-2.45, 11, -3.2, 2.45, 12, 2.5, d)).skull(skin);
		switch (helm) {
			case 0 -> f.b(-4.7, -8.8, -3.4, 4.7, -7.6, 4.8, suit).b(-4.7, -8, -3.4, -3.9, .4, 4.8, suit).b(3.9, -8, -3.4, 4.7, .4, 4.8, suit).b(-4.5, -8, 3.8, 4.5, .4, 5, d);
			case 1 -> f.b(-5.2, -9.2, -4.8, 5.2, -7.8, 5.2, trim).b(-5.2, -8, -4.8, -4.2, .2, 5.2, suit).b(4.2, -8, -4.8, 5.2, .2, 5.2, suit).b(-5, -8, 4.2, 5, .2, 5.4, suit).b(-5, -.9, -5, 5, .5, -4, trim).gpair(4.9, -5.4, -1, 5.5, -3.4, 1, light);
			case 2 -> f.b(-4.5, -8.8, -.9, 4.5, -7.9, .9, trim).pair(3.9, -8.4, -.7, 4.7, -5, .7, trim).pair(3.9, -5.8, -1.8, 5.3, -2.2, 1.8, d).b(-5, -2.8, -4.6, -4.2, -2.2, -1.4, d).gl(-5, -3, -5.2, -4, -2, -4.4, light);
			default -> f.b(-4.3, -7.4, -4.3, 4.3, -5.8, 4.3, d).pair(.4, -8.2, -4.9, 3.8, -5.6, -4.1, trim).gpair(.9, -7.7, -5.1, 3.3, -6.1, -4.7, light);
		}
		return f;
	}

	static {
		add("crew", "orbi", "Kapitänin Orbi", f -> {
			crew(f, 0x2F4A8C, GOLD, 0x7FC8C0, 0x9BE8FF, 3).bigEyes(0x2A3A6A).mouth(0x3F7A78, 2.2).pads(GOLD, 0x2F4A8C);
			f.on("head").pair(1.4, -12.6, -.4, 2.2, -8, .4, 0x7FC8C0).gpair(.9, -14, -1, 2.7, -12.2, .8, 0xFFE98A);
		});
		add("crew", "mork", "Koch Morchel", f -> {
			crew(f, 0xE8E0D0, 0xD0603A, 0xEAD8B8, 0xFFB04A, 2).eyes(0x5A3A24).mouth(0x8A5A3A, 2.4).on("head").b(-6, -10.6, -6, 6, -8, 6, 0xC8503A).b(-4.4, -13, -4.4, 4.4, -10.2, 4.4, 0xD8644A).b(-4, -12, -4.8, -2, -10.4, -4.2, 0xFFF0D8).b(1, -12.4, -4.8, 3.4, -10.8, -4.2, 0xFFF0D8).b(-.8, -10.2, -6.4, 1, -8.6, -5.8, 0xFFF0D8);
			f.on("rarm").b(-1.4, 8, -7, -.6, 8.8, 1, STEEL).b(-2, 7.6, -9.4, 0, 9.4, -6.8, STEEL);
		});
		add("crew", "qualla", "Doktor Qualla", f -> {
			crew(f, WHITE, 0x4AB8C8, 0xB49AF0, 0xFF6A7A, 2).bigEyes(0x4A2A90).mouth(0x6A4AB0, 1.6).on("head").b(-4.8, -10.4, -4.8, 4.8, -7.6, 4.8, 0xC8B0FF).b(-3.4, -11.8, -3.4, 3.4, -10, 3.4, 0xD8C6FF);
			for (int i = 0; i < 4; i++) f.on("head").grp("sway" + i, 0, -8, 4).b(-4 + i * 2.2, -8, 4.2, -2.8 + i * 2.2, 1 + i % 2 * 2, 5.4, i % 2 == 0 ? 0xC8B0FF : 0xB49AF0);
			f.on("body").pix(0, 8.6, -2.6, .7, ".r./rrr/.r.", 'r', 0xFF5A6A);
		});
		add("crew", "schraubi", "Mechaniker Kolbo", f -> {
			crew(f, 0xE08A2A, 0x3F4450, 0x9AA8B8, 0xFFE04A, 3).glowEyes(0xFFE04A).mouth(0x3F4450, 3).on("head").b(-2.6, -10.6, -2.6, 2.6, -7.8, 2.6, 0x7C8A9A).pair(4, -5, -1.2, 5.4, -2.6, 1.2, 0x7C8A9A);
			f.on("rarm").b(-1.6, 7.6, -8, -.4, 8.8, 2, STEEL).b(-2.6, 7.4, -10, .6, 9, -7.6, STEEL).b(-1.6, 7.2, -10.4, -.4, 9.2, -8.8, 0x3F4450);
		});
		add("crew", "gloop", "Gloop", f -> {
			crew(f, 0x4A5568, 0x8CE06A, 0x7CE07A, 0xB8FF8A, 1).on("head").b(-2, -5.6, -4.5, 2, -2.2, -3.9, 0xFFFFFF).b(-1, -4.9, -4.7, 1, -2.9, -4.4, 0x1E3A1E).b(-2, -1.6, -4.3, 2, -.9, -3.9, 0x3F8A3E).b(-3.4, -.6, -4.4, -2, 2.6, -3.4, 0x7CE07A).b(1.6, -.4, -4.4, 2.8, 1.8, -3.4, 0x7CE07A).grp("float", 0, -11, 0).b(-1.4, -12.6, -1.4, 1.4, -10, 1.4, 0x8CF08A).b(1.8, -11.4, .4, 3, -10.2, 1.6, 0x8CF08A);
		});
		add("crew", "lumi", "Lichtkundlerin Lumi", f -> {
			crew(f, 0x5A3A8C, 0xF2D27A, 0xF7E8B0, 0xFFF0A0, 0).bigEyes(0x8A5A1A).mouth(0xC08A3A, 1.8).on("head").b(-.4, -11.6, -4.6, .4, -8.4, -3.8, 0xF2D27A).b(-.4, -11.6, -7, .4, -10.8, -4, 0xF2D27A).gl(-1.2, -11.8, -8.6, 1.2, -9.4, -6.4, 0xFFF6C0);
		});
		add("crew", "mira", "Navigatorin Miau-7", f -> {
			crew(f, 0x3A6A7A, 0xF0A8B8, 0xF2DCC0, 0x9BE8FF, 2).ears(0xE0A060, 0xF5A3B8, "spitz").bigEyes(0x3F8AB0).snout(WHITE, 0xF08AA0, 3.2, .8).tail(0xE0A060, 0xF2DCC0, 8, 1.6, 1).on("head").b(-4.2, -8.3, -4.2, 4.2, -6.4, 1, 0xE0A060);
		});
		add("crew", "krater", "Felsling Krater", f -> {
			crew(f, 0x6B5A4A, 0xC0C4CC, 0x8A8478, 0xFFA04A, 2).glowEyes(0xFFB05A).mouth(0x4A463E, 3.4).on("head").b(-4.6, -9.6, -3, -.6, -7.4, 3, 0x9A9488).b(.4, -10.6, -2, 4.4, -7.4, 4, 0x7A7468).b(-5, -4, 0, -3.6, -1, 3, 0x7A7468).b(1.4, -7, -4.5, 3.6, -5.6, -3.8, 0x6A645A);
		});
		add("crew", "flora", "Gärtnerin Farnia", f -> {
			crew(f, 0x4F8A5A, 0xE8D8A8, 0xB8E08A, 0xD0FF9A, 0).eyes(0x2F6A2A).mouth(0x5F9A4A, 2);
			for (int i = 0; i < 5; i++) f.on("head").grp("sway" + i, 0, -8, 0).b(-4 + i * 1.7, -12 - i * 3 % 4, -1 + i % 2, -2.8 + i * 1.7, -8, .2 + i % 2, i % 2 == 0 ? 0x5FB04A : 0x82D05E);
			f.on("head").gl(1.6, -9.8, -5, 4, -7.6, -3.8, 0xFF9AD0).on("body").b(-2.4, 1, 2.2, 2.4, 9, 5, 0xD8F0E0).b(-2.7, .4, 2.2, 2.7, 1.6, 5.3, 0xE8D8A8).b(-1.4, 3, 2.6, 1.4, 8.6, 5.2, 0x5FB04A);
		});
		add("crew", "zyklo", "Späher Zyklo", f -> crew(f, 0x8C3A4A, 0xE8D0B0, 0xE88A6A, 0xFFD24A, 0).on("head").b(-2.4, -6.2, -4.6, 2.4, -2.2, -3.9, 0xFFFFFF).b(-1.4, -5.4, -4.8, 1.4, -2.8, -4.4, 0x4A8AD0).b(-.6, -4.8, -4.95, .6, -3.4, -4.7, 0x15151A).b(-2.6, -7, -4.8, 2.6, -6, -4, 0xC8704F).mouth(0x8A3A2A, 2.6).pair(1.4, -1.6, -4.5, 2, -.6, -4, WHITE));
		add("crew", "kristalla", "Funkerin Kristalla", f -> {
			crew(f, 0x2A3A5A, 0x8FD8F0, 0xA8E4F4, 0x8FF0FF, 2).glowEyes(0xFFFFFF).mouth(0x5AA0C0, 1.8);
			for (int i = 0; i < 6; i++) f.on("head").gl(-4 + i * 1.4, -10.6 - i * 5 % 4, -2.4 + i * 3 % 5, -2.9 + i * 1.4, -7.8, -1.2 + i * 3 % 5, i % 2 == 0 ? 0x8FF0FF : 0xC8A8FF);
		});
		add("crew", "nebelo", "Nebelo", f -> {
			crew(f, 0x23283A, 0xA06BE0, 0x3A2F5A, 0xE08AFF, 1).gpair(1, -5, -4.5, 3, -3, -3.9, 0xFFC0F8).on("head").gl(-3, -7, -4.3, -2.4, -6.4, -3.9, 0xFFFFFF).gl(2, -2, -4.3, 2.6, -1.4, -3.9, 0x9BE8FF).gl(-1.4, -1.6, -4.3, -.9, -1.1, -3.9, 0xFFE98A).gl(.2, -7, -4.3, .7, -6.5, -3.9, 0xFF9AD0);
		});
		add("crew", "bruno", "Lader Brummbart", f -> crew(f, 0xB08A3A, 0x5A3A24, SKIN, 0xFFE04A, 3).eyes(0x3A2A1A).nose(0xDDA47C).brows(0x5A3A24).on("head").b(-4.2, -2.2, -4.8, 4.2, 2, -3.6, 0x6B4429).b(-3, 1.6, -4.6, 3, 4, -3.6, 0x5A3A24).b(-4.3, -8.6, -4.2, 4.3, -7.2, 4.4, 0x6B4429));
		add("crew", "pip", "Praktikant Pip", f -> {
			crew(f, 0xF2C230, 0x4A5AA0, 0xF2C8A8, 0x9BE8FF, 1).bigEyes(0x5A3A8A).mouth(0xB05A4A, 2.8).on("head").b(-3.8, -7.8, -4.5, 3.8, -6.4, -3.8, 0xE0703A).pair(2.6, -2.6, -4.3, 3.8, -2, -3.9, 0xF59A8A).on("larm").b(-.4, 6.4, -5.4, 3, 11, -4.6, 0x4A5AA0).gl(0, 6.8, -5.6, 2.6, 10, -5.2, 0x9BE8FF);
		});
		add("crew", "tentaklo", "Tentaklo", f -> {
			crew(f, 0x3A3A48, 0xF07A6A, 0xE06A7A, 0xFFB0A0, 2).eyes(0x3A1420);
			for (int i = 0; i < 5; i++) f.on("head").grp("sway" + i, 0, -1, -4).b(-3.8 + i * 1.6, -1.6, -5.2, -2.6 + i * 1.6, 3 + i * 3 % 4, -3.8, i % 2 == 0 ? 0xE06A7A : 0xF08A92);
			f.on("head").b(-4.2, -9.6, -3, 4.2, -7.6, 4.6, 0xD05A6C);
		});
		add("crew", "piepsi", "Drohnenpilot Piepser", f -> {
			crew(f, 0x5AA0D8, WHITE, 0xFFD85A, 0xFFF0A0, 3).pair(1.4, -4.6, -4.4, 2.8, -3.2, -3.9, 0x15151A).on("head").b(-1.6, -3, -6.4, 1.6, -1.6, -3.8, 0xF08A30).b(-1.3, -1.7, -5.8, 1.3, -.8, -3.8, 0xD87420).b(-.6, -11, -1, .6, -8, .6, 0xFFD85A).b(.4, -10.4, 0, 1.6, -8, 1.4, 0xF2C230);
			f.arms(l -> l.b(-3.4, 1, -1.4, -1.8, 6, 2.2, 0xFFD85A));
		});
		add("crew", "eisi", "Kälteforscher Glazius", f -> crew(f, 0xDDEAF6, 0x5A8AC8, 0xC8E8F8, 0x9BE8FF, 0).eyes(0x2A5AA0).mouth(0x7AA8C8, 2.2).brows(WHITE).on("head").b(-5, -9.2, -4.4, 5, -7.6, -3, WHITE).b(-5, -8.4, -4.4, -4.2, .6, -3, WHITE).b(4.2, -8.4, -4.4, 5, .6, -3, WHITE).b(-1.8, -1, -4.8, 1.8, 1.6, -3.8, WHITE));
		add("crew", "voltra", "Elektrikerin Voltra", f -> {
			crew(f, 0x23283A, 0xFFE04A, TAN, 0xFFF27A, 2).bigEyes(0x8A6A1A).mouth(0x7A3A2A, 2.2).hair(0x4AE0FF, "zacken").on("body").pix(0, 8.6, -2.6, .5, "..yy/.yy./yyyy/.yy./yy..", 'y', 0xFFE04A);
		});
		add("crew", "kugli", "Planetenkind Rondo", f -> {
			crew(f, 0x7A4AA0, 0xF0B060, 0xE8A86A, 0xFFD8A0, 2).bigEyes(0x5A2A1A).mouth(0x9A5A3A, 2.4).on("head").b(-4.2, -6.8, -4.2, 4.2, -5.8, 4.2, 0xC8804A).grp("spin", 0, -7, 0).b(-7.4, -7.3, -7.4, 7.4, -6.8, -5.8, 0xF7DCA8).b(-7.4, -7.3, 5.8, 7.4, -6.8, 7.4, 0xF7DCA8).b(-7.4, -7.3, -6, -5.8, -6.8, 6, 0xF0B060).b(5.8, -7.3, -6, 7.4, -6.8, 6, 0xF0B060);
		});
		add("crew", "wuffo", "Sicherheitschef Wuffo", f -> crew(f, 0x3F4A5A, 0xC03A4A, 0xA87A4E, 0xFF7A6A, 2).eyes(0x2A1B12).snout(0xE0C09A, 0x2A1B12, 4, 2).tail(0xA87A4E, 0xE0C09A, 5, 1.8, 1.2).on("head").pair(3.8, -8, -1.4, 5.4, -2.6, 1.4, 0x6B4429).b(-1.2, -.9, -6.2, 1.2, .8, -5.4, 0xF08AA0));
		add("crew", "dreiauge", "Orakel Trinox", f -> crew(f, 0x8A6AB8, 0xE8E0F4, 0x9AD0A0, 0xD8A8FF, 0).eyes(0x5A2A8A).on("head").b(-1, -7, -4.3, 1, -5.4, -3.9, 0xFFFFFF).gl(-.6, -6.7, -4.5, .6, -5.7, -4.2, 0xC87AFF).b(-1.4, -1.7, -4.2, 1.4, -1.2, -3.9, 0x4F8A5A).cape(0x6A4A98, 0xC8B0E8, 14));
		add("crew", "roboeins", "Bordroboter Bim", f -> {
			crew(f, 0xD8DEE8, 0xF07A3A, 0xE8ECF2, 0x6BE8FF, 2).on("head").b(-3.6, -6.6, -4.4, 3.6, -1.4, -3.9, 0x1E2430).pix(0, -4, -4.4, .8, ".C...C./CCC.CCC/......./..C.C../...C...", 'C', 0x6BE8FF).b(-1.4, -10, -1.4, 1.4, -7.8, 1.4, 0xF07A3A).grp("spin", 0, -10, 0).b(-4, -10.8, -.6, 4, -10.2, .6, STEEL);
		});
		add("crew", "sandy", "Wüstenläuferin Dunya", f -> crew(f, 0xC8A060, 0x7A4A2A, 0xB97F56, 0x8FE8FF, 0).eyes(0x3A6A5A).on("head").b(-4.4, -2.8, -4.6, 4.4, .6, 4.4, 0xD8644A).b(-4.5, -.4, -4.8, 4.5, 1.8, 4.7, 0xC0503A).grp("tail", 3, 0, 4).b(2, -.4, 4, 4, 7, 5, 0xD8644A));
		add("crew", "schleimi", "Zwilling Blobb & Bla", f -> {
			crew(f, 0xE06A9A, 0x4A3A6A, 0x8AC8F0, 0xFFB0E0, 1).bigEyes(0x2A4A8A).mouth(0x4A80A8, 2.8).on("head").grp("hop", 0, -9, 0).b(-2.6, -13.4, -2.4, 2.6, -9, 2.4, 0xF0A0D0).pair(.5, -12, -2.7, 1.5, -10.8, -2.3, 0x4A1A3A).b(-.8, -10.4, -2.7, .8, -10, -2.3, 0xA04A80);
		});
	}
}
