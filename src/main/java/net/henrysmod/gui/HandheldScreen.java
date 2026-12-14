package net.henrysmod.gui;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;

public class HandheldScreen extends BaseScreen {
	public HandheldScreen(Screen parent) {
		super("Handheld Items Size", parent);
		ph = 200;
	}

	@Override
	protected void draw(DrawContext c, float delta) {
		header(c, "Handheld Items Size");
		text(c, "Größe der Items in deinen Händen (Ich-Perspektive)", px + 20, py + 38, 0xFFAAAAB8);
		slider(c, "main", px + 30, py + 66, pw - 60, "Main Hand", 0.1f, 1.5f, cfg.handMain, v -> cfg.handMain = v, Screens::pctF);
		slider(c, "off", px + 30, py + 106, pw - 60, "Offhand", 0.1f, 1.5f, cfg.handOff, v -> cfg.handOff = v, Screens::pctF);
		btn(c, px + pw / 2 - 60, py + 152, 120, 20, "Auf 100% zurück", () -> {
			cfg.handMain = 1f;
			cfg.handOff = 1f;
		});
	}
}
