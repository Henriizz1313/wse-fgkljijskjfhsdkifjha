package net.henrysmod.gui;

import net.henrysmod.Config;
import net.henrysmod.Themes;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;

/** Design der Mod wählen: jede Karte zeigt ihre Szene live. Darunter der Glas-Modus für alle Designs. */
public class ThemeScreen extends BaseScreen {
	private static final int COLS = 3, CW = 184, CH = 80, GAP = 8, LH = 3 * (CH + GAP) - GAP;
	private float scroll, anim;

	public ThemeScreen(Screen parent) {
		super("Design", parent);
		pw = 14 + COLS * (CW + GAP) - GAP + 14;
		ph = 44 + LH + 10 + 30 + 32 + 10;
	}

	private float maxScroll() {
		return Math.max(0, (Themes.ALL.length + COLS - 1) / COLS * (CH + GAP) - GAP - LH);
	}

	@Override
	protected void onScroll(double v) {
		scroll = Math.max(0, Math.min(maxScroll(), scroll - (float) v * (CH + GAP) / 2));
	}

	@Override
	protected void draw(DrawContext c, float delta) {
		header(c, "Design");
		int x0 = px + 14, y0 = py + 44, lw = pw - 28;
		anim = glide(anim, scroll);
		boolean inside = hit(x0, y0, lw, LH);
		c.enableScissor(x0 - 4, y0 - 4, x0 + lw + 4, y0 + LH + 4);
		for (int i = 0; i < Themes.ALL.length; i++) {
			int x = x0 + i % COLS * (CW + GAP), y = y0 + i / COLS * (CH + GAP) - Math.round(anim);
			if (y + CH < y0 || y > y0 + LH) continue;
			Ui.solid = true;
			card(c, i, x, y, inside ? hover(x, y, CW, CH) : 0);
			Ui.solid = false;
			final int idx = i;
			if (inside) addSelf(x, Math.max(y, y0), CW, CH, () -> {
				cfg.theme = idx;
				Config.save();
			});
		}
		c.disableScissor();
		scrollbar(c, x0 + lw + 5, y0, LH, anim, maxScroll());
		int by = y0 + LH + 12, half = (lw - 16) / 2;
		toggle(c, x0, by + 2, half, 22, "Szene über den ganzen Bildschirm", cfg.themeFx, () -> cfg.themeFx = !cfg.themeFx);
		slider(c, "amount", x0 + half + 20, by, half - 8, "Menge der Teilchen", 0.2f, 2f, cfg.themeAmount, v -> cfg.themeAmount = v, Screens::pctF);
		// Glas-Modus: gilt für jedes Design und alle Menüs
		int gy = by + 32, q = (lw - 24) / 3;
		toggle(c, x0, gy + 2, q, 22, "Glas-Modus", cfg.glassMode, () -> cfg.glassMode = !cfg.glassMode);
		if (cfg.glassMode) {
			slider(c, "glass", x0 + q + 14, gy, q - 4, "Durchsichtigkeit", 0f, 1f, cfg.glassClear, v -> cfg.glassClear = v, Screens::pctF);
			toggle(c, x0 + 2 * q + 24, gy + 2, q, 22, "Spiel dahinter unscharf", cfg.glassBlur, () -> cfg.glassBlur = !cfg.glassBlur);
		} else textFit(c, "Alle Menüs werden durchsichtig wie Glas, bei jedem Design", x0 + q + 14, gy + 9, 2 * q - 4, 0xFF9090A6);
	}

	private void card(DrawContext c, int i, int x, int y, float k) {
		Themes.Theme th = Themes.ALL[i];
		boolean sel = Math.floorMod(cfg.theme, Themes.ALL.length) == i;
		if (sel || k > 0) Ui.shadow(c, x, y, CW, CH, 8, Ui.alpha(th.accent(), sel ? 0xB0 : Math.round(0x70 * k)));
		Ui.rgrad(c, x - 1, y - 1, CW + 2, CH + 2, 11, sel ? th.accent() : Ui.alpha(th.accent(), Math.round(0x60 + 0x80 * k)), sel ? th.accent2() : Ui.alpha(th.accent2(), Math.round(0x30 + 0x60 * k)));
		Ui.rgrad(c, x, y, CW, CH, 10, 0xFF000000 | Ui.lerp(th.bg(), th.accent(), 0.16f), 0xFF000000 | th.bg());
		Ui.decorate(c, x + 3, y + 3, CW - 6, CH - 6, th, true);
		// kleines Menü in den Farben des Designs
		int mx0 = x + 38, mw = CW - 76, my0 = y + 14;
		Ui.rgrad(c, mx0 - 1, my0 - 1, mw + 2, 36, 7, Ui.alpha(th.accent(), 0xD0), Ui.alpha(th.accent2(), 0x70));
		Ui.rgrad(c, mx0, my0, mw, 34, 6, 0xF0000000 | Ui.lerp(th.bg(), 0xFF20202E, 0.4f) & 0xFFFFFF, 0xF0000000 | th.bg() & 0xFFFFFF);
		centered(c, "Henriizz Mod", x + CW / 2, my0 + 5, th.accent());
		int bw = (mw - 18) / 2;
		Ui.rgrad(c, mx0 + 6, my0 + 19, bw, 10, 4, Ui.lerp(th.accent(), 0xFFFFFFFF, 0.15f), Ui.lerp(th.accent(), 0xFF000000, 0.3f));
		Ui.rgrad(c, mx0 + 12 + bw, my0 + 19, bw, 10, 4, Ui.alpha(th.accent2(), 0x90), Ui.alpha(th.accent2(), 0x50));
		// Name auf dunklem Verlauf, damit er immer lesbar ist
		Ui.rgrad(c, x + 1, y + CH - 32, CW - 2, 31, 9, 0x40000000, 0xD0000000);
		centeredFit(c, th.name() + (sel ? " ✔" : ""), x + CW / 2, y + CH - 26, CW - 12, 0xFFFFFFFF);
		centeredFit(c, th.info(), x + CW / 2, y + CH - 14, CW - 12, 0xFFB8B8C8);
	}
}
