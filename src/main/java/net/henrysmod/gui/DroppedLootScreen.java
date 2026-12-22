package net.henrysmod.gui;

import net.henrysmod.LootRender;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.Util;

/** Dropped Loot: wie Items auf dem Boden aussehen, mit Vorschau. */
public class DroppedLootScreen extends BaseScreen {
	private static final ItemStack[] ITEMS = {new ItemStack(Items.BREAD), new ItemStack(Items.DIAMOND), new ItemStack(Items.NETHERITE_SWORD), new ItemStack(Items.ELYTRA)};
	private static final int[] RANK = {0, 1, 2, 3};
	private static final String[] WHICH = {"Aus", "Besondere", "Alle"}, NAME = {"Aus", "Beim Hinsehen", "Immer"};

	public DroppedLootScreen(Screen parent) {
		super("Dropped Loot", parent);
		pw = 490;
		ph = 290;
	}

	@Override
	protected void draw(DrawContext c, float delta) {
		header(c, "Dropped Loot");
		int hover = -1, w = 206;
		for (int i = 0; i < LootRender.STYLES.length; i++) {
			int x = px + 14, y = py + 42 + i * 32, h = 28;
			final int m = i;
			boolean sel = cfg.lootStyle == i, hv = hit(x, y, w, h);
			if (hv) hover = i;
			if (sel) Ui.rrad(c, x - 2, y - 2, w + 4, h + 4, 8, cfg.accent());
			Ui.rrad(c, x, y, w, h, 7, hv ? 0xF0262636 : 0xF0151520);
			text(c, LootRender.STYLES[i], x + 9, y + 5, 0xFFFFFFFF);
			textFit(c, LootRender.INFO[i], x + 9, y + 16, w - 18, 0xFF9999AA);
			add(x, y, w, h, () -> cfg.lootStyle = m);
		}
		int style = hover >= 0 ? hover : cfg.lootStyle;
		if (style == 2 || style == 3) slider(c, "speed", px + 14, py + 240, w, "Tempo", 0.2f, 2.5f, cfg.lootSpeed, v -> cfg.lootSpeed = v, BaseScreen::pct);

		int bx = px + 232, by = py + 42, vw = pw - 246, vh = 128, hz = by + 58;
		Ui.rrad(c, bx - 2, by - 2, vw + 4, vh + 4, 6, Ui.alpha(cfg.accent(), 0x88));
		WorldScene.draw(c, bx, by, vw, vh, hz);
		double t = Util.getMeasuringTimeMs() / 1000.0;
		int look = -1;
		c.enableScissor(bx, by, bx + vw, by + vh);
		for (int i = 0; i < 4; i++) {
			int x = bx + 34 + i * 58, y = by + (i % 2 == 0 ? 82 : 108);
			if (hit(x - 16, y - 26, 32, 38)) look = i;
			preview(c, i, style, x, y, t);
		}
		c.disableScissor();
		for (int i = 0; i < 4; i++) {
			if (cfg.lootName == 0 || cfg.lootName == 1 && look != i) continue;
			int x = bx + 34 + i * 58, y = by + (i % 2 == 0 ? 82 : 108) - 40;
			String n = ITEMS[i].getName().getString();
			int tw = textRenderer.getWidth(n), xx = Math.max(bx + 3, Math.min(bx + vw - tw - 5, x - tw / 2));
			c.fill(xx - 2, y - 2, xx + tw + 2, y + 9, 0x70000000);
			c.drawTextWithShadow(textRenderer, n, xx, y, LootRender.COLORS[RANK[i]]);
		}

		int y = by + vh + 10, hw = (vw - 6) / 2;
		btn(c, bx, y, hw, 18, "Leuchten: " + WHICH[cfg.lootGlow], () -> cfg.lootGlow = (cfg.lootGlow + 1) % 3);
		btn(c, bx + hw + 6, y, hw, 18, "Strahl: " + WHICH[cfg.lootBeam], () -> cfg.lootBeam = (cfg.lootBeam + 1) % 3);
		btn(c, bx, y + 23, vw, 18, "Name und Anzahl: " + NAME[cfg.lootName], () -> cfg.lootName = (cfg.lootName + 1) % 3);
		toggle(c, bx, y + 46, vw, 18, "Aufploppen beim Fallenlassen", cfg.lootPop, () -> cfg.lootPop = !cfg.lootPop);
		btn(c, bx, y + 69, vw, 18, "Größe der Items ändern", () -> client.setScreen(new ItemPickerScreen(this, ItemPickerScreen.Mode.SCALE)));
	}

	private void preview(DrawContext c, int i, int style, int x, int y, double t) {
		int col = LootRender.COLORS[RANK[i]];
		boolean rare = RANK[i] > 0;
		float yaw = i * 1.7f + 0.6f, bob = 0, sx = 1.7f, sy = 1.7f, tilt = 1f, rot = 0, up = 13;
		double sp = t * cfg.lootSpeed;
		switch (style) {
			case 1 -> {
				tilt = WorldScene.TILT + 0.08f;
				rot = yaw;
				up = 1;
			}
			case 4 -> {
				rot = -0.45f + (i % 2) * 0.8f;
				tilt = 0.8f;
				up = 8;
			}
			case 0, 2 -> {
				double a = style == 0 ? t + yaw : sp * 0.9 + yaw;
				sx *= Math.max(0.15f, Math.abs((float) Math.cos(a)));
				bob = (float) Math.sin((style == 0 ? t * 2 : sp * 1.7) + yaw) * (style == 0 ? 3.5f : 1.8f);
				up = 17;
			}
			case 3 -> {
				bob = (float) Math.sin(sp * 1.7 + yaw) * 1.8f;
				up = 16;
			}
			default -> sx *= 0.6f + 0.4f * Math.abs((float) Math.cos(yaw));
		}
		WorldScene.shadow(c, x, y, 26, 0.9f);
		if (cfg.lootGlow == 2 || cfg.lootGlow == 1 && rare) {
			c.getMatrices().pushMatrix();
			c.getMatrices().translate(x, y);
			c.getMatrices().scale(1f, WorldScene.TILT);
			Ui.glowDot(c, 0, 0, 52, Ui.alpha(col, rare ? 190 : 90));
			c.getMatrices().popMatrix();
		}
		if (cfg.lootBeam == 2 || cfg.lootBeam == 1 && rare) {
			int h = 40 + RANK[i] * 8;
			c.fillGradient(x - 4, y - h, x + 4, y, Ui.alpha(col, 0), Ui.alpha(col, 0x60));
			c.fillGradient(x - 1, y - h, x + 1, y, Ui.alpha(col, 0), Ui.alpha(0xFFFFFFFF, 0xB0));
		}
		WorldScene.item(c, ITEMS[i], x, y - up - bob, sx, sy, tilt, rot);
	}
}
