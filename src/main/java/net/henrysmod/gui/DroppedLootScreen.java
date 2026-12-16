package net.henrysmod.gui;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.Util;

public class DroppedLootScreen extends BaseScreen {
	private static final String[] NAMES = {"Standard", "Flach (2D)", "Statisch", "Nur drehen", "Fast Items (schräg)"};
	private static final String[] DESC = {
		"Items drehen sich und schweben wie in Vanilla",
		"Items liegen flach wie ein Blatt Papier auf dem Boden",
		"Items stehen ruhig da, ohne Schweben und Drehen",
		"Items drehen sich, schweben aber nicht",
		"Items liegen normal da, nur leicht schräg gekippt"
	};

	public DroppedLootScreen(Screen parent) {
		super("Dropped Loot", parent);
		ph = 260;
	}

	@Override
	protected void draw(DrawContext c, float delta) {
		header(c, "Dropped Loot");
		text(c, "Wie sollen Items auf dem Boden aussehen?", px + 20, py + 38, 0xFFAAAAB8);
		int hovered = -1;
		for (int i = 0; i < NAMES.length; i++) {
			int y = py + 56 + i * 38;
			int x = px + 20, w = 250, h = 32;
			boolean sel = cfg.lootMode == i;
			boolean hv = hit(x, y, w, h);
			if (hv) hovered = i;
			if (sel) Ui.rr(c, x - 1, y - 1, w + 2, h + 2, cfg.accent());
			Ui.rr(c, x, y, w, h, hv ? 0xEE262636 : 0xEE13131D);
			text(c, NAMES[i], x + 10, y + 6, 0xFFFFFFFF);
			String d = DESC[i];
			if (textRenderer.getWidth(d) > w - 20) d = d.substring(0, Math.min(d.length(), 38)) + "…";
			text(c, d, x + 10, y + 18, 0xFF9999AA);
			if (sel) text(c, "✔", x + w - 16, y + 12, cfg.accent());
			final int m = i;
			add(x, y, w, h, () -> cfg.lootMode = m);
		}
		// Vorschau (Maus über einem Modus zeigt diesen, sonst der gewählte)
		int mode = hovered >= 0 ? hovered : cfg.lootMode;
		int bx = px + 290, by = py + 56, bw = 150, bh = 184;
		Ui.rr(c, bx, by, bw, bh, 0xCC10101A);
		text(c, "Vorschau", bx + 6, by + 5, 0xFF8888A0);
		int groundY = by + bh - 40;
		Ui.rr(c, bx + 10, groundY, bw - 20, 6, 0xFF3A2E22);
		c.fill(bx + 10, groundY, bx + bw - 10, groundY + 1, 0xFF6B5638);
		double t = Util.getMeasuringTimeMs() / 1000.0;
		float spin = (float) Math.abs(Math.cos(t * 1.6));
		spin = Math.max(0.12f, spin);
		float cxp = bx + bw / 2f;
		ItemStack st = new ItemStack(Items.DIAMOND_SWORD);
		c.getMatrices().pushMatrix();
		switch (mode) {
			case 0 -> {
				float bob = (float) (Math.sin(t * 2.2) * 5);
				c.getMatrices().translate(cxp, groundY - 38 + bob);
				c.getMatrices().scale(4f * spin, 4f);
			}
			case 1 -> {
				c.getMatrices().translate(cxp, groundY - 8);
				c.getMatrices().scale(4f, 1.1f);
			}
			case 2 -> {
				c.getMatrices().translate(cxp, groundY - 36);
				c.getMatrices().scale(4f, 4f);
			}
			case 3 -> {
				c.getMatrices().translate(cxp, groundY - 36);
				c.getMatrices().scale(4f * spin, 4f);
			}
			default -> {
				c.getMatrices().translate(cxp, groundY - 18);
				c.getMatrices().scale(4f, 2.4f);
			}
		}
		c.drawItem(st, -8, -8);
		c.getMatrices().popMatrix();
	}
}
