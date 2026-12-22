package net.henrysmod;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.Map;

/**
 * Eingebaute "Ersatz"-Texturen: komplett andere Gegenstände in Pixel-Art (z.B. Baseballschläger statt Schwert),
 * fünf pro Kategorie. Gemalt mit kleinen Formen, automatisch schattiert und mit Umriss.
 */
public final class Art {
	public static final String PREFIX = "art:";

	public interface M {
		int at(float x, float y);
	}

	public interface Painter {
		void paint(P p, String path);
	}

	public record Design(String name, String tags, int color, Painter paint) {}

	private Art() {
	}

	// ================= Mal-Fläche =================

	public static final class P {
		public final int w, h;
		final float sc;
		final int[] px;
		public BufferedImage src;
		public boolean outline = true;
		float ax1 = 5, ay1 = 27, ax2 = 27, ay2 = 5;
		/** Platzierung: Motive aus dem 32er-Entwurf verkleinert/verschoben malen. */
		AffineTransform xf, inv;

		/** Alles Folgende als 32er-Motiv in das Quadrat (x, y, size) malen. */
		public P place(float x, float y, float size) {
			return place(x, y, size, 0);
		}

		public P place(float x, float y, float size, double rot) {
			xf = AffineTransform.getTranslateInstance(x + size / 2, y + size / 2);
			xf.rotate(rot);
			xf.scale(size / 32f, size / 32f);
			xf.translate(-16, -16);
			try {
				inv = xf.createInverse();
			} catch (Exception e) {
				inv = null;
			}
			return this;
		}

		public P unplace() {
			xf = null;
			inv = null;
			return this;
		}

		public P(int w, int h, float unit) {
			this.w = w;
			this.h = h;
			this.sc = w / unit;
			this.px = new int[w * h];
		}

		private boolean[] mask(Shape s) {
			BufferedImage m = new BufferedImage(w, h, BufferedImage.TYPE_BYTE_GRAY);
			Graphics2D g = m.createGraphics();
			g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
			g.scale(sc, sc);
			if (xf != null) g.transform(xf);
			g.setColor(Color.WHITE);
			g.fill(s);
			g.dispose();
			boolean[] out = new boolean[w * h];
			var r = m.getRaster();
			for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) out[y * w + x] = r.getSample(x, y, 0) > 0;
			return out;
		}

		public P fill(Shape s, M m) {
			return fill(s, m, true);
		}

		public P fill(Shape s, M m, boolean bevel) {
			boolean[] mk = mask(s);
			for (int y = 0; y < h; y++)
				for (int x = 0; x < w; x++) {
					if (!mk[y * w + x]) continue;
					float qx = (x + 0.5f) / sc, qy = (y + 0.5f) / sc;
					if (inv != null) {
						java.awt.geom.Point2D q = inv.transform(new java.awt.geom.Point2D.Float(qx, qy), null);
						qx = (float) q.getX();
						qy = (float) q.getY();
					}
					int c = m.at(qx, qy);
					if ((c >>> 24) == 0) continue;
					if (bevel) {
						boolean ul = !in(mk, x - 1, y) || !in(mk, x, y - 1);
						boolean dr = !in(mk, x + 1, y) || !in(mk, x, y + 1);
						if (ul && !dr) c = lt(c, 0.28f);
						else if (dr && !ul) c = dk(c, 0.28f);
					}
					put(x, y, c);
				}
			return this;
		}

		private boolean in(boolean[] mk, int x, int y) {
			return x >= 0 && y >= 0 && x < w && y < h && mk[y * w + x];
		}

		void put(int x, int y, int c) {
			if (x < 0 || y < 0 || x >= w || y >= h) return;
			int a = c >>> 24;
			if (a >= 255) {
				px[y * w + x] = c;
				return;
			}
			int d = px[y * w + x];
			int da = d >>> 24;
			if (da == 0) {
				px[y * w + x] = c;
				return;
			}
			float t = a / 255f;
			int rgb = mixc(d, c, t);
			int oa = Math.min(255, a + da * (255 - a) / 255);
			px[y * w + x] = (oa << 24) | (rgb & 0xFFFFFF);
		}

		public int get(int x, int y) {
			if (x < 0 || y < 0 || x >= w || y >= h) return 0;
			return px[y * w + x];
		}

		public P stroke(Shape s, float wd, M m) {
			return fill(new BasicStroke(wd, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND).createStrokedShape(s), m);
		}

		public P strokeFlat(Shape s, float wd, M m) {
			return fill(new BasicStroke(wd, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND).createStrokedShape(s), m, false);
		}

		public P line(float x1, float y1, float x2, float y2, float wd, M m) {
			return stroke(new Line2D.Float(x1, y1, x2, y2), wd, m);
		}

		public P oval(float cx, float cy, float rx, float ry, M m) {
			return fill(E(cx, cy, rx, ry), m);
		}

		public P rect(float x, float y, float rw, float rh, M m) {
			return fill(new Rectangle2D.Float(x, y, rw, rh), m);
		}

		public P rrect(float x, float y, float rw, float rh, float r, M m) {
			return fill(new RoundRectangle2D.Float(x, y, rw, rh, r * 2, r * 2), m);
		}

		public P poly(M m, float... xy) {
			return fill(POLY(xy), m);
		}

		/** Einzelner Punkt (in Entwurfs-Koordinaten), füllt eine Entwurfs-Einheit. */
		public P dot(float x, float y, int c) {
			float k = 1;
			if (xf != null) {
				java.awt.geom.Point2D q = xf.transform(new java.awt.geom.Point2D.Float(x, y), null);
				x = (float) q.getX();
				y = (float) q.getY();
				k = (float) Math.sqrt(Math.abs(xf.getDeterminant()));
			}
			int x0 = (int) Math.floor(x * sc), y0 = (int) Math.floor(y * sc);
			int n = Math.max(1, Math.round(sc * k));
			for (int j = 0; j < n; j++) for (int i = 0; i < n; i++) put(x0 + i, y0 + j, c);
			return this;
		}

		public P axis(float x1, float y1, float x2, float y2) {
			ax1 = x1;
			ay1 = y1;
			ax2 = x2;
			ay2 = y2;
			return this;
		}

		/** Punkt auf der Achse (t = 0..1) mit seitlichem Versatz o. */
		public float[] pt(float t, float o) {
			float dx = ax2 - ax1, dy = ay2 - ay1, len = (float) Math.hypot(dx, dy);
			float nx = -dy / len, ny = dx / len;
			return new float[]{ax1 + dx * t + nx * o, ay1 + dy * t + ny * o};
		}

		/** Verjüngtes Stück entlang der Achse. */
		public P seg(float t1, float w1, float t2, float w2, M m) {
			float[] a = pt(t1, -w1 / 2), b = pt(t2, -w2 / 2), c = pt(t2, w2 / 2), d = pt(t1, w1 / 2);
			return poly(m, a[0], a[1], b[0], b[1], c[0], c[1], d[0], d[1]);
		}

		public P segLine(float t1, float o1, float t2, float o2, float wd, M m) {
			float[] a = pt(t1, o1), b = pt(t2, o2);
			return line(a[0], a[1], b[0], b[1], wd, m);
		}

		/** Form im Achsen-System (x entlang der Achse, Mitte bei t). */
		public Shape onAxis(Shape local, float t) {
			float[] c = pt(t, 0);
			AffineTransform at = AffineTransform.getTranslateInstance(c[0], c[1]);
			at.rotate(Math.atan2(ay2 - ay1, ax2 - ax1));
			return at.createTransformedShape(local);
		}

		public P along(Shape local, float t, M m) {
			return fill(onAxis(local, t), m);
		}

		public P text(String s, float x, float y, float size, int col) {
			BufferedImage m = new BufferedImage(w, h, BufferedImage.TYPE_BYTE_GRAY);
			Graphics2D g = m.createGraphics();
			g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_OFF);
			g.scale(sc, sc);
			if (xf != null) g.transform(xf);
			g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, Math.max(1, Math.round(size))));
			g.setColor(Color.WHITE);
			int tw = g.getFontMetrics().stringWidth(s);
			g.drawString(s, x - tw / 2f, y);
			g.dispose();
			var r = m.getRaster();
			for (int yy = 0; yy < h; yy++) for (int xx = 0; xx < w; xx++) if (r.getSample(xx, yy, 0) > 0) put(xx, yy, col);
			return this;
		}

		public BufferedImage img() {
			int[] out = px.clone();
			if (outline) {
				for (int y = 0; y < h; y++)
					for (int x = 0; x < w; x++) {
						if ((px[y * w + x] >>> 24) != 0) continue;
						int best = 0, bl = 999;
						for (int[] o : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
							int n = get(x + o[0], y + o[1]);
							if ((n >>> 24) < 128) continue;
							int l = lum(n);
							if (l < bl) {
								bl = l;
								best = n;
							}
						}
						if (best != 0) out[y * w + x] = 0xFF000000 | (dk(best, 0.62f) & 0xFFFFFF);
					}
			}
			BufferedImage im = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
			im.setRGB(0, 0, w, h, out, 0, w);
			return im;
		}
	}

	// ================= Farben & Materialien =================

	static int hash(int x, int y) {
		int h = x * 73856093 ^ y * 19349663;
		h ^= h >>> 13;
		h *= 0x5bd1e995;
		return (h ^ h >>> 15) & 0x7FFFFFFF;
	}

	static int lum(int c) {
		return (((c >> 16) & 255) * 3 + ((c >> 8) & 255) * 6 + (c & 255)) / 10;
	}

	static int mixc(int a, int b, float t) {
		t = Math.max(0, Math.min(1, t));
		int r = Math.round(((a >> 16) & 255) * (1 - t) + ((b >> 16) & 255) * t);
		int g = Math.round(((a >> 8) & 255) * (1 - t) + ((b >> 8) & 255) * t);
		int bl = Math.round((a & 255) * (1 - t) + (b & 255) * t);
		return (a & 0xFF000000) | (r << 16) | (g << 8) | bl;
	}

	static int lt(int c, float f) {
		return mixc(c, 0xFFFFFFFF, f) | (c & 0xFF000000);
	}

	static int dk(int c, float f) {
		return (mixc(c, 0xFF000000, f) & 0xFFFFFF) | (c & 0xFF000000);
	}

	static int op(int rgb) {
		return 0xFF000000 | rgb;
	}

	static M C(int rgb) {
		int c = op(rgb);
		return (x, y) -> c;
	}

	static M A(int rgb, int alpha) {
		int c = (alpha << 24) | (rgb & 0xFFFFFF);
		return (x, y) -> c;
	}

	static M stripes(int a, int b, float wd) {
		return (x, y) -> op(((int) Math.floor((x + y) / wd)) % 2 == 0 ? a : b);
	}

	static M stripesB(int a, int b, float wd) {
		return (x, y) -> op(Math.floorMod((int) Math.floor((x - y) / wd), 2) == 0 ? a : b);
	}

	static M hstr(int a, int b, float wd) {
		return (x, y) -> op(((int) Math.floor(y / wd)) % 2 == 0 ? a : b);
	}

	static M vstr(int a, int b, float wd) {
		return (x, y) -> op(((int) Math.floor(x / wd)) % 2 == 0 ? a : b);
	}

	static M hcols(float y0, float wd, int... cols) {
		return (x, y) -> op(cols[Math.floorMod((int) Math.floor((y - y0) / wd), cols.length)]);
	}

	static M dcols(float wd, int... cols) {
		return (x, y) -> op(cols[Math.floorMod((int) Math.floor((x + y) / wd), cols.length)]);
	}

	static M wood(int c) {
		return (x, y) -> {
			int g = Math.floorMod((int) Math.floor(x - y + (hash((int) (x + y), 3) % 3)), 5);
			return op(g == 0 ? dk(c, 0.18f) : g == 2 ? lt(c, 0.08f) : c);
		};
	}

	static M plankV(int c) {
		return (x, y) -> {
			int g = Math.floorMod((int) Math.floor(x), 8);
			int base = (((int) Math.floor(x / 8)) % 2 == 0) ? c : dk(c, 0.08f);
			if (g == 0) return op(dk(c, 0.4f));
			if (hash((int) x, (int) (y / 3)) % 7 == 0) return op(dk(base, 0.15f));
			return op(base);
		};
	}

	static M metal(int c) {
		return (x, y) -> {
			float d = Math.abs(((x + y) - 32f) / 32f);
			return op(d < 0.12f ? lt(c, 0.45f) : d < 0.3f ? lt(c, 0.15f) : c);
		};
	}

	static M grad(int a, int b, float y0, float y1) {
		return (x, y) -> op(mixc(op(a), op(b), (y - y0) / (y1 - y0)));
	}

	static M gradD(int a, int b) {
		return (x, y) -> op(mixc(op(a), op(b), (x + (32 - y)) / 64f));
	}

	static M noise(int c, float amt) {
		return (x, y) -> {
			int hh = hash((int) Math.floor(x), (int) Math.floor(y)) % 5;
			return op(hh == 0 ? dk(c, amt) : hh == 1 ? lt(c, amt * 0.7f) : c);
		};
	}

	static M dots(int base, int dot, float sp) {
		return (x, y) -> {
			int ix = (int) Math.floor(x / sp), iy = (int) Math.floor(y / sp);
			float lx = x - ix * sp - (iy % 2 == 0 ? 0 : sp / 2), ly = y - iy * sp;
			lx = ((lx % sp) + sp) % sp;
			return op(Math.abs(lx - sp / 2) < 0.9f && Math.abs(ly - sp / 2) < 0.9f ? dot : base);
		};
	}

	static M confetti(int base, float density, int... cols) {
		return (x, y) -> {
			int hh = hash((int) Math.floor(x), (int) Math.floor(y));
			return op(hh % 100 < density * 100 ? cols[(hh >> 7) % cols.length] : base);
		};
	}

	static M checker(int a, int b, float n) {
		return (x, y) -> op((((int) Math.floor(x / n) + (int) Math.floor(y / n)) % 2 == 0) ? a : b);
	}

	static M swirl(int a, int b, float cx, float cy, float arms) {
		return (x, y) -> {
			double ang = Math.atan2(y - cy, x - cx), r = Math.hypot(x - cx, y - cy);
			double v = ang / (Math.PI * 2) * arms + r * 0.22;
			return op(Math.floorMod((int) Math.floor(v * 2), 2) == 0 ? a : b);
		};
	}

	static M rings(int a, int b, float cx, float cy, float wd) {
		return (x, y) -> op(((int) Math.floor(Math.hypot(x - cx, y - cy) / wd)) % 2 == 0 ? a : b);
	}

	static M rainbow(float wd) {
		return (x, y) -> op(Color.HSBtoRGB(((x + y) / wd % 1f + 1f) % 1f, 0.7f, 1f) & 0xFFFFFF);
	}

	static M camo(int... cols) {
		return (x, y) -> {
			int hh = hash((int) Math.floor(x / 3), (int) Math.floor(y / 3)) ^ hash((int) Math.floor((x + 1) / 4), (int) Math.floor((y + 2) / 4));
			return op(cols[hh % cols.length]);
		};
	}

	/** Echte Sechseck-Waben: Grenze dort, wo zwei Waben-Mitten gleich weit entfernt sind. */
	static M hex(int fillc, int line, float s) {
		float hy = s * 1.732f;
		return (x, y) -> {
			float ax = Math.round(x / s) * s, ay = Math.round(y / hy) * hy;
			float bx = (float) Math.floor(x / s) * s + s / 2, by = (float) Math.floor(y / hy) * hy + hy / 2;
			float d1 = (float) Math.hypot(x - ax, y - ay), d2 = (float) Math.hypot(x - bx, y - by);
			float d = Math.abs(d1 - d2);
			if (d < 0.9f) return op(line);
			return op(Math.min(d1, d2) < s * 0.22f ? lt(op(fillc), 0.15f) : fillc);
		};
	}

	// ================= Formen =================

	static Shape E(float cx, float cy, float rx, float ry) {
		return new Ellipse2D.Float(cx - rx, cy - ry, rx * 2, ry * 2);
	}

	static Shape R(float x, float y, float w, float h) {
		return new Rectangle2D.Float(x, y, w, h);
	}

	static Shape RR(float x, float y, float w, float h, float r) {
		return new RoundRectangle2D.Float(x, y, w, h, r * 2, r * 2);
	}

	static Shape POLY(float... xy) {
		Path2D.Float p = new Path2D.Float();
		p.moveTo(xy[0], xy[1]);
		for (int i = 2; i < xy.length; i += 2) p.lineTo(xy[i], xy[i + 1]);
		p.closePath();
		return p;
	}

	static Shape STAR(float cx, float cy, float r1, float r2, int n, double rot) {
		float[] xy = new float[n * 4];
		for (int i = 0; i < n * 2; i++) {
			double a = rot - Math.PI / 2 + i * Math.PI / n;
			float r = i % 2 == 0 ? r1 : r2;
			xy[i * 2] = cx + (float) Math.cos(a) * r;
			xy[i * 2 + 1] = cy + (float) Math.sin(a) * r;
		}
		return POLY(xy);
	}

	static Shape HEART(float cx, float cy, float s) {
		Area a = new Area(E(cx - s * 0.5f, cy - s * 0.25f, s * 0.55f, s * 0.55f));
		a.add(new Area(E(cx + s * 0.5f, cy - s * 0.25f, s * 0.55f, s * 0.55f)));
		a.add(new Area(POLY(cx - s * 1.02f, cy - s * 0.05f, cx + s * 1.02f, cy - s * 0.05f, cx, cy + s * 1.05f)));
		return a;
	}

	static Shape RING(float cx, float cy, float r1, float r2) {
		Area a = new Area(E(cx, cy, r1, r1));
		a.subtract(new Area(E(cx, cy, r2, r2)));
		return a;
	}

	static Shape MINUS(Shape a, Shape b) {
		Area r = new Area(a);
		r.subtract(new Area(b));
		return r;
	}

	static Shape PLUS(Shape... s) {
		Area r = new Area();
		for (Shape x : s) r.add(new Area(x));
		return r;
	}

	static Shape CURVE(float... xy) {
		Path2D.Float p = new Path2D.Float();
		p.moveTo(xy[0], xy[1]);
		for (int i = 2; i + 3 < xy.length; i += 4) p.quadTo(xy[i], xy[i + 1], xy[i + 2], xy[i + 3]);
		return p;
	}

	static Shape BOLT(float x, float y, float s) {
		return POLY(x + 0.2f * s, y, x + 0.75f * s, y, x + 0.5f * s, y + 0.4f * s, x + 0.85f * s, y + 0.4f * s,
			x + 0.25f * s, y + s, x + 0.4f * s, y + 0.55f * s, x + 0.1f * s, y + 0.55f * s);
	}

	static Shape NOTE(float x, float y, float s) {
		return PLUS(E(x + 0.3f * s, y + 0.8f * s, 0.28f * s, 0.2f * s), R(x + 0.5f * s, y + 0.05f * s, 0.12f * s, 0.8f * s),
			POLY(x + 0.5f * s, y + 0.05f * s, x + 0.95f * s, y + 0.25f * s, x + 0.95f * s, y + 0.42f * s, x + 0.5f * s, y + 0.25f * s));
	}

	static Shape SNOWMAN(float cx, float by, float s) {
		return PLUS(E(cx, by - s * 0.32f, s * 0.34f, s * 0.32f), E(cx, by - s * 0.78f, s * 0.24f, s * 0.22f));
	}

	// ================= Daten =================

	private static volatile Map<String, Design[]> byCat;

	static Design d(String name, String tags, int color, Painter p) {
		return new Design(name, tags, color, p);
	}

	public static Design[] of(String cat) {
		Map<String, Design[]> m = byCat;
		if (m == null) synchronized (Art.class) {
			// erst ganz füllen, dann freigeben: Styles werden auch aus dem Hintergrund abgefragt
			if (byCat == null) {
				Map<String, Design[]> all = new HashMap<>();
				ArtDesigns.register(all);
				byCat = all;
			}
			m = byCat;
		}
		Design[] d = m.get(cat);
		return d == null ? new Design[0] : d;
	}

	public static boolean is(String packId) {
		return packId != null && packId.startsWith(PREFIX);
	}

	public static String id(String cat, int i) {
		return PREFIX + cat + "#" + i;
	}

	public static Design design(String packId) {
		if (!is(packId)) return null;
		String rest = packId.substring(PREFIX.length());
		int k = rest.lastIndexOf('#');
		if (k < 0) return null;
		Design[] ds = of(rest.substring(0, k));
		try {
			int i = Integer.parseInt(rest.substring(k + 1));
			return i >= 0 && i < ds.length ? ds[i] : null;
		} catch (NumberFormatException e) {
			return null;
		}
	}

	static String catOf(String packId) {
		String rest = packId.substring(PREFIX.length());
		int k = rest.lastIndexOf('#');
		return k < 0 ? rest : rest.substring(0, k);
	}

	/** Zusätzliche Dateien, die ein Ersatz-Design mitschreibt (z.B. die Trank-Füllung). */
	public static String[] extraPaths(String cat) {
		return switch (cat) {
			case "Potions" -> new String[]{"item/potion_overlay"};
			default -> new String[0];
		};
	}

	/** Animations-Daten für eine Datei (oder null). */
	public static String mcmeta(String packId, String path) {
		if (catOf(packId).equals("Fire")) return "{\"animation\":{\"frametime\":2}}";
		return null;
	}

	/** Bild eines Ersatz-Designs für eine Datei (null = Datei nicht ändern). */
	public static BufferedImage image(String packId, String path, BufferedImage vanilla) {
		Design d = design(packId);
		if (d == null) return null;
		String cat = catOf(packId);
		try {
			return ArtDesigns.render(cat, d, path, vanilla);
		} catch (Throwable t) {
			return null;
		}
	}

	/** Vanilla-Bild ganzzahlig vergrößern (für feinere Entity-Texturen). */
	static BufferedImage upscale(BufferedImage src, int k) {
		BufferedImage out = new BufferedImage(src.getWidth() * k, src.getHeight() * k, BufferedImage.TYPE_INT_ARGB);
		for (int y = 0; y < out.getHeight(); y++)
			for (int x = 0; x < out.getWidth(); x++) out.setRGB(x, y, src.getRGB(x / k, y / k));
		return out;
	}

	static void paste(BufferedImage dst, BufferedImage src, int x0, int y0) {
		for (int y = 0; y < src.getHeight(); y++)
			for (int x = 0; x < src.getWidth(); x++) {
				int xx = x0 + x, yy = y0 + y;
				if (xx < dst.getWidth() && yy < dst.getHeight()) dst.setRGB(xx, yy, src.getRGB(x, y));
			}
	}
}
