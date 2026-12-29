package net.henrysmod.gui;

import net.henrysmod.Config;
import net.henrysmod.HitFx;
import net.henrysmod.PopCause;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.util.Util;

/** Effekte: alle Effekte als Karten mit Vorschau, rechts läuft der gewählte an deiner Figur. */
public class EffectsScreen extends BaseScreen {
	private static final String[] TABS = {"Schlag", "Mace-Schlag", "Kill", "Totem-Pop"};
	private static final int CW = 92, CH = 92, GAP = 6, COLS = 4;
	/** Totem-Pop: wodurch (Reihenfolge wie in PopCause). */
	private static final String[] POPS = {"Crystal", "Schwert", "Mace", "Sonstiges"};
	private static final String[] POP_INFO = {"Totem-Pop durch einen Endkristall", "Totem-Pop durch einen Spieler mit Schwert, Axt oder Faust", "Totem-Pop durch einen Mace-Schlag", "Alles andere: Anker, TNT, Pfeile, Sturz, Feuer"};
	private static int tab, pop;
	private float scroll, anim;
	private int over = -1;
	private long shownSince;
	private int shownIdx = -1;

	public EffectsScreen(Screen parent) {
		super("Effects", parent);
		pw = 640;
		ph = 378;
	}

	private int get() {
		return tab == 0 ? cfg.fxHit : tab == 1 ? cfg.fxMace : tab == 2 ? cfg.fxKill : cfg.totemFx(pop);
	}

	private void set(int v) {
		if (tab == 0) cfg.fxHit = v;
		else if (tab == 1) cfg.fxMace = v;
		else if (tab == 2) cfg.fxKill = v;
		else if (pop == PopCause.CRYSTAL) cfg.fxPopCrystal = v;
		else if (pop == PopCause.SWORD) cfg.fxPopSword = v;
		else if (pop == PopCause.MACE) cfg.fxPopMace = v;
		else cfg.fxTotem = v;
		shownIdx = -1;
		Config.save();
	}

	/** Beim Totem-Pop braucht die Auswahl der Ursache oben Platz. */
	private int extra() {
		return tab == 3 ? 42 : 0;
	}

	private int maxScroll() {
		int rows = (HitFx.DEFS.length + 1 + COLS - 1) / COLS;
		return Math.max(0, rows * (CH + GAP) - GAP - 290 + extra());
	}

	@Override
	protected void onScroll(double v) {
		scroll = Math.max(0, Math.min(maxScroll(), scroll - (float) v * 49));
	}

	@Override
	protected void draw(DrawContext c, float delta) {
		header(c, "Effects");
		int x0 = px + 14, y0 = py + 74 + extra(), w = COLS * (CW + GAP) - GAP, h = 290 - extra();
		tabs(c, x0 + 2, py + 44, 20, TABS, tab, i -> {
			tab = i;
			shownIdx = -1;
			scroll = Math.min(scroll, maxScroll());
		});
		if (tab == 3) {
			tabs(c, x0 + 2, py + 72, 20, POPS, pop, i -> {
				pop = i;
				shownIdx = -1;
			});
			textFit(c, POP_INFO[pop], x0 + 4, py + 100, w - 8, 0xFFA8A8BC);
		}
		anim = glide(anim, scroll);
		double now = Util.getMeasuringTimeMs() / 1000.0;
		over = -1;
		boolean inside = hit(x0, y0, w, h);
		c.enableScissor(x0 - 3, y0 - 2, x0 + w + 3, y0 + h + 2);
		for (int i = 0; i <= HitFx.DEFS.length; i++) {
			int x = x0 + i % COLS * (CW + GAP), y = y0 + i / COLS * (CH + GAP) - Math.round(anim);
			if (y + CH < y0 || y > y0 + h) continue;
			boolean hv = inside && hit(x, y, CW, CH), sel = get() == i;
			if (hv) over = i;
			if (sel) Ui.shadow(c, x, y, CW, CH, 7, Ui.alpha(cfg.accent(), 0xA0));
			Ui.card(c, x, y, CW, CH, 10, sel ? 1f : inside ? hover(x, y, CW, CH) : 0f);
			if (i == 0) {
				Ui.dot(c, x + CW / 2, y + 36, 34, 0x50FFFFFF);
				Ui.dot(c, x + CW / 2, y + 36, 29, 0xFF1A1A26);
				Ui.rrad(c, x + CW / 2 - 9, y + 35, 18, 3, 1, 0x90FFFFFF);
			} else {
				float t = hv || sel ? HitFx.loop(i, now, 0.5f) : HitFx.DEFS[i - 1].time() * 0.36f;
				c.enableScissor(x + 2, Math.max(y0, y + 2), x + CW - 2, Math.max(y0, Math.min(y0 + h, y + CH - 18)));
				Ui.glowDot(c, x + CW / 2, y + 44, 84, Ui.alpha(HitFx.DEFS[i - 1].c1(), 0x30));
				HitFx.preview(c, i, t, x + CW / 2f, y + 64, 24, 0);
				c.disableScissor();
			}
			centeredFit(c, i == 0 ? "Aus" : HitFx.DEFS[i - 1].name(), x + CW / 2, y + CH - 14, CW - 8, sel ? 0xFFFFFFFF : 0xFFC8C8D6);
			if (hv) {
				final int f = i;
				addSelf(x, y, CW, CH, () -> set(f));
			}
		}
		c.disableScissor();
		scrollbar(c, x0 + w + 5, y0, h, anim, maxScroll());

		int rx = px + 420, rw = pw - 434;
		sx = rx;
		sy = py + 44;
		sw = rw;
		int idx = over >= 0 ? over : get();
		Ui.card(c, sx, sy, sw, SH, 12, 0f);
		Ui.rgrad(c, sx + 3, sy + SH - 58, sw - 6, 55, 9, 0x00FFFFFF, 0x16FFFFFF);
		if (idx != shownIdx) {
			shownIdx = idx;
			shownSince = Util.getMeasuringTimeMs();
		}
		int y = sy + SH + 8, half = (rw - 12) / 2;
		slider(c, "fxs", rx, y, half, "Größe", 0.4f, 2f, cfg.fxSize, v -> cfg.fxSize = v, Screens::pctF);
		slider(c, "fxt", rx + half + 12, y, half, "Tempo", 0.4f, 2f, cfg.fxSpeed, v -> cfg.fxSpeed = v, Screens::pctF);
		slider(c, "fxa", rx, y + 27, half, "Deckkraft", 0.1f, 1f, cfg.fxAlpha, v -> cfg.fxAlpha = v, Screens::pctF);
		slider(c, "fxd", rx + half + 12, y + 27, half, "Menge", 0.2f, 1f, cfg.fxDensity, v -> cfg.fxDensity = v, Screens::pctF);
		toggle(c, rx, y + 54, rw, 18, "Eigene Farbe", cfg.fxColor != 0, () -> cfg.fxColor = cfg.fxColor != 0 ? 0 : cfg.accent() & 0xFFFFFF | 0x010000);
		if (cfg.fxColor != 0) colorPick(c, rx, y + 77, rw, cfg.fxColor, v -> cfg.fxColor = Math.max(1, v & 0xFFFFFF));
		else textFit(c, "Originalfarben des Effekts", rx + 6, y + 80, rw - 12, 0xFF8080A0);
	}

	private static final int SH = 196;
	private int sx, sy, sw;

	@Override
	protected void afterDraw(DrawContext c, int mouseX, int mouseY, float delta) {
		int idx = shownIdx, feet = sy + SH - 42, unit = 50;
		float t = HitFx.loop(idx, (Util.getMeasuringTimeMs() - shownSince) / 1000.0, 0.7f);
		c.getMatrices().pushMatrix();
		c.getMatrices().scale(s, s);
		c.enableScissor(sx + 2, sy + 2, sx + sw - 2, sy + SH - 2);
		HitFx.preview(c, idx, t, sx + sw / 2f, feet, unit, 1);
		c.disableScissor();
		c.getMatrices().popMatrix();
		if (client.player != null) {
			int cy = feet - Math.round(unit * 0.9f);
			InventoryScreen.drawEntity(c, real(sx + 4), real(cy - 80), real(sx + sw - 4), real(cy + 80), Math.round(unit * s), 0f, mouseX, mouseY, client.player);
		}
		c.getMatrices().pushMatrix();
		c.getMatrices().scale(s, s);
		c.enableScissor(sx + 2, sy + 2, sx + sw - 2, sy + SH - 2);
		HitFx.preview(c, idx, t, sx + sw / 2f, feet, unit, 2);
		c.disableScissor();
		centered(c, HitFx.nameOf(idx), sx + sw / 2, sy + 9, 0xFFFFFFFF);
		if (idx > 0) centeredFit(c, HitFx.DEFS[idx - 1].info(), sx + sw / 2, sy + SH - 16, sw - 14, 0xFFA8A8BC);
		c.getMatrices().popMatrix();
	}
}
