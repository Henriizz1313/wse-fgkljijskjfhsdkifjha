package net.henrysmod.gui;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.util.Util;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;

/** Gemeinsame Bild-Auswahl: Raster mit Vorschauen, × zum Löschen eigener Bilder und Feld zum Reinziehen. */
public abstract class PickerScreen extends BaseScreen {
	protected int scroll;
	private float anim;
	protected String status = "";

	protected PickerScreen(String title, Screen parent) {
		super(title, parent);
	}

	protected interface Thumb {
		void draw(DrawContext c, String key, int x, int y, int w, int h);
	}

	@Override
	protected void onScroll(double v) {
		scroll = Math.max(0, scroll - (int) Math.signum(v));
	}

	protected void small(DrawContext c, String t, int cx, int y, int maxW, int color) {
		float sc = 0.75f;
		String s = t;
		while (textRenderer.getWidth(s) * sc > maxW && s.length() > 3) s = s.substring(0, s.length() - 2);
		if (!s.equals(t)) s = s + "…";
		c.getMatrices().pushMatrix();
		c.getMatrices().translate(cx, y);
		c.getMatrices().scale(sc, sc);
		c.drawCenteredTextWithShadow(textRenderer, s, 0, 0, color);
		c.getMatrices().popMatrix();
	}

	protected void grid(DrawContext c, int ox, int oy, int ow, int oh, List<String> keys, String selected, Thumb thumb,
						Function<String, String> label, Consumer<String> pick, Predicate<String> deletable, Consumer<String> delete,
						Path folder, String dropText) {
		int tw = 100, th = 56, gap = 8;
		int cols = Math.max(1, (ow + gap) / (tw + gap));
		int rows = Math.max(1, (oh + gap) / (th + 14 + gap));
		int count = keys.size() + 1;
		int total = (count + cols - 1) / cols;
		scroll = Math.max(0, Math.min(Math.max(0, total - rows), scroll));
		int x0 = ox + (ow - (cols * (tw + gap) - gap)) / 2;
		anim = glide(anim, scroll);
		boolean still = anim == scroll;
		int bottom = oy + rows * (th + 14 + gap) - gap + 2;
		c.enableScissor(ox - 4, oy - 3, ox + ow + 3, bottom);
		for (int i = 0; i < count; i++) {
			int x = x0 + (i % cols) * (tw + gap), y = oy + Math.round((i / cols - anim) * (th + 14 + gap));
			if (y + th + 14 <= oy - 3 || y >= bottom) continue;
			boolean hv = still && hit(x, y, tw, th + 12);
			if (i == keys.size()) {
				int col = hv ? cfg.accent() : 0x80FFFFFF;
				Ui.rr(c, x, y, tw, th, 0x40101018);
				for (int k = 0; k < tw; k += 6) {
					c.fill(x + k, y, x + Math.min(tw, k + 3), y + 1, col);
					c.fill(x + k, y + th - 1, x + Math.min(tw, k + 3), y + th, col);
				}
				for (int k = 0; k < th; k += 6) {
					c.fill(x, y + k, x + 1, y + Math.min(th, k + 3), col);
					c.fill(x + tw - 1, y + k, x + tw, y + Math.min(th, k + 3), col);
				}
				small(c, "+", x + tw / 2, y + 14, tw, col);
				small(c, dropText, x + tw / 2, y + 26, tw, 0xFFFFFFFF);
				small(c, "hier reinziehen", x + tw / 2, y + 36, tw, 0xFFAAAABB);
				small(c, "Ordner öffnen", x + tw / 2, y + th + 3, tw, hv ? cfg.accent() : 0xFF9999AA);
				if (still) add(x, y, tw, th + 12, () -> {
					try {
						Files.createDirectories(folder);
						Util.getOperatingSystem().open(folder.toUri());
					} catch (Exception ignored) {
					}
				});
				continue;
			}
			String key = keys.get(i);
			boolean sel = key.equals(selected);
			if (sel) Ui.rrad(c, x - 3, y - 3, tw + 6, th + 6, 4, 0x505EE6B4);
			c.fill(x - 1, y - 1, x + tw + 1, y + th + 1, sel ? 0xFF5EE6B4 : hv ? cfg.accent() : 0x40FFFFFF);
			thumb.draw(c, key, x, y, tw, th);
			small(c, label.apply(key), x + tw / 2, y + th + 3, tw, sel ? 0xFF5EE6B4 : 0xFFFFFFFF);
			if (still) add(x, y, tw, th + 12, () -> pick.accept(key));
			if (hv && deletable.test(key)) btn(c, x + tw - 13, y + 2, 11, 11, "×", () -> delete.accept(key));
		}
		c.disableScissor();
		if (total > rows) {
			int gh = rows * (th + 14 + gap) - gap;
			int bh = Math.max(12, gh * rows / total);
			int by = oy + Math.round((gh - bh) * anim / Math.max(1, total - rows));
			Ui.rr(c, ox + ow + 4, oy, 3, gh, 0x44FFFFFF);
			Ui.rr(c, ox + ow + 4, by, 3, bh, cfg.accent());
		}
	}
}
