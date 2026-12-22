package net.henrysmod.gui;

import net.henrysmod.Config;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;

/** Drop Protection: links dein Inventar, rechts alle Items; ein Klick sperrt oder entsperrt. */
public class DropProtectionScreen extends GridScreen {
	public DropProtectionScreen(Screen parent) {
		super("Drop Protection", parent, 246, 44, 13, 10, "Gesperrt");
		pw = 246 + 13 * CELL + 22 + 14;
		ph = 44 + 10 * CELL + 60 + 14;
	}

	@Override
	protected boolean marked(String id) {
		return cfg.lockedItems.contains(id);
	}

	@Override
	protected void pick(Item it, String id) {
		if (!cfg.lockedItems.remove(id)) cfg.lockedItems.add(id);
		Config.save();
	}

	@Override
	protected void badge(DrawContext c, String id, int x, int y) {
		Ui.lockScaled(c, x + CELL - 11, y - 1, 0.85f);
	}

	@Override
	protected void draw(DrawContext c, float delta) {
		header(c, "Drop Protection");
		grid(c, delta);
		int x = px + 14, w = 222, y = py + 44;
		panel(c, x, y, w, 146, "Dein Inventar");
		String n = cfg.lockedItems.size() + " gesperrt";
		text(c, n, x + w - 10 - textRenderer.getWidth(tx(n)), y + 10, cfg.accent());
		int gx = x + 8, gy = y + 27;
		for (int i = 0; i < 36; i++) slot(c, i < 27 ? 9 + i : i - 27, gx + i % 9 * CELL, gy + i / 9 * CELL + (i >= 27 ? 4 : 0));
		centeredFit(c, "Klick sperrt oder entsperrt ein Item", x + w / 2, y + 131, w - 16, 0xFF8888A0);

		int sy = y + 154, sh = gridH() - 154;
		panel(c, x, sy, w, sh, "Schloss");
		// so sieht es im Inventar aus
		int bx = x + w - 62, by = sy + 12;
		Ui.glowDot(c, bx + 24, by + 24, 90, Ui.alpha(cfg.accent(), 0x40));
		c.getMatrices().pushMatrix();
		c.getMatrices().translate(bx, by);
		c.getMatrices().scale(2.3f, 2.3f);
		cell(c, 0, 0, 21, false, false);
		c.drawItem(new ItemStack(Items.TOTEM_OF_UNDYING), 2, 2);
		Ui.lockScaled(c, 9, 1, cfg.lockScale);
		c.getMatrices().popMatrix();
		slider(c, "lock", x + 12, sy + 34, w - 88, "Größe", 0.5f, 2f, cfg.lockScale, v -> cfg.lockScale = v, Screens::pctF);
		toggle(c, x + 10, sy + sh - 60, w - 20, 22, "Schloss in der Hotbar", cfg.lockHotbar, () -> cfg.lockHotbar = !cfg.lockHotbar);
		toggle(c, x + 10, sy + sh - 32, w - 20, 22, "Hinweis beim Wegwerfen", cfg.lockHint, () -> cfg.lockHint = !cfg.lockHint);
	}

	private void slot(DrawContext c, int slot, int x, int y) {
		PlayerInventory inv = client.player == null ? null : client.player.getInventory();
		ItemStack st = inv == null ? ItemStack.EMPTY : inv.getStack(slot);
		int q = CELL - 2;
		boolean lock = Config.locks(st), hv = !st.isEmpty() && hit(x, y, q, q);
		cell(c, x, y, q, lock, hv);
		if (st.isEmpty()) return;
		c.drawItem(st, x + 2, y + 2);
		c.drawStackOverlay(textRenderer, st, x + 2, y + 2);
		if (lock) Ui.lockScaled(c, x + CELL - 11, y - 1, 0.85f);
		if (hv) tooltipStack = st;
		addSelf(x, y, q, q, () -> {
			ItemStack f = net.henrysmod.Snap.fix(st);
			String id = Registries.ITEM.getId(f.getItem()).toString();
			if (lock) {
				cfg.lockedItems.remove(id);
				cfg.lockedItems.remove(Registries.ITEM.getId(st.getItem()).toString());
			} else cfg.lockedItems.add(id);
			Config.save();
			filter();
		});
	}
}
