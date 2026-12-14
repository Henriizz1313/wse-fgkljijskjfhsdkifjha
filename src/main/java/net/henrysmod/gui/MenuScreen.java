package net.henrysmod.gui;

import net.henrysmod.Config;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.Util;
import net.minecraft.util.math.MathHelper;

public class MenuScreen extends BaseScreen {
	public MenuScreen() {
		super("Henriizz Mod", null);
		pw = 460;
		ph = 252;
	}

	@Override
	protected void draw(DrawContext c, float delta) {
		// ---- Titel: "Henriizz" mit Farbverlauf + "Mod" in Weiß ----
		String a = "Henriizz";
		String b = " Mod";
		float scale = 2.6f;
		int wa = textRenderer.getWidth(a);
		int wb = textRenderer.getWidth(b);
		float total = (wa + wb) * scale;
		float t = (Util.getMeasuringTimeMs() % 6000L) / 6000f;
		c.getMatrices().pushMatrix();
		c.getMatrices().translate(px + pw / 2f - total / 2f, py + 12f);
		c.getMatrices().scale(scale, scale);
		int cx = 0;
		for (int i = 0; i < a.length(); i++) {
			String ch = String.valueOf(a.charAt(i));
			float hue = (t + i * 0.09f) % 1f;
			int col = 0xFF000000 | MathHelper.hsvToRgb(0.72f + 0.2f * (float) Math.sin((hue) * Math.PI * 2), 0.65f, 1f);
			c.drawTextWithShadow(textRenderer, ch, cx, 0, col);
			cx += textRenderer.getWidth(ch);
		}
		c.drawTextWithShadow(textRenderer, b, cx, 0, 0xFFFFFFFF);
		c.getMatrices().popMatrix();

		String cr = "Credits: ";
		int cw = textRenderer.getWidth(cr + "Henriizz");
		int cxs = px + pw / 2 - cw / 2;
		text(c, cr, cxs, py + 46, 0xFFAAAAB8);
		text(c, "Henriizz", cxs + textRenderer.getWidth(cr), py + 46, cfg.accent());

		btn(c, px + pw - 30, py + 10, 20, 20, "×", () -> client.setScreen(null));

		// ---- Kacheln ----
		int tw = 104, th = 62, gap = 8;
		int x0 = px + (pw - (4 * tw + 3 * gap)) / 2;
		int y0 = py + 64;
		tile(c, x0, y0, tw, th, null, "Drop", "Protection", () -> client.setScreen(new ItemPickerScreen(this, ItemPickerScreen.Mode.LOCK)));
		tile(c, x0 + (tw + gap), y0, tw, th, new ItemStack(Items.DIAMOND), "Dropped", "Loot", () -> client.setScreen(new DroppedLootScreen(this)));
		tile(c, x0 + 2 * (tw + gap), y0, tw, th, new ItemStack(Items.NETHER_STAR), "Effects", null, () -> client.setScreen(new EffectsScreen(this)));
		tile(c, x0 + 3 * (tw + gap), y0, tw, th, new ItemStack(Items.DIAMOND_SWORD), "Handheld", "Items Size", () -> client.setScreen(new HandheldScreen(this)));
		int y1 = y0 + th + gap;
		tile(c, x0, y1, tw, th, new ItemStack(Items.EMERALD), "Dropped Item", "Scale", () -> client.setScreen(new ItemPickerScreen(this, ItemPickerScreen.Mode.SCALE)));
		tile(c, x0 + (tw + gap), y1, tw, th, new ItemStack(Items.TOTEM_OF_UNDYING), "Totem Pop", "Size", () -> client.setScreen(new TotemScreen(this)));
		tile(c, x0 + 2 * (tw + gap), y1, tw, th, new ItemStack(Items.ENDER_EYE), "InvSee", "Summary", () -> client.setScreen(new InvSeeScreen(this)));
		// vierte Kachel der zweiten Reihe: Platzhalter-Info
		Ui.rr(c, x0 + 3 * (tw + gap), y1, tw, th, 0x6613131D);
		centered(c, "Inventory Save", x0 + 3 * (tw + gap) + tw / 2, y1 + th / 2 - 8, 0xFF55556A);
		centered(c, "(entfernt)", x0 + 3 * (tw + gap) + tw / 2, y1 + th / 2 + 4, 0xFF55556A);

		// ---- untere Leiste ----
		int by = py + ph - 44;
		btn(c, px + 10, by, 140, 20, "Scale  " + pct(cfg.uiScale), () -> {
			int idx = 0;
			for (int i = 0; i < Config.UI_SCALES.length; i++) if (Math.abs(Config.UI_SCALES[i] - cfg.uiScale) < 0.01f) idx = i;
			cfg.uiScale = Config.UI_SCALES[(idx + 1) % Config.UI_SCALES.length];
			Config.save();
			client.setScreen(new MenuScreen());
		});
		btn(c, px + 155, by, 150, 20, "Mod enabled · " + (cfg.enabled ? "ON" : "OFF"), () -> {
			cfg.enabled = !cfg.enabled;
			Config.save();
		});
		btn(c, px + 310, by, 140, 20, "Design  " + Config.ACCENT_NAMES[Math.floorMod(cfg.theme, Config.ACCENT_NAMES.length)], () -> {
			cfg.theme = (cfg.theme + 1) % Config.ACCENTS.length;
			Config.save();
		});
		centered(c, "Henriizz Mod · v1.0.0", px + pw / 2, py + ph - 16, 0xFF8888A0);
	}
}
