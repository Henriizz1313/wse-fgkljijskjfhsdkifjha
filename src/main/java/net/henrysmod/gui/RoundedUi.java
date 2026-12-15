package net.henrysmod.gui;

import net.henrysmod.Config;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;

/** Gerundete Varianten von Buttons und der Hotbar. */
public final class RoundedUi {
	public static void button(DrawContext c, TextRenderer tr, int x, int y, int w, int h, net.minecraft.text.Text label,
							  boolean hovered, boolean active, float r) {
		int accent = Config.get().accent();
		Ui.rrad(c, x - 1, y - 1, w + 2, h + 2, r + 1, hovered && active ? accent : 0xCC000000);
		int bg = !active ? 0xFF1A1A20 : hovered ? 0xFF3A3A4C : 0xFF2A2A36;
		Ui.rrad(c, x, y, w, h, r, bg);
		c.drawCenteredTextWithShadow(tr, label, x + w / 2, y + (h - 8) / 2, active ? 0xFFFFFFFF : 0xFF777777);
	}

	/** Ersatz für die Vanilla-Hotbar. */
	public static void hotbar(DrawContext c) {
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.player == null) return;
		float r = Config.get().roundRadius;
		int accent = Config.get().accent();
		int w = c.getScaledWindowWidth(), h = c.getScaledWindowHeight();
		int x0 = w / 2 - 91, y0 = h - 22;
		PlayerInventory inv = mc.player.getInventory();
		Ui.rrad(c, x0 - 3, y0 - 2, 182 + 6, 24, r + 2, 0xB0101014);
		for (int i = 0; i < 9; i++) {
			int sx = x0 + i * 20 + 1;
			boolean sel = i == inv.getSelectedSlot();
			Ui.rrad(c, sx, y0, 18, 18, r, sel ? Ui.alpha(accent, 0xB0) : 0x66000000);
			if (sel) Ui.outline(c, sx - 1, y0 - 1, 20, 20, 0xFFFFFFFF);
			ItemStack st = inv.getStack(i);
			if (!st.isEmpty()) {
				c.drawItem(st, sx + 1, y0 + 1);
				c.drawStackOverlay(mc.textRenderer, st, sx + 1, y0 + 1);
			}
		}
		ItemStack off = mc.player.getOffHandStack();
		if (!off.isEmpty()) {
			int ox = x0 - 26;
			Ui.rrad(c, ox, y0, 18, 18, r, 0x80101014);
			c.drawItem(off, ox + 1, y0 + 1);
			c.drawStackOverlay(mc.textRenderer, off, ox + 1, y0 + 1);
		}
	}
}
