package net.henrysmod.gui;

import net.henrysmod.TotemAnim;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.Util;

/** Totem Pop: die Animation läuft lautlos im Fenster, daneben Art, Größe, Dauer und Leuchten. */
public class TotemScreen extends BaseScreen {
	private long since = Util.getMeasuringTimeMs();

	public TotemScreen(Screen parent) {
		super("Totem Pop", parent);
		pw = 560;
		ph = 330;
	}

	private void replay() {
		since = Util.getMeasuringTimeMs();
	}

	@Override
	protected void draw(DrawContext c, float delta) {
		header(c, "Totem Pop");
		int x = px + 14, y = py + 44, w = 320, h = 200;
		// kleiner Bildschirm mit laufender Animation
		Ui.shadow(c, x, y, w, h, 10, Ui.alpha(cfg.accent(), 0x60));
		Ui.rgrad(c, x - 2, y - 2, w + 4, h + 4, 12, Ui.alpha(cfg.accent(), 0xC0), Ui.alpha(cfg.accent(), 0x50));
		Ui.rgrad(c, x, y, w, h, 10, 0xFF0A0A12, 0xFF14141E);
		c.enableScissor(x + 3, y + 3, x + w - 3, y + h - 3);
		Backgrounds.drawBg(c, "Sonnenuntergang am Meer", x + 3, y + 3, w - 6, h - 6, Util.getMeasuringTimeMs() / 1000.0);
		Ui.rgrad(c, x, y, w, h, 0, 0x50000000, 0x80000000);
		float t = (Util.getMeasuringTimeMs() - since) / 1000f, len = TotemAnim.seconds();
		if (t > len + 0.6f) replay();
		TotemAnim.draw(c, new ItemStack(Items.TOTEM_OF_UNDYING), t / len, x + w / 2f, y + h / 2f, 0.62f);
		c.disableScissor();
		if (cfg.totemSize <= 0.01f) centered(c, "Animation ist aus", x + w / 2, y + h / 2 - 4, 0xFFFFFFFF);
		Ui.rrad(c, x + 10, y + h - 12, w - 20, 3, 1, 0x50FFFFFF);
		Ui.rrad(c, x + 10, y + h - 12, Math.max(2, Math.round((w - 20) * Math.min(1f, t / len))), 3, 1, cfg.accent());

		int rx = x + w + 12, rw = pw - w - 40;
		panel(c, rx, y, rw, h, "Animation");
		int n = TotemAnim.STYLES.length, bw = (rw - 26) / 2;
		for (int i = 0; i < n; i++) {
			final int f = i;
			int bx = rx + 10 + i % 2 * (bw + 6), by = y + 28 + i / 2 * 25, ww = i == n - 1 && n % 2 == 1 ? rw - 20 : bw;
			Runnable r = () -> {
				cfg.totemStyle = f;
				replay();
			};
			if (Math.floorMod(cfg.totemStyle, n) == i) primary(c, bx, by, ww, 20, TotemAnim.STYLES[i], r);
			else btn(c, bx, by, ww, 20, TotemAnim.STYLES[i], r);
		}
		toggle(c, rx + 10, y + 136, rw - 20, 22, "Ohne Ton", cfg.totemSilent, () -> cfg.totemSilent = !cfg.totemSilent);
		btn(c, rx + 10, y + 166, rw - 20, 22, "Nochmal abspielen", this::replay);

		int sy = y + h + 10, sw = (pw - 28 - 56) / 3;
		panel(c, x, sy, pw - 28, 44, null);
		slider(c, "totem", x + 14, sy + 11, sw, "Größe", 0f, 1.5f, cfg.totemSize, v -> cfg.totemSize = v, Screens::pctF);
		slider(c, "ttime", x + 28 + sw, sy + 11, sw, "Dauer", 0.6f, 3f, cfg.totemTime, v -> cfg.totemTime = v, v -> String.format(java.util.Locale.ROOT, "%.1f s", v));
		slider(c, "tglow", x + 42 + 2 * sw, sy + 11, sw, "Leuchten", 0f, 1f, cfg.totemGlow, v -> cfg.totemGlow = v, Screens::pctF);
		centeredFit(c, "„Ohne Ton“ macht nur deinen eigenen Totem-Pop stumm. Die Totems der anderen hörst du weiter.", px + pw / 2, py + ph - 20, pw - 30, 0xFF8080A0);
	}
}
