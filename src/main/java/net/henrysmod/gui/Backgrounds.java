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
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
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

	private static NativeImage toNative(BufferedImage img) {
		int w = img.getWidth(), h = img.getHeight();
		int[] px = img.getRGB(0, 0, w, h, null, 0, w);
		NativeImage ni = new NativeImage(w, h, false);
		for (int y = 0; y < h; y++)
			for (int x = 0; x < w; x++) ni.setColorArgb(x, y, px[y * w + x]);
		return ni;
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
			MinecraftClient.getInstance().getTextureManager().registerTexture(id, new SmoothTexture("henrysmod_bg", ni));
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
		if (small) {
			blit(c, tex, x, y, w, h, 0xFFFFFFFF);
			return;
		}
		c.enableScissor(x, y, x + w, y + h);
		// langsame Kamerafahrt: leichtes Zoomen und Schwenken, damit das Bild lebt
		float zoom = 1.06f + 0.03f * (float) Math.sin(t * 0.07);
		float panX = (float) Math.sin(t * 0.05) * 0.012f * w, panY = (float) Math.cos(t * 0.043) * 0.008f * h;
		var m = c.getMatrices();
		m.pushMatrix();
		m.translate(x + w / 2f + panX, y + h / 2f + panY);
		m.scale(zoom, zoom);
		m.translate(-(x + w / 2f), -(y + h / 2f));
		blit(c, tex, x, y, w, h, 0xFFFFFFFF);
		m.popMatrix();
		if (ALL[i].fx() != SceneList.NONE) mist(c, ALL[i], x, y, w, h, t, s);
		effects(c, ALL[i], x, y, w, h, t, s);
		c.disableScissor();
	}

	/** Nahtloser Nebel-/Wolkenstreifen (wiederholt sich waagerecht, oben und unten weich ausgeblendet). */
	private static BufferedImage mistStrip(long seed) {
		int sw = 1024, sh = 256, per = 8;
		BufferedImage img = canvas(sw, sh);
		Random r = new Random(seed);
		float[][] grid = new float[4][];
		for (int o = 0; o < 4; o++) {
			int gx = per << o, gy = 4 << o;
			grid[o] = new float[gx * (gy + 1)];
			for (int k = 0; k < grid[o].length; k++) grid[o][k] = r.nextFloat();
		}
		for (int y = 0; y < sh; y++)
			for (int x = 0; x < sw; x++) {
				float v = 0, amp = 0.5f, norm = 0;
				for (int o = 0; o < 4; o++) {
					int gx = per << o, gy = 4 << o;
					float fx = x / (float) sw * gx, fy = y / (float) sh * gy;
					int x0 = (int) fx, y0 = (int) fy;
					float tx = fx - x0, ty = fy - y0;
					tx = tx * tx * (3 - 2 * tx);
					ty = ty * ty * (3 - 2 * ty);
					int x1 = (x0 + 1) % gx, y1 = Math.min(gy, y0 + 1);
					float[] gr = grid[o];
					float a = gr[y0 * gx + x0 % gx] + (gr[y0 * gx + x1] - gr[y0 * gx + x0 % gx]) * tx;
					float b = gr[y1 * gx + x0 % gx] + (gr[y1 * gx + x1] - gr[y1 * gx + x0 % gx]) * tx;
					v += (a + (b - a) * ty) * amp;
					norm += amp;
					amp *= 0.5f;
				}
				v /= norm;
				float dens = Math.max(0, Math.min(1, (v - 0.42f) / 0.35f));
				dens = dens * dens * (3 - 2 * dens);
				float edge = (float) Math.sin(Math.PI * y / (sh - 1));
				int al = Math.round(dens * edge * edge * 255);
				img.setRGB(x, y, (al << 24) | 0xFFFFFF);
			}
		return img;
	}

	/** Zwei Lagen Nebel/Wolken, die langsam durchs Bild ziehen. */
	private static void mist(DrawContext c, SceneList.Scene sc, int x, int y, int w, int h, double t, float s) {
		Tex strip = sprite("mist", () -> mistStrip(77));
		if (strip == null) return;
		boolean water = sc.fx() == SceneList.BUBBLES;
		int col = water ? 0xA8E0FF : sc.fx() == SceneList.EMBERS ? 0x8A3A2A : 0xFFFFFF;
		float a1 = water ? 0.10f : sc.fx() == SceneList.FOG ? 0.22f : 0.11f;
		band(c, strip, x, y + h * 0.08f, w, h * 0.32f, t * w * 0.006, argb(col, a1 * 0.8f));
		band(c, strip, x, y + h * 0.5f, w, h * 0.4f, -t * w * 0.011 + w * 0.37, argb(col, a1));
	}

	private static void band(DrawContext c, Tex strip, int x, float by, int w, float bh, double ox, int color) {
		float tileW = bh * 4f; // Seitenverhältnis des Streifens beibehalten
		float sx = (float) (((ox % tileW) + tileW) % tileW) - tileW;
		var m = c.getMatrices();
		for (float tx = sx; tx < w; tx += tileW) {
			m.pushMatrix();
			m.translate(x + tx, by);
			m.scale(tileW / strip.w(), bh / strip.h());
			blit(c, strip, 0, 0, strip.w(), strip.h(), color);
			m.popMatrix();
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

	/** Grauer Rabe von der Seite (Blick nach rechts); up = Flügel oben. */
	private static BufferedImage ravenSprite(boolean up) {
		int n = 96;
		BufferedImage img = canvas(n, n);
		Graphics2D g = gfx(img);
		java.awt.geom.Path2D.Float body = new java.awt.geom.Path2D.Float();
		// Körper mit Kopf, Schnabel und Fächerschwanz
		body.moveTo(16, 50);
		body.lineTo(4, 44);
		body.lineTo(6, 56);
		body.lineTo(18, 54);
		body.curveTo(34, 60, 56, 58, 66, 52);
		body.curveTo(72, 52, 76, 50, 78, 47);
		body.lineTo(90, 48);
		body.lineTo(79, 43);
		body.curveTo(76, 39, 68, 39, 64, 43);
		body.curveTo(52, 42, 30, 42, 16, 50);
		body.closePath();
		java.awt.geom.Path2D.Float wing = new java.awt.geom.Path2D.Float();
		if (up) {
			wing.moveTo(34, 47);
			wing.curveTo(36, 30, 30, 16, 18, 4);
			wing.curveTo(30, 10, 40, 14, 46, 20);
			wing.curveTo(50, 12, 54, 10, 58, 8);
			wing.curveTo(58, 24, 56, 38, 54, 46);
		} else {
			wing.moveTo(34, 50);
			wing.curveTo(34, 64, 28, 78, 18, 92);
			wing.curveTo(30, 86, 38, 80, 44, 74);
			wing.curveTo(48, 82, 52, 86, 56, 90);
			wing.curveTo(58, 74, 56, 60, 54, 52);
		}
		wing.closePath();
		g.setPaint(new GradientPaint(0, 40, new Color(0.62f, 0.64f, 0.68f, 1f), 0, 60, new Color(0.38f, 0.40f, 0.44f, 1f)));
		g.fill(body);
		g.setPaint(new GradientPaint(0, up ? 4 : 92, new Color(0.30f, 0.32f, 0.36f, 1f), 0, 48, new Color(0.55f, 0.57f, 0.61f, 1f)));
		g.fill(wing);
		g.setColor(new Color(0.15f, 0.15f, 0.17f, 0.9f));
		g.setStroke(new BasicStroke(1.4f));
		for (int i = 0; i < 3; i++) {
			float k = 0.35f + i * 0.2f;
			g.draw(new Line2D.Float(44, up ? 46 - 0 : 50, up ? 18 + k * 40 : 18 + k * 40, up ? 4 + k * 20 : 92 - k * 20));
		}
		g.setColor(new Color(1f, 1f, 1f, 0.9f));
		g.fill(new Ellipse2D.Float(73, 43, 2.6f, 2.6f));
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
			case SceneList.RAVENS -> {
				Tex up = sprite("raven_up", () -> ravenSprite(true));
				Tex down = sprite("raven_down", () -> ravenSprite(false));
				for (int i = 0; i < 9; i++) {
					boolean left = hash(i, 9) < 0.4f;
					float sp = 0.025f + hash(i, 3) * 0.035f;
					float k = (float) ((hash(i, 2) + t * sp) % 1.0);
					float far = 0.45f + hash(i, 4) * 0.8f;
					float px = x + (left ? 1.1f - k * 1.2f : k * 1.2f - 0.1f) * w;
					float py = y + h * (0.08f + hash(i, 1) * 0.42f) + (float) Math.sin(t * 0.9 + i * 2.1) * 18 * u * far;
					// Flügelschlag: ab und zu gleiten
					double fl = t * (2.4 + hash(i, 5) * 1.2) + i;
					boolean glide = Math.sin(t * 0.35 + i * 1.3) > 0.55;
					Tex fr = glide ? up : (((int) Math.floor(fl * 2)) % 2 == 0 ? up : down);
					var m = c.getMatrices();
					m.pushMatrix();
					m.translate(px, py);
					if (left) m.scale(-1f, 1f);
					put(c, fr, 0, 0, 78 * u * far, (float) Math.sin(t * 0.7 + i) * 0.08f, s, argb(col, 0.55f + 0.4f * far));
					m.popMatrix();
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

	// ================= Eigene Hintergründe (Bild oder animiertes GIF) =================

	public static final String CUSTOM = "custom:";
	private static final long BUDGET = 200_000_000L;

	private record Frames(List<NativeImage> imgs, int[] delays) {}

	private record Anim(Tex[] frames, int[] delays, int total) {}

	private static final Map<String, Frames> READY_ANIM = new ConcurrentHashMap<>();
	private static final Map<String, Boolean> FAILED = new ConcurrentHashMap<>();
	private static final Map<String, Anim> ANIM = new HashMap<>();
	private static String bigAnimKey;
	private static List<String> customCache;
	private static long customTime;

	public static Path customDir() {
		return net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("henrysmod").resolve("backgrounds");
	}

	public static boolean supported(Path f) {
		String n = f.getFileName().toString().toLowerCase(Locale.ROOT);
		return n.endsWith(".png") || n.endsWith(".jpg") || n.endsWith(".jpeg") || n.endsWith(".gif") || n.endsWith(".bmp")
			|| n.endsWith(".hvid") || n.endsWith(".mp4") || n.endsWith(".m4v") || n.endsWith(".mov");
	}

	private static boolean isVideoSrc(String n) {
		n = n.toLowerCase(Locale.ROOT);
		return n.endsWith(".mp4") || n.endsWith(".m4v") || n.endsWith(".mov");
	}

	/** Videos, die gerade umgewandelt werden (Name → Fortschritt 0..1). */
	public static final Map<String, Double> CONVERTING = new ConcurrentHashMap<>();

	/** Alle eigenen Hintergründe ("custom:datei.gif"). */
	public static List<String> customs() {
		long now = System.currentTimeMillis();
		if (customCache == null || now - customTime > 2000) {
			List<String> out = new ArrayList<>();
			try (var st = Files.list(customDir())) {
				st.filter(f -> Files.isRegularFile(f) && supported(f) && !isVideoSrc(f.getFileName().toString())).sorted().forEach(f -> out.add(CUSTOM + f.getFileName()));
			} catch (Exception ignored) {
			}
			for (String k : CONVERTING.keySet()) if (!out.contains(k)) out.add(k);
			customCache = out;
			customTime = now;
		}
		return customCache;
	}

	/** Datei in den Hintergrund-Ordner kopieren; gibt den Namen zurück (oder null, wenn das Format nicht geht). */
	public static String importFile(Path src) throws IOException {
		if (!supported(src)) return null;
		Files.createDirectories(customDir());
		String name = src.getFileName().toString().replaceAll("[^A-Za-z0-9._-]", "_");
		if (isVideoSrc(name)) {
			// MP4 → .hvid im Hintergrund umwandeln (dauert ein paar Sekunden)
			String vid = name.substring(0, name.lastIndexOf('.')) + ".hvid";
			Path out = customDir().resolve(vid);
			CONVERTING.put(CUSTOM + vid, 0.0);
			Thread t = new Thread(() -> {
				try {
					VideoConvert.convert(src, out, part -> CONVERTING.put(CUSTOM + vid, part));
				} catch (Throwable e) {
					FAILED.put(CUSTOM + vid + "#convert", true);
				} finally {
					CONVERTING.remove(CUSTOM + vid);
					customCache = null;
				}
			}, "HenriizzMod-VideoConvert");
			t.setDaemon(true);
			t.start();
			VideoBg.forget(out);
			customCache = null;
			return CUSTOM + vid;
		}
		Files.copy(src, customDir().resolve(name), StandardCopyOption.REPLACE_EXISTING);
		forget(CUSTOM + name);
		customCache = null;
		return CUSTOM + name;
	}

	public static void delete(String name) {
		if (!name.startsWith(CUSTOM)) return;
		forget(name);
		VideoBg.forget(customDir().resolve(name.substring(CUSTOM.length())));
		try {
			Files.deleteIfExists(customDir().resolve(name.substring(CUSTOM.length())));
		} catch (IOException ignored) {
		}
		customCache = null;
	}

	private static void forget(String name) {
		for (String k : new ArrayList<>(ANIM.keySet()))
			if (k.startsWith(name + "#")) {
				Anim a = ANIM.remove(k);
				for (Tex t : a.frames()) MinecraftClient.getInstance().getTextureManager().destroyTexture(t.id());
				if (k.equals(bigAnimKey)) bigAnimKey = null;
			}
		FAILED.keySet().removeIf(k -> k.startsWith(name + "#"));
	}

	// ---------- Bewegte Hintergründe aus der Mod ----------
	/** Mitgelieferte, nahtlos laufende Videos: "live:datei" → Name. */
	public static final String LIVE = "live:";
	private static final String[][] LIVES = {
		{"fenster", "Regen am Fenster"}, {"strasse", "Regen auf der Straße"}, {"wald", "Regen im Nebelwald"}, {"meer", "Meer im Sonnenuntergang"},
		{"wolken", "Flug über den Wolken"}, {"polar", "Polarlicht am See"}, {"schnee", "Schnee an der Hütte"}};
	/** Bei neuen Videos erhöhen, damit alte Kopien ersetzt werden. */
	private static final String LIVE_VERSION = "1";

	public static List<String> lives() {
		List<String> out = new ArrayList<>();
		for (String[] l : LIVES) out.add(LIVE + l[0]);
		return out;
	}

	/** Datei des Videos; beim ersten Mal wird sie im Hintergrund aus der Mod kopiert (solange null). */
	private static Path liveFile(String name) {
		String id = name.substring(LIVE.length());
		Path dir = customDir().resolveSibling("live"), f = dir.resolve(id + "-" + LIVE_VERSION + ".hvid");
		String key = name + "#ready";
		if (TRUE.containsKey(key)) return f;
		if (FAILED.containsKey(key) || PENDING.putIfAbsent(key, true) != null) return null;
		WORKER.submit(() -> {
			try {
				if (!Files.exists(f)) {
					Files.createDirectories(dir);
					Path tmp = dir.resolve(id + ".tmp");
					try (var in = Backgrounds.class.getResourceAsStream("/assets/henrysmod/live/" + id + ".hvid")) {
						if (in == null) throw new IOException("fehlt: " + id);
						Files.copy(in, tmp, StandardCopyOption.REPLACE_EXISTING);
					}
					Files.move(tmp, f, StandardCopyOption.REPLACE_EXISTING);
				}
				TRUE.put(key, true);
			} catch (Throwable e) {
				FAILED.put(key, true);
			} finally {
				PENDING.remove(key);
			}
		});
		return null;
	}

	private static final Map<String, Boolean> TRUE = new ConcurrentHashMap<>();

	/** Anzeigename eines Hintergrunds. */
	public static String label(String name) {
		if (name != null && name.startsWith(LIVE)) {
			for (String[] l : LIVES) if (name.equals(LIVE + l[0])) return l[1];
		}
		if (name != null && name.startsWith(CUSTOM)) {
			String f = name.substring(CUSTOM.length());
			int dot = f.lastIndexOf('.');
			return "Eigenes: " + (dot > 0 ? f.substring(0, dot) : f);
		}
		return ALL[index(name)].name();
	}

	/** Hintergrund nach Namen zeichnen (Szene oder eigene Datei). */
	public static void drawBg(DrawContext c, String name, int x, int y, int w, int h, double t) {
		if (name != null && name.startsWith(LIVE)) {
			Path f = liveFile(name);
			if (f == null || !VideoBg.draw(c, f, x, y, w, h, t, w < 220, false)) c.fillGradient(x, y, x + w, y + h, 0xFF1A2233, 0xFF07080C);
		} else if (name != null && name.startsWith(CUSTOM)) drawCustom(c, name, x, y, w, h, t);
		else draw(c, index(name), x, y, w, h, t);
	}

	private static void drawCustom(DrawContext c, String name, int x, int y, int w, int h, double t) {
		float s = guiScale();
		int rw = Math.max(16, Math.round(w * s)), rh = Math.max(16, Math.round(h * s));
		boolean small = w < 220;
		boolean fit = net.henrysmod.Config.get().bgFit;
		String key = name + (small ? "#thumb@" : fit ? "#fit@" : "#big@") + rw + "x" + rh;
		Path file = customDir().resolve(name.substring(CUSTOM.length()));
		if (name.toLowerCase(Locale.ROOT).endsWith(".hvid")) {
			boolean ok = !CONVERTING.containsKey(name) && Files.exists(file) && VideoBg.draw(c, file, x, y, w, h, t, small, fit && !small);
			if (!ok) {
				c.fillGradient(x, y, x + w, y + h, 0xFF1A1C28, 0xFF07080C);
				var tr = MinecraftClient.getInstance().textRenderer;
				Double part = CONVERTING.get(name);
				String msg = part != null ? "Video wird umgewandelt ... " + Math.round(part * 100) + "%"
					: FAILED.containsKey(name + "#convert") ? "Video konnte nicht gelesen werden" : "Video lädt ...";
				if (small) msg = part != null ? Math.round(part * 100) + "%" : "...";
				c.drawCenteredTextWithShadow(tr, msg, x + w / 2, y + h / 2 - 4, 0xFFAAAABB);
			}
			return;
		}
		Anim a = anim(key, () -> load(file, rw, rh, small, fit && !small));
		if (!small) {
			if (a != null && !key.equals(bigAnimKey)) {
				if (bigAnimKey != null && !bigAnimKey.startsWith(name + "#")) dropAnim(bigAnimKey);
				bigAnimKey = key;
			} else if (a == null && bigAnimKey != null) a = ANIM.get(bigAnimKey);
		}
		if (a == null) {
			c.fillGradient(x, y, x + w, y + h, 0xFF1A1C28, 0xFF07080C);
			if (!small) {
				var tr = MinecraftClient.getInstance().textRenderer;
				String msg = FAILED.containsKey(key) ? "Datei konnte nicht gelesen werden" : "Lädt " + label(name) + " ...";
				c.drawCenteredTextWithShadow(tr, msg, x + w / 2, y + h / 2, 0xFFAAAABB);
			}
			return;
		}
		int f = 0;
		if (a.frames().length > 1 && a.total() > 0) {
			long ms = (long) (t * 1000) % a.total();
			while (f < a.frames().length - 1 && ms >= a.delays()[f]) ms -= a.delays()[f++];
		}
		blit(c, a.frames()[f], x, y, w, h, 0xFFFFFFFF);
	}

	private static void dropAnim(String key) {
		Anim a = ANIM.remove(key);
		if (a != null) for (Tex t : a.frames()) MinecraftClient.getInstance().getTextureManager().destroyTexture(t.id());
	}

	private interface FrameMaker {
		Frames make() throws Exception;
	}

	private static Anim anim(String key, FrameMaker maker) {
		Anim a = ANIM.get(key);
		if (a != null) return a;
		Frames fr = READY_ANIM.remove(key);
		if (fr != null) {
			Tex[] tex = new Tex[fr.imgs().size()];
			int total = 0;
			for (int i = 0; i < tex.length; i++) {
				NativeImage ni = fr.imgs().get(i);
				Identifier id = Identifier.of("henrysmod", "styles_bg/c" + (counter++));
				int w = ni.getWidth(), h = ni.getHeight();
				MinecraftClient.getInstance().getTextureManager().registerTexture(id, new SmoothTexture("henrysmod_custom_bg", ni));
				tex[i] = new Tex(id, w, h);
				total += fr.delays()[i];
			}
			a = new Anim(tex, fr.delays(), total);
			ANIM.put(key, a);
			PENDING.remove(key);
			return a;
		}
		if (FAILED.containsKey(key)) return null;
		if (PENDING.putIfAbsent(key, Boolean.TRUE) == null) {
			WORKER.submit(() -> {
				try {
					READY_ANIM.put(key, maker.make());
				} catch (Throwable e) {
					FAILED.put(key, Boolean.TRUE);
					PENDING.remove(key);
				}
			});
		}
		return null;
	}

	/** Bild/GIF laden, auf Bildschirmgröße zuschneiden (wie "cover") und in Texturen umwandeln. */
	private static Frames load(Path file, int rw, int rh, boolean thumb, boolean fit) throws Exception {
		List<BufferedImage> frames = new ArrayList<>();
		List<Integer> delays = new ArrayList<>();
		if (file.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".gif")) readGif(file, frames, delays, thumb);
		if (frames.isEmpty()) {
			BufferedImage b = ImageIO.read(file.toFile());
			if (b == null) throw new IOException("unbekanntes Format");
			frames.add(b);
			delays.add(100);
		}
		int n = frames.size();
		double sc = 1;
		if (n > 1) sc = Math.max(0.5, Math.min(1, Math.sqrt(BUDGET / (n * (double) rw * rh * 4))));
		int tw = Math.max(16, (int) Math.round(rw * sc)), th = Math.max(16, (int) Math.round(rh * sc));
		int maxFrames = (int) Math.max(1, BUDGET / ((double) tw * th * 4));
		int step = Math.max(1, (n + maxFrames - 1) / maxFrames);
		List<NativeImage> out = new ArrayList<>();
		List<Integer> d = new ArrayList<>();
		for (int i = 0; i < n; i += step) {
			int sum = 0;
			for (int k = i; k < Math.min(n, i + step); k++) sum += delays.get(k);
			out.add(toNative(fit ? fit(frames.get(i), tw, th) : cover(frames.get(i), tw, th)));
			d.add(sum);
			frames.set(i, null);
		}
		int[] da = new int[d.size()];
		for (int i = 0; i < da.length; i++) da[i] = d.get(i);
		return new Frames(out, da);
	}

	/** Ganzes Bild zeigen: dahinter dieselbe Szene stark unscharf und dunkler, damit keine schwarzen Balken entstehen. */
	private static BufferedImage fit(BufferedImage src, int tw, int th) {
		BufferedImage out = new BufferedImage(tw, th, BufferedImage.TYPE_INT_ARGB);
		Graphics2D g = out.createGraphics();
		g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
		// unscharfer Hintergrund: winzig verkleinern und wieder groß ziehen
		BufferedImage tiny = cover(src, Math.max(4, tw / 24), Math.max(4, th / 24));
		g.drawImage(tiny, 0, 0, tw, th, null);
		g.setColor(new java.awt.Color(0, 0, 0, 110));
		g.fillRect(0, 0, tw, th);
		g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
		g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
		double s = Math.min(tw / (double) src.getWidth(), th / (double) src.getHeight());
		int dw = (int) Math.round(src.getWidth() * s), dh = (int) Math.round(src.getHeight() * s);
		g.drawImage(src, (tw - dw) / 2, (th - dh) / 2, dw, dh, null);
		g.dispose();
		return out;
	}

	private static BufferedImage cover(BufferedImage src, int tw, int th) {
		BufferedImage out = new BufferedImage(tw, th, BufferedImage.TYPE_INT_ARGB);
		Graphics2D g = out.createGraphics();
		g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
		g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
		double s = Math.max(tw / (double) src.getWidth(), th / (double) src.getHeight());
		int dw = (int) Math.ceil(src.getWidth() * s), dh = (int) Math.ceil(src.getHeight() * s);
		g.drawImage(src, (tw - dw) / 2, (th - dh) / 2, dw, dh, null);
		g.dispose();
		return out;
	}

	/** GIF Bild für Bild lesen, Teilbilder richtig übereinanderlegen. */
	private static void readGif(Path file, List<BufferedImage> frames, List<Integer> delays, boolean firstOnly) throws IOException {
		var readers = ImageIO.getImageReadersByFormatName("gif");
		if (!readers.hasNext()) return;
		javax.imageio.ImageReader r = readers.next();
		try (var in = ImageIO.createImageInputStream(file.toFile())) {
			r.setInput(in, false);
			int sw = -1, sh = -1;
			try {
				var sm = r.getStreamMetadata();
				if (sm != null) {
					var root = (javax.imageio.metadata.IIOMetadataNode) sm.getAsTree("javax_imageio_gif_stream_1.0");
					var lsd = root.getElementsByTagName("LogicalScreenDescriptor");
					if (lsd.getLength() > 0) {
						var e = (javax.imageio.metadata.IIOMetadataNode) lsd.item(0);
						sw = Integer.parseInt(e.getAttribute("logicalScreenWidth"));
						sh = Integer.parseInt(e.getAttribute("logicalScreenHeight"));
					}
				}
			} catch (Exception ignored) {
			}
			BufferedImage canvas = null;
			for (int i = 0; ; i++) {
				BufferedImage fr;
				try {
					fr = r.read(i);
				} catch (IndexOutOfBoundsException e) {
					break;
				}
				int left = 0, top = 0, delay = 10;
				String disposal = "none";
				try {
					var root = (javax.imageio.metadata.IIOMetadataNode) r.getImageMetadata(i).getAsTree("javax_imageio_gif_image_1.0");
					var id = root.getElementsByTagName("ImageDescriptor");
					if (id.getLength() > 0) {
						var e = (javax.imageio.metadata.IIOMetadataNode) id.item(0);
						left = Integer.parseInt(e.getAttribute("imageLeftPosition"));
						top = Integer.parseInt(e.getAttribute("imageTopPosition"));
					}
					var gce = root.getElementsByTagName("GraphicControlExtension");
					if (gce.getLength() > 0) {
						var e = (javax.imageio.metadata.IIOMetadataNode) gce.item(0);
						delay = Integer.parseInt(e.getAttribute("delayTime"));
						disposal = e.getAttribute("disposalMethod");
					}
				} catch (Exception ignored) {
				}
				if (canvas == null) {
					if (sw <= 0 || sh <= 0) {
						sw = fr.getWidth() + left;
						sh = fr.getHeight() + top;
					}
					canvas = new BufferedImage(sw, sh, BufferedImage.TYPE_INT_ARGB);
				}
				BufferedImage before = "restoreToPrevious".equals(disposal) ? copy(canvas) : null;
				Graphics2D g = canvas.createGraphics();
				g.drawImage(fr, left, top, null);
				g.dispose();
				frames.add(copy(canvas));
				delays.add(Math.max(20, (delay <= 1 ? 10 : delay) * 10));
				if ("restoreToBackgroundColor".equals(disposal)) {
					Graphics2D g2 = canvas.createGraphics();
					g2.setComposite(java.awt.AlphaComposite.Clear);
					g2.fillRect(left, top, fr.getWidth(), fr.getHeight());
					g2.dispose();
				} else if (before != null) canvas = before;
				if (firstOnly || frames.size() >= 600) break;
			}
		} finally {
			r.dispose();
		}
	}

	private static BufferedImage copy(BufferedImage src) {
		BufferedImage out = new BufferedImage(src.getWidth(), src.getHeight(), BufferedImage.TYPE_INT_ARGB);
		Graphics2D g = out.createGraphics();
		g.drawImage(src, 0, 0, null);
		g.dispose();
		return out;
	}
}
