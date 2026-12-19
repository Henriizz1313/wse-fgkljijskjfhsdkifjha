package net.henrysmod;

import java.awt.Shape;
import java.awt.geom.Arc2D;
import java.awt.geom.Area;
import java.awt.image.BufferedImage;
import java.util.Map;

import static net.henrysmod.Art.*;

/** Die gemalten Ersatz-Designs (fünf pro Kategorie). */
final class ArtDesigns {
	private ArtDesigns() {
	}

	static final String W = "winter weihnachten xmas schnee";

	// ================= Rendern =================

	static boolean isBlock(String cat) {
		return switch (cat) {
			case "Obsidian", "Glowstone", "Respawn Anchor", "TNT" -> true;
			default -> false;
		};
	}

	static BufferedImage render(String cat, Design d, String path, BufferedImage van) {
		switch (cat) {
			case "End Crystal" -> {
				if (path.startsWith("entity/")) return crystalEntity(d, van);
			}
			case "Shield" -> {
				return shieldEntity(d, van);
			}
			case "Ench. Golden Apple" -> {
				if (path.equals("item/golden_apple")) return null;
			}
			case "Fire" -> {
				return fire(d);
			}
			case "Inventory", "Hotbar" -> {
				if (van != null && (cat.equals("Inventory") || path.contains("hud/hotbar"))) {
					P p = new P(van.getWidth(), van.getHeight(), van.getWidth());
					p.outline = false;
					p.src = van;
					d.paint().paint(p, path);
					return p.img();
				}
			}
			default -> {
			}
		}
		if (path.startsWith("entity/")) {
			return van == null ? null : TexGen.apply(new TexGen.Style("art", "art", "t", d.color()), van);
		}
		P p;
		if (cat.equals("Effects")) {
			p = new P(128, 128, 32);
			p.outline = false;
		} else if (cat.equals("Particles")) p = new P(16, 16, 16);
		else if (cat.equals("Hotbar")) p = new P(18, 18, 9);
		else {
			p = new P(32, 32, 32);
			if (isBlock(cat)) p.outline = false;
		}
		p.src = van;
		d.paint().paint(p, path);
		return p.img();
	}

	/** End Crystal: Vanilla-Layout 8-fach vergrößert, jede Würfelseite neu gemalt (64 x 64 Pixel pro Seite). */
	static BufferedImage crystalEntity(Design d, BufferedImage van) {
		BufferedImage base = van != null ? van : new BufferedImage(64, 32, BufferedImage.TYPE_INT_ARGB);
		int k = Math.max(1, 512 / base.getWidth());
		BufferedImage out = upscale(base, k);
		int s = 8 * k * base.getWidth() / 64;
		for (int part = 0; part < 2; part++) {
			int u = part == 0 ? 0 : 4 * s;
			int[][] pos = {{u + s, 0}, {u + 2 * s, 0}, {u + s, s}, {u + 3 * s, s}, {u + 2 * s, s}, {u, s}};
			for (int i = 0; i < 6; i++) {
				P f = new P(s, s, 16);
				f.outline = false;
				d.paint().paint(f, "face:" + (part == 0 ? "glass" : "core") + ":" + i);
				paste(out, f.img(), pos[i][0], pos[i][1]);
			}
		}
		return out;
	}

	/** Schild: Vorderseite (12 x 22 bei 64 px) in 4-facher Auflösung neu gemalt. */
	static BufferedImage shieldEntity(Design d, BufferedImage van) {
		BufferedImage base = van != null ? van : new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
		int k = Math.max(1, 256 / base.getWidth());
		BufferedImage out = upscale(base, k);
		int q = k * base.getWidth() / 64;
		P f = new P(12 * q, 22 * q, 48);
		f.outline = false;
		d.paint().paint(f, "shield");
		paste(out, f.img(), q, q);
		return out;
	}

	/** Feuer: 16 Bilder untereinander, die Formen steigen nach oben. */
	static BufferedImage fire(Design d) {
		BufferedImage out = new BufferedImage(32, 32 * 16, BufferedImage.TYPE_INT_ARGB);
		for (int f = 0; f < 16; f++) {
			P p = new P(32, 32, 32);
			d.paint().paint(p, "frame:" + f);
			paste(out, p.img(), 0, f * 32);
		}
		return out;
	}

	// ================= Helfer =================

	static Shape AND(Shape a, Shape b) {
		Area r = new Area(a);
		r.intersect(new Area(b));
		return r;
	}

	static int frame(String path) {
		try {
			return Integer.parseInt(path.substring(path.indexOf(':') + 1));
		} catch (Exception e) {
			return 0;
		}
	}

	static String face(String path) {
		if (path.contains("top")) return "top";
		if (path.contains("bottom")) return "bottom";
		return "side";
	}

	static void eyes(P p, float x1, float x2, float y, float r) {
		p.oval(x1, y, r, r, C(0x111111));
		p.oval(x2, y, r, r, C(0x111111));
		p.dot(x1 - r * 0.4f, y - r * 0.5f, 0xFFFFFFFF);
		p.dot(x2 - r * 0.4f, y - r * 0.5f, 0xFFFFFFFF);
	}

	static void wings(P p, M m, float... xy) {
		p.poly(m, xy);
		float[] mirror = xy.clone();
		for (int i = 0; i < mirror.length; i += 2) mirror[i] = 32 - mirror[i];
		p.poly(m, mirror);
	}

	static void pencil(P p, float w) {
		p.seg(0.1f, w, 0.78f, w, stripesB(0xFFC81A, 0xE8A810, Math.max(1f, w / 3)));
		p.seg(0f, w, 0.06f, w, C(0xFF8AA8));
		p.seg(0.06f, w, 0.1f, w, metal(0xC0C4CC));
		float[] a = p.pt(0.78f, -w / 2), b = p.pt(0.78f, w / 2), t = p.pt(0.98f, 0);
		p.poly(C(0xF2D3A0), a[0], a[1], b[0], b[1], t[0], t[1]);
		float[] c = p.pt(0.91f, -w * 0.16f), e = p.pt(0.91f, w * 0.16f);
		p.poly(C(0x333338), c[0], c[1], e[0], e[1], t[0], t[1]);
	}

	static void carrot(P p) {
		for (float[] l : new float[][]{{-3.5f, 0.02f}, {1.5f, 0.0f}, {4.5f, 0.05f}}) {
			float[] a = p.pt(0.26f, 0), b = p.pt(l[1], l[0]);
			p.line(a[0], a[1], b[0], b[1], 1.6f, C(0x3AA83A));
		}
		p.seg(0.24f, 7f, 0.97f, 1.2f, C(0xF08A24));
		for (float t : new float[]{0.4f, 0.55f, 0.7f, 0.82f}) p.segLine(t, -1.8f, t + 0.02f, 0.4f, 0.8f, C(0xC86A14));
	}

	static void banana(P p) {
		p.fill(MINUS(E(15, 15, 13, 13), E(19, 10, 13, 13)), gradD(0xF2C21A, 0xFFE86A));
		p.line(3.5f, 9, 5, 12, 1.6f, C(0x6A4A1A));
	}

	static void pumpkin(P p, float cx, float cy, float rx, float ry, boolean face) {
		p.fill(E(cx, cy, rx, ry), vstr(0xF08A1A, 0xE07810, rx / 3.5f));
		p.rrect(cx - 1.5f, cy - ry - 3, 3, 5, 1, C(0x4A8A2A));
		if (!face) return;
		float s = rx / 13f;
		p.poly(C(0xFFC21A), cx - 7 * s, cy - 3 * s, cx - 3 * s, cy - 3 * s, cx - 5 * s, cy - 7 * s);
		p.poly(C(0xFFC21A), cx + 3 * s, cy - 3 * s, cx + 7 * s, cy - 3 * s, cx + 5 * s, cy - 7 * s);
		p.poly(C(0xFFC21A), cx - 8 * s, cy + 2 * s, cx + 8 * s, cy + 2 * s, cx + 6 * s, cy + 7 * s, cx + 3 * s, cy + 5 * s,
			cx, cy + 7 * s, cx - 3 * s, cy + 5 * s, cx - 6 * s, cy + 7 * s);
	}

	static void bubble(P p, float cx, float cy, float r) {
		p.fill(E(cx, cy, r, r), A(0xB8ECFF, 90), false);
		p.strokeFlat(E(cx, cy, r, r), Math.max(1f, r / 6), rainbow(r * 2));
		p.oval(cx - r * 0.4f, cy - r * 0.4f, Math.max(0.8f, r * 0.22f), Math.max(0.6f, r * 0.16f), C(0xFFFFFF));
	}

	static void shirt(P p, M m) {
		p.poly(m, 4, 9, 11, 4, 14, 6, 18, 6, 21, 4, 28, 9, 26, 15, 23, 14, 23, 28, 9, 28, 9, 14, 6, 15);
	}

	static final float[] PANTS = {8, 4, 24, 4, 26, 28, 18.5f, 28, 16, 13, 13.5f, 28, 6, 28};
	static final float[] SHORTS = {8, 4, 24, 4, 25.5f, 19, 18, 19, 16, 13, 14, 19, 6.5f, 19};

	/** Grauton-Flächen einer GUI-Textur neu einfärben (hell, Fläche, Slot, Schatten, Rand). */
	static void remap(P p, int light, M panel, int slot, int shadow, int border) {
		BufferedImage s = p.src;
		for (int y = 0; y < p.h; y++)
			for (int x = 0; x < p.w; x++) {
				int c = s.getRGB(x, y);
				int a = c >>> 24;
				if (a == 0) continue;
				int l = lum(c);
				int out;
				if (l >= 230) out = light;
				else if (l >= 170) out = panel.at(x + 0.5f, y + 0.5f);
				else if (l >= 110) out = slot;
				else if (l >= 40) out = shadow;
				else out = border;
				p.put(x, y, (a << 24) | (out & 0xFFFFFF));
			}
	}

	static void crystalFaceDice(P p, String path) {
		boolean core = path.contains("core");
		int i = frame(path.substring(path.indexOf(':') + 1));
		if (core) {
			p.rect(0, 0, 16, 16, C(0xE0202E));
			p.oval(8, 8, 2, 2, C(0xFFFFFF));
			return;
		}
		p.rect(0, 0, 16, 16, C(0xF8F8F8));
		p.strokeFlat(R(0.5f, 0.5f, 15, 15), 1, C(0xD0D0D8));
		int n = i + 1;
		float[][] pos = switch (n) {
			case 1 -> new float[][]{{8, 8}};
			case 2 -> new float[][]{{4.5f, 4.5f}, {11.5f, 11.5f}};
			case 3 -> new float[][]{{4.5f, 4.5f}, {8, 8}, {11.5f, 11.5f}};
			case 4 -> new float[][]{{4.5f, 4.5f}, {11.5f, 4.5f}, {4.5f, 11.5f}, {11.5f, 11.5f}};
			case 5 -> new float[][]{{4.5f, 4.5f}, {11.5f, 4.5f}, {8, 8}, {4.5f, 11.5f}, {11.5f, 11.5f}};
			default -> new float[][]{{4.5f, 4}, {11.5f, 4}, {4.5f, 8}, {11.5f, 8}, {4.5f, 12}, {11.5f, 12}};
		};
		for (float[] q : pos) p.fill(E(q[0], q[1], 1.5f, 1.5f), C(n == 1 ? 0xD0202E : 0x1A1A22));
	}

	// ================= Designs =================

	static void register(Map<String, Design[]> m) {
		// ---------- Crystal PvP ----------
		m.put("End Crystal", new Design[]{
			d("Würfel", "spiel dice weiß", 0xF4F4F4, (p, path) -> {
				if (path.startsWith("face:")) {
					crystalFaceDice(p, path);
					return;
				}
				p.rrect(5, 5, 22, 22, 4, C(0xF8F8F8));
				for (float[] q : new float[][]{{10, 10}, {22, 10}, {16, 16}, {10, 22}, {22, 22}}) p.oval(q[0], q[1], 2.2f, 2.2f, C(0x1A1A22));
			}),
			d("Discokugel", "party glitzer", 0xC8D0E0, (p, path) -> {
				M tiles = (x, y) -> {
					int hh = hash((int) Math.floor(x / 2), (int) Math.floor(y / 2));
					int[] cols = {0xE8ECF4, 0xA8B0C0, 0xFFFFFF, 0x8AE0FF, 0xFFB0E8, 0x707888};
					return op((((int) Math.floor(x) % 2 == 0) && ((int) Math.floor(y) % 2 == 0)) ? 0x4A5060 : cols[hh % cols.length]);
				};
				if (path.startsWith("face:")) {
					if (path.contains("core")) p.rect(0, 0, 16, 16, gradD(0xD02AE0, 0xFF8AF0));
					else p.rect(0, 0, 16, 16, tiles);
					return;
				}
				p.line(16, 0, 16, 6, 1, C(0x9A9AA8));
				p.oval(16, 17, 11, 11, tiles);
			}),
			d("Auge", "gruselig halloween", 0xF8F8F8, (p, path) -> {
				if (path.startsWith("face:")) {
					if (path.contains("core")) {
						p.rect(0, 0, 16, 16, C(0xF8F8F8));
						p.oval(8, 8, 5.5f, 5.5f, rings(0x2A9AE0, 0x1A6AB0, 8, 8, 1.6f));
						p.oval(8, 8, 2.6f, 2.6f, C(0x0A0A0A));
						p.oval(6.5f, 6.5f, 1, 1, C(0xFFFFFF));
					} else {
						p.rect(0, 0, 16, 16, C(0xF6F2F0));
						p.strokeFlat(CURVE(0, 4, 4, 6, 7, 5), 0.6f, C(0xE0404A));
						p.strokeFlat(CURVE(16, 11, 12, 10, 10, 13), 0.6f, C(0xE0404A));
					}
					return;
				}
				p.oval(16, 16, 11, 11, C(0xF8F6F4));
				p.strokeFlat(CURVE(6, 10, 9, 12, 11, 11), 0.8f, C(0xE0404A));
				p.strokeFlat(CURVE(26, 22, 23, 20, 21, 22), 0.8f, C(0xE0404A));
				p.oval(17, 15, 5.5f, 5.5f, rings(0x2A9AE0, 0x1A6AB0, 17, 15, 1.8f));
				p.oval(17, 15, 2.6f, 2.6f, C(0x0A0A0A));
				p.oval(15.5f, 13.5f, 1, 1, C(0xFFFFFF));
			}),
			d("Erde", "planet welt", 0x2A7AE0, (p, path) -> {
				M earth = (x, y) -> {
					int hh = hash((int) Math.floor(x / 2.5f), (int) Math.floor(y / 2.5f)) ^ hash((int) Math.floor((x + 1) / 3), (int) Math.floor((y + 2) / 3));
					return op(hh % 3 == 0 ? (hh % 5 == 0 ? 0xE8D8A0 : 0x3AA83A) : 0x2A6AD8);
				};
				if (path.startsWith("face:")) {
					if (path.contains("core")) p.rect(0, 0, 16, 16, gradD(0xE04A0A, 0xFFC03A));
					else p.rect(0, 0, 16, 16, earth);
					return;
				}
				p.oval(16, 16, 11, 11, earth);
				p.oval(12, 11, 2.4f, 1.6f, A(0xFFFFFF, 200));
			}),
			d("Kürbis", "halloween herbst", 0xF08A1A, (p, path) -> {
				if (path.startsWith("face:")) {
					if (path.contains("core")) {
						p.rect(0, 0, 16, 16, gradD(0xFF8A1A, 0xFFE04A));
						return;
					}
					p.rect(0, 0, 16, 16, vstr(0xF08A1A, 0xE07810, 2));
					p.poly(C(0x2A1406), 3, 7, 6, 7, 4.5f, 4);
					p.poly(C(0x2A1406), 10, 7, 13, 7, 11.5f, 4);
					p.poly(C(0x2A1406), 3, 10, 13, 10, 11, 13, 8, 11.5f, 5, 13);
					return;
				}
				pumpkin(p, 16, 18, 12, 10, true);
			}),
		});

		m.put("Obsidian", new Design[]{
			d("Schokolade", "süß essen", 0x6A3E22, (p, path) -> p.fill(R(0, 0, 32, 32), (x, y) -> {
				int lx = (int) x % 8, ly = (int) y % 8;
				if (lx == 0 || ly == 0) return op(0x3A1E10);
				if (lx == 1 || ly == 1) return op(0x8A5434);
				if (lx == 7 || ly == 7) return op(0x4A2614);
				return op(0x6A3E22);
			}, false)),
			d("Baustein", "lego spielzeug", 0xE0202E, (p, path) -> {
				p.fill(R(0, 0, 32, 32), C(0xD81E2C), false);
				p.strokeFlat(R(0.5f, 0.5f, 31, 31), 1, C(0xB01622));
				for (float[] q : new float[][]{{8, 8}, {24, 8}, {8, 24}, {24, 24}}) {
					p.oval(q[0] + 0.8f, q[1] + 0.8f, 5, 5, C(0x9A1018));
					p.oval(q[0], q[1], 5, 5, C(0xE8303C));
				}
			}),
			d("Diskoboden", "party bunt", 0xFF4AD0, (p, path) -> p.fill(R(0, 0, 32, 32), (x, y) -> {
				int cx = (int) (x / 8), cy = (int) (y / 8);
				int[] cols = {0xFF3A8A, 0x3AD0FF, 0xFFE04A, 0x7AFF5A, 0xB04AFF, 0xFF8A2A};
				int c = cols[hash(cx, cy) % cols.length];
				int lx = (int) x % 8, ly = (int) y % 8;
				if (lx == 0 || ly == 0) return op(0x1A1A22);
				if (lx == 1 || ly == 1) return op(lt(c, 0.45f));
				return op(c);
			}, false)),
			d("Sternenhimmel", "nacht weltraum sterne " + W, 0x1A2A6A, (p, path) -> {
				p.fill(R(0, 0, 32, 32), grad(0x050A24, 0x1E2E7A, 0, 32), false);
				for (int i = 0; i < 22; i++) {
					int hh = hash(i, 77);
					p.put(hh % 32, (hh >> 6) % 32, op(i % 4 == 0 ? 0xFFF2A8 : 0xFFFFFF));
				}
				p.fill(STAR(22, 9, 3.5f, 1.4f, 4, 0), C(0xFFFFFF), false);
			}),
			d("Waffel", "süß essen", 0xE8B860, (p, path) -> p.fill(R(0, 0, 32, 32), (x, y) -> {
				int a = Math.floorMod((int) Math.floor(x + y), 8), b = Math.floorMod((int) Math.floor(x - y), 8);
				if (a < 2 || b < 2) return op(a == 0 || b == 0 ? 0xA06A28 : 0xC08A3A);
				return op(0xEBBE68);
			}, false)),
		});

		Painter cake = (p, path) -> {
			String f = face(path);
			if (f.equals("top")) {
				p.fill(R(0, 0, 32, 32), C(0xFFF8F2), false);
				p.strokeFlat(CURVE(2, 8, 8, 2, 16, 8, 24, 14, 30, 8), 1.6f, C(0xFF8AB8));
				p.strokeFlat(CURVE(2, 22, 8, 16, 16, 22, 24, 28, 30, 22), 1.6f, C(0xFF8AB8));
				for (float[] q : new float[][]{{8, 8}, {24, 8}, {8, 24}, {24, 24}}) p.oval(q[0], q[1], 2.6f, 2.6f, C(0xE0102A));
			} else if (f.equals("bottom")) {
				p.fill(R(0, 0, 32, 32), noise(0xE8B060, 0.1f), false);
			} else {
				p.fill(R(0, 0, 32, 32), (x, y) -> {
					int drip = 4 + hash((int) x / 3, 1) % 4;
					if (y < drip) return op(0xFFF8F2);
					int band = (int) ((y - 6) / 5) % 3;
					return op(band == 0 ? 0xE8B060 : band == 1 ? 0xFFF2E0 : 0xE0305A);
				}, false);
			}
		};
		Painter gift = (p, path) -> {
			String f = face(path);
			p.fill(R(0, 0, 32, 32), dots(0x2A6AE0, 0x8AC8FF, 5), false);
			p.fill(R(13, 0, 6, 32), vstr(0xFFD23A, 0xF0B020, 3), false);
			p.fill(R(0, 13, 32, 6), hstr(0xFFD23A, 0xF0B020, 3), false);
			if (f.equals("top")) {
				p.fill(E(11, 12, 5, 3.5f), C(0xFFD23A));
				p.fill(E(21, 12, 5, 3.5f), C(0xFFD23A));
				p.oval(16, 16, 3, 3, C(0xF0B020));
			}
		};
		Painter tv = (p, path) -> {
			String f = face(path);
			p.fill(R(0, 0, 32, 32), noise(0x5A5A62, 0.06f), false);
			if (f.equals("side")) {
				p.rrect(3, 3, 26, 19, 3, C(0x1A1A22));
				p.fill(RR(4.5f, 4.5f, 23, 16, 2), (x, y) -> op(((int) y) % 2 == 0 ? 0x3AA8FF : 0x2A80E0), false);
				p.oval(11, 12, 3, 2, C(0xFFFFFF));
				p.oval(8, 26.5f, 2, 2, C(0xB8BEC8));
				p.oval(14, 26.5f, 2, 2, C(0xB8BEC8));
				p.rect(19, 25, 9, 1.5f, C(0x2A2A30));
				p.rect(19, 27.5f, 9, 1.5f, C(0x2A2A30));
			} else if (f.equals("top")) {
				for (int i = 0; i < 6; i++) p.fill(R(6, 6 + i * 3.5f, 20, 1.5f), C(0x2A2A30), false);
			}
		};
		Painter honey = (p, path) -> {
			String f = face(path);
			if (f.equals("top")) {
				p.fill(R(0, 0, 32, 32), C(0xFFB01A), false);
				p.fill(E(12, 12, 8, 5), C(0xFFD25A), false);
				p.oval(10, 10, 2, 1.4f, C(0xFFF4C8));
			} else if (f.equals("bottom")) p.fill(R(0, 0, 32, 32), hex(0xC87A0A, 0x8A5206, 6), false);
			else p.fill(R(0, 0, 32, 32), hex(0xFFB01A, 0xC87A0A, 6), false);
		};
		Painter ice = (p, path) -> {
			p.fill(R(0, 0, 32, 32), (x, y) -> {
				int d = Math.floorMod((int) Math.floor(x + y * 0.6f), 11);
				return op(d == 0 ? 0xFFFFFF : d == 1 ? 0xD8F2FF : hash((int) x, (int) y) % 13 == 0 ? 0xE8F8FF : 0xA8E0FF);
			}, false);
			p.strokeFlat(R(0.5f, 0.5f, 31, 31), 1, C(0xE8F8FF));
			if (face(path).equals("top")) for (int i = 0; i < 12; i++) p.put(hash(i, 3) % 32, hash(i, 9) % 32, op(0xFFFFFF));
		};
		Painter melon = (p, path) -> {
			String f = face(path);
			if (f.equals("top")) {
				p.fill(R(0, 0, 32, 32), C(0x3AA83A), false);
				p.fill(R(2, 2, 28, 28), C(0xE8F4D8), false);
				p.fill(R(3.5f, 3.5f, 25, 25), C(0xF03A4A), false);
				for (int i = 0; i < 9; i++) p.fill(E(7 + (i % 3) * 9, 7 + (i / 3) * 9, 1, 1.6f), C(0x1A1A1A), false);
			} else if (f.equals("bottom")) p.fill(R(0, 0, 32, 32), C(0x2A8A2A), false);
			else p.fill(R(0, 0, 32, 32), (x, y) -> op(((int) ((x + Math.sin(y * 0.4) * 1.5) / 4)) % 2 == 0 ? 0x2A8A2A : 0x5AC84A), false);
		};
		Painter fireworks = (p, path) -> {
			String f = face(path);
			p.fill(R(0, 0, 32, 32), grad(0x0A1030, 0x1A2A6A, 0, 32), false);
			if (f.equals("side")) {
				int[] cols = {0xE0202E, 0x3AA8FF, 0xFFD21A};
				for (int i = 0; i < 3; i++) {
					float x = 4 + i * 9.5f;
					p.rect(x, 10, 5, 20, hstr(cols[i], 0xFFFFFF, 3));
					p.poly(C(cols[i]), x - 0.5f, 10, x + 5.5f, 10, x + 2.5f, 4);
				}
				for (int i = 0; i < 10; i++) p.put(hash(i, 5) % 32, hash(i, 15) % 8, op(0xFFF2A8));
			} else if (f.equals("top")) {
				int[] cols = {0xE0202E, 0x3AA8FF, 0xFFD21A, 0x7AFF5A};
				for (int i = 0; i < 4; i++) p.oval(9 + (i % 2) * 14, 9 + (i / 2) * 14, 5, 5, C(cols[i]));
			}
		};
		Painter barrel = (p, path) -> {
			String f = face(path);
			if (f.equals("side")) {
				p.fill(R(0, 0, 32, 32), plankV(0xA8703A), false);
				p.fill(R(0, 5, 32, 2.5f), C(0x5A5A62), false);
				p.fill(R(0, 24.5f, 32, 2.5f), C(0x5A5A62), false);
			} else {
				p.fill(R(0, 0, 32, 32), rings(0xB8803A, 0x9A6428, 16, 16, 3), false);
				p.strokeFlat(R(1, 1, 30, 30), 2, C(0x5A5A62));
			}
		};
		Painter pumpkinBlock = (p, path) -> {
			String f = face(path);
			p.fill(R(0, 0, 32, 32), vstr(0xF08A1A, 0xE07810, 4), false);
			if (f.equals("side")) {
				p.poly(C(0xFFC21A), 6, 13, 12, 13, 9, 7);
				p.poly(C(0xFFC21A), 20, 13, 26, 13, 23, 7);
				p.poly(C(0xFFC21A), 5, 18, 27, 18, 24, 26, 19, 22, 16, 26, 13, 22, 8, 26);
			} else if (f.equals("top")) p.rrect(13, 13, 6, 6, 2, C(0x4A8A2A));
		};

		m.put("Respawn Anchor", new Design[]{
			d("Fernseher", "technik retro", 0x5A5A62, tv),
			d("Honig", "biene süß", 0xFFB01A, honey),
			d("Eiswürfel", "eis kalt " + W, 0xA8E0FF, ice),
			d("Geschenk", "geschenk " + W, 0x2A6AE0, gift),
			d("Torte", "kuchen süß geburtstag", 0xFFF2E0, cake),
		});
		m.put("TNT", new Design[]{
			d("Wassermelone", "obst sommer", 0x3AA83A, melon),
			d("Feuerwerk", "silvester party " + W, 0x1A2A6A, fireworks),
			d("Fass", "holz", 0xA8703A, barrel),
			d("Kürbis", "halloween herbst", 0xF08A1A, pumpkinBlock),
			d("Torte", "kuchen süß geburtstag", 0xFFF2E0, cake),
		});

		m.put("Glowstone", new Design[]{
			d("Popcorn", "kino essen", 0xFFF4D0, (p, path) -> {
				p.fill(R(0, 0, 32, 32), vstr(0xE0202E, 0xFFFFFF, 4), false);
				for (int i = 0; i < 26; i++) {
					int hh = hash(i, 41);
					float x = hh % 32, y = (hh >> 6) % 32;
					p.oval(x, y, 3.2f, 2.8f, C(i % 4 == 0 ? 0xFFE88A : 0xFFF8E6));
				}
			}),
			d("Zitrone", "obst sommer", 0xFFE04A, (p, path) -> {
				p.fill(R(0, 0, 32, 32), C(0xFFE65A), false);
				for (float[] q : new float[][]{{8, 8}, {24, 8}, {16, 16}, {8, 24}, {24, 24}}) {
					p.fill(E(q[0], q[1], 6, 6), C(0xF0B810));
					p.fill(E(q[0], q[1], 5, 5), C(0xFFFBE0), false);
					p.fill(E(q[0], q[1], 4, 4), (x, y) -> {
						double a = Math.atan2(y - q[1], x - q[0]);
						return op(Math.floorMod((int) Math.floor((a + Math.PI) / (Math.PI / 4)), 2) == 0 ? 0xFFE84A : 0xFFD21A);
					}, false);
				}
			}),
			d("Lichterkette", "lichter " + W, 0x101820, (p, path) -> {
				p.fill(R(0, 0, 32, 32), C(0x101820), false);
				int[] cols = {0xFF3048, 0xFFD838, 0x38A8FF, 0x58FF78, 0xFF7AE0};
				for (int row = 0; row < 3; row++) {
					float y0 = 6 + row * 10;
					p.strokeFlat(CURVE(0, y0, 8, y0 + 4, 16, y0, 24, y0 - 4, 32, y0), 0.9f, C(0x3A4A3A));
					for (int i = 0; i < 4; i++) {
						float x = 4 + i * 8, y = y0 + (float) Math.sin((x / 32f) * Math.PI * 2) * -2 + 2;
						int c = cols[(i + row * 2) % cols.length];
						p.fill(E(x, y, 4, 4), A(c, 70), false);
						p.oval(x, y, 1.8f, 2.4f, C(c));
					}
				}
			}),
			d("Honigwabe", "biene", 0xFFB01A, (p, path) -> p.fill(R(0, 0, 32, 32), hex(0xFFC03A, 0xC87A0A, 6), false)),
			d("Lavalampe", "retro bunt", 0x8A3AD8, (p, path) -> {
				p.fill(R(0, 0, 32, 32), grad(0x3A1A6A, 0x9A3AD8, 0, 32), false);
				for (float[] q : new float[][]{{8, 7, 5}, {22, 12, 6}, {12, 22, 4.5f}, {26, 27, 4}, {4, 28, 3}}) {
					p.oval(q[0], q[1], q[2], q[2] * 1.2f, C(0xFF8A2A));
					p.oval(q[0] - q[2] * 0.3f, q[1] - q[2] * 0.4f, q[2] * 0.35f, q[2] * 0.35f, C(0xFFD06A));
				}
			}),
		});

		// ---------- Mace ----------
		m.put("Mace", new Design[]{
			d("Lolli", "süß bonbon", 0xFF4A9A, (p, path) -> {
				p.segLine(0f, 0, 0.55f, 0, 1.6f, C(0xF4F4F4));
				float[] c = p.pt(0.75f, 0);
				p.along(E(0, 0, 7.5f, 7.5f), 0.75f, swirl(0xFF4A9A, 0xFFF4FA, c[0], c[1], 3));
			}),
			d("Pömpel", "lustig bad", 0xD8202E, (p, path) -> {
				p.seg(0f, 2.6f, 0.62f, 2.6f, wood(0xC8904A));
				p.fill(p.onAxis(AND(E(2, 0, 5, 7.5f), R(-6, -9, 8, 18)), 0.74f), C(0xD8202E));
				p.along(RR(1, -8, 2.2f, 16, 1), 0.74f, C(0xA8141E));
			}),
			d("Hähnchenkeule", "essen grill", 0xC07028, (p, path) -> {
				p.seg(0.03f, 2.2f, 0.45f, 2.2f, C(0xF4EEDC));
				p.fill(p.onAxis(PLUS(E(0, -1.7f, 1.7f, 1.7f), E(0, 1.7f, 1.7f, 1.7f)), 0.03f), C(0xF4EEDC));
				p.along(E(1, 0, 8.5f, 6.5f), 0.7f, noise(0xC07028, 0.15f));
				p.along(E(-1, -2.5f, 3, 1.5f), 0.7f, C(0xE09A4A));
			}),
			d("Mikrofon", "musik karaoke", 0x9AA0AA, (p, path) -> {
				p.seg(0f, 2.4f, 0.55f, 3.6f, C(0x222226));
				p.seg(0.55f, 3.8f, 0.62f, 3.8f, metal(0xC0C4CC));
				p.along(E(0, 0, 6, 6), 0.79f, (x, y) -> op((((int) Math.floor(x)) + ((int) Math.floor(y))) % 2 == 0 ? 0xC8CCD4 : 0x8A909A));
			}),
			d("Quietsche-Hammer", "spielzeug lustig", 0xE02A4A, (p, path) -> {
				p.seg(0f, 2.6f, 0.68f, 2.6f, stripes(0xFFD21A, 0xFF8A1A, 2));
				p.along(RR(-3.5f, -7.5f, 7, 15, 2.5f), 0.82f, C(0xE02A4A));
				p.along(RR(-3.8f, -8, 7.6f, 3.5f, 1.5f), 0.82f, C(0xFFD21A));
				p.along(RR(-3.8f, 4.5f, 7.6f, 3.5f, 1.5f), 0.82f, C(0xFFD21A));
			}),
		});
		m.put("Wind Charge", new Design[]{
			d("Seifenblase", "blase wasser", 0xB8ECFF, (p, path) -> bubble(p, 16, 16, 11)),
			d("Wolke", "himmel wetter", 0xF4F8FF, (p, path) ->
				p.fill(PLUS(E(10, 18, 6, 5), E(16, 13, 7, 6.5f), E(23, 17, 6, 5.5f), R(8, 17, 17, 6)), grad(0xFFFFFF, 0xC8D8F0, 8, 24))),
			d("Tennisball", "sport ball", 0xD8F23A, (p, path) -> {
				p.oval(16, 16, 11, 11, noise(0xD8F23A, 0.1f));
				p.strokeFlat(CURVE(6, 8, 14, 16, 6, 24), 1.4f, C(0xFFFFFF));
				p.strokeFlat(CURVE(26, 8, 18, 16, 26, 24), 1.4f, C(0xFFFFFF));
			}),
			d("Donut", "süß essen", 0xFF8AC8, (p, path) -> {
				p.fill(MINUS(E(16, 17, 12, 10), E(16, 16, 3.5f, 2.8f)), C(0xD9A060));
				p.fill(MINUS(E(16, 15.5f, 10.5f, 8.2f), E(16, 16, 4.5f, 3.6f)), confetti(0xFF8AC8, 0.12f, 0xFFFFFF, 0x3AD0FF, 0xFFE04A, 0x6AE070));
			}),
			d("Wirbel", "wind spirale", 0x3AD0FF, (p, path) -> p.oval(16, 16, 11, 11, swirl(0x3AD0FF, 0xEAFBFF, 16, 16, 3))),
		});
		m.put("Breeze Rod", new Design[]{
			d("Leuchtstab", "party neon", 0x5AFF6A, (p, path) -> {
				p.seg(0.08f, 3.4f, 0.92f, 3.4f, C(0x5AFF6A));
				p.segLine(0.12f, 0, 0.88f, 0, 1f, C(0xE8FFE8));
				p.seg(0f, 3.6f, 0.08f, 3.6f, C(0x6A6A70));
				p.seg(0.92f, 3.6f, 1f, 3.6f, C(0x6A6A70));
			}),
			d("Zauberstab", "magie stern", 0xFFD21A, (p, path) -> {
				p.segLine(0f, 0, 0.62f, 0, 1.8f, C(0x3A1A5A));
				float[] c = p.pt(0.8f, 0);
				p.fill(STAR(c[0], c[1], 7, 3, 5, 0.3), gradD(0xFFB01A, 0xFFF08A));
				p.dot(c[0] - 8, c[1] + 2, 0xFFFFFFFF).dot(c[0] + 2, c[1] + 8, 0xFFFFFFFF);
			}),
			d("Churro", "süß essen", 0xD08A3A, (p, path) -> {
				p.seg(0.04f, 4.2f, 0.96f, 4.2f, stripes(0xD08A3A, 0xB06A24, 1.3f));
				p.seg(0.04f, 4.2f, 0.96f, 4.2f, (x, y) -> hash((int) x, (int) y) % 7 == 0 ? op(0xFFFFFF) : 0);
			}),
			d("Bambus", "pflanze natur", 0x5ABF3A, (p, path) -> {
				p.seg(0f, 3.6f, 1f, 3.6f, gradD(0x4AAF2A, 0x9AE05A));
				for (float t : new float[]{0.25f, 0.5f, 0.75f}) p.seg(t, 4.2f, t + 0.03f, 4.2f, C(0x3A8A2A));
				p.along(E(0, -5, 4, 1.6f), 0.62f, C(0x3AA83A));
			}),
			d("Flöte", "musik", 0xC8904A, (p, path) -> {
				p.seg(0.04f, 3f, 0.96f, 3f, wood(0xC8904A));
				for (float t = 0.45f; t < 0.9f; t += 0.1f) {
					float[] c = p.pt(t, 0);
					p.oval(c[0], c[1], 0.8f, 0.8f, C(0x3A2210));
				}
				p.seg(0f, 3.4f, 0.1f, 2.4f, C(0x3A2210));
			}),
		});

		// ---------- Waffen & Werkzeuge ----------
		m.put("Sword", new Design[]{
			d("Baseballschläger", "sport holz", 0xD9A866, (p, path) -> {
				p.seg(0.1f, 2.2f, 0.45f, 3.2f, wood(0xD9A866));
				p.seg(0.45f, 3.2f, 0.94f, 6f, wood(0xE0B070));
				p.along(E(0, 0, 1.6f, 3f), 0.94f, wood(0xE0B070));
				p.seg(0.05f, 2.6f, 0.3f, 2.6f, stripes(0x2A2A2A, 0x4A4A4A, 1.5f));
				p.along(E(0, 0, 1.4f, 2.4f), 0.04f, C(0x3A3A3A));
			}),
			d("Zuckerstange", "süß " + W, 0xE01A2A, (p, path) ->
				p.stroke(CURVE(7, 28, 13, 20, 19, 12, 22, 6, 25, 5, 29, 5, 29, 10), 4f, stripes(0xE01A2A, 0xFFF6F0, 2.5f))),
			d("Laserschwert", "weltraum neon", 0x37A8FF, (p, path) -> {
				p.seg(0f, 3.2f, 0.3f, 3.2f, metal(0x8A8F99));
				for (float t : new float[]{0.08f, 0.15f, 0.22f}) p.segLine(t, -1.7f, t, 1.7f, 0.8f, C(0x2A2A30));
				p.seg(0.29f, 4.4f, 0.34f, 4.4f, C(0x3A3A40));
				p.seg(0.34f, 4f, 0.97f, 4f, C(0x37A8FF));
				p.along(E(0, 0, 1.6f, 2f), 0.97f, C(0x37A8FF));
				p.segLine(0.36f, 0, 0.95f, 0, 1.4f, C(0xE8F8FF));
			}),
			d("Clownfisch", "meer fisch lustig", 0xFF8A2A, (p, path) -> {
				Shape body = p.onAxis(E(0, 0, 10, 5), 0.6f);
				p.along(POLY(-8, 0, -14, -6, -14, 6), 0.6f, C(0xFF6A10));
				p.fill(body, C(0xFF8A2A));
				p.fill(AND(body, p.onAxis(R(-4, -6, 2, 12), 0.6f)), C(0xFFFFFF));
				p.fill(AND(body, p.onAxis(R(3, -6, 2, 12), 0.6f)), C(0xFFFFFF));
				float[] e = p.pt(0.86f, -1.2f);
				p.oval(e[0], e[1], 1.2f, 1.2f, C(0x111111));
			}),
			d("Riesenkarotte", "gemüse essen", 0xF08A24, (p, path) -> carrot(p)),
		});
		m.put("Axe", new Design[]{
			d("Golfschläger", "sport", 0xB8BEC8, (p, path) -> {
				p.seg(0.15f, 1.6f, 0.86f, 1.6f, metal(0xB8BEC8));
				p.seg(0f, 2.8f, 0.25f, 2.6f, stripes(0x222222, 0x3A3A3A, 1.2f));
				p.rrect(21, 6, 9, 5, 2, metal(0xD0D4DC));
				p.oval(26, 26, 3, 3, dots(0xFFFFFF, 0xD8D8E0, 2));
			}),
			d("Bratpfanne", "küche essen", 0x2B2B30, (p, path) -> {
				p.seg(0f, 2.6f, 0.42f, 2.6f, wood(0x5A3A22));
				p.oval(21, 11, 9, 9, C(0x2B2B30));
				p.fill(E(21, 11, 7.2f, 7.2f), C(0x45454D), false);
				p.oval(20, 12, 4.8f, 4f, C(0xFFFFFF));
				p.oval(21, 11, 2, 2, C(0xFFC21A));
			}),
			d("Gitarre", "musik", 0xE08A30, (p, path) -> {
				p.seg(0.02f, 2.2f, 0.56f, 2.2f, C(0x4A2E1A));
				p.along(RR(-2, -2.2f, 4, 4.4f, 1), 0.02f, C(0x2A1A10));
				p.fill(PLUS(E(22, 10, 6.5f, 6.5f), E(17.5f, 14.5f, 5.2f, 5.2f)), wood(0xE08A30));
				p.oval(20, 12, 2, 2, C(0x1A1008));
				p.line(5, 27, 23, 9, 0.5f, C(0xEEEEEE));
			}),
			d("Eishockeyschläger", "sport eis " + W, 0xD8B27A, (p, path) -> {
				p.axis(25, 3, 10, 22);
				p.seg(0f, 2.4f, 1f, 2.4f, wood(0xD8B27A));
				p.poly(stripes(0x1A1A1A, 0x3A3A3A, 1.5f), 11.5f, 20, 11, 27, 2, 28, 2, 25, 7, 24);
			}),
			d("Tennisschläger", "sport", 0xE02A4A, (p, path) -> {
				p.seg(0f, 2.8f, 0.4f, 2.4f, stripes(0xFFFFFF, 0xD8D8D8, 1));
				p.seg(0.38f, 1.4f, 0.5f, 1.4f, C(0xE02A4A));
				p.fill(p.onAxis(E(0, 0, 7.3f, 5.3f), 0.7f), (x, y) -> (((int) x) % 2 == 0 || ((int) y) % 2 == 0) ? op(0xF2F2F2) : 0, false);
				p.fill(p.onAxis(MINUS(E(0, 0, 9, 7), E(0, 0, 7.3f, 5.3f)), 0.7f), C(0xE02A4A));
			}),
		});
		m.put("Spear", new Design[]{
			d("Riesengabel", "küche essen", 0xC8CCD4, (p, path) -> {
				p.seg(0f, 2.4f, 0.6f, 2.4f, metal(0xC8CCD4));
				p.seg(0.58f, 3f, 0.67f, 7.4f, metal(0xC8CCD4));
				for (float o : new float[]{-2.7f, -0.9f, 0.9f, 2.7f}) p.segLine(0.67f, o, 0.97f, o, 1.1f, metal(0xD0D4DC));
			}),
			d("Zahnbürste", "bad lustig", 0x3AA8FF, (p, path) -> {
				p.seg(0f, 3f, 0.8f, 2.2f, gradD(0x2A8AE0, 0x8AE0FF));
				for (float t = 0.66f; t < 0.96f; t += 0.045f) p.segLine(t, -1.2f, t, -5, 0.9f, C(0xFFFFFF));
				p.fill(p.onAxis(RR(-4.5f, -7.8f, 9, 2.6f, 1.2f), 0.81f), hstr(0xFFFFFF, 0x3AD0FF, 1));
			}),
			d("Besen", "hexe putzen halloween", 0xE8C35A, (p, path) -> {
				p.seg(0f, 2f, 0.7f, 2f, wood(0xB07A44));
				float[] a = p.pt(0.66f, -2.5f), b = p.pt(0.66f, 2.5f), c = p.pt(1.02f, 6.5f), e = p.pt(1.02f, -6.5f);
				p.poly(stripesB(0xE8C35A, 0xC9A040, 1.2f), a[0], a[1], b[0], b[1], c[0], c[1], e[0], e[1]);
				p.seg(0.64f, 3.4f, 0.7f, 3.4f, C(0xD02A2A));
			}),
			d("Bleistift", "schule", 0xFFC81A, (p, path) -> pencil(p, 5f)),
			d("Regenschirm", "regen wetter", 0x2A7AFF, (p, path) -> {
				p.segLine(0.05f, 0, 1f, 0, 1.2f, C(0x333338));
				p.seg(0.32f, 1.5f, 0.55f, 6.5f, stripes(0x2A7AFF, 0xFFD21A, 3f));
				p.seg(0.55f, 6.5f, 0.95f, 1.2f, stripes(0x2A7AFF, 0xFFD21A, 3f));
				p.stroke(CURVE(6, 26, 4, 30, 2, 27), 1.8f, C(0x7A3A1A));
			}),
		});
		m.put("Pickaxe", new Design[]{
			d("Anker", "meer schiff", 0x7D8594, (p, path) -> {
				p.rect(14.8f, 7, 2.4f, 20, metal(0x7D8594));
				p.fill(RING(16, 5, 3.2f, 1.8f), metal(0x7D8594));
				p.rrect(9, 10, 14, 2.4f, 1, metal(0x7D8594));
				p.stroke(CURVE(5, 20, 6, 29, 16, 28, 26, 29, 27, 20), 2.4f, metal(0x7D8594));
				p.poly(C(0x7D8594), 3, 21, 7, 19, 5, 17);
				p.poly(C(0x7D8594), 29, 21, 25, 19, 27, 17);
			}),
			d("Eistüte", "eis sommer süß", 0xFF9AC0, (p, path) -> {
				p.poly((x, y) -> op((Math.floorMod((int) (x + y), 4) == 0 || Math.floorMod((int) (x - y), 4) == 0) ? 0xA8662A : 0xE0A050), 10, 14, 22, 14, 16, 30);
				p.oval(16, 12, 7, 5.5f, C(0xFF9AC0));
				p.oval(16, 7, 5.5f, 4.5f, C(0x9AF0C8));
				p.oval(16, 2.5f, 1.8f, 1.8f, C(0xE0102A));
			}),
			d("Zuckerwatte", "süß jahrmarkt", 0xFFA8D8, (p, path) -> {
				p.line(8, 29, 15, 17, 1.4f, C(0xF2F2F2));
				p.fill(PLUS(E(19, 11, 7, 6), E(14, 13, 5, 5), E(23, 15, 5, 4.5f), E(20, 6, 5, 4.5f)), noise(0xFFA8D8, 0.12f));
			}),
			d("Lupe", "detektiv", 0xE0B030, (p, path) -> {
				p.seg(0f, 3.2f, 0.45f, 2.4f, C(0x3A2210));
				p.fill(p.onAxis(E(0, 0, 6.2f, 6.2f), 0.72f), A(0xA8E4FF, 200));
				p.fill(p.onAxis(RING(0, 0, 8, 6.2f), 0.72f), metal(0xE0B030));
				p.line(18, 10, 20, 8, 1.2f, C(0xFFFFFF));
			}),
			d("Banane", "obst lustig", 0xFFE04A, (p, path) -> banana(p)),
		});
		m.put("Shovel", new Design[]{
			d("Löffel", "küche essen", 0xC8CCD4, (p, path) -> {
				p.seg(0f, 2f, 0.58f, 2.6f, metal(0xC8CCD4));
				p.along(E(0, 0, 6.5f, 4.6f), 0.8f, metal(0xD8DCE4));
				p.fill(p.onAxis(E(0.5f, 0, 5, 3.2f), 0.8f), C(0xB0B6C0), false);
			}),
			d("Pfannenwender", "küche grill", 0x222226, (p, path) -> {
				p.seg(0f, 3f, 0.42f, 3f, C(0x222226));
				p.seg(0.42f, 1.2f, 0.6f, 1.2f, metal(0xB8BEC8));
				p.along(RR(-5, -4.5f, 10, 9, 2), 0.8f, metal(0xC8CCD4));
				for (float o : new float[]{-2, 0, 2}) p.segLine(0.7f, o, 0.9f, o, 0.9f, C(0x50545C));
			}),
			d("Tischtennisschläger", "sport", 0xD8202E, (p, path) -> {
				p.seg(0f, 3.2f, 0.38f, 3.2f, wood(0xC89A5A));
				p.fill(p.onAxis(E(0, 0, 8.6f, 8.1f), 0.66f), C(0x1A1A1A));
				p.along(E(0, 0, 7.8f, 7.3f), 0.66f, C(0xD8202E));
			}),
			d("Paddel", "boot wasser", 0xFFC21A, (p, path) -> {
				p.seg(0.1f, 1.8f, 0.82f, 1.8f, wood(0xC89A5A));
				p.along(E(0, 0, 5.5f, 3.6f), 0.88f, C(0xFFC21A));
				p.along(E(0, 0, 3.6f, 2.6f), 0.05f, C(0x2A7AFF));
			}),
			d("Fliegenklatsche", "lustig", 0x3ADF6A, (p, path) -> {
				p.seg(0f, 1.6f, 0.55f, 1.6f, C(0x2ABF5A));
				p.along(RR(-5.5f, -5.5f, 11, 11, 2), 0.8f,
					(x, y) -> op((Math.floorMod((int) (x + y), 3) == 0 || Math.floorMod((int) (x - y), 3) == 0) ? 0x1E9A46 : 0x3ADF6A));
			}),
		});

		// ---------- Rüstung ----------
		m.put("Helmet", new Design[]{
			d("Partyhut", "party geburtstag", 0xFF4A9A, (p, path) -> {
				p.poly(stripes(0xFF4A9A, 0x3AD0FF, 3.5f), 16, 4, 7, 26, 25, 26);
				p.rrect(6, 25, 20, 3, 1.5f, C(0xFFE04A));
				p.oval(16, 4, 3, 3, C(0xFFE04A));
			}),
			d("Kochmütze", "küche koch", 0xFFFFFF, (p, path) -> {
				p.rect(8, 14, 16, 12, vstr(0xF4F4F8, 0xE0E0EA, 4));
				p.fill(PLUS(E(10, 11, 6, 6), E(16, 8, 7, 7), E(22, 11, 6, 6)), C(0xFFFFFF));
			}),
			d("Cowboyhut", "western", 0x8A5A2A, (p, path) -> {
				p.rrect(10, 7, 12, 13, 4, C(0x8A5A2A));
				p.rect(10, 16, 12, 2.4f, C(0x3A2210));
				p.fill(E(16, 21, 14, 3.6f), C(0x7A4A20));
			}),
			d("Zylinder", "zauberer schick", 0x1E1E24, (p, path) -> {
				p.rect(9, 5, 14, 18, C(0x1E1E24));
				p.rect(9, 18, 14, 3, C(0xC8202E));
				p.fill(E(16, 24, 13, 3), C(0x2A2A30));
			}),
			d("Kürbiskopf", "halloween herbst", 0xF08A1A, (p, path) -> pumpkin(p, 16, 18, 13, 11, true)),
		});
		m.put("Chestplate", new Design[]{
			d("Hawaiihemd", "sommer urlaub", 0x2A9AD8, (p, path) -> {
				shirt(p, confetti(0x2A9AD8, 0.1f, 0xFF5A9A, 0xFFE04A, 0xFFFFFF));
				p.poly(C(0xF4F4F4), 13, 6, 16, 11, 19, 6, 18, 6, 16, 8, 14, 6);
				for (float y : new float[]{14, 19, 24}) p.dot(16, y, 0xFFFFFFFF);
			}),
			d("Weihnachtspulli", "pulli " + W, 0xC8202E, (p, path) -> {
				shirt(p, C(0xC8202E));
				p.fill(R(9, 15, 14, 4), (x, y) -> op(((int) (x + (int) y)) % 3 == 0 ? 0x2A9A4A : 0xFFFFFF), false);
				for (float[] q : new float[][]{{12, 10}, {20, 10}, {12, 24}, {20, 24}}) {
					p.dot(q[0], q[1], 0xFFFFFFFF).dot(q[0] - 1, q[1], 0xFFFFFFFF).dot(q[0] + 1, q[1], 0xFFFFFFFF)
						.dot(q[0], q[1] - 1, 0xFFFFFFFF).dot(q[0], q[1] + 1, 0xFFFFFFFF);
				}
			}),
			d("Fußballtrikot", "sport fußball", 0xE02A3A, (p, path) -> {
				shirt(p, vstr(0xE02A3A, 0xFFFFFF, 3));
				p.text("10", 16, 25, 9, 0xFF1A1A2A);
			}),
			d("Smoking", "schick party", 0x1A1A22, (p, path) -> {
				shirt(p, C(0x1A1A22));
				p.poly(C(0xFFFFFF), 13, 6, 19, 6, 16, 21);
				p.poly(C(0xD0202E), 13, 6.5f, 16, 8.5f, 13, 10.5f);
				p.poly(C(0xD0202E), 19, 6.5f, 16, 8.5f, 19, 10.5f);
			}),
			d("Rettungsweste", "wasser boot", 0xFF7A1A, (p, path) -> {
				shirt(p, C(0xFF7A1A));
				p.fill(R(9, 15, 14, 2), C(0xD8DCE4), false);
				p.fill(R(9, 21, 14, 2), C(0xD8DCE4), false);
				p.fill(R(9, 18.2f, 14, 1.4f), C(0x1A1A1A), false);
			}),
		});
		m.put("Leggings", new Design[]{
			d("Jeans", "mode", 0x3A5A9A, (p, path) -> {
				p.poly(noise(0x3A5A9A, 0.12f), PANTS);
				p.rect(8, 4, 16, 2.6f, C(0x6A4020));
				p.rect(15, 4, 2.4f, 2.6f, C(0xE0B030));
			}),
			d("Boxershorts", "lustig herz", 0xFFFFFF, (p, path) -> {
				p.poly(dots(0xFFFFFF, 0xE0203A, 4), SHORTS);
				p.rect(8, 4, 16, 2.6f, C(0x3A7AFF));
			}),
			d("Regenbogen-Leggings", "bunt regenbogen", 0xFF8A1A, (p, path) ->
				p.poly(hcols(4, 3.4f, 0xE0303A, 0xFF8A1A, 0xFFE04A, 0x4AD06A, 0x3A8AFF, 0x9A4AFF), PANTS)),
			d("Lederhose", "bayern fest", 0x8A5A2A, (p, path) -> {
				p.poly(noise(0x8A5A2A, 0.12f), SHORTS);
				p.rect(12, 6, 8, 6, C(0x6A4018));
				p.dot(14, 9, 0xFF3AA83A).dot(18, 9, 0xFF3AA83A);
			}),
			d("Tarnhose", "militär camo", 0x4A5A2A, (p, path) -> p.poly(camo(0x4A5A2A, 0x6A7A3A, 0x2E3A1A, 0x8A8A5A), PANTS)),
		});
		m.put("Boots", new Design[]{
			d("Gummistiefel", "regen", 0xFFD21A, (p, path) -> {
				for (float x : new float[]{3, 17}) {
					p.poly(C(0xFFD21A), x, 6, x + 6, 6, x + 6, 21, x + 11, 22, x + 11, 28, x, 28);
					p.rect(x, 26.5f, 11, 2.4f, C(0x3A3A3A));
					p.rect(x, 6, 6, 2, C(0xFFB000));
				}
			}),
			d("Sneaker", "mode sport", 0xFFFFFF, (p, path) -> {
				for (float x : new float[]{2, 17}) {
					p.poly(C(0xF8F8F8), x, 16, x + 6, 15, x + 11, 22, x + 12.5f, 27, x, 27);
					p.line(x + 2, 24, x + 9, 21, 1.2f, C(0xE0203A));
					p.rect(x, 26, 12.5f, 2.2f, C(0xD8D8D8));
				}
			}),
			d("Clownschuhe", "lustig zirkus", 0xE0203A, (p, path) -> {
				for (float x : new float[]{1, 16}) {
					p.rect(x + 1, 16, 4, 6, C(0x3A7AFF));
					p.oval(x + 7, 24, 7.5f, 4.5f, C(0xE0203A));
					p.oval(x + 3, 16, 2, 2, C(0xFFE04A));
				}
			}),
			d("Flossen", "wasser tauchen", 0x2ABF5A, (p, path) -> {
				for (float x : new float[]{4, 18}) p.poly(vstr(0x2ABF5A, 0x1E9A46, 2.5f), x + 2, 10, x + 7, 10, x + 11, 28, x - 1, 28);
			}),
			d("Hasen-Hausschuhe", "kuschelig süß " + W, 0xFFC8DA, (p, path) -> {
				for (float x : new float[]{2, 17}) {
					p.oval(x + 4, 14, 1.6f, 4.5f, C(0xFFC8DA));
					p.oval(x + 8, 14, 1.6f, 4.5f, C(0xFFC8DA));
					p.oval(x + 6, 23, 6.5f, 5, noise(0xFFC8DA, 0.08f));
					p.dot(x + 4, 21, 0xFF111111).dot(x + 8, 21, 0xFF111111).dot(x + 6, 23, 0xFFFF6A9A);
				}
			}),
		});
		m.put("Elytra", new Design[]{
			d("Fledermausflügel", "halloween", 0x3A2A4A, (p, path) -> {
				wings(p, gradD(0x2A1A3A, 0x5A3A7A), 16, 10, 4, 5, 2, 10, 3, 18, 6, 15, 8, 19, 11, 16, 14, 20, 16, 16);
				p.oval(16, 14, 2, 4, C(0x1A1020));
			}),
			d("Schmetterling", "natur bunt", 0xFF8A1A, (p, path) -> {
				for (float s : new float[]{-1, 1}) {
					p.oval(16 + s * 6, 11, 7, 6, C(0x1A1A1A));
					p.oval(16 + s * 6, 11, 5.6f, 4.6f, C(0xFF8A1A));
					p.oval(16 + s * 5, 21, 5, 4.5f, C(0x1A1A1A));
					p.oval(16 + s * 5, 21, 3.6f, 3.2f, C(0xFFA83A));
					p.dot(16 + s * 9, 8, 0xFFFFFFFF);
				}
				p.rrect(15, 7, 2, 18, 1, C(0x2A1A10));
			}),
			d("Engelsflügel", "himmel weiß", 0xFFFFFF, (p, path) -> {
				for (float s : new float[]{-1, 1})
					for (float[] e : new float[][]{{7, 10, 7, 4}, {8, 15, 7, 3.5f}, {9, 20, 5.5f, 3}, {11, 24, 3.5f, 2.4f}})
						p.oval(16 + s * (16 - e[0]), e[1], e[2], e[3], grad(0xFFFFFF, 0xE8E0C8, e[1] - e[3], e[1] + e[3]));
			}),
			d("Drachenflügel", "drache feuer", 0xB0202A, (p, path) -> {
				wings(p, C(0xB0202A), 16, 10, 4, 4, 2, 9, 3, 18, 7, 15, 9, 20, 12, 17, 15, 21, 16, 16);
				for (float s : new float[]{-1, 1}) {
					p.line(16, 10, 16 + s * 12, 4, 1.1f, C(0x5A1010));
					p.line(16, 11, 16 + s * 9, 20, 0.9f, C(0x5A1010));
				}
			}),
			d("Papierflieger", "papier", 0xF4F4F4, (p, path) -> {
				p.poly(C(0xFFFFFF), 2, 16, 30, 6, 14, 20);
				p.poly(C(0xE0E6F0), 14, 20, 30, 6, 16, 27);
			}),
		});
		m.put("Shield", new Design[]{
			d("Stoppschild", "straße verkehr", 0xD8202E, (p, path) -> {
				p.fill(R(0, 0, 48, 88), C(0x8A8F99), false);
				p.fill(STAR(24, 36, 22, 22, 4, Math.PI / 8), C(0xFFFFFF), false);
				p.fill(STAR(24, 36, 19.5f, 19.5f, 4, Math.PI / 8), C(0xD8202E), false);
				p.text("STOP", 24, 41, 13, 0xFFFFFFFF);
				p.fill(R(21, 60, 6, 28), C(0x5A5F69), false);
			}),
			d("Zielscheibe", "sport pfeil", 0xE0202E, (p, path) -> {
				p.fill(R(0, 0, 48, 88), wood(0x8A5A2A), false);
				p.fill(E(24, 44, 22, 22), rings(0xE0202E, 0xFFFFFF, 24, 44, 4.4f), false);
			}),
			d("Pizza", "essen", 0xFFD04A, (p, path) -> {
				p.fill(R(0, 0, 48, 88), C(0xC8843A), false);
				p.fill(R(4, 4, 40, 80), noise(0xFFD04A, 0.1f), false);
				for (float[] q : new float[][]{{14, 16}, {32, 26}, {17, 40}, {34, 52}, {14, 64}, {31, 74}}) p.oval(q[0], q[1], 5, 5, dots(0xC0202A, 0x8A1018, 3));
			}),
			d("Smiley", "lustig gesicht", 0xFFD21A, (p, path) -> {
				p.fill(R(0, 0, 48, 88), C(0xFFD21A), false);
				p.fill(E(16, 32, 3.5f, 6), C(0x1A1A1A), false);
				p.fill(E(32, 32, 3.5f, 6), C(0x1A1A1A), false);
				p.strokeFlat(CURVE(10, 52, 24, 68, 38, 52), 3.5f, C(0x1A1A1A));
				p.fill(E(9, 48, 3, 2), C(0xFF8A8A), false);
				p.fill(E(39, 48, 3, 2), C(0xFF8A8A), false);
			}),
			d("Schachbrett", "spiel", 0xF2F2F2, (p, path) -> {
				p.fill(R(0, 0, 48, 88), wood(0x6A4020), false);
				p.fill(R(4, 4, 40, 80), checker(0x1A1A1A, 0xF2F2F2, 8), false);
			}),
		});

		// ---------- Fernkampf ----------
		m.put("Bow", new Design[]{
			d("Steinschleuder", "holz", 0x9A6A3A, (p, path) -> {
				p.line(14, 29, 15, 19, 3f, wood(0x9A6A3A));
				p.stroke(CURVE(15, 19, 8, 16, 7, 5), 2.6f, wood(0x9A6A3A));
				p.stroke(CURVE(15, 19, 22, 16, 25, 6), 2.6f, wood(0x9A6A3A));
				p.strokeFlat(CURVE(7, 6, 16, 12, 25, 7), 1.2f, C(0xE0303A));
				p.rrect(14, 9.5f, 4, 3, 1, C(0x6A4020));
			}),
			d("Regenbogen", "bunt himmel", 0xFF8A1A, (p, path) -> {
				int[] cols = {0xE0303A, 0xFF8A1A, 0xFFE04A, 0x4AD06A, 0x3A8AFF, 0x9A4AFF};
				for (int i = 0; i < cols.length; i++) {
					float r = 25 - i * 2.4f;
					p.strokeFlat(new Arc2D.Float(30 - r, 30 - r, r * 2, r * 2, 90, 90, Arc2D.OPEN), 2.6f, C(cols[i]));
				}
				p.fill(PLUS(E(27, 6, 4, 3), E(30, 7.5f, 3, 2.6f)), C(0xFFFFFF));
				p.fill(PLUS(E(6, 27, 3.4f, 3), E(9, 29, 3.4f, 2.6f)), C(0xFFFFFF));
			}),
			d("Banane", "obst lustig", 0xFFE04A, (p, path) -> banana(p)),
			d("Kleiderbügel", "lustig", 0xC8904A, (p, path) -> {
				p.stroke(CURVE(16, 10, 16, 3, 19, 4), 1.4f, metal(0xB8BEC8));
				p.stroke(POLY(16, 10, 3, 22, 29, 22), 1.8f, wood(0xC8904A));
			}),
			d("Harfe", "musik", 0xE0B030, (p, path) -> {
				for (float x = 10; x < 25; x += 3) {
					float yb = 12 + (27 - x) * (16 / 21f);
					p.line(x, 6 - (x - 6) * 0.05f + (x > 16 ? (x - 16) * 0.6f : 0), x, yb, 0.6f, C(0xF4F4F4));
				}
				p.line(6, 5, 6, 28, 2.6f, metal(0xE0B030));
				p.stroke(CURVE(6, 6, 16, 2, 27, 12), 2.2f, metal(0xE0B030));
				p.line(27, 12, 7, 28, 2.6f, wood(0x8A5A2A));
			}),
		});
		m.put("Arrows", new Design[]{
			d("Bleistift", "schule", 0xFFC81A, (p, path) -> pencil(p, 3.6f)),
			d("Karotte", "gemüse", 0xF08A24, (p, path) -> carrot(p)),
			d("Rakete", "weltraum feuerwerk", 0xF2F2F2, (p, path) -> {
				float[] f1 = p.pt(0.18f, -2.5f), f2 = p.pt(0.32f, -2.5f), f3 = p.pt(0.12f, -6.5f);
				float[] g1 = p.pt(0.18f, 2.5f), g2 = p.pt(0.32f, 2.5f), g3 = p.pt(0.12f, 6.5f);
				p.poly(C(0xE0202E), f1[0], f1[1], f2[0], f2[1], f3[0], f3[1]);
				p.poly(C(0xE0202E), g1[0], g1[1], g2[0], g2[1], g3[0], g3[1]);
				float[] a = p.pt(0.18f, -2), b = p.pt(0.18f, 2), c = p.pt(0.02f, 0);
				p.poly(C(0xFFB01A), a[0], a[1], b[0], b[1], c[0], c[1]);
				p.seg(0.18f, 5f, 0.78f, 5f, C(0xF2F2F2));
				float[] n1 = p.pt(0.78f, -2.5f), n2 = p.pt(0.98f, 0), n3 = p.pt(0.78f, 2.5f);
				p.poly(C(0xE0202E), n1[0], n1[1], n2[0], n2[1], n3[0], n3[1]);
				p.along(E(0, 0, 1.6f, 1.6f), 0.6f, C(0x3AB0FF));
			}),
			d("Federball", "sport", 0xFFFFFF, (p, path) -> {
				float[] a = p.pt(0.62f, -2.2f), b = p.pt(0.62f, 2.2f), c = p.pt(0.05f, 6.5f), e = p.pt(0.05f, -6.5f);
				p.poly(stripesB(0xFFFFFF, 0xE0E4EC, 1.5f), a[0], a[1], b[0], b[1], c[0], c[1], e[0], e[1]);
				p.seg(0.6f, 4.6f, 0.67f, 4.6f, C(0x3A8AFF));
				p.along(E(1.5f, 0, 4.5f, 3.4f), 0.76f, C(0xF2E6D0));
			}),
			d("Strohhalm", "trinken sommer", 0xE0202E, (p, path) -> {
				p.seg(0.0f, 2.6f, 0.72f, 2.6f, stripes(0xE0202E, 0xFFFFFF, 2));
				float[] c = p.pt(0.72f, 0);
				p.line(c[0], c[1], c[0] + 6, c[1] - 0.5f, 2.6f, stripes(0xE0202E, 0xFFFFFF, 2));
			}),
		});
		m.put("Crossbow", new Design[]{
			d("Wasserpistole", "wasser sommer", 0x3AA8FF, (p, path) -> {
				p.rrect(6, 10, 18, 7, 3, C(0x3AA8FF));
				p.oval(15, 8, 5, 3.5f, C(0xFFD21A));
				p.poly(C(0x2A7AD8), 8, 16, 13, 16, 11, 26, 5, 26);
				p.rect(13, 17, 2, 4, C(0xFF4A9A));
				p.rect(24, 12, 5, 3, C(0xFF8A1A));
				p.dot(30, 13, 0xFF8AD8FF).dot(31, 11, 0xFF8AD8FF);
			}),
			d("Föhn", "bad lustig", 0xFF7AB0, (p, path) -> {
				p.rrect(9, 14, 5, 13, 2, C(0xFF7AB0));
				p.rrect(5, 7, 18, 9, 4.5f, C(0xFF7AB0));
				p.rect(22, 8.5f, 6, 6, C(0x3A3A40));
				p.line(9, 9, 9, 14, 0.8f, C(0xD85A90));
			}),
			d("Kamera", "foto", 0x2A2A30, (p, path) -> {
				p.rect(9, 6, 8, 4, C(0x2A2A30));
				p.rrect(4, 9, 24, 15, 2, C(0x2A2A30));
				p.fill(RING(16, 16.5f, 6, 4.2f), metal(0xB8BEC8));
				p.oval(16, 16.5f, 4.2f, 4.2f, gradD(0x1A2A5A, 0x5A8AE0));
				p.rect(22, 11, 4, 2.4f, C(0xFFFFFF));
			}),
			d("Bohrmaschine", "werkzeug", 0x2ABF5A, (p, path) -> {
				p.poly(C(0x1E8A40), 8, 15, 14, 15, 13, 26, 7, 26);
				p.rrect(5, 25, 10, 4, 1, C(0x2A2A30));
				p.rrect(5, 7, 17, 9, 3, C(0x2ABF5A));
				p.rect(22, 9, 4, 5, metal(0xB8BEC8));
				p.line(26, 11.5f, 31, 11.5f, 1.3f, metal(0xC8CCD4));
			}),
			d("Megafon", "laut party", 0xFFFFFF, (p, path) -> {
				p.rect(10, 19, 3, 8, C(0x2A2A30));
				p.poly(C(0xF4F4F4), 6, 12, 6, 19, 27, 27, 27, 4);
				p.rect(26, 4, 2.5f, 23, C(0xE0202E));
				p.rect(3, 13, 3, 5, C(0x2A2A30));
			}),
		});
		m.put("Trident", new Design[]{
			d("Grillgabel", "grill essen", 0xB8BEC8, (p, path) -> {
				p.seg(0f, 3f, 0.45f, 3f, wood(0x6A4020));
				p.seg(0.45f, 1.4f, 0.72f, 1.4f, metal(0xB8BEC8));
				p.segLine(0.72f, -2.2f, 0.72f, 2.2f, 1.2f, metal(0xB8BEC8));
				p.segLine(0.72f, -2.2f, 0.98f, -2.2f, 1.2f, metal(0xB8BEC8));
				p.segLine(0.72f, 2.2f, 0.98f, 2.2f, 1.2f, metal(0xB8BEC8));
				p.along(RR(-4, -1.6f, 8, 3.2f, 1.6f), 0.86f, C(0xC0502A));
			}),
			d("Kaktus", "wüste pflanze", 0x3AA83A, (p, path) -> {
				p.rrect(13, 4, 6, 26, 3, vstr(0x3AA83A, 0x2E8A2E, 2));
				p.rrect(6, 10, 4, 10, 2, C(0x3AA83A));
				p.rect(8, 17, 6, 3, C(0x3AA83A));
				p.rrect(22, 7, 4, 9, 2, C(0x3AA83A));
				p.rect(18, 13, 6, 3, C(0x3AA83A));
				p.oval(16, 4, 2.4f, 2, C(0xFF6AA8));
			}),
			d("Rechen", "garten herbst", 0x5A5A60, (p, path) -> {
				p.seg(0f, 1.8f, 0.8f, 1.8f, wood(0xB07A44));
				p.seg(0.8f, 12, 0.84f, 12, C(0x5A5A60));
				for (float o = -5; o <= 5; o += 2) p.segLine(0.84f, o, 0.96f, o, 0.9f, C(0x5A5A60));
			}),
			d("Schaschlik", "grill essen", 0xC0502A, (p, path) -> {
				p.segLine(0f, 0, 1f, 0, 1f, C(0xD8B27A));
				int[] cols = {0xE0202E, 0xF4F0E0, 0x8A4A2A, 0x3AA83A, 0xFFC21A, 0x8A4A2A};
				for (int i = 0; i < 6; i++) p.along(RR(-2, -3, 4, 6, 1.2f), 0.2f + i * 0.13f, C(cols[i]));
			}),
			d("Seestern-Stab", "meer", 0xFF7A4A, (p, path) -> {
				p.segLine(0f, 0, 0.6f, 0, 1.6f, C(0x6A4020));
				float[] c = p.pt(0.8f, 0);
				p.fill(STAR(c[0], c[1], 7, 3, 5, 0.2), noise(0xFF7A4A, 0.1f));
			}),
		});

		// ---------- Heilung & Items ----------
		m.put("Totem", new Design[]{
			d("Teddybär", "kuschelig süß " + W, 0xA8703A, (p, path) -> {
				p.oval(8, 21, 2.6f, 3.4f, C(0xA8703A));
				p.oval(24, 21, 2.6f, 3.4f, C(0xA8703A));
				p.oval(16, 23, 8, 7, noise(0xA8703A, 0.1f));
				p.fill(E(16, 23.5f, 4.5f, 4.5f), C(0xE8C89A), false);
				p.oval(10, 6, 2.6f, 2.6f, C(0xA8703A));
				p.oval(22, 6, 2.6f, 2.6f, C(0xA8703A));
				p.oval(16, 11, 7, 6.5f, noise(0xA8703A, 0.1f));
				p.fill(E(16, 13, 3, 2.2f), C(0xE8C89A), false);
				eyes(p, 13, 19, 9.5f, 0.9f);
				p.dot(16, 12, 0xFF2A1A10);
				p.poly(C(0xE0202E), 12, 16.5f, 16, 18, 12, 19.5f);
				p.poly(C(0xE0202E), 20, 16.5f, 16, 18, 20, 19.5f);
			}),
			d("Gummiente", "bad süß", 0xFFD21A, (p, path) -> {
				p.fill(PLUS(E(15, 22, 11, 6.5f), E(20, 11, 6, 6)), C(0xFFD21A));
				p.poly(C(0xFF8A1A), 25, 11, 30, 12.5f, 25, 14);
				p.oval(12, 21, 5, 3, C(0xF0C010));
				p.oval(21, 9, 1, 1, C(0x111111));
			}),
			d("Pinguin", "tier eis " + W, 0x1E1E28, (p, path) -> {
				p.oval(16, 18, 9, 12, C(0x1E1E28));
				p.fill(E(16, 20, 6, 9), C(0xFFFFFF), false);
				p.fill(E(13.5f, 11, 1.4f, 1.4f), C(0xFFFFFF), false);
				p.fill(E(18.5f, 11, 1.4f, 1.4f), C(0xFFFFFF), false);
				p.dot(13.5f, 11, 0xFF111111).dot(18.5f, 11, 0xFF111111);
				p.poly(C(0xFF9A1A), 14.5f, 13, 17.5f, 13, 16, 15.5f);
				p.rect(9, 15.5f, 14, 2, C(0xE0202E));
				p.oval(12, 29.5f, 2.6f, 1.3f, C(0xFF9A1A));
				p.oval(20, 29.5f, 2.6f, 1.3f, C(0xFF9A1A));
			}),
			d("Schneemann", "schneemann " + W, 0xF4F8FF, (p, path) -> {
				p.fill(SNOWMAN(16, 30, 28), grad(0xFFFFFF, 0xD8E6F8, 4, 30));
				p.rect(11, 2, 10, 5, C(0x1A1A22));
				p.rect(9, 7, 14, 1.8f, C(0x1A1A22));
				p.poly(C(0xFF8A1A), 16, 10.5f, 21, 11.5f, 16, 12.5f);
				eyes(p, 14, 18, 9.5f, 0.8f);
				p.rect(10, 14, 12, 2.2f, stripes(0xE0202E, 0xFFFFFF, 2));
				for (float y : new float[]{19, 23, 27}) p.oval(16, y, 0.9f, 0.9f, C(0x1A1A22));
			}),
			d("Roboter", "technik", 0x9AA0AA, (p, path) -> {
				p.line(16, 1, 16, 4, 1, C(0x5A5A62));
				p.oval(16, 1.5f, 1.4f, 1.4f, C(0xE0202E));
				p.rrect(9, 4, 14, 10, 2, metal(0xB8BEC8));
				p.rect(12, 7, 3, 3, C(0x3AF0FF));
				p.rect(17, 7, 3, 3, C(0x3AF0FF));
				p.rrect(8, 15, 16, 13, 2, metal(0x9AA0AA));
				p.rect(12, 18, 8, 5, C(0x2A2A30));
				p.dot(13, 19, 0xFF4AFF6A).dot(15, 19, 0xFFFFD21A).dot(17, 19, 0xFFFF3A4A);
				p.rect(4, 16, 3, 9, metal(0x8A909A));
				p.rect(25, 16, 3, 9, metal(0x8A909A));
			}),
		});
		m.put("Golden Apple", new Design[]{
			d("Donut", "süß essen", 0x6A3A1A, (p, path) -> {
				p.fill(MINUS(E(16, 17, 12, 10), E(16, 16, 3.5f, 2.8f)), C(0xD9A060));
				p.fill(MINUS(E(16, 15.5f, 10.5f, 8.2f), E(16, 16, 4.5f, 3.6f)), confetti(0x6A3A1A, 0.12f, 0xFFFFFF, 0xFF6AA8, 0xFFE04A, 0x6AE070));
			}),
			d("Burger", "essen", 0xE0A050, (p, path) -> {
				p.rrect(5, 22, 22, 5, 2.5f, C(0xE0A050));
				p.rrect(4, 18, 24, 4, 2, C(0x6A3A1A));
				p.poly(C(0xFFC21A), 4, 16.5f, 28, 16.5f, 24, 19.5f, 8, 19.5f);
				p.rrect(4, 14, 24, 2.5f, 1, C(0x5AC83A));
				p.fill(MINUS(E(16, 14, 12, 8), R(0, 14, 32, 20)), dots(0xE0A050, 0xFFF4D8, 4));
			}),
			d("Erdbeere", "obst süß", 0xE0202E, (p, path) -> {
				p.fill(PLUS(E(16, 16, 10, 8), POLY(6, 16, 26, 16, 16, 29)), dots(0xE0202E, 0xFFE04A, 4));
				p.fill(STAR(16, 8, 6, 2.4f, 5, 0), C(0x3AA83A));
			}),
			d("Kirschen", "obst", 0xD0102A, (p, path) -> {
				p.stroke(CURVE(10, 22, 14, 10, 19, 4), 1.2f, C(0x4A8A2A));
				p.stroke(CURVE(22, 22, 20, 10, 19, 4), 1.2f, C(0x4A8A2A));
				p.oval(22, 5, 4, 2, C(0x3AA83A));
				p.oval(10, 23, 5, 5, C(0xD0102A));
				p.oval(22, 23, 5, 5, C(0xD0102A));
			}),
			d("Pizzastück", "essen", 0xFFD04A, (p, path) -> {
				p.poly(noise(0xFFD04A, 0.1f), 4, 6, 28, 6, 16, 29);
				p.rrect(3, 4, 26, 4, 2, C(0xC8843A));
				for (float[] q : new float[][]{{12, 11}, {20, 11}, {16, 18}}) p.oval(q[0], q[1], 2.6f, 2.6f, C(0xC0202A));
			}),
		});
		m.put("Ench. Golden Apple", new Design[]{
			d("Cupcake", "süß geburtstag", 0xFF9AC8, (p, path) -> {
				p.poly(vstr(0x3AB0FF, 0x2A8AE0, 2.5f), 8, 18, 24, 18, 22, 29, 10, 29);
				p.fill(PLUS(E(16, 16, 9, 4), E(16, 12, 7, 4), E(16, 8, 4.5f, 3.4f)), confetti(0xFF9AC8, 0.1f, 0xFFFFFF, 0xFFE04A, 0x6AE070));
				p.oval(16, 4, 2, 2, C(0xE0102A));
			}),
			d("Melonenstück", "obst sommer", 0xF03A4A, (p, path) -> {
				p.fill(MINUS(E(16, 8, 14, 18), R(0, -12, 32, 20)), C(0x3AA83A));
				p.fill(MINUS(E(16, 8, 12.8f, 16.6f), R(0, -12, 32, 20)), C(0xE8F4D8), false);
				p.fill(MINUS(E(16, 8, 11.5f, 15), R(0, -12, 32, 21)), C(0xF03A4A), false);
				for (float[] q : new float[][]{{11, 12}, {16, 15}, {21, 12}, {16, 19}}) p.oval(q[0], q[1], 0.9f, 1.4f, C(0x1A1A1A));
			}),
			d("Glitzer-Herz", "liebe herz", 0xFF3A8A, (p, path) -> {
				p.fill(HEART(16, 15, 10), gradD(0xE0205A, 0xFFA8D8));
				p.fill(STAR(10, 10, 3, 1, 4, 0), C(0xFFFFFF), false);
				p.dot(22, 19, 0xFFFFFFFF).dot(19, 9, 0xFFFFFFFF);
			}),
			d("Sushi", "essen", 0xFF8A5A, (p, path) -> {
				p.rrect(5, 14, 22, 11, 4, noise(0xFFFFFF, 0.06f));
				p.rrect(4, 9, 24, 7, 3.5f, stripes(0xFF8A5A, 0xFFC8A8, 2.5f));
				p.rect(13, 9, 6, 16, C(0x1A2A1A));
			}),
			d("Tortenstück", "kuchen geburtstag", 0xFFF2E0, (p, path) -> {
				p.rect(6, 13, 22, 13, hcols(13, 3.2f, 0xFFFFFF, 0xE8B060, 0xFF7AA8, 0xE8B060));
				p.poly(C(0xFFF8F0), 6, 13, 28, 13, 22, 8, 10, 8);
				p.oval(17, 7, 2.6f, 2.6f, C(0xE0102A));
			}),
		});
		m.put("Ender Pearl", new Design[]{
			d("Murmel", "glas spiel", 0x2A8AE0, (p, path) -> {
				p.oval(16, 16, 11, 11, gradD(0x1A6AE0, 0x7AE0FF));
				p.strokeFlat(CURVE(9, 18, 16, 10, 23, 16), 2f, C(0xFFD21A));
				p.oval(12, 11, 2.4f, 1.6f, C(0xFFFFFF));
			}),
			d("Augapfel", "gruselig halloween", 0xF8F8F8, (p, path) -> {
				p.oval(16, 16, 11, 11, C(0xF8F6F4));
				p.strokeFlat(CURVE(6, 12, 9, 13, 10, 16), 0.8f, C(0xE0404A));
				p.oval(18, 14, 5, 5, C(0x2ABF5A));
				p.oval(18, 14, 2.4f, 2.4f, C(0x101010));
				p.oval(16.5f, 12.5f, 1, 1, C(0xFFFFFF));
			}),
			d("Basketball", "sport ball", 0xF07A1A, (p, path) -> {
				p.oval(16, 16, 11, 11, C(0xF07A1A));
				p.strokeFlat(new java.awt.geom.Line2D.Float(16, 5, 16, 27), 1, C(0x1A1A1A));
				p.strokeFlat(new java.awt.geom.Line2D.Float(5, 16, 27, 16), 1, C(0x1A1A1A));
				p.strokeFlat(CURVE(8, 8, 13, 16, 8, 24), 1, C(0x1A1A1A));
				p.strokeFlat(CURVE(24, 8, 19, 16, 24, 24), 1, C(0x1A1A1A));
			}),
			d("Saturn", "planet weltraum", 0xE0C890, (p, path) -> {
				p.strokeFlat(new Arc2D.Float(2, 13, 28, 8, 0, 180, Arc2D.OPEN), 1.6f, C(0xC8B078));
				p.oval(16, 16, 8.5f, 8.5f, hcols(8, 3, 0xE8B878, 0xD09A58, 0xF0D0A0));
				p.strokeFlat(new Arc2D.Float(2, 13, 28, 8, 180, 180, Arc2D.OPEN), 1.6f, C(0xF0DCA8));
			}),
			d("Blaubeere", "obst", 0x3A4AA8, (p, path) -> {
				p.oval(16, 17, 10, 10, gradD(0x2A3A8A, 0x6A7AD8));
				p.fill(STAR(16, 8.5f, 4, 1.6f, 5, 0), C(0x1A2050));
				p.oval(12, 13, 2, 1.4f, C(0xB8C8FF));
			}),
		});
		m.put("Potions", new Design[]{
			d("Getränkedose", "trinken", 0xD0D4DC, (p, path) -> {
				boolean ov = path.endsWith("overlay");
				if (ov) {
					p.rect(10, 10, 12, 12, C(0xFFFFFF));
					return;
				}
				p.rrect(9, 5, 14, 23, 2, metal(0xD0D4DC));
				p.rect(10, 4, 12, 2, C(0xA0A6B0));
				p.rect(10, 10, 12, 12, C(path.endsWith("glass_bottle") ? 0x8A8F99 : 0xF2F2F2));
			}),
			d("Milchtüte", "trinken", 0xF4F4F8, (p, path) -> {
				if (path.endsWith("overlay")) {
					p.rect(11, 15, 10, 9, C(0xFFFFFF));
					return;
				}
				p.rect(14, 3, 4, 3, C(0xE0E4EC));
				p.poly(C(0xE0E4EC), 9, 11, 16, 4, 23, 11);
				p.rect(9, 11, 14, 17, C(0xF4F4F8));
				p.rect(11, 15, 10, 9, C(0xD0D4DC));
			}),
			d("Kaffeebecher", "trinken " + W, 0x3A2A20, (p, path) -> {
				if (path.endsWith("overlay")) {
					p.poly(C(0xFFFFFF), 8.7f, 15, 23.3f, 15, 22.7f, 22, 9.3f, 22);
					return;
				}
				p.poly(C(0xF4F4F8), 8, 9, 24, 9, 22, 28, 10, 28);
				p.rrect(7, 6, 18, 4, 1.5f, C(0x3A2A20));
				p.poly(C(0xC8A070), 8.7f, 15, 23.3f, 15, 22.7f, 22, 9.3f, 22);
			}),
			d("Saftkarton", "trinken obst", 0xFFFFFF, (p, path) -> {
				if (path.endsWith("overlay")) {
					p.oval(16, 18, 5, 5, C(0xFFFFFF));
					return;
				}
				p.line(20, 7, 24, 2, 1.2f, C(0xFF4A4A));
				p.rect(9, 7, 14, 21, C(0xFFFFFF));
				p.oval(16, 18, 5, 5, C(0xD8D8E0));
			}),
			d("Glühbirne", "licht idee", 0xFFF2A8, (p, path) -> {
				if (path.endsWith("overlay")) {
					p.oval(16, 13, 6, 6, C(0xFFFFFF));
					return;
				}
				p.fill(E(16, 13, 9, 9), A(0xE8F4FF, 200));
				p.rect(12, 21, 8, 7, hstr(0xB8BEC8, 0x8A909A, 1.6f));
				p.strokeFlat(CURVE(13, 16, 16, 10, 19, 16), 0.8f, C(0x8A8070));
			}),
		});
		m.put("XP Bottle", new Design[]{
			d("Limo", "trinken sommer", 0x5AE07A, (p, path) -> {
				p.fill(PLUS(RR(9, 12, 14, 16, 3), R(13, 5, 6, 8)), gradD(0x3AC85A, 0x9AF0A8));
				p.rect(12.5f, 3, 7, 3, C(0xE0202E));
				p.rect(10, 17, 12, 6, C(0xFFE04A));
				p.dot(13, 25, 0xFFFFFFFF).dot(18, 14, 0xFFFFFFFF);
			}),
			d("Glühwürmchenglas", "licht nacht", 0xFFE84A, (p, path) -> {
				p.fill(RR(8, 8, 16, 20, 3), A(0x1A2A3A, 170));
				p.rrect(8, 5, 16, 4, 1, metal(0xB8BEC8));
				for (float[] q : new float[][]{{12, 13}, {19, 16}, {14, 22}, {20, 24}, {11, 19}}) {
					p.fill(E(q[0], q[1], 2.2f, 2.2f), A(0xFFE84A, 90), false);
					p.dot(q[0], q[1], 0xFFFFF4A8);
				}
			}),
			d("Goldfischglas", "tier wasser", 0xA8E0FF, (p, path) -> {
				p.fill(E(16, 18, 11, 10), A(0xA8E0FF, 170));
				p.poly(C(0xFF8A1A), 10, 19, 7, 16.5f, 7, 21.5f);
				p.oval(14, 19, 3.6f, 2.4f, C(0xFF8A1A));
				p.dot(16, 18, 0xFF111111);
				p.rect(10, 8, 12, 2, C(0xE0F4FF));
			}),
			d("Sanduhr", "zeit", 0xF0C870, (p, path) -> {
				p.poly(A(0xE0F0FF, 160), 9, 6, 23, 6, 17, 16, 23, 26, 9, 26, 15, 16);
				p.poly(C(0xF0C870), 11, 8, 21, 8, 16, 14);
				p.poly(C(0xF0C870), 12, 26, 20, 26, 16, 21);
				p.rect(7, 3, 18, 3, wood(0x8A5A2A));
				p.rect(7, 26, 18, 3, wood(0x8A5A2A));
			}),
			d("Ketchup", "essen grill", 0xE0202A, (p, path) -> {
				p.poly(C(0xFFFFFF), 12, 9, 20, 9, 18, 4, 14, 4);
				p.rrect(9, 9, 14, 19, 4, C(0xE0202A));
				p.rect(11, 15, 10, 7, C(0xFFFFFF));
				p.oval(16, 18.5f, 2, 2, C(0xE0202A));
			}),
		});

		// ---------- Welt ----------
		m.put("Cobweb", new Design[]{
			d("Zuckerwatte", "süß", 0xFFB8DC, (p, path) ->
				p.fill(PLUS(E(16, 16, 10, 9), E(10, 12, 6, 5), E(22, 12, 6, 5), E(12, 22, 6, 5), E(21, 22, 6, 5)), noise(0xFFB8DC, 0.12f))),
			d("Blume", "natur frühling", 0xFF6AA8, (p, path) -> {
				for (int i = 0; i < 6; i++) {
					double a = i * Math.PI / 3;
					p.oval(16 + (float) Math.cos(a) * 7, 16 + (float) Math.sin(a) * 7, 5, 5, C(0xFF6AA8));
				}
				p.oval(16, 16, 4.5f, 4.5f, C(0xFFD21A));
			}),
			d("Stern", "sterne nacht " + W, 0xFFC21A, (p, path) -> {
				p.fill(STAR(16, 17, 14, 6, 5, 0), gradD(0xFFB01A, 0xFFF08A));
				eyes(p, 13, 19, 16, 0.9f);
			}),
			d("Spaghetti", "essen", 0xF2D07A, (p, path) -> {
				for (int i = 0; i < 5; i++)
					p.strokeFlat(CURVE(3, 8 + i * 4, 10, 2 + i * 5, 16, 10 + i * 3, 22, 18 + i * 2, 29, 9 + i * 4), 1.5f, C(i % 2 == 0 ? 0xF2D07A : 0xE8C060));
				p.oval(12, 14, 3.4f, 3.4f, noise(0x8A3A1A, 0.15f));
				p.oval(20, 20, 3.4f, 3.4f, noise(0x8A3A1A, 0.15f));
			}),
			d("Seifenblasen", "blase wasser", 0xB8ECFF, (p, path) -> {
				bubble(p, 11, 12, 6);
				bubble(p, 22, 10, 4.5f);
				bubble(p, 19, 22, 6.5f);
				bubble(p, 8, 24, 3.5f);
			}),
		});
		m.put("Fire", new Design[]{
			d("Herzen", "liebe herz", 0xFF3A6A, (p, path) -> rising(p, path, (q, x, y, i) -> q.fill(HEART(x, y, 3.2f), C(i % 2 == 0 ? 0xFF3A6A : 0xFF9AC0)))),
			d("Sterne", "sterne " + W, 0xFFD21A, (p, path) -> rising(p, path, (q, x, y, i) -> q.fill(STAR(x, y, 4, 1.8f, 5, i), C(i % 2 == 0 ? 0xFFD21A : 0xFFF2A8)))),
			d("Seifenblasen", "blase", 0xB8ECFF, (p, path) -> rising(p, path, (q, x, y, i) -> bubble(q, x, y, 3 + i % 2))),
			d("Konfetti", "party bunt", 0xFF4AD0, (p, path) -> rising(p, path, (q, x, y, i) ->
				q.rect(x, y, 2.6f, 1.8f, C(new int[]{0xFF3A8A, 0x3AD0FF, 0xFFE04A, 0x7AFF5A, 0xB04AFF}[i % 5])))),
			d("Musiknoten", "musik", 0xB04AFF, (p, path) -> rising(p, path, (q, x, y, i) -> q.fill(NOTE(x - 3, y - 3, 7), C(i % 2 == 0 ? 0xB04AFF : 0x3AD0FF)))),
		});

		// ---------- Oberfläche ----------
		m.put("Inventory", new Design[]{
			d("Holz", "holz natur", 0xB07A44, (p, path) -> remap(p, 0xE8C08A, wood(0xB07A44), 0x6A4424, 0x4A2E18, 0x2A1A0C)),
			d("Notizbuch", "schule papier", 0xFBF8EE, (p, path) -> remap(p, 0xFFFFFF,
				(x, y) -> op(((int) y) % 8 == 0 ? 0x9AC0F0 : ((int) x) == 20 ? 0xF07A7A : 0xFBF8EE), 0xD8D4C8, 0xA8A498, 0x3A3A4A)),
			d("Neon-Nacht", "neon dunkel", 0x14101E, (p, path) -> remap(p, 0x3AF0FF,
				(x, y) -> op((((int) x) % 16 == 0 || ((int) y) % 16 == 0) ? 0x22183A : 0x14101E), 0x0A0812, 0x7A2AD8, 0xFF3AD0)),
			d("Schokolade", "süß", 0x6A3E22, (p, path) -> remap(p, 0xA8704A,
				(x, y) -> op((((int) x) % 16 == 0 || ((int) y) % 16 == 0) ? 0x4A2814 : 0x6A3E22), 0x4A2814, 0x3A1E0E, 0x1E0E06)),
			d("Weltraum", "sterne nacht weltraum " + W, 0x1A1036, (p, path) -> remap(p, 0x8A7AFF,
				(x, y) -> op(hash((int) x, (int) y) % 41 == 0 ? 0xFFFFFF : 0x1A1036), 0x120A26, 0x3A2A7A, 0x05030C)),
		});
		m.put("Hotbar", new Design[]{
			d("Sterne", "sterne " + W, 0xFFD21A, hud(0xFFE88A, 0x3A2A6A, 0x1A1040, 0xFFD21A,
				(p, full) -> p.fill(STAR(4.5f, 4.8f, 4.4f, 1.9f, 5, 0), full),
				(p, full) -> {
					p.oval(4.5f, 4.5f, 3.8f, 3.8f, full);
				})),
			d("Kristalle", "kristall edelstein", 0xE0203A, hud(0xFF8AA8, 0x3A1A2A, 0x200A14, 0xE0203A,
				(p, full) -> p.poly(full, 1, 3.5f, 3, 1, 6, 1, 8, 3.5f, 4.5f, 8.2f),
				(p, full) -> p.fill(PLUS(E(4.5f, 4.5f, 2.6f, 2.6f), POLY(0.2f, 2.5f, 2.5f, 4.5f, 0.2f, 6.5f), POLY(8.8f, 2.5f, 6.5f, 4.5f, 8.8f, 6.5f)), full))),
			d("Pizza", "essen", 0xFFD04A, hud(0xFFE8A0, 0x6A3A1A, 0x3A1E0E, 0xFFD04A,
				(p, full) -> p.fill(PLUS(E(4.5f, 4.2f, 3.6f, 3), POLY(1, 4.4f, 8, 4.4f, 4.5f, 8.6f)), full),
				(p, full) -> p.poly(full, 0.8f, 1, 8.2f, 1, 4.5f, 8.6f))),
			d("Blitze", "blitz gewitter", 0xFFE04A, hud(0xFFF4A8, 0x2A2A3A, 0x101018, 0xFFE04A,
				(p, full) -> p.fill(BOLT(0.5f, 0.3f, 8.4f), full),
				(p, full) -> p.rrect(0.6f, 1.5f, 7.8f, 6.4f, 2.5f, full))),
			d("Blumen", "natur frühling", 0xFF6AA8, hud(0xFFC8E0, 0x2A5A2A, 0x123012, 0xFF6AA8,
				(p, full) -> p.fill(PLUS(E(4.5f, 2.2f, 2, 2), E(4.5f, 6.8f, 2, 2), E(2.2f, 4.5f, 2, 2), E(6.8f, 4.5f, 2, 2)), full),
				(p, full) -> p.poly(full, 2.5f, 1.5f, 6.5f, 1.5f, 4.5f, 8.6f))),
		});
		m.put("Particles", new Design[]{
			d("Sterne", "sterne", 0xFFD21A, (p, path) -> p.fill(STAR(8, 8.5f, 7, 3, 5, 0), C(particleColor(path)))),
			d("Noten", "musik", 0xB04AFF, (p, path) -> p.fill(NOTE(1.5f, 1, 13), C(particleColor(path)))),
			d("Konfetti", "party bunt", 0xFF4AD0, (p, path) -> {
				int[] cols = {particleColor(path), 0xFF3A8A, 0x3AD0FF, 0xFFE04A};
				for (int i = 0; i < 4; i++) p.rect(2 + (i % 2) * 7, 2 + (i / 2) * 7, 4, 3, C(cols[i]));
			}),
			d("Blasen", "blase wasser", 0xB8ECFF, (p, path) -> {
				p.fill(RING(8, 8, 6.5f, 4.6f), C(particleColor(path)));
				p.dot(5.5f, 5.5f, 0xFFFFFFFF);
			}),
			d("Blitze", "blitz", 0xFFE04A, (p, path) -> p.fill(BOLT(1.5f, 1, 14), C(particleColor(path)))),
		});
		m.put("Effects", new Design[]{
			d("Sterne", "sterne", 0x8A5AFF, (p, path) -> glint(p, (q, x, y, i) -> q.fill(STAR(x, y, 2.2f, 0.9f, 4, 0), C(i % 2 == 0 ? 0x8A5AFF : 0x5A8AFF), false))),
			d("Herzen", "liebe herz", 0xFF3A8A, (p, path) -> glint(p, (q, x, y, i) -> q.fill(HEART(x, y, 1.6f), C(i % 2 == 0 ? 0xC02A6A : 0xFF5AA0), false))),
			d("Regenbogen-Streifen", "bunt regenbogen", 0xFF8A1A, (p, path) ->
				p.fill(R(0, 0, 32, 32), (x, y) -> dk(op(hue(x + y)), 0.35f), false)),
			d("Waben", "muster", 0x3AD0FF, (p, path) -> p.fill(R(0, 0, 32, 32), hex(0x05080E, 0x2A8AD0, 4), false)),
			d("Glitzer", "glitzer", 0xFFFFFF, (p, path) -> {
				p.fill(R(0, 0, 32, 32), C(0x000000), false);
				for (int i = 0; i < 160; i++) {
					int hh = hash(i, 13);
					p.put(hh % 128, (hh >> 7) % 128, op(i % 3 == 0 ? 0x8AE0FF : i % 3 == 1 ? 0xFFFFFF : 0xC08AFF));
				}
			}),
		});
		ArtMore.extend(m);
	}

	static int hue(float v) {
		return java.awt.Color.HSBtoRGB(((v / 24f) % 1f + 1f) % 1f, 0.75f, 1f) & 0xFFFFFF;
	}

	interface Elem {
		void draw(P p, float x, float y, int i);
	}

	/** Feuer-Animation: Formen steigen auf. */
	static void rising(P p, String path, Elem e) {
		int f = frame(path);
		for (int i = 0; i < 6; i++) {
			float x = 4 + i * 4.8f + (float) Math.sin((f + i * 3) * 0.4) * 1.4f;
			float y = Math.floorMod((int) (i * 11 + 40 - f * 2.5f), 40) - 4;
			e.draw(p, x, y, i);
		}
	}

	/** Glint-Muster auf schwarzem Grund (wird im Spiel als Leuchten addiert). */
	static void glint(P p, Elem e) {
		p.fill(R(0, 0, 32, 32), C(0x000000), false);
		for (int i = 0; i < 18; i++) {
			int hh = hash(i, 21);
			e.draw(p, 2 + hh % 28, 2 + (hh >> 6) % 28, i);
		}
	}

	static int particleColor(String path) {
		if (path.contains("soul")) return 0x3AD0FF;
		if (path.contains("flame")) return 0xFF8A1A;
		if (path.contains("heart")) return 0xFF3A6A;
		if (path.contains("enchanted")) return 0xB04AFF;
		return 0xF4F4F4;
	}

	interface Icon {
		void draw(P p, M fill);
	}

	/** Hotbar-Thema: Leiste umgefärbt, Herzen und Hunger als eigene Formen. */
	static Painter hud(int light, int panel, int border, int col, Icon heart, Icon food) {
		return (p, path) -> {
			if (path.contains("hud/hotbar")) {
				if (path.contains("selection")) remap(p, light, C(col), col, dk(op(col), 0.3f), lt(op(col), 0.4f));
				else remap(p, light, C(panel), dk(op(panel), 0.3f), dk(op(panel), 0.55f), border);
				return;
			}
			boolean empty = path.contains("container") || path.contains("empty");
			M m = empty ? C(0x2A2A30) : C(path.contains("food") ? (col == 0xFFD04A ? 0xC8843A : lt(op(col), 0.15f)) : col);
			if (path.contains("food")) food.draw(p, m);
			else heart.draw(p, m);
		};
	}
}
