package net.henrysmod.gui;

import net.henrysmod.TotemAnim;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

public class TotemScreen extends BaseScreen {
	public TotemScreen(Screen parent) {
		super("Totem Pop Size", parent);
		ph = 180;
	}

	@Override
	protected void draw(DrawContext c, float delta) {
		header(c, "Totem Pop Size");
		text(c, "Größe der Totem-Animation auf dem Bildschirm (0% = aus)", px + 20, py + 38, 0xFFAAAAB8);
		slider(c, "totem", px + 30, py + 70, pw - 60, "Größe", 0.0f, 1.0f, cfg.totemSize, v -> cfg.totemSize = v, Screens::pctF);
		btn(c, px + pw / 2 - 80, py + 120, 160, 22, "Totem Pop zeigen", () -> TotemAnim.start(new ItemStack(Items.TOTEM_OF_UNDYING)));
	}

	@Override
	public void render(DrawContext c, int mouseX, int mouseY, float delta) {
		super.render(c, mouseX, mouseY, delta);
		TotemAnim.render(c, width, height);
	}
}
