package net.henrysmod.gui;

import net.henrysmod.Config;
import net.henrysmod.PickupAnim;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.Util;

/** Item Pickup Animation: Auswahl mit Live-Vorschau. */
public class PickupScreen extends BaseScreen {
	private static final ItemStack ITEM = new ItemStack(Items.DIAMOND);
	private static final ItemStack PLAYER = new ItemStack(Items.PLAYER_HEAD);
	private final double[] out = new double[3];

	public PickupScreen(Screen parent) {
		super("Item Pickup Animation", parent);
		pw = 480;
		ph = 300;
	}

	private int lifeOf(int anim) {
		if (anim == 0) return 3;
		if (anim == 9) return 2;
		return Math.max(2, Math.min(30, cfg.pickupTicks));
	}

	@Override
	protected void draw(DrawContext c, float delta) {
		header(c, "Item Pickup Animation");
		text(c, "Wie aufgehobene Items zu dir fliegen:", px + 16, py + 38, 0xFFAAAAB8);
		int bw = 104, bh = 18;
		for (int i = 0; i < PickupAnim.NAMES.length; i++) {
			int x = px + 16 + (i % 2) * (bw + 6), y = py + 52 + (i / 2) * (bh + 5);
			final int idx = i;
			boolean sel = cfg.pickupAnim == i;
			if (sel) Ui.rrad(c, x - 2, y - 2, bw + 4, bh + 4, 8, 0xFF5EE6B4);
			btn(c, x, y, bw, bh, PickupAnim.NAMES[i], () -> {
				cfg.pickupAnim = idx;
				Config.save();
			});
		}
		int sy = py + 52 + 6 * (bh + 5) + 4;
		if (cfg.pickupAnim != 0 && cfg.pickupAnim != 9) {
			slider(c, "ticks", px + 16, sy, 2 * bw + 6, "Flugdauer", 3, 20, cfg.pickupTicks,
				v -> cfg.pickupTicks = Math.round(v), v -> String.format("%.2f s", Math.round(v) / 20f));
		} else {
			text(c, cfg.pickupAnim == 0 ? "Flugdauer: wie Minecraft (0,15 s)" : "Flugdauer: 0,10 s", px + 16, sy + 4, 0xFF8888A0);
		}

		// Vorschau
		int bx = px + 248, by = py + 52, bw2 = pw - 264, bh2 = 168;
		Ui.rrad(c, bx, by, bw2, bh2, 8, 0xFF10101A);
		Ui.outline(c, bx, by, bw2, bh2, Ui.alpha(cfg.accent(), 0x66));
		text(c, "Vorschau (Zeitlupe)", bx + 8, by + 6, 0xFF8888A0);
		int gy = by + bh2 - 26;
		c.fill(bx + 8, gy + 8, bx + bw2 - 8, gy + 9, 0x40FFFFFF);
		int anim = cfg.pickupAnim;
		int life = lifeOf(anim);
		double fly = life / 20.0 * 3.0, pause = 0.7;
		double t = (Util.getMeasuringTimeMs() / 1000.0) % (fly + pause);
		double k = bw2 - 84;
		int sx0 = bx + 22, sy0 = gy;
		for (int j = 14; j >= 0; j--) {
			double p = (t - j * 0.025) / fly;
			if (p < 0 || p > 1) continue;
			double[] q = at(anim, p);
			int qx = (int) (sx0 + (q[0] + q[2] * 0.35) * k), qy = (int) (sy0 - (q[1] + q[2] * 0.35) * k * 0.75);
			if (j == 0) c.drawItem(ITEM, qx - 8, qy - 8);
			else Ui.dot(c, qx, qy, Math.max(2, 6 - j / 3), Ui.alpha(cfg.accent(), Math.max(0x10, 0xA0 - j * 10)));
		}
		if (t > fly) c.drawItem(ITEM, sx0 - 8, sy0 - 8);
		c.getMatrices().pushMatrix();
		c.getMatrices().translate((float) (sx0 + k) - 12, (float) (sy0 - 0.35 * k * 0.75) - 12);
		c.getMatrices().scale(1.5f, 1.5f);
		c.drawItem(PLAYER, 0, 0);
		c.getMatrices().popMatrix();
		centered(c, PickupAnim.INFO[Math.max(0, Math.min(PickupAnim.INFO.length - 1, anim))], bx + bw2 / 2, by + bh2 + 8, 0xFFFFFFFF);
		centered(c, "Gilt für alle Items, die du (oder andere) aufheben.", px + pw / 2, py + ph - 18, 0xFF77778C);
	}

	private double[] at(int anim, double p) {
		if (anim == 0) p = p * p;
		PickupAnim.pos(anim, p, 0, 0, 0, 1, 0.35, 0, out);
		return out;
	}
}
