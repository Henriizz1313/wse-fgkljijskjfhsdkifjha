package net.henrysmod.gui;

import net.henrysmod.Config;
import net.henrysmod.HitFx;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.Util;

/** Dropped Item Scale: Item wählen, Größe ziehen, daneben liegt es im Vergleich zum normalen Item am Boden. */
public class ItemScaleScreen extends GridScreen {
	private static Item selected = Items.TOTEM_OF_UNDYING;

	public ItemScaleScreen(Screen parent) {
		super("Dropped Item Scale", parent, 14, 44, 13, 10, "Angepasst");
		pw = 14 + 13 * CELL + 22 + 10 + 250 + 14;
		ph = 44 + 10 * CELL + 60 + 14;
	}

	@Override
	protected boolean marked(String id) {
		return cfg.lootScale.containsKey(id);
	}

	@Override
	protected boolean current(Item it) {
		return it == selected;
	}

	@Override
	protected void pick(Item it, String id) {
		selected = it;
	}

	@Override
	protected void draw(DrawContext c, float delta) {
		header(c, "Dropped Item Scale");
		grid(c, delta);
		String id = ItemPickerScreen.idOf(selected);
		int w = 250, x = px + pw - 14 - w, y = py + 44, h = 150;
		float k = cfg.lootScaleFor(id);
		stage(c, x, y, w, h, k);
		int by = y + h + 8, bh = gridH() - h - 8;
		panel(c, x, by, w, bh, selected.getName().getString());
		slider(c, "sel", x + 14, by + 30, w - 28, "Dieses Item", 0.25f, 3f, k, v -> cfg.lootScale.put(id, v), Screens::pctF);
		float[] ps = {0.5f, 1f, 1.5f, 2f, 3f};
		int bw = (w - 28 - 16) / 5;
		for (int i = 0; i < 5; i++) {
			final float p = ps[i];
			int bx = x + 14 + i * (bw + 4);
			if (Math.abs(k - p) < 0.01f) primary(c, bx, by + 56, bw, 17, pct(p), () -> cfg.lootScale.put(id, p));
			else btn(c, bx, by + 56, bw, 17, pct(p), () -> cfg.lootScale.put(id, p));
		}
		slider(c, "all", x + 14, by + 82, w - 28, "Alle anderen Items", 0.25f, 3f, cfg.lootScaleAll, v -> cfg.lootScaleAll = v, Screens::pctF);
		int half = (w - 34) / 2, ry = by + bh - 25;
		btn(c, x + 14, ry, half, 18, "Item zurück", () -> cfg.lootScale.remove(id));
		btn(c, x + 20 + half, ry, half, 18, "Alles zurück", () -> {
			cfg.lootScale.clear();
			cfg.lootScaleAll = 1f;
		});
	}

	/** Boden mit zwei Items: links normal, rechts in deiner Größe. */
	private void stage(DrawContext c, int x, int y, int w, int h, float k) {
		Ui.card(c, x, y, w, h, 12, 0f);
		int ground = y + h - 34;
		c.enableScissor(x + 3, y + 3, x + w - 3, y + h - 3);
		// Holzboden in Fluchtperspektive
		Quads q = new Quads(c, Ui.CIRCLE);
		for (int i = -9; i < 9; i++) {
			int col = Ui.lerp(0xFF4A3826, 0xFF5E4932, ((i * 7 + 70) % 5) / 4f);
			float a = x + w / 2f + i * 17, b = x + w / 2f + i * 40;
			q.free(a, ground - 16, .5f, .5f, Ui.alpha(col, 0x00), b, y + h, .5f, .5f, col, b + 38.5f, y + h, .5f, .5f, col, a + 16.4f, ground - 16, .5f, .5f, Ui.alpha(col, 0x00));
		}
		q.draw();
		int cx1 = x + 52, cx2 = x + 162;
		Ui.tex(c, HitFx.BEAM, cx2 - 14, y + 4, 28, ground - y, 28, ground - y, Ui.alpha(cfg.accent(), 0x48));
		Ui.glowDot(c, cx2, ground - 20, 150, Ui.alpha(cfg.accent(), 0x48));
		item(c, cx1, ground, 1f);
		item(c, cx2, ground, k);
		c.disableScissor();
		centered(c, "Normal", cx1, y + h - 15, 0xFFB0B0C0);
		centered(c, "Deine Größe: " + pct(k), cx2, y + h - 15, 0xFFFFFFFF);
	}

	private void item(DrawContext c, int cx, int ground, float k) {
		double t = Util.getMeasuringTimeMs() / 1000.0;
		float sc = 2f * k, bob = (float) (2.5 + 2.5 * Math.sin(t * 2)) * (0.6f + 0.4f * k);
		int sw = Math.round(26 * k);
		Ui.tex(c, Ui.GLOW, cx - sw, ground - 3 - sw / 4, sw * 2, sw / 2 + 6, sw * 2, sw / 2 + 6, 0xC0000000);
		float turn = selected instanceof BlockItem ? 1f : (float) Math.max(0.12, Math.abs(Math.cos(t * 1.3)));
		c.getMatrices().pushMatrix();
		c.getMatrices().translate(cx, ground - 8 * sc - bob);
		c.getMatrices().scale(sc * turn, sc);
		c.drawItem(new ItemStack(selected), -8, -8);
		c.getMatrices().popMatrix();
	}
}
