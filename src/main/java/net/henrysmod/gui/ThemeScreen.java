package net.henrysmod.gui;

import net.henrysmod.Config;
import net.henrysmod.Themes;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;

public class ThemeScreen extends BaseScreen {
	public ThemeScreen(Screen parent) {
		super("Design", parent);
		ph = 340;
	}

	@Override
	protected void draw(DrawContext c, float delta) {
		header(c, "Design");
		int cw = 140, ch = 52, gap = 6;
		int x0 = px + (pw - (3 * cw + 2 * gap)) / 2;
		int y0 = py + 38;
		for (int i = 0; i < Themes.ALL.length; i++) {
			Themes.Theme th = Themes.ALL[i];
			int x = x0 + (i % 3) * (cw + gap);
			int y = y0 + (i / 3) * (ch + gap);
			boolean sel = cfg.theme == i;
			boolean hv = hit(x, y, cw, ch);
			Ui.rrad(c, x - 2, y - 2, cw + 4, ch + 4, 10, sel ? th.accent() : hv ? Ui.alpha(th.accent(), 0x90) : 0x30FFFFFF);
			Ui.rrad(c, x, y, cw, ch, 8, 0xFF000000 | (th.bg() & 0xFFFFFF));
			c.fillGradient(x + 2, y + 2, x + cw - 2, y + ch - 2, Ui.alpha(th.accent(), 0x30), Ui.alpha(th.accent2(), 0x10));
			Ui.decorate(c, x, y, cw, ch, th, true);
			// Glas-Glanz
			c.fillGradient(x + 3, y + 2, x + cw - 3, y + ch / 2, 0x22FFFFFF, 0x00FFFFFF);
			c.fill(x + 8, y + 1, x + cw - 8, y + 2, 0x50FFFFFF);
			// Mini-Vorschau: Titel und zwei Kacheln
			c.drawCenteredTextWithShadow(textRenderer, "Henriizz Mod", x + cw / 2, y + 10, th.accent());
			Ui.rrad(c, x + 14, y + 22, 50, 12, 5, 0x30FFFFFF);
			Ui.rrad(c, x + cw - 64, y + 22, 50, 12, 5, Ui.alpha(th.accent(), 0x70));
			c.drawCenteredTextWithShadow(textRenderer, th.name() + (sel ? " ✔" : ""), x + cw / 2, y + ch - 12, 0xFFFFFFFF);
			final int idx = i;
			add(x, y, cw, ch, () -> {
				cfg.theme = idx;
				Config.save();
			});
		}
		int ty = y0 + ((Themes.ALL.length + 2) / 3) * (ch + gap) + 2;
		toggle(c, px + (pw - 220) / 2, ty, 220, 18, "Effekte über den ganzen Bildschirm", cfg.themeFx, () -> {
			cfg.themeFx = !cfg.themeFx;
			Config.save();
		});
	}
}
