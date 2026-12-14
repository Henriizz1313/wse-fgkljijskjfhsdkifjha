package net.henrysmod.gui;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;

public class DroppedLootScreen extends BaseScreen {
	private static final String[] NAMES = {"Standard", "Flach (2D)", "Statisch", "Nur drehen"};
	private static final String[] DESC = {
		"Items drehen sich und schweben wie in Vanilla",
		"Items liegen flach wie ein Blatt Papier auf dem Boden",
		"Items stehen ruhig da, ohne Schweben und ohne Drehen",
		"Items drehen sich, schweben aber nicht"
	};

	public DroppedLootScreen(Screen parent) {
		super("Dropped Loot", parent);
		ph = 230;
	}

	@Override
	protected void draw(DrawContext c, float delta) {
		header(c, "Dropped Loot");
		text(c, "Wie sollen Items auf dem Boden aussehen?", px + 20, py + 38, 0xFFAAAAB8);
		for (int i = 0; i < NAMES.length; i++) {
			int y = py + 56 + i * 38;
			int x = px + 20, w = pw - 40, h = 32;
			boolean sel = cfg.lootMode == i;
			boolean hv = hit(x, y, w, h);
			if (sel) Ui.rr(c, x - 1, y - 1, w + 2, h + 2, cfg.accent());
			Ui.rr(c, x, y, w, h, hv ? 0xEE262636 : 0xEE13131D);
			text(c, NAMES[i], x + 10, y + 6, 0xFFFFFFFF);
			text(c, DESC[i], x + 10, y + 18, 0xFF9999AA);
			if (sel) text(c, "✔", x + w - 18, y + 12, cfg.accent());
			final int m = i;
			add(x, y, w, h, () -> cfg.lootMode = m);
		}
	}
}
