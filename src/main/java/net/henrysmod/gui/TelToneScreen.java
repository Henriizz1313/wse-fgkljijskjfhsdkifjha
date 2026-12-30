package net.henrysmod.gui;

import net.henrysmod.Config;
import net.henrysmod.PhoneSound;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;

import java.util.function.IntConsumer;

/** Klingelton und Ton beim Auflegen aussuchen; ein Klick spielt ihn gleich vor. */
public class TelToneScreen extends BaseScreen {
	public TelToneScreen(Screen parent) {
		super("Töne", parent);
		pw = 224;
		ph = 404;
	}

	@Override
	protected void draw(DrawContext c, float delta) {
		header(c, "Töne");
		text(c, "Wenn dich jemand anruft", px + 14, py + 40, 0xFFFFFFFF);
		grid(c, py + 54, PhoneSound.RINGS, cfg.telRing, i -> {
			cfg.telRing = i;
			Config.save();
			PhoneSound.ring(false);
		});
		text(c, "Wenn aufgelegt wird", px + 14, py + 196, 0xFFFFFFFF);
		grid(c, py + 210, PhoneSound.HANGS, cfg.telHang, i -> {
			cfg.telHang = i;
			Config.save();
			PhoneSound.hang();
		});
		slider(c, "ringvol", px + 14, py + 306, pw - 28, "Lautstärke", 0, 1, cfg.telRingVol, v -> cfg.telRingVol = v, BaseScreen::pct);
		centeredFit(c, "Anklicken spielt den Ton vor", px + pw / 2, py + 340, pw - 28, 0xFFA0A0B4);
	}

	private void grid(DrawContext c, int y0, String[][] l, int cur, IntConsumer pick) {
		int w = (pw - 34) / 2;
		for (int i = 0; i < l.length; i++) {
			int n = i, x = px + 14 + i % 2 * (w + 6), y = y0 + i / 2 * 26;
			if (Math.floorMod(cur, l.length) == i) primary(c, x, y, w, 21, l[i][1], 0xFF34C759, () -> pick.accept(n));
			else btn(c, x, y, w, 21, l[i][1], () -> pick.accept(n));
		}
	}
}
