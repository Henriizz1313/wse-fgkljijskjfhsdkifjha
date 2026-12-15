package net.henrysmod.gui;

import net.henrysmod.Fx;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;

public class EffectsScreen extends BaseScreen {
	private static final String[] LABELS = {"Mace-Schlag", "Schlag (Hand/Schwert)", "Kill"};

	public EffectsScreen(Screen parent) {
		super("Effects", parent);
		ph = 338;
	}

	private int get(int row) {
		return row == 0 ? cfg.fxMace : row == 1 ? cfg.fxHit : cfg.fxKill;
	}

	private void set(int row, int v) {
		int n = Fx.DEFS.length + 1;
		v = Math.floorMod(v, n);
		if (row == 0) cfg.fxMace = v;
		else if (row == 1) cfg.fxHit = v;
		else cfg.fxKill = v;
	}

	@Override
	protected void draw(DrawContext c, float delta) {
		header(c, "Effects");
		int bx = px + 300, by = py + 40, bw = 148, bh = 200;
		for (int row = 0; row < 3; row++) {
			int y = py + 40 + row * 70;
			text(c, LABELS[row], px + 20, y, 0xFFFFFFFF);
			final int r = row;
			btn(c, px + 20, y + 14, 24, 20, "◀", () -> set(r, get(r) - 1));
			Ui.rr(c, px + 48, y + 14, 150, 20, 0xCC15151F);
			centered(c, Fx.nameOf(get(row)), px + 48 + 75, y + 20, cfg.accent());
			btn(c, px + 202, y + 14, 24, 20, "▶", () -> set(r, get(r) + 1));
			btn(c, px + 20, y + 38, 206, 18, "Effekt zeigen", () -> show(r, bx + bw / 2f, by + bh - 20f, 120f));
		}
		toggle(c, px + 20, py + 252, 206, 18, "Shockwave (Mace)", cfg.shockwave, () -> cfg.shockwave = !cfg.shockwave);
		slider(c, "shock", px + 20, py + 278, 206, "Shockwave-Transparenz", 0.1f, 1.0f, cfg.shockAlpha,
			v -> cfg.shockAlpha = v, Screens::pctF);
		toggle(c, px + 240, py + 252, 208, 18, "Blitzeinschlag bei Kill", cfg.killLightning, () -> cfg.killLightning = !cfg.killLightning);
		text(c, "Transparenz = wie stark die Druckwelle am Boden zu sehen ist", px + 20, py + 312, 0xFF777788);
		// Vorschau-Box mit deinem Skin
		Ui.rr(c, bx, by, bw, bh, 0xCC10101A);
		text(c, "Vorschau", bx + 6, by + 4, 0xFF8888A0);
		if (client.player != null) {
			InventoryScreen.drawEntity(c, bx, by + 14, bx + bw, by + bh - 6, 58, 0.0625f, (float) mx, (float) my, client.player);
		}
		Fx.drawPreview(c);
	}

	private void show(int row, float cx, float feetY, float h) {
		int idx = get(row);
		if (idx <= 0 || idx > Fx.DEFS.length) return;
		float mult = row == 2 ? 1.6f : 1f;
		Fx.spawnPreview(Fx.DEFS[idx - 1], cx, feetY, h, mult);
		if (client.player != null) {
			Fx.spawnWorld(Fx.DEFS[idx - 1], client.player, mult);
			if (row == 0 && cfg.shockwave) Fx.shockwave(client.player);
			if (row == 2 && cfg.killLightning) Fx.lightning(client.player);
		}
	}
}
