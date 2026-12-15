package net.henrysmod.gui;

import net.henrysmod.Config;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;

import java.util.ArrayList;
import java.util.List;

/** Zeigt alle Items aus deinem Inventar; Klick wählt den Giveaway-Preis. */
public class InvItemPickerScreen extends BaseScreen {
	public InvItemPickerScreen(Screen parent) {
		super("Preis wählen", parent);
		ph = 250;
	}

	@Override
	protected void draw(DrawContext c, float delta) {
		header(c, "Preis wählen");
		text(c, "Wähle ein Item aus deinem Inventar als Preis:", px + 20, py + 38, 0xFFAAAAB8);
		List<ItemStack> stacks = new ArrayList<>();
		if (client.player != null) {
			PlayerInventory inv = client.player.getInventory();
			for (int i = 0; i < inv.size(); i++) if (!inv.getStack(i).isEmpty()) stacks.add(inv.getStack(i));
		}
		if (stacks.isEmpty()) text(c, "Dein Inventar ist leer.", px + 20, py + 64, 0xFF777788);
		int cell = 26, cols = 14;
		int x0 = px + (pw - cols * cell) / 2, y0 = py + 58;
		ItemStack hover = null;
		for (int i = 0; i < stacks.size(); i++) {
			ItemStack st = stacks.get(i);
			int x = x0 + (i % cols) * cell, y = y0 + (i / cols) * cell;
			boolean hv = hit(x, y, cell - 2, cell - 2);
			Ui.rr(c, x, y, cell - 2, cell - 2, hv ? 0xEE2A2A3A : 0xAA181824);
			c.drawItem(st, x + 4, y + 4);
			c.drawStackOverlay(textRenderer, st, x + 4, y + 4);
			if (hv) hover = st;
			add(x, y, cell - 2, cell - 2, () -> {
				cfg.gaItem = Registries.ITEM.getId(st.getItem()).toString();
				cfg.gaCount = st.getCount();
				Config.save();
				close();
			});
		}
		if (hover != null) centered(c, hover.getName().getString(), px + pw / 2, py + ph - 20, 0xFFFFFFFF);
	}
}
