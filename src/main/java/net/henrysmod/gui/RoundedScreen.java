package net.henrysmod.gui;

import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;

import java.util.Locale;

/** Rounded UI: oben deine echte Hotbar vorher und nachher, unten Regler und Schalter. */
public class RoundedScreen extends BaseScreen {
	private static final Item[] DEMO = {Items.DIAMOND_SWORD, Items.END_CRYSTAL, Items.OBSIDIAN, Items.GOLDEN_APPLE, Items.ENDER_PEARL, Items.TOTEM_OF_UNDYING};

	public RoundedScreen(Screen parent) {
		super("Rounded UI", parent);
		pw = 600;
		ph = 366;
	}

	private static float half(float v) {
		return Math.round(v * 2) / 2f;
	}

	private static String px(float v) {
		return v < 0.5f ? "eckig" : String.format(Locale.ROOT, "%.1f", v);
	}

	@Override
	protected void draw(DrawContext c, float delta) {
		header(c, "Rounded UI");
		int x = px + 14, w = pw - 28, y = py + 44;
		stage(c, x, y, w, 148);
		int half = (w - 10) / 2, y2 = y + 158;
		panel(c, x, y2, half, 150, "Hotbar");
		slider(c, "hot", x + 14, y2 + 26, half - 28, "Rundung", 0f, 11f, cfg.roundHotRadius, v -> cfg.roundHotRadius = half(v), RoundedScreen::px);
		toggle(c, x + 12, y2 + 54, half - 24, 20, "Hotbar runden", cfg.roundHotbar, () -> cfg.roundHotbar = !cfg.roundHotbar);
		toggle(c, x + 12, y2 + 78, half - 24, 20, "Auswahl-Rahmen runden", cfg.roundSelect, () -> cfg.roundSelect = !cfg.roundSelect);
		toggle(c, x + 12, y2 + 102, half - 24, 20, "Jeden Slot einzeln runden", cfg.roundSlots, () -> cfg.roundSlots = !cfg.roundSlots);
		centeredFit(c, "Farben und Muster bleiben genau wie in deinem Pack", x + half / 2, y2 + 131, half - 20, 0xFF8888A0);
		int x2 = x + half + 10;
		panel(c, x2, y2, half, 150, "Knöpfe");
		slider(c, "rad", x2 + 14, y2 + 26, half - 28, "Rundung", 0f, 10f, cfg.roundRadius, v -> cfg.roundRadius = half(v), RoundedScreen::px);
		toggle(c, x2 + 12, y2 + 54, half - 24, 20, "Knöpfe im ESC-Menü", cfg.roundMenu, () -> cfg.roundMenu = !cfg.roundMenu);
		toggle(c, x2 + 12, y2 + 78, half - 24, 20, "Knöpfe überall in Minecraft", cfg.roundAllButtons, () -> cfg.roundAllButtons = !cfg.roundAllButtons);
		toggle(c, x2 + 12, y2 + 102, half - 24, 20, "Auch Regler und Textfelder", cfg.roundFields, () -> cfg.roundFields = !cfg.roundFields);
		centeredFit(c, "Auch hier wird nur die Form geändert", x2 + half / 2, y2 + 131, half - 20, 0xFF8888A0);
	}

	private void stage(DrawContext c, int x, int y, int w, int h) {
		Ui.card(c, x, y, w, h, 12, 0f);
		Ui.rgrad(c, x + 3, y + 3, w - 6, h - 6, 9, 0xFF6FA6E8, 0xFFBFDCF5);
		Ui.rgrad(c, x + 3, y + h - 60, w - 6, 57, 9, 0xFF6FAE4C, 0xFF3E7A2E);
		int half = w / 2, sel = (int) (Util.getMeasuringTimeMs() / 900 % 9);
		side(c, x + half / 2, y, 1, "Vorher", sel);
		side(c, x + half + half / 2, y, 2, "Nachher", sel);
		Ui.rrad(c, x + half - 1, y + 14, 2, h - 28, 1, 0x70FFFFFF);
	}

	/** Dieselben Bilder wie im Spiel, einmal eckig und einmal rund. */
	private void side(DrawContext c, int cx, int y, int mode, String title, int sel) {
		int tw = textRenderer.getWidth(tx(title)) + 16;
		Ui.rrad(c, cx - tw / 2, y + 10, tw, 15, 7, mode == 2 ? Ui.alpha(cfg.accent(), 0xE0) : 0xA0101018);
		centered(c, title, cx, y + 14, 0xFFFFFFFF);
		RoundedUi.preview = mode;
		try {
			gui(c, "widget/button", cx - 100, y + 34, 98, 20);
			gui(c, "widget/button_highlighted", cx + 2, y + 34, 98, 20);
			gui(c, "widget/slider", cx - 100, y + 60, 200, 20);
			gui(c, "widget/slider_handle", cx + 46, y + 60, 8, 20);
			// Hotbar etwas größer als im Spiel
			c.getMatrices().pushMatrix();
			c.getMatrices().translate(cx, y + 104);
			c.getMatrices().scale(1.2f, 1.2f);
			gui(c, "hud/hotbar", -91, 0, 182, 22);
			gui(c, "hud/hotbar_selection", -92 + sel * 20, -1, 24, 23);
			for (int i = 0; i < DEMO.length; i++) c.drawItem(new ItemStack(DEMO[i]), -88 + i * 20, 3);
			c.getMatrices().popMatrix();
		} finally {
			RoundedUi.preview = 0;
		}
		centered(c, "Optionen", cx - 51, y + 40, 0xFFFFFFFF);
		centered(c, "Fertig", cx + 51, y + 40, 0xFFFFFFFF);
		centered(c, "Sichtfeld: 90", cx, y + 66, 0xFFFFFFFF);
	}

	private static void gui(DrawContext c, String id, int x, int y, int w, int h) {
		c.drawGuiTexture(RenderPipelines.GUI_TEXTURED, Identifier.ofVanilla(id), x, y, w, h);
	}
}
