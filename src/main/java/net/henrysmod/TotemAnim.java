package net.henrysmod;

import net.henrysmod.gui.Quads;
import net.henrysmod.gui.Ui;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Util;

/** Eigene Totem-Pop-Animationen: Art, Größe, Dauer und Leuchten sind einstellbar. */
public final class TotemAnim {
	public static final String[] STYLES = {"Klassisch", "Aufploppen", "Wirbel", "Himmelfahrt", "Einschlag", "Herzschlag", "Scheinwerfer", "Minecraft normal"};
	/** Der echte Minecraft-Pop: wird vom Spiel selbst gezeichnet, ohne Kreis, Strahlen oder Leuchten. */
	public static final int NORMAL = 7;
	private static ItemStack stack;
	private static long start;

	private TotemAnim() {
	}

	public static void start(ItemStack s) {
		stack = s.copy();
		start = Util.getMeasuringTimeMs();
	}

	public static boolean normal() {
		return Math.floorMod(Config.get().totemStyle, STYLES.length) == NORMAL;
	}

	public static float seconds() {
		if (normal()) return 2f;
		return Math.max(0.6f, Math.min(3f, Config.get().totemTime));
	}

	public static void render(DrawContext c, int w, int h) {
		if (stack == null) return;
		float p = (Util.getMeasuringTimeMs() - start) / 1000f / seconds();
		if (p >= 1) {
			stack = null;
			return;
		}
		draw(c, stack, p, w / 2f, h / 2f, Math.min(1f, Math.min(w, h) / 480f + 0.4f));
	}

	private static float sat(float v) {
		return Math.max(0, Math.min(1, v));
	}

	private static float out(float v) {
		float q = 1 - sat(v);
		return 1 - q * q * q;
	}

	/** Überschwingen beim Aufploppen. */
	private static float pop(float v) {
		float q = sat(v) - 1;
		return 1 + 2.9f * q * q * q + 1.9f * q * q;
	}

	/** Ein Bild der Animation: p = 0..1, Mitte cx/cy, unit = Größe des Bereichs. */
	public static void draw(DrawContext c, ItemStack st, float p, float cx, float cy, float unit) {
		Config cfg = Config.get();
		float size = (normal() ? 1f : cfg.totemSize) * unit;
		if (size <= 0.01f || p < 0 || p >= 1) return;
		float k, x = 0, y = 0, rot = 0, flip = 1, glow;
		float end = sat((1 - p) / 0.16f), t = p * seconds();
		switch (Math.floorMod(cfg.totemStyle, STYLES.length)) {
			case 1 -> {
				k = 150 * pop(p / 0.22f) * out(end);
				y = (float) Math.sin(p * 9) * 5;
				rot = (float) Math.sin(p * 16) * 0.10f * (1 - p);
				glow = sat(p / 0.1f) * end;
			}
			case 2 -> {
				float a = (1 - out(p / 0.55f)) * 9, r = (1 - out(p / 0.55f)) * 130;
				x = (float) Math.cos(a) * r;
				y = (float) Math.sin(a) * r;
				k = (40 + 115 * out(p / 0.55f)) * out(end);
				rot = (1 - out(p / 0.6f)) * -9;
				glow = sat((p - 0.25f) / 0.3f) * end;
			}
			case 3 -> {
				float up = out(p / 0.45f), leave = sat((p - 0.72f) / 0.28f);
				y = 190 * (1 - up) - 260 * leave * leave * leave;
				k = 145 * (0.7f + 0.3f * up) * (1 - 0.6f * leave);
				flip = (float) Math.cos(p * 13 * (1 - up * 0.4f));
				glow = up * (1 - leave);
			}
			case 4 -> {
				float in = sat(p / 0.13f), shake = Math.max(0, 1 - (p - 0.13f) / 0.25f);
				k = (150 + 420 * (1 - in) * (1 - in)) * out(end);
				if (in >= 1) {
					x = (float) Math.sin(p * 190) * 7 * shake;
					y = (float) Math.cos(p * 163) * 6 * shake;
				}
				rot = (1 - in) * 0.8f;
				glow = in * end;
			}
			case 5 -> {
				float b = (t / 0.55f) % 1f, beat = b < 0.18f ? b / 0.18f : Math.max(0, 1 - (b - 0.18f) / 0.45f);
				k = 135 * pop(p / 0.15f) * (1 + 0.20f * beat) * out(end);
				glow = (0.45f + 0.55f * beat) * end;
			}
			case 6 -> {
				k = 145 * out(p / 0.3f) * out(end);
				flip = (float) Math.cos(t * 4.2f);
				y = (float) Math.sin(t * 2.4f) * 6;
				glow = sat(p / 0.2f) * end;
			}
			case NORMAL -> {
				// nur für die Vorschau im Menü: Bewegung und Drehung wie im Spiel
				float p2 = p * p, p3 = p2 * p, l = (10.25f * p3 * p2 - 24.95f * p2 * p2 + 25.5f * p3 - 13.8f * p2 + 4.0f * p) * (float) Math.PI;
				k = 50f + 175f * (float) Math.sin(l);
				flip = (float) Math.cos(Math.toRadians(900 * Math.abs(Math.sin(l))));
				rot = (float) Math.toRadians(6 * Math.cos(p * 8));
				glow = 0;
			}
			default -> {
				// gleiche Kurve wie das normale Totem-Pop
				float p2 = p * p, p3 = p2 * p, j = 10.25f * p3 * p2 - 24.95f * p2 * p2 + 25.5f * p3 - 13.8f * p2 + 4.0f * p;
				k = 50f + 175f * (float) Math.sin(j * Math.PI);
				x = (float) Math.sin(p * 14f) * 4f * (1f - p);
				y = -20;
				glow = sat(k / 200f);
			}
		}
		cx += x * size;
		cy += y * size;
		k *= size;
		if (cfg.totemGlow > 0.01f && !normal()) light(c, p, cx, cy, size, glow * Math.min(1f, cfg.totemGlow), Math.floorMod(cfg.totemStyle, STYLES.length));
		if (Math.abs(flip) < 0.06f) flip = 0.06f;
		c.getMatrices().pushMatrix();
		c.getMatrices().translate(cx, cy);
		c.getMatrices().rotate(rot);
		float sc = Math.max(0.01f, k / 16f);
		c.getMatrices().scale(sc * Math.abs(flip), sc);
		c.drawItem(st, -8, -8);
		c.getMatrices().popMatrix();
	}

	/** Licht hinter dem Totem: Schein, drehende Strahlen, Ringe und Funken in Gold und Grün. */
	private static void light(DrawContext c, float p, float cx, float cy, float size, float a, int style) {
		int gold = 0xFFFFD75A, green = 0xFF6BE86A;
		quad(c, HitFx.GLOW, cx, cy, 170 * size, 0, gold, a * 0.75f);
		if (style != 0) {
			quad(c, Ui.RAYS, cx, cy, 165 * size, p * 2.2f, gold, a * 0.55f);
			quad(c, Ui.RAYS, cx, cy, 125 * size, -p * 1.7f, green, a * 0.45f);
		}
		float[] rings = style == 5 ? new float[]{0.05f, 0.28f, 0.5f} : style == 4 ? new float[]{0.12f, 0.18f} : new float[]{0.06f};
		for (float r0 : rings) {
			float q = sat((p - r0) / 0.35f);
			if (q > 0 && q < 1) quad(c, HitFx.RING, cx, cy, (40 + 190 * out(q)) * size, 0, r0 == rings[0] ? gold : green, (1 - q) * Math.min(1f, Config.get().totemGlow));
		}
		Quads s = new Quads(c, HitFx.FLARE);
		for (int i = 0; i < 26; i++) {
			float h1 = (i * 0.61803f) % 1f, h2 = (i * 0.41421f) % 1f, q = sat((p - 0.05f - h2 * 0.25f) / (0.45f + h1 * 0.25f));
			if (q <= 0 || q >= 1) continue;
			float an = h1 * 6.2832f, d = (30 + (110 + 90 * h2) * out(q)) * size, r = (9 + 9 * h2) * size * (1 - q * 0.5f);
			float x = cx + (float) Math.cos(an) * d, y = cy + (float) Math.sin(an) * d + 40 * q * q * size;
			int col = Ui.alpha(i % 2 == 0 ? gold : green, Math.round(255 * (1 - q) * Math.min(1f, Config.get().totemGlow)));
			s.rect(x - r, y - r, r * 2, r * 2, 0, 0, 1, 1, col, col);
		}
		s.draw();
	}

	private static void quad(DrawContext c, net.minecraft.util.Identifier tex, float cx, float cy, float r, float rot, int col, float a) {
		int cc = Ui.alpha(col, Math.round(255 * sat(a)));
		float co = (float) Math.cos(rot) * r, si = (float) Math.sin(rot) * r;
		new Quads(c, tex).free(cx - co + si, cy - si - co, 0, 0, cc, cx - co - si, cy - si + co, 0, 1, cc, cx + co - si, cy + si + co, 1, 1, cc, cx + co + si, cy + si - co, 1, 0, cc).draw();
	}
}
