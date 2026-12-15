package net.henrysmod.gui;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.text.Text;

public class RoundedScreen extends BaseScreen {
	public RoundedScreen(Screen parent) {
		super("Rounded UI", parent);
		ph = 270;
	}

	@Override
	protected void draw(DrawContext c, float delta) {
		header(c, "Rounded UI");
		text(c, "Runde Kanten für eckige Menüs", px + 20, py + 38, 0xFFAAAAB8);
		slider(c, "rad", px + 20, py + 64, 210, "Rundung", 0f, 10f, cfg.roundRadius, v -> cfg.roundRadius = v,
			v -> Math.round(v) + " px");
		toggle(c, px + 20, py + 100, 210, 20, "ESC-Menü Buttons", cfg.roundMenu, () -> cfg.roundMenu = !cfg.roundMenu);
		toggle(c, px + 20, py + 126, 210, 20, "Alle Menü-Buttons", cfg.roundAllButtons, () -> cfg.roundAllButtons = !cfg.roundAllButtons);
		toggle(c, px + 20, py + 152, 210, 20, "Hotbar-Slots", cfg.roundHotbar, () -> cfg.roundHotbar = !cfg.roundHotbar);
		text(c, "Die Vorschau rechts ändert sich mit dem Regler.", px + 20, py + 190, 0xFF777788);

		// Vorschau
		int bx = px + 246, by = py + 60, bw = 198, bh = 190;
		Ui.rr(c, bx, by, bw, bh, 0xCC10101A);
		text(c, "Vorschau", bx + 6, by + 5, 0xFF8888A0);
		float r = cfg.roundRadius;
		RoundedUi.button(c, textRenderer, bx + 14, by + 24, bw - 28, 20, Text.literal("Zurück zum Spiel"), false, true, r);
		RoundedUi.button(c, textRenderer, bx + 14, by + 50, bw - 28, 20, Text.literal("Optionen..."), true, true, r);
		RoundedUi.button(c, textRenderer, bx + 14, by + 76, bw - 28, 20, Text.literal("Speichern und beenden"), false, true, r);
		int hx = bx + (bw - 9 * 20) / 2, hy = by + 126;
		Ui.rrad(c, hx - 3, hy - 2, 186, 24, r + 2, 0xB0101014);
		ItemStack[] demo = {new ItemStack(Items.DIAMOND_SWORD), new ItemStack(Items.GOLDEN_APPLE), new ItemStack(Items.ENDER_PEARL)};
		for (int i = 0; i < 9; i++) {
			int sx = hx + i * 20 + 1;
			boolean sel = i == 1;
			Ui.rrad(c, sx, hy, 18, 18, r, sel ? Ui.alpha(cfg.accent(), 0xB0) : 0x66000000);
			if (sel) Ui.outline(c, sx - 1, hy - 1, 20, 20, 0xFFFFFFFF);
			if (i < 3) c.drawItem(demo[i], sx + 1, hy + 1);
		}
	}
}
