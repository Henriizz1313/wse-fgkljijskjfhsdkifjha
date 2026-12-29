package net.henrysmod.gui;

import net.henrysmod.Config;
import net.henrysmod.Themes;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.DefaultSkinHelper;
import net.minecraft.entity.player.PlayerSkinType;
import net.minecraft.entity.player.SkinTextures;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

/** Handy-Modus: Gehäuse, Hände mit deinem Skin, Statusleiste und der weiche Übergang von einer App zur nächsten. */
public final class Phone {
	/** Rahmen ums Display, Platz für die Statusleiste oben und den Strich unten. */
	static final int BEZEL = 9, TOP = 14, BOTTOM = 10;
	/** So viel Platz brauchen Rahmen und Hände links und rechts zusammen. */
	static final int SIDE = 112;

	/** Letztes Display in echten Bildschirm-Koordinaten {x, y, w, h}; von dort wächst das nächste. */
	static float[] last;
	static long lastMs;
	/** App, die gerade aufgeht: ihre Farbe und ihr Symbol liegen noch kurz über dem neuen Menü. */
	static int splash;
	static java.util.function.BiConsumer<DrawContext, float[]> splashIcon;

	private Phone() {
	}

	public static boolean on() {
		return Config.get().phone;
	}

	/** Wo das Display gerade liegt (echte Bildschirm-Koordinaten), null = kein Handy zu sehen. */
	public static float[] display() {
		return last != null && Util.getMeasuringTimeMs() - lastMs < 400 ? last : null;
	}

	/** Startpunkt für den Übergang, null = Handy war zu und kommt von unten. */
	static float[] from() {
		return last != null && Util.getMeasuringTimeMs() - lastMs < 400 ? last.clone() : null;
	}

	static SkinTextures skin() {
		MinecraftClient mc = MinecraftClient.getInstance();
		return mc.player != null ? mc.player.getSkin() : DefaultSkinHelper.getSkinTextures(mc.getSession().getUuidOrNull());
	}

	// ------------------------------------------------------------ Hände

	private static void skinPart(DrawContext c, Identifier id, float x, float y, int w, int h, int u, int v, int rw, int rh, int col) {
		c.getMatrices().pushMatrix();
		c.getMatrices().translate(x, y);
		c.drawTexture(RenderPipelines.GUI_TEXTURED, id, 0, 0, u, v, w, h, rw, rh, 64, 64, col);
		c.getMatrices().popMatrix();
	}

	/** Arm hinter dem Handy: Blockarm mit heller Vorderseite und dunkler Seite, kommt schräg von unten außen. */
	static void arms(DrawContext c, float[] r, float k, boolean hole) {
		SkinTextures st = skin();
		Identifier id = st.body().texturePath();
		int aw = st.model() == PlayerSkinType.SLIM ? 3 : 4;
		float breath = (float) Math.sin(Util.getMeasuringTimeMs() / 900.0) * 1.2f;
		for (int side = -1; side <= 1; side += 2) {
			boolean right = side > 0;
			// Kamera: durch das Display darf man die Arme nicht sehen
			if (hole) c.enableScissor(right ? Math.round(r[0] + r[2]) + 2 : -200, -200, right ? Math.round(r[0] + r[2]) + 400 : Math.round(r[0]) - 2, 4000);
			c.getMatrices().pushMatrix();
			c.getMatrices().translate((right ? r[0] + r[2] + BEZEL : r[0] - BEZEL) + side * 9, r[1] + r[3] * 0.56f + breath + (1 - k) * 160);
			c.getMatrices().rotate((float) Math.toRadians(-side * 17));
			int w = aw * 11, l = 190;
			int u = right ? 44 : 36, v = right ? 20 : 52, su = right ? 40 : 36 + aw, ou = right ? 44 : 52, ov = right ? 36 : 52;
			float x = -w / 2f;
			// Außenseite des Blocks, dunkler
			skinPart(c, id, right ? x + w : x - 17, 0, 17, l, su, v + 12, 4, -12, 0xFF9A9A9A);
			skinPart(c, id, x, 0, w, l, u, v + 12, aw, -12, 0xFFFFFFFF);
			skinPart(c, id, x - 1, 0, w + 2, l, ou, ov + 12, aw, -12, 0xFFFFFFFF);
			// Hand oben etwas dunkler, dort liegt das Handy darauf
			c.fillGradient(right ? Math.round(x) : Math.round(x - 17), 0, right ? Math.round(x + w + 17) : Math.round(x + w), 46, 0x66000000, 0x00000000);
			c.getMatrices().popMatrix();
			if (hole) c.disableScissor();
		}
	}

	/** Daumen, die vorn auf dem Rahmen liegen. */
	static void thumbs(DrawContext c, float[] r, float k) {
		SkinTextures st = skin();
		Identifier id = st.body().texturePath();
		float breath = (float) Math.sin(Util.getMeasuringTimeMs() / 900.0) * 1.2f;
		for (int side = -1; side <= 1; side += 2) {
			boolean right = side > 0;
			c.getMatrices().pushMatrix();
			c.getMatrices().translate((right ? r[0] + r[2] + BEZEL : r[0] - BEZEL) + side * 13, r[1] + r[3] * 0.60f + breath + (1 - k) * 160);
			c.getMatrices().rotate((float) Math.toRadians(-side * 24));
			int u = right ? 44 : 36, v = right ? 30 : 62;
			Ui.rrad(c, -8, -30, 17, 44, 3, 0x50000000);
			skinPart(c, id, -7, -32, 14, 44, u + 1, v + 2, 1, -2, 0xFFFFFFFF);
			skinPart(c, id, right ? 4 : -7, -32, 3, 44, u + 1, v + 2, 1, -2, 0xFFB4B4B4);
			c.fill(-7, -32, 7, -30, 0x38FFFFFF);
			// Daumennagel
			c.fill(-4, -29, 4, -22, 0x2EFFFFFF);
			c.getMatrices().popMatrix();
		}
	}

	// ------------------------------------------------------------ Gehäuse

	/** Alles hinter dem Inhalt; hole = in der Mitte bleibt das Spiel zu sehen (Kamera). */
	static void body(DrawContext c, float[] r, Themes.Theme th, boolean hole, float k) {
		int x = Math.round(r[0]), y = Math.round(r[1]), w = Math.round(r[2]), h = Math.round(r[3]), b = BEZEL;
		arms(c, r, k, hole);
		boolean wide = w > h;
		if (!hole) {
			Ui.shadow(c, x - b, y - b + 6, w + 2 * b, h + 2 * b, 26, 0xB0000000);
			// Seitentasten
			if (wide) {
				Ui.rrad(c, x + w - 92, y - b - 2, 34, 5, 2, 0xFF3A3A44);
				Ui.rrad(c, x + w - 52, y - b - 2, 24, 5, 2, 0xFF3A3A44);
			} else {
				Ui.rrad(c, x - b - 2, y + 74, 5, 26, 2, 0xFF3A3A44);
				Ui.rrad(c, x - b - 2, y + 106, 5, 26, 2, 0xFF3A3A44);
				Ui.rrad(c, x + w + b - 3, y + 88, 5, 40, 2, 0xFF3A3A44);
			}
			Ui.rgrad(c, x - b - 1, y - b - 1, w + 2 * b + 2, h + 2 * b + 2, 22, 0xFFB8B8C6, 0xFF4A4A56);
			Ui.rgrad(c, x - b, y - b, w + 2 * b, h + 2 * b, 21, 0xFF55555F, 0xFF2A2A32);
			Ui.rrad(c, x - b + 2, y - b + 2, w + 2 * b - 4, h + 2 * b - 4, 19, 0xFF050507);
			int a = th.accent(), a2 = th.accent2();
			Ui.rgrad(c, x, y, w, h, 13, Ui.lerp(Ui.lerp(th.bg(), 0xFF15151F, 0.5f), a, 0.16f), Ui.lerp(0xFF08080D, a2, 0.09f));
			c.enableScissor(x + 2, y + 2, x + w - 2, y + h - 2);
			double t = Util.getMeasuringTimeMs() / 5200.0;
			int g = Math.max(w, h);
			Ui.glowDot(c, x + (int) (w * (0.15 + 0.12 * Math.sin(t))), y + h / 8, g, Ui.alpha(a, 0x3C));
			Ui.glowDot(c, x + (int) (w * (0.9 + 0.1 * Math.cos(t * 0.8))), y + h * 9 / 10, g, Ui.alpha(a2, 0x30));
			c.disableScissor();
		}
	}

	/** Kamera: nur der Rahmen mit runden Ecken, liegt über dem Sucher. */
	static void frame(DrawContext c, float[] r) {
		int x = Math.round(r[0]), y = Math.round(r[1]), w = Math.round(r[2]), h = Math.round(r[3]);
		ring(c, x, y, w, h, BEZEL + 1, 13, 0xFFA8A8B6);
		ring(c, x, y, w, h, BEZEL, 13, 0xFF3A3A44);
		ring(c, x, y, w, h, BEZEL - 2, 13, 0xFF050507);
	}

	/** Ring der Breite o um das Rechteck, innen mit Radius ri abgerundet. */
	static void ring(DrawContext c, int x, int y, int w, int h, int o, int ri, int col) {
		c.fill(x + ri, y - o, x + w - ri, y, col);
		c.fill(x + ri, y + h, x + w - ri, y + h + o, col);
		c.fill(x - o, y + ri, x, y + h - ri, col);
		c.fill(x + w, y + ri, x + w + o, y + h - ri, col);
		Quads q = new Quads(c, Ui.CIRCLE);
		for (int k = 0; k < 4; k++) {
			int sx = (k & 1) == 0 ? -1 : 1, sy = k < 2 ? -1 : 1;
			float cx = sx < 0 ? x + ri : x + w - ri, cy = sy < 0 ? y + ri : y + h - ri;
			for (int i = 0; i < 12; i++) {
				double a = Math.PI / 24 * i, b = Math.PI / 24 * (i + 1);
				float ax = sx * (float) Math.cos(a), ay = sy * (float) Math.sin(a), bx = sx * (float) Math.cos(b), by = sy * (float) Math.sin(b), ro = ri + o;
				// Reihenfolge je Ecke so, dass jede Fläche zur selben Seite zeigt
				if (sx * sy > 0) q.free(cx + ax * ri, cy + ay * ri, .5f, .5f, col, cx + bx * ri, cy + by * ri, .5f, .5f, col, cx + bx * ro, cy + by * ro, .5f, .5f, col, cx + ax * ro, cy + ay * ro, .5f, .5f, col);
				else q.free(cx + ax * ro, cy + ay * ro, .5f, .5f, col, cx + bx * ro, cy + by * ro, .5f, .5f, col, cx + bx * ri, cy + by * ri, .5f, .5f, col, cx + ax * ri, cy + ay * ri, .5f, .5f, col);
			}
		}
		q.draw();
	}

	private static final DateTimeFormatter CLOCK = DateTimeFormatter.ofPattern("HH:mm");

	public static String clock() {
		return LocalTime.now().format(CLOCK);
	}

	/** Statusleiste, Kamera-Insel und der Strich unten. */
	static void status(DrawContext c, float[] r) {
		MinecraftClient mc = MinecraftClient.getInstance();
		int x = Math.round(r[0]), y = Math.round(r[1]), w = Math.round(r[2]), h = Math.round(r[3]);
		c.drawText(mc.textRenderer, clock(), x + 13, y + 4, 0xFFFFFFFF, false);
		int iw = w > h ? 44 : 52;
		Ui.rrad(c, x + (w - iw) / 2, y + 3, iw, 10, 5, 0xFF000000);
		Ui.dot(c, x + (w + iw) / 2 - 6, y + 8, 5, 0xFF1C2A48);
		int bx = x + w - 27, by = y + 4;
		// Akku, Empfang
		Ui.rrad(c, bx, by, 15, 8, 2, 0x90FFFFFF);
		Ui.rrad(c, bx + 1, by + 1, 13, 6, 1, 0xFF14141C);
		c.fill(bx + 2, by + 2, bx + 12, by + 6, 0xFF4CD964);
		c.fill(bx + 15, by + 3, bx + 16, by + 5, 0x90FFFFFF);
		var e = mc.getNetworkHandler() == null || mc.player == null ? null : mc.getNetworkHandler().getPlayerListEntry(mc.player.getUuid());
		int bars = e == null ? 0 : e.getLatency() < 60 ? 4 : e.getLatency() < 120 ? 3 : e.getLatency() < 250 ? 2 : 1;
		for (int i = 0; i < 4; i++) c.fill(bx - 17 + i * 3, by + 6 - i * 2, bx - 15 + i * 3, by + 8, i < bars ? 0xFFFFFFFF : 0x50FFFFFF);
		int lw = Math.min(110, w / 3);
		Ui.rrad(c, x + (w - lw) / 2, y + h - 6, lw, 3, 1, 0xC0FFFFFF);
	}

	/** Farbe und Symbol der App, die gerade aufgegangen ist, blenden aus. */
	static void splash(DrawContext c, float[] r, float p) {
		if (splash == 0) return;
		int a = Math.round(255 * Math.max(0, 1 - p * 1.25f));
		if (a > 4) {
			Ui.rgrad(c, Math.round(r[0]), Math.round(r[1]), Math.round(r[2]), Math.round(r[3]), 13, Ui.alpha(Ui.lerp(splash, 0xFFFFFFFF, 0.12f), a), Ui.alpha(Ui.lerp(splash, 0xFF000000, 0.45f), a));
			if (splashIcon != null && p < 0.55f) splashIcon.accept(c, new float[]{r[0] + r[2] / 2, r[1] + r[3] / 2, 3.2f * (1 + 0.3f * p)});
		}
		if (p >= 1) splash = 0;
	}
}
