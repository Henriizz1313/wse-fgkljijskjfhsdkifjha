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
	};

	private TexGen() {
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

	/** Erzeugt die Variante aus der Original-Textur. */
	public static BufferedImage apply(Style s, BufferedImage src) {
		if (src == null) return null;
		int w = src.getWidth(), h = src.getHeight();
		int fh = h > w && h % w == 0 ? w : h; // Animationen: Bilder untereinander
		BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
		int px = Math.max(1, w / 16); // Pixelgröße bei hochauflösenden Texturen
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
				int fy = y % fh;
				float u = x / (float) w, v = fy / (float) fh;
				int gx = x / px, gy = fy / px;
				boolean edge = isEdge(src, x, y, fh, px);
				int c;
				switch (s.kind()) {
					case "t" -> c = shade(s.cols()[0], l);
					case "g" -> c = shade(grad(s.cols(), (u + v) / 2f), l);
					case "r" -> c = shade(Color.HSBtoRGB((u + v) / 2f, 0.75f, 1f) & 0xFFFFFF, l);
					case "crystal" -> {
						c = shade(s.cols()[0], l * 0.8f + 0.25f);
						if (!edge) a = Math.min(a, 175);
						else c = mix(c, 0xFFFFFF, 0.6f);
					}
					case "neon" -> c = edge ? mix(s.cols()[0], 0xFFFFFF, 0.25f) : shade(mix(s.cols()[0], 0x000000, 0.75f), l * 0.6f + 0.2f);
					case "enc" -> {
						c = shade(s.cols()[0], l);
						int hh = hash(gx, gy);
						if (!edge && hh % 9 == 0) c = mix(s.cols()[1], 0xFFFFFF, (hh >> 4) % 3 == 0 ? 0.55f : 0.05f);
						else if (!edge && hh % 9 == 1) c = mix(s.cols()[1], 0x000000, 0.45f);
					}
					case "frost" -> {
						c = shade(s.cols()[0], l * 0.7f + 0.35f);
						if (edge || hash(gx, gy) % 11 == 0) c = 0xFFFFFF;
					}
					case "candy" -> c = shade(((gx + gy) / 2) % 2 == 0 ? 0xE01A2A : 0xFFFFFF, l * 0.6f + 0.42f);
					case "tree" -> {
						c = shade(0x1E8A3A, l);
						int hh = hash(gx, gy);
						if (!edge && hh % 13 == 0) c = new int[]{0xFF2A2A, 0xFFD23A, 0x3A8BFF, 0xFFFFFF}[(hh >> 5) % 4];
					}
					case "snow" -> {
						c = (r << 16) | (g << 8) | b;
						boolean top = topEdge(src, x, y, fh, px) || gy < 1 + hash(gx, 7) % 2;
						if (top) c = mix(0xFFFFFF, 0xDDEEFF, (hash(gx, gy) % 3) / 3f);
						else c = mix(c, 0xCFE8FF, 0.18f);
					}
					case "ginger" -> c = edge ? 0xFFFFFF : shade(0xA0612A, l);
					case "lights" -> {
						c = shade(0x154A22, l * 0.8f);
						if (edge && (gx + gy) % 3 == 0) c = new int[]{0xFF3A3A, 0xFFE03A, 0x3AA8FF, 0x5AFF6A}[((gx + gy) / 3) % 4];
					}
					case "gift" -> {
						int mid = (fh / px) / 2, midx = (w / px) / 2;
						boolean ribbon = Math.abs(gx - midx) < 1 || Math.abs(gy - mid) < 1;
						c = ribbon ? shade(0xFFD23A, l * 0.5f + 0.5f) : shade(0xD0202E, l);
					}
					case "santa" -> c = edge || gy >= (fh / px) - 3 ? mix(0xFFFFFF, 0xE8E8F0, (hash(gx, gy) % 2) * 0.5f) : shade(0xD0202E, l);
					default -> c = (r << 16) | (g << 8) | b;
				}
				out.setRGB(x, y, (a << 24) | (c & 0xFFFFFF));
			}
		}
		return out;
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
