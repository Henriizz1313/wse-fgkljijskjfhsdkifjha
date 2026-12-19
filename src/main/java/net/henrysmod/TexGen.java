package net.henrysmod;

import java.awt.Color;
import java.awt.image.BufferedImage;

/**
 * Eingebaute Textur-Varianten: färbt die Original-Texturen um (Farben, Verläufe, Kristall, Verkrustet, Neon, Weihnachten).
 * Funktioniert für jede Kategorie, weil immer die Minecraft-Textur als Vorlage dient.
 */
public final class TexGen {
	public static final String PREFIX = "gen:";

	/** id, Anzeigename, Art, Farben. Art: t = Farbe, g = Verlauf, r = Regenbogen, sonst Spezial-Effekt. */
	public record Style(String id, String name, String kind, int... cols) {}

	public static final Style[] STYLES = {
		// Kristall-Look und helle Packs
		new Style("crystal", "Kristall", "crystal", 0x9FE8FF),
		new Style("crystal_pink", "Rosenkristall", "crystal", 0xFFB3DE),
		new Style("white", "Schneeweiß", "t", 0xF4F4FF),
		new Style("midnight", "Mitternacht", "g", 0x05061A, 0x1A2A6B, 0x6A8BFF),
		// Farben
		new Style("red", "Rubinrot", "t", 0xE5263A),
		new Style("orange", "Orange", "t", 0xFF8A1A),
		new Style("gold", "Gold", "t", 0xFFC83A),
		new Style("lemon", "Zitrone", "t", 0xF4FF5A),
		new Style("lime", "Limette", "t", 0x7CFF4A),
		new Style("emerald", "Smaragd", "t", 0x1ED27A),
		new Style("teal", "Türkis", "t", 0x1AD6C8),
		new Style("ice", "Eisblau", "t", 0x7FD8FF),
		new Style("sapphire", "Saphir", "t", 0x2F6BFF),
		new Style("amethyst", "Amethyst", "t", 0x9B4DFF),
		new Style("magenta", "Magenta", "t", 0xFF3DD2),
		new Style("rose", "Rosé", "t", 0xFF8AB8),
		new Style("cherry", "Kirsche", "t", 0xB0123A),
		new Style("copper", "Kupfer", "t", 0xD9773E),
		new Style("dark", "Obsidian-Schwarz", "t", 0x3A2E52),
		// Verläufe
		new Style("sunset", "Sonnenuntergang", "g", 0xFF3D6E, 0xFF9A3D, 0xFFE066),
		new Style("ocean", "Ozean", "g", 0x0A3D91, 0x1AC8FF, 0xA8FFF1),
		new Style("aurora", "Polarlicht", "g", 0x3DFF8A, 0x1AD6FF, 0xA84DFF),
		new Style("lava", "Lava", "g", 0x3A0500, 0xFF3A0A, 0xFFD23A),
		new Style("blaze", "Flammengold", "g", 0xB34700, 0xFFB000, 0xFFF3A0),
		new Style("galaxy", "Galaxie", "g", 0x140A3A, 0x7A2BFF, 0xFF6AD5),
		new Style("toxic", "Toxisch", "g", 0x1A3A00, 0x7CFF1A, 0xE6FF6A),
		new Style("rainbow", "Regenbogen", "r"),
		// Effekte
		new Style("neon_purple", "Neon Lila", "neon", 0xC04DFF),
		new Style("neon_green", "Neon Grün", "neon", 0x3DFF6A),
		new Style("neon_blue", "Neon Blau", "neon", 0x3DC8FF),
		new Style("enc_diamond", "Verkrustet Diamant", "enc", 0x2A2A34, 0x5CF2FF),
		new Style("enc_ruby", "Verkrustet Rubin", "enc", 0xD9A520, 0xFF2A3A),
		new Style("enc_amethyst", "Verkrustet Amethyst", "enc", 0x2E1F44, 0xC77DFF),
		new Style("enc_emerald", "Verkrustet Smaragd", "enc", 0xE8E8F0, 0x1EE07A),
		new Style("frost", "Frost", "frost", 0xBFEFFF),
		// Weihnachten
		new Style("xmas_candy", "❄ Zuckerstange", "candy"),
		new Style("xmas_tree", "❄ Tannenbaum", "tree"),
		new Style("xmas_snow", "❄ Schnee", "snow"),
		new Style("xmas_ginger", "❄ Lebkuchen", "ginger"),
		new Style("xmas_lights", "❄ Lichterkette", "lights"),
		new Style("xmas_gift", "❄ Geschenk", "gift"),
		new Style("xmas_santa", "❄ Weihnachtsmann", "santa"),
		new Style("xmas_icicle", "❄ Eiszapfen", "icicle"),
		new Style("xmas_night", "❄ Winternacht", "night"),
		new Style("xmas_reindeer", "❄ Rentier", "reindeer"),
	};

	private TexGen() {
	}

	/** Stichwörter für die Suche. */
	public static String tags(Style s) {
		if (s.id().startsWith("xmas_")) return "winter weihnachten xmas schnee eingebaut";
		return switch (s.kind()) {
			case "t" -> "farbe eingebaut";
			case "g", "r" -> "verlauf bunt eingebaut";
			case "crystal" -> "kristall glas eingebaut";
			case "neon" -> "neon leuchten eingebaut";
			case "enc" -> "verkrustet edelstein eingebaut";
			case "frost" -> "frost eis winter eingebaut";
			default -> "eingebaut";
		};
	}

	public static boolean is(String packId) {
		return packId != null && packId.startsWith(PREFIX);
	}

	public static Style style(String packId) {
		String id = packId.substring(PREFIX.length());
		for (Style s : STYLES) if (s.id().equals(id)) return s;
		return null;
	}

	private static int hash(int x, int y) {
		int h = x * 73856093 ^ y * 19349663;
		h ^= h >>> 13;
		h *= 0x5bd1e995;
		return (h ^ h >>> 15) & 0x7FFFFFFF;
	}

	private static int mix(int a, int b, float t) {
		t = Math.max(0, Math.min(1, t));
		int r = Math.round(((a >> 16) & 255) * (1 - t) + ((b >> 16) & 255) * t);
		int g = Math.round(((a >> 8) & 255) * (1 - t) + ((b >> 8) & 255) * t);
		int bl = Math.round((a & 255) * (1 - t) + (b & 255) * t);
		return (r << 16) | (g << 8) | bl;
	}

	/** Farbe mit Helligkeit L (0..1): dunkel = abgedunkelt, hell = Richtung Weiß. */
	private static int shade(int col, float l) {
		l = Math.max(0, Math.min(1, (l - 0.5f) * 1.15f + 0.5f));
		if (l < 0.55f) return mix(0x000000, col, l / 0.55f * 0.95f + 0.05f);
		return mix(col, 0xFFFFFF, (l - 0.55f) / 0.45f * 0.75f);
	}

	private static int grad(int[] cols, float t) {
		t = Math.max(0, Math.min(0.9999f, t)) * (cols.length - 1);
		int i = (int) t;
		return mix(cols[i], cols[i + 1], t - i);
	}

	/** Farbverlauf dunkel → Farbe → hell, mit leichtem Farbton-Versatz (Schatten kühler, Lichter wärmer) wie bei gemalter Pixel-Art. */
	private static int ramp(int col, float t) {
		t = Math.max(0, Math.min(1, t));
		int dark = mix(col, 0x12081E, 0.82f), light = mix(col, 0xFFFBEA, 0.72f);
		return t < 0.5f ? mix(dark, col, t / 0.5f) : mix(col, light, (t - 0.5f) / 0.5f);
	}

	private static int lighten(int c, float f) {
		return mix(c, 0xFFFFFF, f);
	}

	private static int darken(int c, float f) {
		return mix(c, 0x000000, f);
	}

	private static boolean clear(BufferedImage im, int x, int f0, int fy, int fh) {
		if (x < 0 || x >= im.getWidth() || fy < 0 || fy >= fh) return false;
		return (im.getRGB(x, f0 + fy) >>> 24) == 0;
	}

	/** Abstand (in Texel) zur nächsten durchsichtigen Stelle bzw. zum Rand (border = Rand zählt mit), höchstens 4. */
	private static int dist(BufferedImage im, int x, int y, int fh, int px, boolean border) {
		int f0 = (y / fh) * fh, fy = y - f0;
		for (int d = 1; d <= 4; d++) {
			for (int oy = -d; oy <= d; oy++)
				for (int ox = -d; ox <= d; ox++) {
					if (Math.max(Math.abs(ox), Math.abs(oy)) != d) continue;
					int nx = x + ox * px, ny = fy + oy * px;
					if (nx < 0 || ny < 0 || nx >= im.getWidth() || ny >= fh) {
						if (border) return d - 1;
						continue;
					}
					if ((im.getRGB(nx, f0 + ny) >>> 24) == 0) return d - 1;
				}
		}
		return 4;
	}

	/** Texel bis zur durchsichtigen Stelle bzw. zum oberen Rand darüber (höchstens 6). */
	private static int fromTop(BufferedImage im, int x, int y, int fh, int px) {
		int f0 = (y / fh) * fh, fy = y - f0;
		for (int k = 1; k <= 6; k++) {
			int ny = fy - k * px;
			if (ny < 0 || (im.getRGB(x, f0 + ny) >>> 24) == 0) return k - 1;
		}
		return 6;
	}

	private static boolean bulb(int gx, int gy) {
		int wy = (int) Math.round(Math.sin(gx * 0.8) * 1.4);
		return Math.floorMod(gy - wy, 5) == 0 && gx % 3 == 0;
	}

	private static final int[] BULBS = {0xFF3048, 0xFFD838, 0x38A8FF, 0x58FF78, 0xFF7AE0};

	/** Erzeugt die Variante aus der Original-Textur (Helligkeit wird pro Bild normalisiert, Ränder und Kanten schattiert). */
	public static BufferedImage apply(Style s, BufferedImage src) {
		if (src == null) return null;
		int w = src.getWidth(), h = src.getHeight();
		int fh = h > w && h % w == 0 ? w : h; // Animationen: Bilder untereinander
		BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
		int px = Math.max(1, w / 16); // Pixelgröße bei hochauflösenden Texturen
		int GW = Math.max(1, w / px), GH = Math.max(1, fh / px);
		int frames = h / fh;
		float[] lo = new float[frames], hi = new float[frames];
		java.util.Arrays.fill(lo, 1f);
		for (int y = 0; y < h; y++)
			for (int x = 0; x < w; x++) {
				int p = src.getRGB(x, y);
				if ((p >>> 24) < 8) continue;
				float l = (0.299f * ((p >> 16) & 255) + 0.587f * ((p >> 8) & 255) + 0.114f * (p & 255)) / 255f;
				int f = y / fh;
				lo[f] = Math.min(lo[f], l);
				hi[f] = Math.max(hi[f], l);
			}
		for (int y = 0; y < h; y++) {
			for (int x = 0; x < w; x++) {
				int argb = src.getRGB(x, y);
				int a = argb >>> 24;
				if (a == 0) {
					out.setRGB(x, y, 0);
					continue;
				}
				int r = (argb >> 16) & 255, g = (argb >> 8) & 255, b = argb & 255;
				float l = (0.299f * r + 0.587f * g + 0.114f * b) / 255f;
				int fr = y / fh, f0 = fr * fh, fy = y - f0;
				float range = hi[fr] - lo[fr];
				float ln = range > 0.06f ? (l - lo[fr]) / range : l;
				float t = 0.1f + ln * 0.85f;
				float u = x / (float) w, v = fy / (float) fh;
				int gx = x / px, gy = fy / px;
				boolean edge = isEdge(src, x, y, fh, px);
				boolean litEdge = clear(src, x - px, f0, fy, fh) || clear(src, x, f0, fy - px, fh);
				boolean shadowEdge = clear(src, x + px, f0, fy, fh) || clear(src, x, f0, fy + px, fh);
				boolean outline = true;
				int c;
				switch (s.kind()) {
					case "t" -> c = ramp(s.cols()[0], t);
					case "g" -> c = ramp(grad(s.cols(), (u + v) / 2f), t);
					case "r" -> c = ramp(Color.HSBtoRGB((u + v) / 2f, 0.72f, 1f) & 0xFFFFFF, t);
					case "crystal" -> {
						outline = false;
						c = ramp(s.cols()[0], 0.4f + t * 0.6f);
						if ((gx + gy) % 5 == 0) c = lighten(c, 0.35f);
						if (Math.floorMod(gx - gy, 7) == 0) c = lighten(c, 0.18f);
						if (edge) c = lighten(s.cols()[0], 0.7f);
						else a = Math.min(a, 165);
						if (!edge && hash(gx, gy) % 23 == 0) {
							c = 0xFFFFFF;
							a = 255;
						}
					}
					case "neon" -> {
						outline = false;
						int d = dist(src, x, y, fh, px, true);
						int col = s.cols()[0];
						if (d == 0) c = lighten(col, 0.3f);
						else if (d == 1) c = mix(col, 0x000000, 0.45f);
						else c = mix(0x06030C, col, 0.12f + t * 0.16f);
						if (d > 1 && hash(gx, gy) % 31 == 0) c = mix(col, 0x000000, 0.3f);
					}
					case "enc" -> {
						c = ramp(s.cols()[0], t);
						int cx = gx / 3, cy = gy / 3, lx = gx % 3, ly = gy % 3;
						int hh = hash(cx, cy);
						if (!edge && hh % 3 == 0 && lx < 2 && ly < 2) {
							int gem = s.cols()[1];
							c = lx == 0 && ly == 0 ? lighten(gem, 0.6f) : lx == 1 && ly == 1 ? darken(gem, 0.4f) : gem;
						}
					}
					case "frost" -> {
						c = ramp(mix(s.cols()[0], 0xFFFFFF, 0.15f), 0.3f + t * 0.7f);
						int hh = hash(gx / 2, gy / 2);
						if (hh % 4 == 0 && ((gx + gy) % 2 == 0)) c = lighten(c, 0.55f);
						if (fromTop(src, x, y, fh, px) == 0 || hash(gx, gy) % 17 == 0) c = 0xFFFFFF;
					}
					case "candy" -> {
						int base = ((gx + gy) / 2) % 2 == 0 ? 0xD8172A : 0xFFF4EE;
						c = ramp(base, 0.38f + t * 0.55f);
						if (litEdge && !shadowEdge) c = lighten(c, 0.35f);
						if (edge && !litEdge) c = 0x7A0A16;
						outline = false;
					}
					case "tree" -> {
						c = ramp(0x1F7A35, t);
						int hh = hash(gx, gy);
						if (hh % 5 == 0) c = ramp(0x0F4A20, t);
						if (Math.floorMod(gx - gy, 6) == 0) c = (gx + gy) % 2 == 0 ? 0xFFE27A : 0xE0A82A;
						if (!edge && hh % 17 == 1) c = BULBS[(hh >> 5) % BULBS.length];
						if (!edge && hh % 17 == 2) c = 0xFFFFFF;
						if (fromTop(src, x, y, fh, px) < 1 || (range < 0.06f || !hasClear(src)) && gy < 1 + hash(gx, 9) % 2)
							c = mix(0xFFFFFF, 0xD8ECFF, (hash(gx, gy) % 3) / 4f);
					}
					case "snow" -> {
						c = mix((r << 16) | (g << 8) | b, 0xBFD9FF, 0.22f);
						int cap = 1 + hash(gx, 7) % 3;
						int top = hasClear(src) ? fromTop(src, x, y, fh, px) : gy;
						if (top < cap) c = top == cap - 1 ? 0xD6E9FF : mix(0xFFFFFF, 0xEEF6FF, (hash(gx, gy) % 2) * 0.5f);
						else if (top == cap) c = darken(c, 0.15f);
						if (hash(gx, gy) % 29 == 0) c = 0xFFFFFF;
						outline = top >= cap;
					}
					case "ginger" -> {
						c = ramp(0xA4652C, t);
						if (edge) c = (gx + gy) % 2 == 0 ? 0xFFFFFF : 0xF2E6DC;
						int hh = hash(gx, gy);
						if (!edge && hh % 19 == 0) c = (hh >> 4) % 2 == 0 ? 0xE8243A : 0x2EBF4A;
						else if (!edge && hh % 19 == 1) c = 0xFFFFFF;
						outline = !edge;
					}
					case "lights" -> {
						c = ramp(0x1A5A2A, t * 0.8f);
						int wy = (int) Math.round(Math.sin(gx * 0.8) * 1.4);
						if (Math.floorMod(gy - wy, 5) == 0) c = 0x26302A;
						if (bulb(gx, gy)) {
							c = BULBS[(gx / 3 + gy / 5) % BULBS.length];
							if (litEdge) c = lighten(c, 0.3f);
						} else {
							for (int[] o : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}})
								if (bulb(gx + o[0], gy + o[1])) c = mix(c, BULBS[((gx + o[0]) / 3 + (gy + o[1]) / 5) % BULBS.length], 0.45f);
						}
					}
					case "gift" -> {
						int mid = GH / 2, midx = GW / 2;
						int rw = GW >= 12 ? 1 : 0;
						boolean rx = Math.abs(gx - midx) <= rw, ry = Math.abs(gy - mid) <= rw;
						if (rx || ry) {
							c = ramp(0xF2C230, 0.5f + t * 0.45f);
							if ((rx && gx == midx - rw) || (ry && gy == mid - rw)) c = lighten(c, 0.35f);
							if ((rx && gx == midx + rw) || (ry && gy == mid + rw)) c = darken(c, 0.2f);
						} else {
							c = ramp(0xC81E2E, t);
							if ((gx + gy) % 4 == 0) c = lighten(c, 0.12f);
							if (Math.floorMod(gx - gy, 4) == 0) c = darken(c, 0.08f);
						}
					}
					case "santa" -> {
						int mid = GH / 2, midx = GW / 2;
						boolean bottom = clear(src, x, f0, fy + px, fh) || clear(src, x, f0, fy + 2 * px, fh) || gy >= GH - 3;
						if (bottom || gy <= 0) c = mix(0xFFFFFF, 0xE4E4EE, (hash(gx, gy) % 3) / 3f);
						else if (gy == mid || gy == mid - 1) c = Math.abs(gx - midx) <= 1 ? (gy == mid - 1 ? 0xFFE27A : 0xD9A520) : 0x1A1A1A;
						else c = ramp(0xC8102E, t);
					}
					case "icicle" -> {
						c = ramp(0x8FD6FF, 0.3f + t * 0.7f);
						int len = 1 + hash(gx, 3) % 4;
						int top = hasClear(src) ? fromTop(src, x, y, fh, px) : gy;
						if (top < len) c = mix(0xFFFFFF, 0xCFF0FF, top / (float) len);
						if (gx % 2 == 0 && top == len) c = lighten(c, 0.4f);
						if (hash(gx, gy) % 21 == 0) c = 0xFFFFFF;
					}
					case "night" -> {
						c = ramp(grad(new int[]{0x050A2A, 0x1B2E78, 0x3A55B0}, v), t * 0.7f + 0.15f);
						int hh = hash(gx, gy);
						if (hh % 13 == 0) c = (hh >> 3) % 3 == 0 ? 0xFFF2A8 : 0xFFFFFF;
						int top = hasClear(src) ? fromTop(src, x, y, fh, px) : gy;
						if (top < 1 + hash(gx, 5) % 2) c = mix(0xFFFFFF, 0xDDEBFF, (hh % 2) * 0.5f);
					}
					case "reindeer" -> {
						c = ramp(0x8B5A2B, t);
						int hh = hash(gx / 2, gy / 2);
						if (hh % 6 == 0 && (gx + gy) % 2 == 0) c = ramp(0xF2E6D0, 0.4f + t * 0.5f);
					}
					default -> c = (r << 16) | (g << 8) | b;
				}
				// gemalte Kanten: oben/links heller, unten/rechts dunkler, Umriss kräftig
				if (outline && edge) c = darken(c, shadowEdge ? 0.42f : 0.25f);
				else if (outline && litEdge) c = lighten(c, 0.12f);
				out.setRGB(x, y, (a << 24) | (c & 0xFFFFFF));
			}
		}
		return out;
	}

	private static final java.util.Map<BufferedImage, Boolean> CLEAR = java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());

	/** Hat das Bild durchsichtige Stellen (Item) oder ist es voll (Block)? */
	private static boolean hasClear(BufferedImage im) {
		return CLEAR.computeIfAbsent(im, k -> {
			for (int y = 0; y < k.getHeight(); y++)
				for (int x = 0; x < k.getWidth(); x++) if ((k.getRGB(x, y) >>> 24) == 0) return true;
			return false;
		});
	}

	private static boolean opaque(BufferedImage im, int x, int y, int fh) {
		if (x < 0 || x >= im.getWidth()) return false;
		return (im.getRGB(x, y) >>> 24) > 0;
	}

	/** Rand der Form: ein Nachbar (im Pixel-Raster) ist durchsichtig. */
	private static boolean isEdge(BufferedImage im, int x, int y, int fh, int px) {
		int f0 = (y / fh) * fh, fy = y - f0;
		int[][] d = {{px, 0}, {-px, 0}, {0, px}, {0, -px}};
		for (int[] o : d) {
			int nx = x + o[0], ny = fy + o[1];
			if (ny < 0 || ny >= fh || nx < 0 || nx >= im.getWidth()) continue;
			if ((im.getRGB(nx, f0 + ny) >>> 24) == 0) return true;
		}
		return false;
	}

	private static boolean topEdge(BufferedImage im, int x, int y, int fh, int px) {
		int f0 = (y / fh) * fh, fy = y - f0;
		for (int k = 1; k <= 2; k++) {
			int ny = fy - k * px;
			if (ny < 0) return k == 1;
			if ((im.getRGB(x, f0 + ny) >>> 24) == 0) return true;
		}
		return false;
	}
}
