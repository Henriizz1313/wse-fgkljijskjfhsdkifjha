package net.henrysmod.gui;

import net.henrysmod.Config;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;

/** Drop Protection: dein Inventar mit Schlössern, Schloss-Größe, Hotbar-Anzeige und Items hinzufügen. */
public class DropProtectionScreen extends BaseScreen {
	public DropProtectionScreen(Screen parent) {
		super("Drop Protection", parent);
		ph = 300;
	}

	@Override
	protected void draw(DrawContext c, float delta) {
		header(c, "Drop Protection");
		text(c, "Klick auf ein Item sperrt/entsperrt es", px + 20, py + 36, 0xFFAAAAB8);
		int gx = px + 20, gy = py + 52, cell = 22;
		Ui.rr(c, gx - 4, gy - 4, 9 * cell + 8, 4 * cell + 14, 0xAA10101A);
		if (client.player != null) {
			PlayerInventory inv = client.player.getInventory();
			for (int i = 0; i < 36; i++) {
				int slot = i < 27 ? 9 + i : i - 27;
				int x = gx + (i % 9) * cell, y = gy + (i / 9) * cell + (i >= 27 ? 6 : 0);
				Ui.rr(c, x, y, cell - 2, cell - 2, 0x66000000);
				ItemStack st = inv.getStack(slot);
				if (st.isEmpty()) continue;
				c.drawItem(st, x + 2, y + 2);
				c.drawStackOverlay(textRenderer, st, x + 2, y + 2);
				if (Config.isLocked(st)) Ui.lockScaled(c, x + cell - 13, y, cfg.lockScale);
				if (hit(x, y, cell - 2, cell - 2)) tooltipStack = st;
				add(x, y, cell - 2, cell - 2, () -> {
					String id = Registries.ITEM.getId(st.getItem()).toString();
					if (!cfg.lockedItems.remove(id)) cfg.lockedItems.add(id);
					Config.save();
				});
			}
		}
		int rx = px + 240;
		slider(c, "lock", rx, py + 52, 200, "Schloss-Größe", 0.5f, 2.0f, cfg.lockScale, v -> cfg.lockScale = v, Screens::pctF);
		// Vorschau des Schlosses in der gewählten Größe
		Ui.rr(c, rx, py + 84, 200, 60, 0xAA10101A);
		Ui.rr(c, rx + 88, py + 96, 24, 24, 0x66000000);
		Ui.lockScaled(c, rx + 101, py + 96, cfg.lockScale);
		toggle(c, rx, py + 154, 200, 20, "Schloss in der Hotbar anzeigen", cfg.lockHotbar, () -> cfg.lockHotbar = !cfg.lockHotbar);
		btn(c, rx, py + 182, 200, 22, "Items hinzufügen", () -> client.setScreen(new ItemPickerScreen(this, ItemPickerScreen.Mode.LOCK)));
		// alle gesperrten Items, auch die nicht im Inventar liegen
		int ly = gy + 4 * cell + 22, cols = 9, rows = 5;
		text(c, "Gesperrt: " + cfg.lockedItems.size() + (cfg.lockedItems.isEmpty() ? "" : "  ·  Klick = entsperren"), gx, ly, 0xFFAAAAB8);
		int i = 0;
		for (String id : new java.util.ArrayList<>(cfg.lockedItems)) {
			if (i >= cols * rows) break;
			var ident = net.minecraft.util.Identifier.tryParse(id);
			if (ident == null || !Registries.ITEM.containsId(ident)) continue;
			ItemStack st = new ItemStack(Registries.ITEM.get(ident));
			int x = gx + i % cols * cell, y = ly + 13 + i / cols * (cell - 2);
			Ui.rr(c, x, y, cell - 2, cell - 4, 0x66000000);
			c.drawItem(st, x + 2, y + 1);
			if (hit(x, y, cell - 2, cell - 4)) tooltipStack = st;
			add(x, y, cell - 2, cell - 4, () -> {
				cfg.lockedItems.remove(id);
				Config.save();
			});
			i++;
		}
	}
}
