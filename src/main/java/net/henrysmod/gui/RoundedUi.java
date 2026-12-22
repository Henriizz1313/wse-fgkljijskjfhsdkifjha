package net.henrysmod.gui;

import net.henrysmod.Config;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.GameMenuScreen;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.Scaling;
import net.minecraft.client.texture.Sprite;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Rounded UI: nimmt die Textur, die Minecraft oder dein Resource Pack ohnehin zeigt, und biegt nur ihre Ecken rund.
 * Farben, Muster und Durchsichtigkeit bleiben genau gleich; auch der Rand läuft mit um die Ecke.
 */
public final class RoundedUi {
	/** Vorschau im Menü der Mod: 0 = normales Spiel, 1 = eckig, 2 = rund. */
	static int preview;

	private RoundedUi() {
	}

	/** Rundung für dieses Bild; 0 = normal zeichnen. */
	public static float radius(Identifier id) {
		String p = id.getPath();
		boolean hot = p.startsWith("hud/hotbar"), widget = p.startsWith("widget/");
		if (!hot && !widget || preview == 1 || preview == 0 && !Config.on("rounded")) return 0;
		Config cfg = Config.get();
		if (hot) {
			if (!cfg.roundHotbar) return 0;
			if (p.equals("hud/hotbar") || p.startsWith("hud/hotbar_offhand")) return cfg.roundHotRadius;
			return p.equals("hud/hotbar_selection") && cfg.roundSelect && cfg.roundHotRadius >= 0.5f ? cfg.roundHotRadius + 1 : 0;
		}
		boolean button = p.equals("widget/button") || p.equals("widget/button_highlighted") || p.equals("widget/button_disabled");
		boolean field = p.startsWith("widget/slider") || p.startsWith("widget/text_field");
		if (!button && !(field && cfg.roundFields)) return 0;
		if (preview == 2) return cfg.roundRadius;
		var screen = MinecraftClient.getInstance().currentScreen;
		return screen != null && (cfg.roundAllButtons || cfg.roundMenu && screen instanceof GameMenuScreen) ? cfg.roundRadius : 0;
	}

	/** Stück einer Kante: Ziel von d0 bis d1, im Bild von s0 bis s1. */
	private record Seg(float d0, float d1, float s0, float s1) {}

	/** false = diese Art von Bild kann nicht gerundet werden. */
	public static boolean sprite(DrawContext c, Identifier id, Sprite sp, Scaling sc, int x, int y, int w, int h, int color, float r) {
		if (w <= 0 || h <= 0) return true;
		Quads q = new Quads(c, sp.getAtlasId());
		if (sc instanceof Scaling.NineSlice n) {
			var b = n.border();
			patch(q, sp, slices(w, n.width(), b.left(), b.right(), n.stretchInner()), slices(h, n.height(), b.top(), b.bottom(), n.stretchInner()),
				x, y, w, h, 0, 0, n.width(), n.height(), n.width(), n.height(), r, color);
		} else if (sc instanceof Scaling.Stretch) {
			// nur der sichtbare Teil bekommt runde Ecken (manche Bilder haben einen durchsichtigen Rand)
			float[] b = visible(id, sp);
			float x0 = b[0] * w, y0 = b[1] * h, x1 = b[2] * w, y1 = b[3] * h;
			boolean slots = Config.get().roundSlots && id.getPath().equals("hud/hotbar");
			for (int i = 0; i < (slots ? 9 : 1); i++) {
				float a = !slots || i == 0 ? x0 : w * (1 + 20 * i) / 182f, e = !slots || i == 8 ? x1 : w * (21 + 20 * i) / 182f;
				float pw = e - a, ph = y1 - y0;
				patch(q, sp, List.of(new Seg(0, pw, 0, pw)), List.of(new Seg(0, ph, 0, ph)), x + a, y + y0, pw, ph, a, y0, pw, ph, w, h, r, color);
			}
		} else return false;
		q.draw();
		return true;
	}

	/** Teilt eine Kante so auf wie Minecraft: fester Rand, wiederholte Mitte, fester Rand. */
	private static List<Seg> slices(int len, int nom, int b0, int b1, boolean stretch) {
		if (len == nom) return List.of(new Seg(0, len, 0, len));
		List<Seg> o = new ArrayList<>();
		b0 = Math.min(b0, len / 2);
		b1 = Math.min(b1, len / 2);
		if (b0 > 0) o.add(new Seg(0, b0, 0, b0));
		int in = Math.max(1, nom - b0 - b1);
		if (stretch) o.add(new Seg(b0, len - b1, b0, nom - b1));
		else for (int p = b0; p < len - b1; p += in) {
			int e = Math.min(p + in, len - b1);
			o.add(new Seg(p, e, b0, b0 + e - p));
		}
		if (b1 > 0) o.add(new Seg(len - b1, len, nom - b1, nom));
		return o;
	}

	private static List<Seg> cut(List<Seg> in, float at) {
		List<Seg> o = new ArrayList<>();
		for (Seg s : in) {
			if (at <= s.d0() + 0.001f || at >= s.d1() - 0.001f) {
				o.add(s);
				continue;
			}
			float m = s.s0() + (s.s1() - s.s0()) * (at - s.d0()) / (s.d1() - s.d0());
			o.add(new Seg(s.d0(), at, s.s0(), m));
			o.add(new Seg(at, s.d1(), m, s.s1()));
		}
		return o;
	}

	/** Ein rundes Rechteck: Ziel (x, y, w, h), Ausschnitt im Bild (sx, sy, sw, sh) bei einer Bildgröße von tw x th. */
	private static void patch(Quads q, Sprite sp, List<Seg> xs, List<Seg> ys, float x, float y, float w, float h,
							  float sx, float sy, float sw, float sh, float tw, float th, float r, int col) {
		r = Math.min(r, Math.min(Math.min(w, h), Math.min(sw, sh)) / 2f);
		float u0 = sp.getMinU(), du = (sp.getMaxU() - u0) / tw, v0 = sp.getMinV(), dv = (sp.getMaxV() - v0) / th;
		xs = cut(cut(xs, r), w - r);
		ys = cut(cut(ys, r), h - r);
		for (Seg b : ys) {
			boolean ey = b.d1() <= r + 0.01f || b.d0() >= h - r - 0.01f;
			for (Seg a : xs) {
				if (ey && (a.d1() <= r + 0.01f || a.d0() >= w - r - 0.01f)) continue;
				q.rect(x + a.d0(), y + b.d0(), a.d1() - a.d0(), b.d1() - b.d0(),
					u0 + (sx + a.s0()) * du, v0 + (sy + b.s0()) * dv, u0 + (sx + a.s1()) * du, v0 + (sy + b.s1()) * dv, col, col);
			}
		}
		int n = 16, clear = col & 0xFFFFFF;
		float px = 1f / MinecraftClient.getInstance().getWindow().getScaleFactor();
		float[][] rim = new float[n + 1][];
		for (int i = 0; i <= n; i++) rim[i] = rim(i / (float) n, r, px);
		for (int k = 0; k < 4; k++) {
			boolean rt = k % 2 == 1, bt = k > 1;
			float cx = rt ? x + w - r : x + r, cy = bt ? y + h - r : y + r, mx = rt ? 1 : -1, my = bt ? 1 : -1;
			float cu = u0 + (sx + (rt ? sw - r : r)) * du, cv = v0 + (sy + (bt ? sh - r : r)) * dv;
			for (int i = 0; i < n; i++) {
				float[] a = rim[i], b = rim[i + 1];
				// Tortenstück: der eckige Rand der Textur wird auf den Bogen gelegt
				float ka = a[4], kb = b[4];
				float au = cu + mx * a[2] * du * ka, av = cv + my * a[3] * dv * ka, bu = cu + mx * b[2] * du * kb, bv = cv + my * b[3] * dv * kb;
				float ax = cx + mx * a[0] * ka, ay = cy + my * a[1] * ka, bx = cx + mx * b[0] * kb, by = cy + my * b[1] * kb;
				q.free(cx, cy, cu, cv, col, ax, ay, au, av, col, bx, by, bu, bv, col, bx, by, bu, bv, col);
				// der letzte Pixel läuft weich aus, damit der Bogen nicht treppig ist
				q.free(ax, ay, au, av, col, cx + mx * a[0], cy + my * a[1], au, av, clear, cx + mx * b[0], cy + my * b[1], bu, bv, clear, bx, by, bu, bv, col);
			}
		}
	}

	/** Punkt auf dem Bogen (vom Mittelpunkt aus), passender Punkt auf dem eckigen Rand der Textur, Anteil bis zum weichen Pixel. */
	private static float[] rim(float t, float r, float px) {
		double an = t * Math.PI / 2;
		float tx = t < 0.5f ? r : r * (1 - t) * 2, ty = t < 0.5f ? r * t * 2 : r;
		float soft = px * (float) Math.min(1, 3 * Math.sin(an * 2));
		return new float[]{(float) Math.cos(an) * r, (float) Math.sin(an) * r, tx, ty, Math.max(0, 1 - soft / r)};
	}

	private static final Map<Sprite, float[]> VISIBLE = new WeakHashMap<>();

	/** Sichtbarer Bereich des Bildes (0..1): links, oben, rechts, unten. */
	private static float[] visible(Identifier id, Sprite sp) {
		return VISIBLE.computeIfAbsent(sp, k -> {
			float[] all = {0, 0, 1, 1};
			try (var in = MinecraftClient.getInstance().getResourceManager().open(id.withPath(p -> "textures/gui/sprites/" + p + ".png")); NativeImage im = NativeImage.read(in)) {
				int w = im.getWidth(), h = Math.min(im.getHeight(), Math.max(1, w * sp.getContents().getHeight() / Math.max(1, sp.getContents().getWidth())));
				int x0 = w, y0 = h, x1 = 0, y1 = 0;
				for (int y = 0; y < h; y++) for (int x = 0; x < w; x++)
					if (im.getColorArgb(x, y) >>> 24 > 12) {
						x0 = Math.min(x0, x);
						y0 = Math.min(y0, y);
						x1 = Math.max(x1, x + 1);
						y1 = Math.max(y1, y + 1);
					}
				return x1 > x0 ? new float[]{x0 / (float) w, y0 / (float) h, x1 / (float) w, y1 / (float) h} : all;
			} catch (Exception e) {
				return all;
			}
		});
	}
}
