package net.henrysmod.gui;

import net.henrysmod.Config;
import net.henrysmod.Fx;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;

public class EffectsScreen extends BaseScreen {
	private static final String[] LABELS = {"Mace-Schlag", "Schlag (Hand/Schwert)", "Kill"};

	public EffectsScreen(Screen parent) {
		super("Effects", parent);
		ph = 372;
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
		slider(c, "fxa", px + 20, py + 262, 206, "Transparenz (alle Effekte)", 0.1f, 1.0f, cfg.fxAlpha,
			v -> cfg.fxAlpha = v, Screens::pctF);
		slider(c, "fxd", px + 240, py + 262, 200, "Effekt-Menge (weniger = mehr FPS)", 0.2f, 1.0f, cfg.fxDensity,
			v -> cfg.fxDensity = v, Screens::pctF);
		// Shockwave: Farbe und Dicke
		text(c, "Shockwave-Farbe", px + 20, py + 294, 0xFFFFFFFF);
		int[] pal = {0xFFFFFF, 0xFF3B3B, 0xFF8A1A, 0xFFD21A, 0x7CFF4A, 0x1AD6C8, 0x3DB7FF, 0x2F5BFF, 0x9B4DFF, 0xFF3DD2, 0xFF8AB8, 0x111111};
		for (int i = 0; i < pal.length; i++) {
			int sx = px + 20 + i * 17, sy = py + 306;
			final int pc = pal[i];
			Ui.rrad(c, sx - 1, sy - 1, 16, 16, 4, cfg.shockColor == pc ? 0xFFFFFFFF : 0x40FFFFFF);
			Ui.rrad(c, sx, sy, 14, 14, 3, 0xFF000000 | pc);
			add(sx, sy, 14, 14, () -> {
				cfg.shockColor = pc;
				Config.save();
			});
		}
		slider(c, "shockT", px + 240, py + 296, 200, "Shockwave-Dicke", 0.3f, 3f, cfg.shockThick,
			v -> cfg.shockThick = v, Screens::pctF);
		text(c, "Shockwave und Blitzschlag findest du in der Effekt-Auswahl (◀ ▶).", px + 20, py + 342, 0xFF777788);
		// Vorschau-Box mit deinem Skin
		Ui.rr(c, bx, by, bw, bh, 0xCC10101A);
		text(c, "Vorschau", bx + 6, by + 4, 0xFF8888A0);
		boxX = bx;
		boxY = by;
		boxW = bw;
		boxH = bh;
	}

	private int boxX, boxY, boxW, boxH;

	@Override
	protected void afterDraw(DrawContext c, int mouseX, int mouseY, float delta) {
		if (client.player != null && boxW > 0) {
			InventoryScreen.drawEntity(c, real(boxX), real(boxY + 14), real(boxX + boxW), real(boxY + boxH - 6),
				Math.round(58 * s), 0.0625f, (float) mouseX, (float) mouseY, client.player);
		}
		c.getMatrices().pushMatrix();
		c.getMatrices().scale(s, s);
		Fx.drawPreview(c);
		c.getMatrices().popMatrix();
	}

	private void show(int row, float cx, float feetY, float h) {
		int idx = get(row);
		if (idx <= 0 || idx > Fx.DEFS.length) return;
		float mult = row == 2 ? 1.6f : 1f;
		Fx.spawnPreview(Fx.DEFS[idx - 1], cx, feetY, h, mult);
		if (client.player != null) {
			Fx.spawnWorld(Fx.DEFS[idx - 1], client.player, mult);
		}
	}
}
