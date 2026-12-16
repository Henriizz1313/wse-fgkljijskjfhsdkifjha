package net.henrysmod.gui;

import net.henrysmod.Config;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;

/** Schriftart für die Mod wählen, mit Vorschau. */
public class FontScreen extends BaseScreen {
	public FontScreen(Screen parent) {
		super("Schriftart", parent);
		ph = 270;
	}

	@Override
	protected void draw(DrawContext c, float delta) {
		header(c, "Schriftart");
		for (int i = 0; i < FONTS.length; i++) {
			int y = py + 42 + i * 42;
			int x = px + 30, w = pw - 60, h = 36;
			boolean sel = cfg.font == i;
			boolean hv = hit(x, y, w, h);
			Ui.rrad(c, x - 1, y - 1, w + 2, h + 2, 9, sel ? cfg.accent() : hv ? Ui.alpha(cfg.accent(), 0x99) : 0x26FFFFFF);
			Ui.rrad(c, x, y, w, h, 8, hv ? 0xF0262636 : 0xE616161E);
			c.drawTextWithShadow(textRenderer, styled(FONTS[i], i), x + 10, y + 6, 0xFFFFFFFF);
			c.drawTextWithShadow(textRenderer, styled("Henriizz Mod – Drop Protection 123", i), x + 10, y + 20, 0xFFAAAAB8);
			if (sel) c.drawTextWithShadow(textRenderer, "✔", x + w - 16, y + 14, cfg.accent());
			final int f = i;
			add(x, y, w, h, () -> {
				cfg.font = f;
				Config.save();
			});
		}
	}
}
