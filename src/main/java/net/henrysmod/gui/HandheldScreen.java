package net.henrysmod.gui;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

public class HandheldScreen extends BaseScreen {
	public HandheldScreen(Screen parent) {
		super("Handheld Items Size", parent);
		ph = 290;
	}

	@Override
	protected void draw(DrawContext c, float delta) {
		header(c, "Handheld Items Size");
		text(c, "Größe der Items in deinen Händen (Ich-Perspektive)", px + 20, py + 38, 0xFFAAAAB8);
		slider(c, "main", px + 30, py + 66, pw - 60, "Main Hand", 0.1f, 1.5f, cfg.handMain, v -> cfg.handMain = v, Screens::pctF);
		slider(c, "off", px + 30, py + 106, pw - 60, "Offhand", 0.1f, 1.5f, cfg.handOff, v -> cfg.handOff = v, Screens::pctF);
		// Vorschau: so groß sind die Items im Bild
		int bx = px + 30, by = py + 142, bw = pw - 60, bh = 104;
		Ui.rrad(c, bx - 1, by - 1, bw + 2, bh + 2, 9, Ui.alpha(cfg.accent(), 0x60));
		c.enableScissor(bx, by, bx + bw, by + bh);
		c.fillGradient(bx, by, bx + bw, by + bh * 6 / 10, 0xFF6FA8E0, 0xFFBFDDF2);
		c.fillGradient(bx, by + bh * 6 / 10, bx + bw, by + bh, 0xFF6FA24C, 0xFF3F6A2E);
		hand(c, new ItemStack(Items.TOTEM_OF_UNDYING), bx + 70, by + bh - 16, cfg.handOff);
		hand(c, new ItemStack(Items.DIAMOND_SWORD), bx + bw - 70, by + bh - 16, cfg.handMain);
		c.fill(bx + bw / 2 - 4, by + bh / 2, bx + bw / 2 + 5, by + bh / 2 + 1, 0xC0FFFFFF);
		c.fill(bx + bw / 2, by + bh / 2 - 4, bx + bw / 2 + 1, by + bh / 2 + 5, 0xC0FFFFFF);
		c.disableScissor();
		text(c, "Offhand", bx + 6, by + 5, 0xFFFFFFFF);
		text(c, "Main Hand", bx + bw - 6 - textRenderer.getWidth("Main Hand"), by + 5, 0xFFFFFFFF);
		btn(c, px + pw / 2 - 60, py + 256, 120, 20, "Auf 100% zurück", () -> {
			cfg.handMain = 1f;
			cfg.handOff = 1f;
		});
	}

	private void hand(DrawContext c, ItemStack st, int x, int y, float k) {
		c.getMatrices().pushMatrix();
		c.getMatrices().translate(x, y);
		c.getMatrices().scale(5.2f * k, 5.2f * k);
		c.drawItem(st, -8, -12);
		c.getMatrices().popMatrix();
	}
}
