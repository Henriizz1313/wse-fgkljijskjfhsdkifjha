package net.henrysmod;

import net.henrysmod.gui.Ui;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.ItemStack;

/** Zeichnet ein gespeichertes Inventar als kleines Bild. */
public final class InvPreview {
	private static final int W = 9 * 18 + 8;

	public static int[] size(Snap s, float scale) {
		int h;
		if (s.layout.equals("grid")) {
			int rows = Math.max(1, (s.ids.size() + s.cols - 1) / s.cols);
			h = 16 + rows * 18 + 4;
		} else h = 16 + 18 + 4 + 54 + 4 + 18 + 4;
		return new int[]{Math.round(W * scale), Math.round(h * scale)};
	}

	public static void draw(DrawContext c, TextRenderer tr, Snap s, int x, int y, float scale) {
		int[] sz = size(s, scale);
		c.getMatrices().pushMatrix();
		c.getMatrices().translate(x, y);
		c.getMatrices().scale(scale, scale);
		int w = W, h = Math.round(sz[1] / scale);
		int accent = Config.get().accent();
		Ui.rr(c, -1, -1, w + 2, h + 2, Ui.alpha(accent, 0x99));
		Ui.rr(c, 0, 0, w, h, 0xEE0F0F18);
		String title = s.name.length() > 26 ? s.name.substring(0, 26) : s.name;
		c.drawTextWithShadow(tr, title, 4, 4, accent);
		if (s.layout.equals("grid")) {
			for (int i = 0; i < s.ids.size(); i++) slot(c, tr, s.stack(i), 4 + (i % s.cols) * 18, 16 + (i / s.cols) * 18);
		} else {
			int[] armor = {39, 38, 37, 36, 40};
			for (int i = 0; i < 5; i++) slot(c, tr, s.stack(armor[i]), 4 + i * 18, 16);
			for (int r = 0; r < 3; r++)
				for (int col = 0; col < 9; col++) slot(c, tr, s.stack(9 + r * 9 + col), 4 + col * 18, 38 + r * 18);
			for (int col = 0; col < 9; col++) slot(c, tr, s.stack(col), 4 + col * 18, 96);
		}
		c.getMatrices().popMatrix();
	}

	private static void slot(DrawContext c, TextRenderer tr, ItemStack st, int x, int y) {
		c.fill(x, y, x + 17, y + 17, 0x66000000);
		if (!st.isEmpty()) {
			c.drawItem(st, x + 1, y + 1);
			c.drawStackOverlay(tr, st, x + 1, y + 1);
		}
	}
}
