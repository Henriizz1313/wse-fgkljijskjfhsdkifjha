package net.henrysmod.gui;

import net.henrysmod.Config;
import net.henrysmod.NameIcon;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

/** Einstellungen für das Icon neben deinem Namen: an/aus, Design und Farbe. */
public class IconScreen extends BaseScreen {
	public IconScreen(Screen parent) {
		super("Icon", parent);
		pw = 420;
		ph = 350;
	}

	private void drawIcon(DrawContext c, int design, int color, int cx, int cy, float scale) {
		Text t = NameIcon.icon(design, color);
		c.getMatrices().pushMatrix();
		c.getMatrices().translate(cx, cy);
		c.getMatrices().scale(scale, scale);
		int w = textRenderer.getWidth(t);
		c.drawText(textRenderer, t, -w / 2, -4, 0xFFFFFFFF, true);
		c.getMatrices().popMatrix();
	}

	@Override
	protected void draw(DrawContext c, float delta) {
		header(c, "Icon");
		int hw = (pw - 52) / 3;
		toggle(c, px + 20, py + 40, hw, 22, "Icon", cfg.iconOn, () -> {
			cfg.iconOn = !cfg.iconOn;
			Config.save();
		});
		toggle(c, px + 26 + hw, py + 40, hw, 22, "Leuchten", cfg.iconGlow, () -> {
			cfg.iconGlow = !cfg.iconGlow;
			Config.save();
		});
		toggle(c, px + 32 + hw * 2, py + 40, hw, 22, "Am Namensschild", cfg.iconF5, () -> {
			cfg.iconF5 = !cfg.iconF5;
			Config.save();
		});

		// Vorschau: so sieht es im Chat aus
		String name = client.getSession().getUsername();
		Ui.rrad(c, px + 20, py + 70, pw - 40, 34, 8, 0xC0101016);
		Text line = Text.empty().append(NameIcon.icon()).append(" " + name).append(Text.literal(": Hallo!").withColor(0xAAAAAA));
		if (!cfg.iconOn) line = Text.literal(name).append(Text.literal(": Hallo!").withColor(0xAAAAAA));
		c.getMatrices().pushMatrix();
		c.getMatrices().translate(px + 32, py + 81);
		c.getMatrices().scale(1.5f, 1.5f);
		c.drawText(textRenderer, line, 0, 0, 0xFFFFFFFF, true);
		c.getMatrices().popMatrix();

		text(c, "Design", px + 20, py + 112, 0xFFAAAAB8);
		int n = NameIcon.DESIGNS.length, cell = 30, gx = px + (pw - 8 * (cell + 6) + 6) / 2;
		for (int i = 0; i < n; i++) {
			final int d = i;
			int x = gx + (i % 8) * (cell + 6), y = py + 124 + (i / 8) * (cell + 6);
			boolean sel = cfg.iconDesign == i, hv = hit(x, y, cell, cell);
			Ui.rrad(c, x - 1, y - 1, cell + 2, cell + 2, 8, sel ? cfg.accent() : hv ? 0x80FFFFFF : 0x30FFFFFF);
			Ui.rrad(c, x, y, cell, cell, 7, 0xF0141419);
			drawIcon(c, i, cfg.iconColor, x + cell / 2, y + cell / 2, 2.0f);
			add(x, y, cell, cell, () -> { cfg.iconDesign = d; Config.save(); });
		}

		text(c, "Farbe", px + 20, py + 238, 0xFFAAAAB8);
		int[] cols = NameIcon.COLORS;
		int sw = 20, sx = px + (pw - cols.length * (sw + 5) + 5) / 2;
		for (int i = 0; i < cols.length; i++) {
			final int col = cols[i];
			int x = sx + i * (sw + 5), y = py + 252;
			boolean sel = (cfg.iconColor & 0xFFFFFF) == (col & 0xFFFFFF);
			Ui.rrad(c, x - 2, y - 2, sw + 4, sw + 4, 7, sel ? 0xFFFFFFFF : 0x30FFFFFF);
			Ui.rrad(c, x, y, sw, sw, 6, col);
			add(x, y, sw, sw, () -> { cfg.iconColor = col; Config.save(); });
		}
		toggle(c, px + 20, py + 284, pw - 40, 22, "Mein eigenes Namensschild in F5 einblenden", cfg.iconOwnTag, () -> {
			cfg.iconOwnTag = !cfg.iconOwnTag;
			Config.save();
		});
		centeredFit(c, "Das Icon sitzt direkt vor deinem Namen: im Chat, in der Tab-Liste und über deinem Kopf.", px + pw / 2, py + 313, pw - 30, 0xFF9090A6);
		centeredFit(c, "Den Schalter brauchst du nur, wenn in F5 gar kein Name über dir steht.", px + pw / 2, py + 327, pw - 30, 0xFF77778C);
	}
}
