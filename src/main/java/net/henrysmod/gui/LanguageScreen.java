package net.henrysmod.gui;

import net.henrysmod.Config;
import net.henrysmod.Lang;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;

public class LanguageScreen extends BaseScreen {
	public LanguageScreen(Screen parent) {
		super("Sprache", parent);
		ph = 230;
	}

	@Override
	protected void draw(DrawContext c, float delta) {
		header(c, "Sprache");
		for (int i = 0; i < Lang.CODES.length; i++) {
			int y = py + 44 + i * 36;
			boolean sel = Lang.CODES[i].equals(cfg.lang);
			boolean hv = hit(px + 60, y, pw - 120, 30);
			if (sel) Ui.rr(c, px + 59, y - 1, pw - 118, 32, cfg.accent());
			Ui.rr(c, px + 60, y, pw - 120, 30, hv ? 0xEE262636 : 0xEE13131D);
			c.drawCenteredTextWithShadow(textRenderer, Lang.NAMES[i] + (sel ? "  ✔" : ""), px + pw / 2, y + 11, 0xFFFFFFFF);
			final String code = Lang.CODES[i];
			add(px + 60, y, pw - 120, 30, () -> {
				cfg.lang = code;
				Config.save();
				client.setScreen(new LanguageScreen(parent));
			});
		}
		text(c, "Menü-Texte werden übersetzt, einzelne Texte bleiben Deutsch", px + 20, py + ph - 20, 0xFF777788);
	}
}
