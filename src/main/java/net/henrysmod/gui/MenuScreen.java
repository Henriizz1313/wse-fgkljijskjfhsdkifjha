package net.henrysmod.gui;

import net.henrysmod.Config;
import net.henrysmod.Themes;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.Util;

public class MenuScreen extends BaseScreen {
	public MenuScreen() {
		super("Henriizz Mod", null);
		pw = 460;
		ph = 336;
	}

	@Override
	protected void draw(DrawContext c, float delta) {
		Themes.Theme th = Themes.get(cfg.theme);
		String a = "Henriizz";
		String b = " Mod";
		float scale = 2.6f;
		int wa = textRenderer.getWidth(a);
		int wb = textRenderer.getWidth(b);
		float total = (wa + wb) * scale;
		float t = (Util.getMeasuringTimeMs() % 4000L) / 4000f;
		c.getMatrices().pushMatrix();
		c.getMatrices().translate(px + pw / 2f - total / 2f, py + 12f);
		c.getMatrices().scale(scale, scale);
		int cx = 0;
		for (int i = 0; i < a.length(); i++) {
			String ch = String.valueOf(a.charAt(i));
			float k = (float) (Math.sin((t + i * 0.12f) * Math.PI * 2) * 0.5 + 0.5);
			c.drawTextWithShadow(textRenderer, ch, cx, 0, Ui.lerp(th.accent(), th.accent2(), k));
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

		int tw = 104, th2 = 58, gap = 8;
		int x0 = px + (pw - (4 * tw + 3 * gap)) / 2;
		int y0 = py + 62;
		int[] xs = {x0, x0 + (tw + gap), x0 + 2 * (tw + gap), x0 + 3 * (tw + gap)};
		int[] ys = {y0, y0 + th2 + 6, y0 + 2 * (th2 + 6)};

		iconKind = 0;
		tile(c, xs[0], ys[0], tw, th2, null, "Drop", "Protection", () -> client.setScreen(new ItemPickerScreen(this, ItemPickerScreen.Mode.LOCK)));
		tile(c, xs[1], ys[0], tw, th2, new ItemStack(Items.DIAMOND), "Dropped", "Loot", () -> client.setScreen(new DroppedLootScreen(this)));
		tile(c, xs[2], ys[0], tw, th2, new ItemStack(Items.NETHER_STAR), "Effects", null, () -> client.setScreen(new EffectsScreen(this)));
		tile(c, xs[3], ys[0], tw, th2, new ItemStack(Items.DIAMOND_SWORD), "Handheld", "Items Size", () -> client.setScreen(new HandheldScreen(this)));

		tile(c, xs[0], ys[1], tw, th2, new ItemStack(Items.EMERALD), "Dropped Item", "Scale", () -> client.setScreen(new ItemPickerScreen(this, ItemPickerScreen.Mode.SCALE)));
		tile(c, xs[1], ys[1], tw, th2, new ItemStack(Items.TOTEM_OF_UNDYING), "Totem Pop", "Size", () -> client.setScreen(new TotemScreen(this)));
		tile(c, xs[2], ys[1], tw, th2, new ItemStack(Items.ENDER_EYE), "InvSee", "Summary", () -> client.setScreen(new InvSeeScreen(this)));
		tile(c, xs[3], ys[1], tw, th2, new ItemStack(Items.CHEST), "Inventory", "Save", () -> client.setScreen(new InventorySaveScreen(this)));

		tile(c, xs[0], ys[2], tw, th2, new ItemStack(Items.IRON_SWORD), "Clean", "Hit", () -> client.setScreen(new ItemPickerScreen(this, ItemPickerScreen.Mode.CLEAN)));
		iconKind = 1;
		tile(c, xs[1], ys[2], tw, th2, null, "Giveaways", null, () -> client.setScreen(new GiveawayScreen(this)));
		iconKind = 0;
		tile(c, xs[2], ys[2], tw, th2, new ItemStack(Items.PAINTING), "Rounded", "UI", () -> client.setScreen(new RoundedScreen(this)));
		tile(c, xs[3], ys[2], tw, th2, new ItemStack(Items.JUKEBOX), "Sound", "Mixer", () -> client.setScreen(new SoundMixerScreen(this)));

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
		btn(c, px + 310, by, 140, 20, "Design  " + th.name(), () -> client.setScreen(new ThemeScreen(this)));
		centered(c, "Henriizz Mod · v1.1.0", px + pw / 2, py + ph - 16, 0xFF8888A0);
	}
}
