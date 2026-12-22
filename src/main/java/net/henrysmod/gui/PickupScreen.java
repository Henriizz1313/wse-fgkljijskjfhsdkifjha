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
	private static final ItemStack[] ITEMS = {new ItemStack(Items.DIAMOND), new ItemStack(Items.GOLDEN_APPLE), new ItemStack(Items.ENDER_PEARL), new ItemStack(Items.NETHERITE_SWORD)};
	private static final ItemStack PLAYER = new ItemStack(Items.PLAYER_HEAD);
	private final PickupAnim.Pose o = new PickupAnim.Pose();
	private int shown = -1;
	private long since;

	public PickupScreen(Screen parent) {
		super("Item Pickup Animation", parent);
		pw = 490;
		ph = 290;
	}

	@Override
	protected void draw(DrawContext c, float delta) {
		header(c, "Item Pickup Animation");
		int sel = PickupAnim.selected(), hover = -1;
		int bw = 100, bh = 24;
		for (int i = 0; i < PickupAnim.ALL.length; i++) {
			int x = px + 14 + (i % 2) * (bw + 6), y = py + 42 + (i / 2) * (bh + 5);
			final int idx = i;
			if (hit(x, y, bw, bh)) hover = i;
			if (sel == i) Ui.rrad(c, x - 2, y - 2, bw + 4, bh + 4, 8, cfg.accent());
			btn(c, x, y, bw, bh, PickupAnim.ALL[i].name(), () -> {
				cfg.pickupStyle = idx;
				since = Util.getMeasuringTimeMs();
				Config.save();
			});
		}
		int sy = py + 42 + 6 * (bh + 5) + 6, w = 2 * bw + 6;
		slider(c, "time", px + 14, sy, w, "Flugdauer", 0.25f, 1.2f, cfg.pickupTime, v -> cfg.pickupTime = v,
			v -> sel == 0 ? "0,15 s" : String.format("%.2f s", v * PickupAnim.ALL[sel].time()));
		toggle(c, px + 14, sy + 28, w, 18, "Leucht-Schweif", cfg.pickupTrail, () -> cfg.pickupTrail = !cfg.pickupTrail);

		// Vorschau: Animation unter der Maus, sonst die gewählte
		int anim = hover >= 0 ? hover : sel;
		if (anim != shown) {
			shown = anim;
			since = Util.getMeasuringTimeMs();
		}
		int bx = px + 232, by = py + 42, vw = pw - 246, vh = 188, hz = by + 96;
		Ui.rrad(c, bx - 2, by - 2, vw + 4, vh + 4, 6, Ui.alpha(cfg.accent(), 0x88));
		WorldScene.draw(c, bx, by, vw, vh, hz);
		double fly = PickupAnim.life(anim) / 20.0 * 1.8, wait = 0.55;
		double t = (Util.getMeasuringTimeMs() - since) / 1000.0, cyc = fly + 2 * wait;
		int round = (int) (t / cyc);
		t = t % cyc - wait;
		double p = t / fly;
		int x0 = bx + 40, y0 = by + vh - 44, k = 112;
		float ex = x0 + k, ey = y0 - 8;
		c.enableScissor(bx, by, bx + vw, by + vh);
		WorldScene.shadow(c, ex, ey + 14, 44, 0.8f);
		boolean trail = cfg.pickupTrail && PickupAnim.ALL[anim].trail() != null;
		// Kopf des Spielers; Items, die ihn umkreisen, verschwinden kurz dahinter
		boolean behind = false;
		if (p >= 0 && p <= 1) {
			PickupAnim.at(anim, p, 0, 0, 0, 1, 0.45, 0, o);
			behind = o.z > 0.05;
		}
		if (!behind) head(c, ex, ey);
		if (p > 0 && p <= 1) {
			for (int j = 16; j >= 1; j--) {
				double q = p - j * 0.014;
				if (q <= 0) continue;
				PickupAnim.at(anim, q, 0, 0, 0, 1, 0.45, 0, o);
				Ui.glowDot(c, sx(x0, k), sy(y0, k), (trail ? 15 : 9) - j / 2, Ui.alpha(trail ? 0xFFFFE9A0 : 0xFFFFFFFF, (trail ? 200 : 70) - j * (trail ? 11 : 4)));
			}
		}
		if (p < 1) {
			PickupAnim.at(anim, Math.max(0, p), 0, 0, 0, 1, 0.45, 0, o);
			WorldScene.shadow(c, (float) (x0 + o.x * k), (float) (y0 + 9 - o.z * k * 0.45), 22 * o.scale, 0.8f);
			float s = 1.6f * o.scale * (float) (1 - o.z * 0.18), in = p < 0 ? (float) Math.min(1, (t + wait) / 0.2) : 1f;
			// Drehung um die Hochachse sieht von vorne wie Zusammendrücken aus
			float turn = Math.max(0.18f, Math.abs((float) Math.cos(o.spin)));
			WorldScene.item(c, ITEMS[Math.floorMod(round, ITEMS.length)], sx(x0, k), sy(y0, k), s * turn * in / (float) Math.sqrt(o.squash), s * o.squash * in, 1f, 0f);
		}
		if (behind) head(c, ex, ey);
		c.disableScissor();
		if (p > 1) {
			String plus = "+1";
			int up = (int) Math.min(12, (p - 1) * fly * 40);
			text(c, plus, (int) ex + 14, (int) ey - 28 - up, 0xFF9CFF9C);
		}
		centeredFit(c, PickupAnim.ALL[anim].info(), bx + vw / 2, by + vh + 10, vw, 0xFFFFFFFF);
		centeredFit(c, "Zeitlupe · Maus über einen Namen = ansehen", bx + vw / 2, by + vh + 24, vw, 0xFF77778C);
	}

	private int sx(int x0, int k) {
		return (int) Math.round(x0 + o.x * k + o.z * 10);
	}

	private int sy(int y0, int k) {
		return (int) Math.round(y0 - o.y * k * 0.8 - o.z * k * 0.45);
	}

	private void head(DrawContext c, float x, float y) {
		WorldScene.item(c, PLAYER, x, y - 10, 2.6f, 2.6f, 1f, 0f);
	}
}
