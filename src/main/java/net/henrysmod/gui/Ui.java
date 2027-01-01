package net.henrysmod.gui;

import net.henrysmod.Config;
import net.henrysmod.SoundMixer;
import net.henrysmod.Themes;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.Util;

public final class Ui {
	private static net.minecraft.util.Identifier gui(String n) {
		return net.minecraft.util.Identifier.of("henrysmod", "textures/gui/" + n + ".png");
	}

	public static final net.minecraft.util.Identifier CIRCLE = gui("circle"), GLOW = gui("glow"), HEART = gui("heart");
	public static final net.minecraft.util.Identifier SHADOW = gui("shadow"), RAYS = gui("rays"), BEAM = gui("beam"), HALO = gui("halo"), GEAR = gui("gear"), RIM = gui("rim");

	/** Solange true: normale Farben auch im Glas-Modus (Vorschauen). */
	static boolean solid;

	public static boolean glass() {
		return !solid && Config.get().glassMode && !Config.get().phone;
	}

	/** Deckkraft im Glas-Modus: kaum klar … ganz klar. */
	static int glassA(int milky, int clear) {
		float k = Math.max(0f, Math.min(1f, Config.get().glassClear));
		return Math.round(milky + (clear - milky) * k);
	}

	/** Dunkle Flächen werden im Glas-Modus durchsichtig, bunte bleiben, wie sie sind. */
	private static int thin(int col) {
		int a = col >>> 24, max = Math.max(col >> 16 & 255, Math.max(col >> 8 & 255, col & 255));
		if (a < 0x60 || max > 0x78) return col;
		float k = Math.min(1f, (0x78 - max) / 40f), to = a * glassA(0xD0, 0x40) / 255f;
		return alpha(col, Math.round(a + (to - a) * k));
	}

	/** Feiner Rand ohne Füllung, oben und unten eigene Farbe. */
	public static void rim(DrawContext c, int x, int y, int w, int h, float radius, int top, int bottom) {
		int r = Math.max(2, Math.min((int) radius, Math.min(w, h) / 2));
		round(c, RIM, x, y, w, h, r, top, bottom);
	}

	/** Glasfläche: getönt, oben ein Lichtschimmer, heller Rand. */
	public static void pane(DrawContext c, int x, int y, int w, int h, float r, int tint, int rim, int a) {
		boolean s = solid;
		solid = true;
		rgrad(c, x, y, w, h, r, alpha(lerp(tint, 0xFFFFFFFF, 0.10f), a), alpha(tint, Math.min(255, a * 5 / 4)));
		rgrad(c, x + 1, y + 1, w - 2, Math.max(4, h / 2), r - 1, 0x26FFFFFF, 0x02FFFFFF);
		rim(c, x, y, w, h, r, alpha(lerp(rim, 0xFFFFFFFF, 0.65f), 0xB8), alpha(rim, 0x58));
		solid = s;
	}

	/** Ganze Textur (tw x th) weich skaliert in ein Rechteck zeichnen, mit Farbe/Transparenz. */
	public static void tex(DrawContext c, net.minecraft.util.Identifier id, int x, int y, int w, int h, int tw, int th, int color) {
		c.drawTexture(net.minecraft.client.gl.RenderPipelines.GUI_TEXTURED, id, x, y, 0f, 0f, w, h, tw, th, tw, th, color);
	}

	/** Weicher, runder Leuchtpunkt. */
	public static void glowDot(DrawContext c, int cx, int cy, int size, int color) {
		if (size < 1) return;
		tex(c, GLOW, cx - size / 2, cy - size / 2, size, size, 64, 64, color);
	}

	/** Glatter, kantengeglätteter Kreis. */
	public static void dot(DrawContext c, int cx, int cy, int size, int color) {
		if (size < 1) return;
		tex(c, CIRCLE, cx - size / 2, cy - size / 2, size, size, 128, 128, color);
	}
	/** Cremiger Klick-Sound (oder der im Sound Mixer gewählte). */
	public static void click() {
		if (Config.get().phone) net.henrysmod.PhoneSound.tap();
		else SoundMixer.menuClick();
	}

	public static int alpha(int color, int a) {
		return (Math.max(0, Math.min(255, a)) << 24) | (color & 0xFFFFFF);
	}

	public static int lerp(int a, int b, float t) {
		t = Math.max(0f, Math.min(1f, t));
		int r = (int) (((a >> 16) & 255) * (1 - t) + ((b >> 16) & 255) * t);
		int g = (int) (((a >> 8) & 255) * (1 - t) + ((b >> 8) & 255) * t);
		int bl = (int) ((a & 255) * (1 - t) + (b & 255) * t);
		return 0xFF000000 | (r << 16) | (g << 8) | bl;
	}

	/** Abgerundetes Rechteck mit kleinem Radius. */
	public static void rr(DrawContext c, int x, int y, int w, int h, int col) {
		Config cfg = Config.get();
		rrad(c, x, y, w, h, Math.max(5f, Config.on("rounded") ? cfg.roundRadius : 0f), col);
	}

	/** Abgerundetes Rechteck mit beliebigem Radius. */
	public static void rrad(DrawContext c, int x, int y, int w, int h, float radius, int col) {
		int r = Math.max(0, Math.min((int) radius, Math.min(w, h) / 2));
		if (glass() && w >= 60 && h >= 16) col = thin(col);
		if (r == 0) {
			c.fill(x, y, x + w, y + h, col);
			return;
		}
		round(c, x, y, w, h, r, col, col);
	}

	/** Farbe mischen, auch die Deckkraft. */
	public static int lerpA(int a, int b, float t) {
		t = Math.max(0f, Math.min(1f, t));
		int al = Math.round((a >>> 24) * (1 - t) + (b >>> 24) * t);
		return (al << 24) | (lerp(a, b, t) & 0xFFFFFF);
	}

	/** Abgerundetes Rechteck mit echtem Farbverlauf von oben nach unten (auch in den Ecken). */
	public static void rgrad(DrawContext c, int x, int y, int w, int h, float radius, int top, int bottom) {
		int r = Math.max(0, Math.min((int) radius, Math.min(w, h) / 2));
		if (glass() && w >= 60 && h >= 16) {
			top = thin(top);
			bottom = thin(bottom);
		}
		if (r == 0) {
			c.fillGradient(x, y, x + w, y + h, top, bottom);
			return;
		}
		round(c, x, y, w, h, r, top, bottom);
	}

	/** Stück von einem Ring mit weichen Rändern; Winkel im Bogenmaß, 0 = oben, im Uhrzeigersinn. */
	public static void ring(DrawContext c, float cx, float cy, float r0, float r1, double from, double to, int inner, int outer) {
		Quads q = new Quads(c, CIRCLE);
		int n = Math.max(3, (int) Math.ceil((to - from) * r1 / 5));
		float soft = 0.7f, m = 0.5f;
		for (int i = 0; i < n; i++) {
			double a = from + (to - from) * i / n, b = from + (to - from) * (i + 1) / n;
			float ax = (float) Math.sin(a), ay = (float) -Math.cos(a), bx = (float) Math.sin(b), by = (float) -Math.cos(b);
			float[] r = {r0 - soft, r0, r1, r1 + soft};
			int[] col = {inner & 0xFFFFFF, inner, outer, outer & 0xFFFFFF};
			for (int k = 0; k < 3; k++) q.free(cx + ax * r[k], cy + ay * r[k], m, m, col[k], cx + bx * r[k], cy + by * r[k], m, m, col[k], cx + bx * r[k + 1], cy + by * r[k + 1], m, m, col[k + 1], cx + ax * r[k + 1], cy + ay * r[k + 1], m, m, col[k + 1]);
		}
		q.draw();
	}

	/** Rundes Rechteck als ein einziges Element: vier Ecken aus dem Kreis, dazwischen volle Flächen. */
	private static void round(DrawContext c, int x, int y, int w, int h, int r, int top, int bottom) {
		round(c, CIRCLE, x, y, w, h, r, top, bottom);
	}

	private static void round(DrawContext c, net.minecraft.util.Identifier tex, int x, int y, int w, int h, int r, int top, int bottom) {
		Quads q = new Quads(c, tex);
		if (tex != RIM) {
			round(q, x, y, w, h, r, top, bottom);
			q.draw();
			return;
		}
		int a = lerpA(top, bottom, r / (float) h), b = lerpA(top, bottom, (h - r) / (float) h);
		float m = 0.5f;
		q.rect(x, y, r, r, 0, 0, m, m, top, a).rect(x + w - r, y, r, r, m, 0, 1, m, top, a)
			.rect(x, y + h - r, r, r, 0, m, m, 1, b, bottom).rect(x + w - r, y + h - r, r, r, m, m, 1, 1, b, bottom)
			.rect(x + r, y, w - 2 * r, r, m, 0, m, m, top, a).rect(x + r, y + h - r, w - 2 * r, r, m, m, m, 1, b, bottom)
			.rect(x, y + r, r, h - 2 * r, 0, m, m, m, a, b).rect(x + w - r, y + r, r, h - 2 * r, m, m, 1, m, a, b).draw();
	}

	/** Rundes Rechteck in ein Sammel-Element (Textur CIRCLE) legen. */
	static void round(Quads q, float x, float y, float w, float h, float r, int top, int bottom) {
		int a = top == bottom ? top : lerpA(top, bottom, r / (float) h), b = top == bottom ? top : lerpA(top, bottom, (h - r) / (float) h);
		float m = 0.5f;
		q.rect(x, y, r, r, 0, 0, m, m, top, a).rect(x + w - r, y, r, r, m, 0, 1, m, top, a)
			.rect(x, y + h - r, r, r, 0, m, m, 1, b, bottom).rect(x + w - r, y + h - r, r, r, m, m, 1, 1, b, bottom)
			.rect(x + r, y, w - 2 * r, r, m, m, m, m, top, a).rect(x, y + r, w, h - 2 * r, m, m, m, m, a, b)
			.rect(x + r, y + h - r, w - 2 * r, r, m, m, m, m, b, bottom);
	}

	/** Weicher Schatten oder farbiger Schein rund um ein Rechteck; size = Breite des Auslaufs. */
	public static void shadow(DrawContext c, int x, int y, int w, int h, int size, int col) {
		int m = Math.min(size, Math.min(w, h) / 2);
		int[] xs = {x - size, x + m, x + w - m, x + w + size}, ys = {y - size, y + m, y + h - m, y + h + size};
		float[] t = {0, 60 / 128f, 68 / 128f, 1};
		if (glass()) {
			// durch Glas sieht man hindurch: der Schatten darf nur außen liegen
			int e = Math.min(2, m);
			float te = 60 / 128f * (size + e) / (size + m);
			xs = new int[]{x - size, x + e, x + w - e, x + w + size};
			ys = new int[]{y - size, y + e, y + h - e, y + h + size};
			t = new float[]{0, te, 1 - te, 1};
		}
		Quads q = new Quads(c, SHADOW);
		for (int i = 0; i < 3; i++)
			for (int j = 0; j < 3; j++) if (i != 1 || j != 1 || !glass()) q.rect(xs[i], ys[j], xs[i + 1] - xs[i], ys[j + 1] - ys[j], t[i], t[j], t[i + 1], t[j + 1], col, col);
		q.draw();
	}

	/** Dünne Linie, die an beiden Enden ausläuft und von Farbe a nach b wechselt. */
	public static void hline(DrawContext c, int x, int y, int w, int a, int b, int alpha) {
		int n = 12;
		Quads q = new Quads(c, CIRCLE);
		for (int i = 0; i < n; i++) {
			float t0 = i / (float) n, t1 = (i + 1f) / n;
			int c0 = alpha(lerp(a, b, t0), Math.round(alpha * (float) Math.sin(t0 * Math.PI))), c1 = alpha(lerp(a, b, t1), Math.round(alpha * (float) Math.sin(t1 * Math.PI)));
			q.rect(x + w * t0, y, w / (float) n, 1, 0.5f, 0.5f, 0.5f, 0.5f, c0, c1, c1, c0);
		}
		q.draw();
	}

	/** Karte: Verlauf, feiner heller Rand, weicher Schatten. Grundbaustein aller Menüs. */
	public static void card(DrawContext c, int x, int y, int w, int h, float r, float hover) {
		int a = accent();
		if (glass()) {
			shadow(c, x, y + 1, w, h, 6, alpha(lerp(0xFF000000, a, hover * 0.8f), Math.round(0x28 + hover * 0x40)));
			pane(c, x, y, w, h, r, lerp(0xFF181824, a, hover * 0.75f), lerp(0xFFB8B8D0, a, 0.25f + 0.75f * hover), Math.round(glassA(0xB0, 0x30) + hover * 0x38));
			return;
		}
		if (!solid && Config.get().phone) {
			// Handy: flache, weiche Karten ohne harten Rand
			rrad(c, x, y, w, h, Math.min(h / 2f, r + 2), lerpA(0x30FFFFFF, alpha(a, 0x70), hover));
			rgrad(c, x + 1, y + 1, w - 2, h - 2, Math.min(h / 2f - 1, r + 1), lerpA(0xC0343442, alpha(lerp(0xFF40404E, a, 0.35f), 0xE0), hover), lerpA(0xC0262632, alpha(lerp(0xFF2C2C38, a, 0.25f), 0xE0), hover));
			return;
		}
		shadow(c, x, y + 1, w, h, 7, alpha(lerp(0xFF000000, a, hover * 0.8f), Math.round(0x50 + hover * 0x40)));
		rgrad(c, x - 1, y - 1, w + 2, h + 2, r + 1, lerpA(0x38FFFFFF, alpha(a, 0xF0), hover), lerpA(0x12FFFFFF, alpha(a, 0x70), hover));
		rgrad(c, x, y, w, h, r, lerpA(0xF2232331, lerp(0xFF2B2B3D, a, 0.22f), hover), lerpA(0xF214141C, lerp(0xFF181824, a, 0.08f), hover));
	}

	/** An/Aus-Schalter, k = 0 (aus) bis 1 (an). */
	public static void sw(DrawContext c, int x, int y, int w, int h, float k) {
		int a = accent();
		if (!solid && Config.get().phone) a = 0xFF34C759;
		if (k > 0.05f) shadow(c, x + 1, y + 1, w - 2, h - 2, 5, alpha(a, Math.round(0x70 * k)));
		rgrad(c, x, y, w, h, h / 2f, lerp(0xFF2A2A36, a, k), lerp(0xFF3A3A48, lerp(a, 0xFFFFFFFF, 0.25f), k));
		int d = h - 2, cx = x + h / 2 + Math.round(k * (w - h));
		glowDot(c, cx, y + h / 2 + 1, d + 6, 0x60000000);
		dot(c, cx, y + h / 2, d, 0xFFFFFFFF);
	}

	public static void outline(DrawContext c, int x, int y, int w, int h, int col) {
		c.fill(x, y, x + w, y + 1, col);
		c.fill(x, y + h - 1, x + w, y + h, col);
		c.fill(x, y, x + 1, y + h, col);
		c.fill(x + w - 1, y, x + w, y + h, col);
	}

	/** Hervorgehobener Rand beim Überfahren mit der Maus (zweilagiger Glow). */
	public static void glow(DrawContext c, int x, int y, int w, int h, int accent) {
		shadow(c, x, y, w, h, 5, alpha(accent, 0x38));
		softOutline(c, x - 1, y - 1, w + 2, h + 2, alpha(accent, 0xFF));
	}

	/** Rand mit abgerundeten Ecken. */
	public static void softOutline(DrawContext c, int x, int y, int w, int h, int col) {
		int k = Math.min(3, Math.min(w, h) / 3);
		c.fill(x + k, y, x + w - k, y + 1, col);
		c.fill(x + k, y + h - 1, x + w - k, y + h, col);
		c.fill(x, y + k, x + 1, y + h - k, col);
		c.fill(x + w - 1, y + k, x + w, y + h - k, col);
		for (int i = 1; i < k; i++) {
			int j = k - i;
			c.fill(x + i, y + j, x + i + 1, y + j + 1, col);
			c.fill(x + w - 1 - i, y + j, x + w - i, y + j + 1, col);
			c.fill(x + i, y + h - 1 - j, x + i + 1, y + h - j, col);
			c.fill(x + w - 1 - i, y + h - 1 - j, x + w - i, y + h - j, col);
		}
	}

	/** Schloss mit einstellbarer Größe (Mitte oben rechts verankert). */
	public static void lockScaled(DrawContext c, int x, int y, float scale) {
		c.getMatrices().pushMatrix();
		c.getMatrices().translate(x + 9, y);
		c.getMatrices().scale(scale, scale);
		lock(c, -9, 0);
		c.getMatrices().popMatrix();
	}

	/** Schloss (9x12): rot mit Glanz und silbernem Bügel (Pixel-Art wie vor dem Glatt-Update). */
	public static void lock(DrawContext c, int x, int y) {
		int hi = -1117706, mid = -4603701, dark = -8682608, edge = -12974329;
		int light = -38037, red = -2086101, shade = -6417131, hole = -14023419;
		c.fill(x + 2, y, x + 7, y + 1, hi);
		c.fill(x + 1, y + 1, x + 3, y + 6, mid);
		c.fill(x + 6, y + 1, x + 8, y + 6, mid);
		c.fill(x + 1, y + 1, x + 2, y + 6, hi);
		c.fill(x + 7, y + 1, x + 8, y + 6, dark);
		c.fill(x, y + 5, x + 9, y + 12, edge);
		c.fill(x + 1, y + 6, x + 8, y + 11, red);
		c.fill(x + 1, y + 6, x + 8, y + 7, light);
		c.fill(x + 1, y + 7, x + 2, y + 10, light);
		c.fill(x + 1, y + 10, x + 8, y + 11, shade);
		c.fill(x + 7, y + 7, x + 8, y + 10, shade);
		c.fill(x + 3, y + 7, x + 6, y + 9, hole);
		c.fill(x + 4, y + 9, x + 5, y + 11, hole);
		c.fill(x + 4, y + 7, x + 5, y + 8, -10874864);
	}

	/** Geschenk (16x16): rote Box mit goldener Schleife (Pixel-Art wie vor dem Glatt-Update). */
	public static void gift(DrawContext c, int x, int y) {
		int edge = -11923692, box = -2084549, boxLight = -39312, boxDark = -5759192, lid = -1425847;
		int gold = -10934, goldLight = -3416, goldDark = -2711014, ribbonEdge = -7709174;
		c.fill(x + 1, y + 15, x + 15, y + 16, 1426063360);
		c.fill(x + 1, y + 7, x + 15, y + 15, edge);
		c.fill(x + 2, y + 8, x + 14, y + 14, box);
		c.fill(x + 2, y + 8, x + 4, y + 14, boxLight);
		c.fill(x + 11, y + 8, x + 14, y + 14, boxDark);
		c.fill(x + 2, y + 13, x + 14, y + 14, boxDark);
		c.fill(x, y + 4, x + 16, y + 8, edge);
		c.fill(x + 1, y + 5, x + 15, y + 7, lid);
		c.fill(x + 1, y + 5, x + 15, y + 6, boxLight);
		c.fill(x + 1, y + 6, x + 15, y + 7, boxDark);
		c.fill(x + 6, y + 4, x + 10, y + 15, ribbonEdge);
		c.fill(x + 7, y + 4, x + 9, y + 15, gold);
		c.fill(x + 7, y + 4, x + 8, y + 15, goldLight);
		c.fill(x + 8, y + 8, x + 9, y + 15, goldDark);
		c.fill(x + 2, y + 1, x + 8, y + 5, ribbonEdge);
		c.fill(x + 8, y + 1, x + 14, y + 5, ribbonEdge);
		c.fill(x + 3, y + 2, x + 7, y + 4, gold);
		c.fill(x + 9, y + 2, x + 13, y + 4, gold);
		c.fill(x + 3, y + 2, x + 7, y + 3, goldLight);
		c.fill(x + 9, y + 2, x + 13, y + 3, goldLight);
		c.fill(x + 4, y + 3, x + 6, y + 4, -9758176);
		c.fill(x + 10, y + 3, x + 12, y + 4, -9758176);
		c.fill(x + 7, y + 2, x + 9, y + 6, goldDark);
		c.fill(x + 7, y + 2, x + 8, y + 5, gold);
	}

	/** Szene und Schmuck des Designs in einem Rechteck (Menü oder kleine Vorschau). */
	public static void decorate(DrawContext c, int x, int y, int w, int h, Themes.Theme th, boolean mini) {
		if (mini || !Config.get().themeFx) {
			c.enableScissor(x, y, x + w, y + h);
			ThemeFx.draw(c, x, y, w, h, th, mini ? 0.7f : 1f, false, 1f);
			c.disableScissor();
		}
		ThemeFx.frame(c, x, y, w, h, th, mini);
	}

	public static int accent() {
		return Config.get().accent();
	}
}
