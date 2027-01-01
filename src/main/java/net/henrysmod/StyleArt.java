package net.henrysmod;

import net.henrysmod.StyleData.Look;

import java.awt.image.BufferedImage;
import java.util.Arrays;

/**
 * Malt die Styles ganz dezent: Form, Pixel und Schatten bleiben wie in Minecraft, nur die Farbe ändert sich, und oft nur an
 * einem Teil (Griff, Kristall innen, Augen vom Totem). Reines Java, damit man es ohne Spiel testen kann.
 */
public final class StyleArt {
	public static final String PREFIX = "style:";
	/** Anhang für Totems, bei denen nur die Augen anders sind. */
	public static final String EYES = "+augen";

	private StyleArt() {
	}

	public static boolean is(String pack) {
		return pack != null && pack.startsWith(PREFIX);
	}

	public static boolean eyesOnly(String pack) {
		return pack != null && pack.endsWith(EYES);
	}

	public static Look look(String pack) {
		if (!is(pack)) return null;
		return StyleData.look(pack.substring(PREFIX.length(), pack.length() - (eyesOnly(pack) ? EYES.length() : 0)));
	}

	// ------------------------------------------------------------ Farben

	static int mix(int a, int b, float t) {
		int r = Math.round((a >> 16 & 255) * (1 - t) + (b >> 16 & 255) * t), g = Math.round((a >> 8 & 255) * (1 - t) + (b >> 8 & 255) * t);
		return r << 16 | g << 8 | Math.round((a & 255) * (1 - t) + (b & 255) * t);
	}

	static float lum(int c) {
		return ((c >> 16 & 255) * .3f + (c >> 8 & 255) * .59f + (c & 255) * .11f) / 255f;
	}

	/** Helligkeit fürs Umfärben: kräftige Farben zählen heller, sonst würde Rot oder Orange schmutzig braun. */
	private static float bright(int c) {
		return lum(c) * .5f + Math.max(c >> 16 & 255, Math.max(c >> 8 & 255, c & 255)) / 510f;
	}

	/** Die Farbe c, aber so hell wie u. */
	private static int light(int c, float u) {
		float l = bright(c);
		return l >= u ? mix(0, c, l < .001f ? 0 : u / l) : mix(c, 0xFFFFFF, (u - l) / (1.001f - l));
	}

	/** Sechs Töne für Mützen und Augen, dunkel bis hell. */
	static int tone(int c, int t) {
		return switch (Math.max(0, Math.min(5, t))) {
			case 0 -> mix(0x0E0A1C, c, .2f);
			case 1 -> mix(0x20143C, c, .42f);
			case 2 -> mix(0x20183C, c, .74f);
			case 3 -> c & 0xFFFFFF;
			case 4 -> mix(c, 0xFFF8D8, .32f);
			default -> mix(c, 0xFFFFF4, .68f);
		};
	}

	private static int alpha(int src, int rgb) {
		return src & 0xFF000000 | rgb & 0xFFFFFF;
	}

	// ------------------------------------------------------------ Einfärben

	private interface Part {
		/** Wie stark dieser Bildpunkt gefärbt wird, 0 = bleibt wie im Original. */
		float at(int x, int y, int r, int g, int b);
	}

	/**
	 * Färbt um und behält die Helligkeit fast genau: Schatten und Mitte in main, die hellen Stellen gehen leicht Richtung second.
	 */
	private static int[] tint(int main, int second, int[] p, int w, Part part) {
		float lo = 1, hi = 0;
		float[] k = new float[p.length];
		for (int i = 0; i < p.length; i++) if (p[i] >>> 24 > 8) {
			k[i] = part.at(i % w, i / w, p[i] >> 16 & 255, p[i] >> 8 & 255, p[i] & 255);
			if (k[i] <= 0) continue;
			lo = Math.min(lo, bright(p[i]));
			hi = Math.max(hi, bright(p[i]));
		}
		int[] o = p.clone();
		for (int i = 0; i < p.length; i++) if (k[i] > 0) {
			float u = bright(p[i]), t = hi - lo < .02f ? .5f : (u - lo) / (hi - lo);
			int c = mix(main, second, Math.max(0, t - .45f) * .9f);
			// ein Stück heller oder dunkler je nach Farbe, sonst wären Schwarz und Weiß dasselbe Grau
			float to = Math.min(.97f, u * (.7f + bright(c) * .42f));
			o[i] = alpha(p[i], mix(p[i] & 0xFFFFFF, light(c, to), k[i]));
		}
		return o;
	}

	private static int sat(int r, int g, int b) {
		return Math.max(r, Math.max(g, b)) - Math.min(r, Math.min(g, b));
	}

	/** Holz: Griff, Bogen, Schild. */
	private static boolean wood(int r, int g, int b) {
		return r > g && g > b && r - b > 22 && r < 200 && g < 150 && g * 10 > r * 6;
	}

	/** Bild für eine Datei; van = Minecraft-Original. */
	public static BufferedImage render(String pack, String path, BufferedImage van) {
		Look l = look(pack);
		if (van == null || l == null) return null;
		int w = van.getWidth(), h = van.getHeight();
		int[] p = van.getRGB(0, 0, w, h, null, 0, w);
		StyleForm.Canvas neu = StyleForm.has(l) ? StyleForm.fresh(l, path) : null;
		if (neu != null) {
			BufferedImage out = new BufferedImage(neu.w, neu.h, BufferedImage.TYPE_INT_ARGB);
			out.setRGB(0, 0, neu.w, neu.h, neu.px, 0, neu.w);
			return out;
		}
		int[] o = StyleForm.has(l) ? StyleForm.paint(l, p, w, h, path) : null;
		if (o == null) o = path.equals("item/totem_of_undying") ? totem(l, p, w, eyesOnly(pack)) : paint(l, p, w, h, path);
		BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
		out.setRGB(0, 0, w, h, o, 0, w);
		return out;
	}

	private static int[] paint(Look l, int[] p, int w, int h, String path) {
		int m = l.main(), s = l.second(), g0 = l.gem();
		String n = path.substring(path.lastIndexOf('/') + 1);
		if (path.startsWith("entity/end_crystal/")) return tint(m, g0, p, w, (x, y, r, g, b) -> y < h / 2 && x >= w / 2 ? 1 : 0);
		if (path.startsWith("gui/container/")) return tint(m, m, p, w, (x, y, r, g, b) -> r + g + b == 0 ? 0 : r > 180 ? .3f : .42f);
		if (n.equals("container") || n.equals("food_empty")) return p;
		if (n.startsWith("hotbar")) return tint(n.equals("hotbar") ? m : s, g0, p, w, (x, y, r, g, b) -> .6f);
		if (n.equals("food_full")) return tint(m, s, p, w, (x, y, r, g, b) -> wood(r, g, b) || sat(r, g, b) > 60 ? .7f : 0);
		if (path.startsWith("misc/")) return tint(m, g0, p, w, (x, y, r, g, b) -> 1);
		// Feuer muss leuchten: bei dunklen Looks die hellere Farbe nehmen
		if (n.startsWith("fire_") || n.endsWith("flame")) return tint(bright(m) < .55f && bright(s) > bright(m) ? mix(m, s, .7f) : m, g0, p, w, (x, y, r, g, b) -> 1);
		if (path.startsWith("particle/") || n.equals("full")) return tint(m, s, p, w, (x, y, r, g, b) -> 1);
		if (path.startsWith("block/")) return switch (n) {
			case "cobblestone" -> tint(m, s, p, w, (x, y, r, g, b) -> .45f);
			case "obsidian" -> tint(m, s, p, w, (x, y, r, g, b) -> .85f);
			case "tnt_side", "tnt_top", "tnt_bottom" -> tint(m, s, p, w, (x, y, r, g, b) -> sat(r, g, b) > 60 ? .9f : 0);
			// die lila Stellen vom Anker, der Stein nur zart, die gelben Ladungen in der Leuchtfarbe
			default -> n.startsWith("respawn_anchor") ? tint(m, s, p, w, (x, y, r, g, b) -> r > 120 && g > 90 && r > b ? 0 : sat(r, g, b) > 60 ? 1 : .5f) : tint(m, s, p, w, (x, y, r, g, b) -> 1);
		};
		if (path.contains("shield")) return tint(m, s, p, w, (x, y, r, g, b) -> Math.abs(r - b) > 24 ? .85f : 0);
		if (path.contains("/wings/") || n.equals("elytra")) return tint(m, s, p, w, (x, y, r, g, b) -> .75f);
		if (path.contains("humanoid")) return armor(l, p, w, 64);
		if (n.equals("end_crystal")) return tint(m, g0, p, w, (x, y, r, g, b) -> sat(r, g, b) > 45 && r > g + 20 ? 1 : 0);
		if (n.endsWith("golden_apple")) {
			int[] o = tint(m, n.startsWith("ench") ? g0 : s, p, w, (x, y, r, g, b) -> y * 16 / w < 4 ? 0 : .85f);
			// ein paar Funken, damit man den verzauberten Apfel erkennt
			if (n.startsWith("ench") && w == 16) for (int i : new int[]{3 * 16 + 2, 16 + 12, 9 * 16 + 14, 14 * 16 + 1}) if (o[i] >>> 24 < 8) o[i] = 0xFF000000 | tone(g0, 4);
			return o;
		}
		if (n.equals("experience_bottle")) return tint(m, s, p, w, (x, y, r, g, b) -> sat(r, g, b) > 40 && y * 16 / w > 4 ? 1 : 0);
		if (n.contains("potion") || n.equals("glass_bottle")) {
			int[] o = tint(m, s, p, w, (x, y, r, g, b) -> r > b + 20 ? 1 : 0);
			return tint(s, g0, o, w, (x, y, r, g, b) -> p[y * w + x] == o[y * w + x] ? .45f : 0);
		}
		if (n.startsWith("bow") || n.startsWith("crossbow")) return tint(m, s, p, w, (x, y, r, g, b) -> sat(r, g, b) > 14 ? .75f : 0);
		if (n.equals("ender_pearl") || n.equals("wind_charge") || n.equals("breeze_rod")) return tint(m, s, p, w, (x, y, r, g, b) -> .9f);
		if (n.endsWith("arrow")) return tint(m, s, p, w, (x, y, r, g, b) -> wood(r, g, b) ? 0 : .8f);
		if (n.contains("trident")) return tint(m, s, p, w, (x, y, r, g, b) -> .65f);
		if (n.matches(".*_(helmet|chestplate|leggings|boots)")) return armor(l, p, w, 16);
		return tool(l, p, w, n);
	}

	/** Klinge bleibt fast das Material, der Griff bekommt die Farbe. */
	private static int[] tool(Look l, int[] p, int w, String n) {
		boolean mace = n.equals("mace"), sword = n.endsWith("_sword"), wooden = n.startsWith("wooden_");
		Part grip = (x, y, r, g, b) -> {
			int d = (x - y) * 16 / w;
			if (mace) return d < -2 ? 1 : 0;
			return wooden ? d < (sword ? -6 : 0) ? 1 : 0 : wood(r, g, b) || d < (sword ? -7 : -5) ? 1 : 0;
		};
		int[] o = tint(l.main(), l.gem(), p, w, grip);
		return tint(l.second(), l.gem(), o, w, (x, y, r, g, b) -> {
			int c = p[y * w + x];
			return grip.at(x, y, c >> 16 & 255, c >> 8 & 255, c & 255) > 0 ? 0 : .3f;
		});
	}

	/** Rüstung: das Material bleibt erkennbar, unten ein Saum in der Farbe. */
	private static int[] armor(Look l, int[] p, int w, int base) {
		int k = Math.max(1, w / base);
		int[] o = tint(l.main(), l.second(), p, w, (x, y, r, g, b) -> .42f);
		return tint(l.main(), l.gem(), o, w, (x, y, r, g, b) -> {
			int i = (y + k) * w + x;
			return i >= p.length || p[i] >>> 24 < 8 ? 1 : 0;
		});
	}

	// ------------------------------------------------------------ Totems

	/** Der normale Totem: andere Augen, und wenn gewünscht eine kleine Mütze und ein winziges Detail. */
	private static int[] totem(Look l, int[] p, int w, boolean eyesOnly) {
		int[] o = p.clone();
		int eye = eyesOnly ? l.main() : l.gem();
		// helles Gelb und Weiß sieht man auf dem goldenen Gesicht nicht
		if (!eyesOnly && lum(eye) > .72f && (eye >> 16 & 255) > 200) eye = lum(l.second()) < lum(l.main()) ? l.second() : l.main();
		for (int i = 0; i < p.length; i++) if (p[i] >>> 24 > 8 && (p[i] >> 8 & 255) > (p[i] >> 16 & 255) + 40) o[i] = alpha(p[i], lum(p[i]) > .55f ? eye : tone(eye, 2));
		if (eyesOnly || w != 16 || p.length != 256) return o;
		put(o, l, StyleData.detail(l.detail()), false);
		put(o, l, StyleData.hat(l.hat()), true);
		return o;
	}

	private static int ink(Look l, char c) {
		if (c >= '1' && c <= '5') return tone(l.main(), c - '0');
		if (c >= '6' && c <= '8') return tone(l.second(), c - '5');
		if (c == '9') return tone(l.gem(), 3);
		if (c == '0') return tone(l.gem(), 2);
		return StyleData.color(c);
	}

	private static void put(int[] o, Look l, String[] s, boolean hat) {
		String[] at = s[0].split(",");
		int x0 = Integer.parseInt(at[0]), y0 = Integer.parseInt(at[1]);
		String[] rows = Arrays.copyOfRange(s, 1, s.length);
		boolean[] mine = new boolean[256];
		for (int j = 0; j < rows.length; j++) for (int i = 0; i < rows[j].length(); i++) {
			int c = ink(l, rows[j].charAt(i)), x = x0 + i, y = y0 + j;
			if (c < 0 || x > 15 || y > 15) continue;
			o[y * 16 + x] = 0xFF000000 | c;
			mine[y * 16 + x] = true;
		}
		if (!hat) return;
		// Licht oben links, dunkler Rand rechts
		int[] q = o.clone();
		for (int i = 0; i < 256; i++) if (mine[i]) {
			int x = i % 16, y = i / 16;
			boolean l0 = x == 0 || o[i - 1] >>> 24 < 8, r0 = x == 15 || o[i + 1] >>> 24 < 8, u0 = y == 0 || o[i - 16] >>> 24 < 8;
			if (r0 && !l0) q[i] = 0xFF000000 | mix(o[i], 0x20143C, .4f);
			else if (u0 && !r0) q[i] = 0xFF000000 | mix(o[i], 0xFFFFF0, .22f);
		}
		System.arraycopy(q, 0, o, 0, 256);
	}
}
