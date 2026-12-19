package net.henrysmod.gui;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Identifier;

import javax.imageio.ImageIO;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Hintergründe für HENRIIZZ Styles: gemalte Szenen in echter Bildschirmauflösung (nicht pixelig) und darüber
 * weiche Animationen aus Texturen (Regen, Schnee, Glühwürmchen, Blasen, Glut, Nebel, Blitze ...).
 */
public final class Backgrounds {
	public static final SceneList.Scene[] ALL = SceneList.ALL;

	private record Tex(Identifier id, int w, int h) {}

	private static final ExecutorService WORKER = Executors.newSingleThreadExecutor(r -> {
		Thread t = new Thread(r, "HENRIIZZ-Backgrounds");
		t.setDaemon(true);
		t.setPriority(Thread.MIN_PRIORITY);
		return t;
	});
	/** Fertig gemalte Bilder, die noch auf den Render-Thread warten. */
	private static final Map<String, NativeImage> READY = new ConcurrentHashMap<>();
	private static final Map<String, Boolean> PENDING = new ConcurrentHashMap<>();
	private static final Map<String, Tex> TEX = new HashMap<>();
	private static String bigKey;
	private static int counter;

	private Backgrounds() {
	}

	public static int index(String name) {
		return SceneList.index(name);
	}

	// ---------- Texturen ----------

	private static NativeImage toNative(BufferedImage img) throws Exception {
		ByteArrayOutputStream bos = new ByteArrayOutputStream();
		ImageIO.write(img, "png", bos);
		return NativeImage.read(new ByteArrayInputStream(bos.toByteArray()));
	}

	private interface Maker {
		BufferedImage make();
	}

	/** Liefert die Textur zu key, oder null solange sie noch im Hintergrund gemalt wird. */
	private static Tex get(String key, Maker maker) {
		Tex t = TEX.get(key);
		if (t != null) return t;
		NativeImage ni = READY.remove(key);
		if (ni != null) {
			Identifier id = Identifier.of("henrysmod", "styles_bg/b" + (counter++));
			int w = ni.getWidth(), h = ni.getHeight();
			MinecraftClient.getInstance().getTextureManager().registerTexture(id, new NativeImageBackedTexture(() -> "henrysmod_bg", ni));
			t = new Tex(id, w, h);
			TEX.put(key, t);
			PENDING.remove(key);
			return t;
		}
		if (PENDING.putIfAbsent(key, Boolean.TRUE) == null) {
			WORKER.submit(() -> {
				try {
					READY.put(key, toNative(maker.make()));
				} catch (Throwable e) {
					PENDING.remove(key);
				}
			});
		}
		return null;
	}

	private static void drop(String key) {
		Tex t = TEX.remove(key);
		if (t != null) MinecraftClient.getInstance().getTextureManager().destroyTexture(t.id());
	}

	private static float guiScale() {
		var win = MinecraftClient.getInstance().getWindow();
		return Math.max(1f, win.getFramebufferWidth() / (float) Math.max(1, win.getScaledWidth()));
	}

	private static void blit(DrawContext c, Tex t, int x, int y, int w, int h, int color) {
		c.drawTexture(RenderPipelines.GUI_TEXTURED, t.id(), x, y, 0, 0, w, h, t.w(), t.h(), t.w(), t.h(), color);
	}

	// ---------- Zeichnen ----------

	/** Hintergrund i in das Rechteck zeichnen; t = Zeit in Sekunden. Kleine Rechtecke zeigen eine stille Vorschau. */
	public static void draw(DrawContext c, int i, int x, int y, int w, int h, double t) {
		i = Math.max(0, Math.min(ALL.length - 1, i));
		float s = guiScale();
		int rw = Math.round(w * s), rh = Math.round(h * s);
		boolean small = w < 220;
		final int idx = i;
		Tex tex;
		if (small) {
			tex = get("thumb" + i + "@" + rw + "x" + rh, () -> SceneList.render(idx, rw, rh));
		} else {
			String key = "big" + i + "@" + rw + "x" + rh;
			tex = get(key, () -> SceneList.render(idx, rw, rh));
			if (tex != null && !key.equals(bigKey)) {
				if (bigKey != null) drop(bigKey);
				bigKey = key;
			} else if (tex == null && bigKey != null) {
				tex = TEX.get(bigKey); // altes Bild zeigen, bis das neue fertig ist
			}
		}
		if (tex == null) {
			c.fillGradient(x, y, x + w, y + h, 0xFF1A1C28, 0xFF07080C);
			return;
		}
		blit(c, tex, x, y, w, h, 0xFFFFFFFF);
		if (!small) {
			c.enableScissor(x, y, x + w, y + h);
			effects(c, ALL[i], x, y, w, h, t, s);
			c.disableScissor();
		}
	}

	// ---------- Animationen ----------

	private static final int TILE = 512;

	private static BufferedImage canvas(int w, int h) {
		return new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
	}

	private static Graphics2D gfx(BufferedImage img) {
		Graphics2D g = img.createGraphics();
		g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
		return g;
	}

	/** Kachel mit Regenstreifen (nahtlos wiederholbar). */
	private static BufferedImage rainTile(long seed, int n, float minLen, float maxLen, float width, float maxA) {
		BufferedImage img = canvas(TILE, TILE);
		Graphics2D g = gfx(img);
		Random r = new Random(seed);
		for (int i = 0; i < n; i++) {
			float x = r.nextFloat() * TILE, y = r.nextFloat() * TILE, len = minLen + r.nextFloat() * (maxLen - minLen);
			float a = 0.25f + r.nextFloat() * (maxA - 0.25f), dx = len * 0.12f;
			g.setStroke(new BasicStroke(width * (0.6f + r.nextFloat() * 0.6f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
			for (int ox = -1; ox <= 1; ox++)
				for (int oy = -1; oy <= 1; oy++) {
					float sx = x + ox * TILE, sy = y + oy * TILE;
					g.setPaint(new GradientPaint(sx, sy, new Color(1f, 1f, 1f, 0f), sx - dx, sy + len, new Color(1f, 1f, 1f, a)));
					g.draw(new Line2D.Float(sx, sy, sx - dx, sy + len));
				}
		}
		g.dispose();
		return img;
	}

	/** Kachel mit weichen Schneeflocken. */
	private static BufferedImage snowTile(long seed, int n, float minR, float maxR) {
		BufferedImage img = canvas(TILE, TILE);
		Graphics2D g = gfx(img);
		Random r = new Random(seed);
		for (int i = 0; i < n; i++) {
			float x = r.nextFloat() * TILE, y = r.nextFloat() * TILE, rad = minR + r.nextFloat() * (maxR - minR);
			float a = 0.5f + r.nextFloat() * 0.5f;
			for (int ox = -1; ox <= 1; ox++)
				for (int oy = -1; oy <= 1; oy++) {
					float sx = x + ox * TILE, sy = y + oy * TILE;
					g.setPaint(new RadialGradientPaint(new Point2D.Float(sx, sy), rad, new float[]{0f, 0.5f, 1f},
						new Color[]{new Color(1f, 1f, 1f, a), new Color(1f, 1f, 1f, a * 0.7f), new Color(1f, 1f, 1f, 0f)}));
					g.fill(new Ellipse2D.Float(sx - rad, sy - rad, rad * 2, rad * 2));
				}
		}
		g.dispose();
		return img;
	}

	/** Weiches Licht (für Glühwürmchen, Glut, Sterne, Nebel). */
	private static BufferedImage glowSprite() {
		int n = 64;
		BufferedImage img = canvas(n, n);
		Graphics2D g = gfx(img);
		g.setPaint(new RadialGradientPaint(new Point2D.Float(n / 2f, n / 2f), n / 2f, new float[]{0f, 0.12f, 0.35f, 1f},
			new Color[]{new Color(1f, 1f, 1f, 1f), new Color(1f, 1f, 1f, 0.85f), new Color(1f, 1f, 1f, 0.25f), new Color(1f, 1f, 1f, 0f)}));
		g.fillRect(0, 0, n, n);
		g.dispose();
		return img;
	}

	/** Luftblase mit Rand und Glanzpunkt. */
	private static BufferedImage bubbleSprite() {
		int n = 64;
		BufferedImage img = canvas(n, n);
		Graphics2D g = gfx(img);
		g.setPaint(new RadialGradientPaint(new Point2D.Float(32, 32), 30, new float[]{0f, 0.75f, 0.93f, 1f},
			new Color[]{new Color(1f, 1f, 1f, 0.04f), new Color(1f, 1f, 1f, 0.12f), new Color(1f, 1f, 1f, 0.75f), new Color(1f, 1f, 1f, 0f)}));
		g.fill(new Ellipse2D.Float(2, 2, 60, 60));
		g.setColor(new Color(1f, 1f, 1f, 0.9f));
		g.fill(new Ellipse2D.Float(16, 14, 10, 7));
		g.dispose();
		return img;
	}

	/** Blüten- bzw. Blattform (weiß, wird eingefärbt). */
	private static BufferedImage petalSprite() {
		int n = 48;
		BufferedImage img = canvas(n, n);
		Graphics2D g = gfx(img);
		java.awt.geom.Path2D.Float p = new java.awt.geom.Path2D.Float();
		p.moveTo(24, 4);
		p.quadTo(44, 18, 24, 44);
		p.quadTo(4, 18, 24, 4);
		g.setPaint(new GradientPaint(10, 4, new Color(1f, 1f, 1f, 1f), 38, 44, new Color(0.78f, 0.78f, 0.78f, 1f)));
		g.fill(p);
		g.setColor(new Color(0f, 0f, 0f, 0.15f));
		g.setStroke(new BasicStroke(1.2f));
		g.draw(new Line2D.Float(24, 8, 24, 40));
		g.dispose();
		return img;
	}

	private static Tex sprite(String key, Maker m) {
		return get("fx_" + key, m);
	}

	private static int argb(int rgb, float a) {
		return (Math.max(0, Math.min(255, Math.round(a * 255))) << 24) | (rgb & 0xFFFFFF);
	}

	private static float hash(int i, int salt) {
		int h = i * 73856093 ^ salt * 19349663;
		h ^= h >>> 13;
		h *= 0x5bd1e995;
		h ^= h >>> 15;
		return (h & 0xFFFFFF) / (float) 0xFFFFFF;
	}

	/** Kachel wiederholt über das Rechteck legen, verschoben um (ox, oy) echte Pixel; scale = Kachelgröße. */
	private static void tiled(DrawContext c, Tex tile, int x, int y, int w, int h, float s, double ox, double oy, float scale, int color) {
		if (tile == null) return;
		float size = TILE * scale;
		float rw = w * s, rh = h * s;
		float sx = (float) (((ox % size) + size) % size) - size, sy = (float) (((oy % size) + size) % size) - size;
		var m = c.getMatrices();
		m.pushMatrix();
		m.translate(x, y);
		m.scale(1f / s, 1f / s);
		for (float ty = sy; ty < rh; ty += size)
			for (float tx = sx; tx < rw; tx += size) {
				m.pushMatrix();
				m.translate(tx, ty);
				m.scale(scale, scale);
				blit(c, tile, 0, 0, TILE, TILE, color);
				m.popMatrix();
			}
		m.popMatrix();
	}

	/** Ein Sprite an Position (px, py) in GUI-Koordinaten mit Größe size (echte Pixel), Drehung rot. */
	private static void put(DrawContext c, Tex sp, float px, float py, float size, float rot, float s, int color) {
		if (sp == null) return;
		var m = c.getMatrices();
		m.pushMatrix();
		m.translate(px, py);
		m.scale(1f / s, 1f / s);
		if (rot != 0) m.rotate(rot);
		m.scale(size / sp.w(), size / sp.w());
		blit(c, sp, -sp.w() / 2, -sp.h() / 2, sp.w(), sp.h(), color);
		m.popMatrix();
	}

	private static void effects(DrawContext c, SceneList.Scene sc, int x, int y, int w, int h, double t, float s) {
		int col = sc.fxColor();
		float u = h * s / 1080f; // Maßstab in echten Pixeln
		switch (sc.fx()) {
			case SceneList.RAIN, SceneList.STORM -> {
				boolean storm = sc.fx() == SceneList.STORM;
				Tex far = sprite("rain_far", () -> rainTile(11, 260, 18, 40, 1.1f, 0.55f));
				Tex near = sprite("rain_near", () -> rainTile(29, 70, 50, 110, 2.0f, 0.8f));
				float wind = storm ? 0.25f : 0.12f;
				double v1 = t * 900 * u, v2 = t * 1500 * u;
				tiled(c, far, x, y, w, h, s, -v1 * wind, v1, u * 1.2f, argb(col, 0.45f));
				tiled(c, near, x, y, w, h, s, -v2 * wind, v2, u * 1.6f, argb(col, storm ? 0.6f : 0.5f));
				ripples(c, x, y, w, h, t, s, col);
				if (storm) lightning(c, x, y, w, h, t);
			}
			case SceneList.SNOW, SceneList.BLIZZARD -> {
				boolean bl = sc.fx() == SceneList.BLIZZARD;
				Tex far = sprite("snow_far", () -> snowTile(5, 220, 1.6f, 3.2f));
				Tex near = sprite("snow_near", () -> snowTile(17, 45, 3.5f, 7f));
				double sway = Math.sin(t * 0.7) * 40 * u;
				double v1 = t * (bl ? 260 : 55) * u, v2 = t * (bl ? 520 : 110) * u;
				double side = bl ? -t * 700 * u : 0;
				tiled(c, far, x, y, w, h, s, sway + side * 0.6, v1, u * 1.3f, argb(col, 0.8f));
				tiled(c, near, x, y, w, h, s, sway * 1.6 + side, v2, u * 1.5f, argb(col, 0.95f));
			}
			case SceneList.STARS -> {
				Tex g = sprite("glow", Backgrounds::glowSprite);
				for (int i = 0; i < 26; i++) {
					float px = x + hash(i, 1) * w, py = y + hash(i, 2) * h * 0.6f;
					float tw = (float) (0.5 + 0.5 * Math.sin(t * (1.5 + hash(i, 3) * 2.5) + i * 1.7));
					put(c, g, px, py, (10 + tw * 12) * u, 0, s, argb(col, 0.25f + tw * 0.6f));
				}
				// Sternschnuppe alle paar Sekunden
				double cyc = t / 6.0;
				int n = (int) Math.floor(cyc);
				float f = (float) (cyc - n);
				if (f < 0.18f) {
					float k = f / 0.18f, sx = x + (0.15f + hash(n, 4) * 0.7f) * w, sy = y + (0.05f + hash(n, 5) * 0.25f) * h;
					for (int j = 0; j < 14; j++) {
						float kk = Math.max(0, k - j * 0.012f);
						put(c, g, sx + kk * w * 0.25f, sy + kk * h * 0.12f, (16 - j) * u, 0, s, argb(0xFFFFFF, (1 - k) * (1 - j / 14f) * 0.9f));
					}
				}
			}
			case SceneList.FIREFLIES -> {
				Tex g = sprite("glow", Backgrounds::glowSprite);
				for (int i = 0; i < 45; i++) {
					double ph = hash(i, 7) * 100;
					float px = x + (float) ((hash(i, 1) + 0.06 * Math.sin(t * 0.3 + ph) + 0.03 * Math.sin(t * 0.9 + ph * 2)) * w);
					float py = y + (float) ((0.45 + hash(i, 2) * 0.55 + 0.05 * Math.cos(t * 0.4 + ph)) * h);
					float blink = (float) Math.max(0, Math.sin(t * (0.8 + hash(i, 3)) + ph));
					put(c, g, px, py, (26 + hash(i, 4) * 26) * u, 0, s, argb(col, blink * 0.9f));
				}
			}
			case SceneList.BUBBLES -> {
				Tex b = sprite("bubble", Backgrounds::bubbleSprite);
				for (int i = 0; i < 40; i++) {
					float sp = 0.04f + hash(i, 3) * 0.08f;
					float k = (float) ((hash(i, 2) + t * sp) % 1.0);
					float px = x + (hash(i, 1) * w) + (float) Math.sin(t * 1.5 + i) * 8;
					float py = y + h * (1.05f - k * 1.15f);
					put(c, b, px, py, (8 + hash(i, 4) * 26) * u, 0, s, argb(col, 0.85f));
				}
			}
			case SceneList.PETALS, SceneList.LEAVES -> {
				Tex p = sprite("petal", Backgrounds::petalSprite);
				boolean leaf = sc.fx() == SceneList.LEAVES;
				int[] cols = leaf ? new int[]{0xE0702A, 0xC8402A, 0xF0A83A, 0xFFC83A} : new int[]{col, 0xFFD8E8, 0xFF9AC8};
				for (int i = 0; i < 55; i++) {
					float sp = 0.05f + hash(i, 3) * 0.06f;
					float k = (float) ((hash(i, 2) + t * sp) % 1.0);
					float px = x + (float) (((hash(i, 1) - k * 0.35f) % 1 + 1) % 1) * w + (float) Math.sin(t * 1.2 + i) * 20;
					float py = y + h * (k * 1.15f - 0.08f);
					float rot = (float) (t * (0.6 + hash(i, 5) * 1.5) + i);
					put(c, p, px, py, (leaf ? 22 : 14) * u + hash(i, 4) * 12 * u, rot, s, argb(cols[i % cols.length], 0.95f));
				}
			}
			case SceneList.EMBERS -> {
				Tex g = sprite("glow", Backgrounds::glowSprite);
				for (int i = 0; i < 70; i++) {
					float sp = 0.06f + hash(i, 3) * 0.12f;
					float k = (float) ((hash(i, 2) + t * sp) % 1.0);
					float px = x + hash(i, 1) * w + (float) Math.sin(t * 2 + i) * 14 * k;
					float py = y + h * (1.05f - k * 1.1f);
					float fl = (float) (0.6 + 0.4 * Math.sin(t * 9 + i * 3));
					put(c, g, px, py, (6 + hash(i, 4) * 14) * u, 0, s, argb(i % 3 == 0 ? 0xFFE07A : col, (1 - k) * fl));
				}
			}
			case SceneList.FOG -> {
				Tex g = sprite("glow", Backgrounds::glowSprite);
				for (int i = 0; i < 9; i++) {
					float px = x + (float) (((hash(i, 1) + t * (0.008 + hash(i, 3) * 0.01)) % 1.2) - 0.1) * w;
					float py = y + h * (0.45f + hash(i, 2) * 0.5f);
					put(c, g, px, py, (700 + hash(i, 4) * 600) * u, 0, s, argb(col, 0.10f));
				}
			}
			case SceneList.SPARKLE -> {
				Tex g = sprite("glow", Backgrounds::glowSprite);
				for (int i = 0; i < 60; i++) {
					float px = x + (0.5f + (hash(i, 1) - 0.5f) * (0.2f + hash(i, 2) * 0.6f)) * w;
					float py = y + h * (0.6f + hash(i, 2) * 0.4f);
					float tw = (float) Math.max(0, Math.sin(t * (2 + hash(i, 3) * 3) + i * 2.3));
					put(c, g, px, py, (8 + tw * 14) * u, 0, s, argb(col, tw * 0.8f));
				}
			}
			default -> {
			}
		}
	}

	/** Kleine Regentropfen-Ringe am Boden. */
	private static void ripples(DrawContext c, int x, int y, int w, int h, double t, float s, int col) {
		Tex b = sprite("bubble", Backgrounds::bubbleSprite);
		for (int i = 0; i < 18; i++) {
			double cyc = t * (0.8 + hash(i, 6) * 0.6) + hash(i, 7);
			int n = (int) Math.floor(cyc);
			float k = (float) (cyc - n);
			float px = x + hash(i * 31 + n, 1) * w, py = y + h * (0.78f + hash(i * 31 + n, 2) * 0.22f);
			var m = c.getMatrices();
			m.pushMatrix();
			m.translate(px, py);
			m.scale(1, 0.3f);
			put(c, b, 0, 0, (6 + k * 40) * (h * s / 1080f), 0, s, argb(col, (1 - k) * 0.55f));
			m.popMatrix();
		}
	}

	/** Blitze: kurze helle Aufhellung des ganzen Bildes in unregelmäßigen Abständen. */
	private static void lightning(DrawContext c, int x, int y, int w, int h, double t) {
		double cyc = t / 7.0;
		int n = (int) Math.floor(cyc);
		double f = (cyc - n) * 7.0 - hash(n, 9) * 4.0; // Sekunden seit dem Blitz
		if (f < 0 || f > 0.6) return;
		float a = (float) (f < 0.08 ? 0.55 : f < 0.16 ? 0.1 : f < 0.24 ? 0.4 : 0.4 * (1 - (f - 0.24) / 0.36));
		c.fill(x, y, x + w, y + h, argb(0xDDE6FF, Math.max(0, a)));
	}
}
