package net.henrysmod.gui;

import net.henrysmod.GlowArmor;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

/** Leuchtende Rüstung: jede Farbe an deiner eigenen Figur, dazu Lichtschein und Pulsieren. */
public class GlowArmorScreen extends StudioScreen {
	private static final int COLS = 5, TW = 76, TH = 90, GAP = 5;

	public GlowArmorScreen(Screen parent) {
		super("Leuchtende Rüstung", parent);
		pw = 640;
		ph = 344;
	}

	/** Reihenfolge der Kacheln: „Eigene“ ans Ende. */
	@Override
	protected void draw(DrawContext c, float delta) {
		header(c, "Leuchtende Rüstung");
		int x = px + 14, y = py + 44;
		for (int i = 0; i < GlowArmor.STYLES.length; i++) {
			final int f = i;
			int bx = x + i % COLS * (TW + GAP), by = y + i / COLS * (TH + GAP), col = i == GlowArmor.OWN ? cfg.arColor : i == GlowArmor.RAINBOW ? GlowArmor.tint(i) : GlowArmor.STYLES[i].mid();
			tile(c, bx, by, TW, TH, GlowArmor.STYLES[i].name(), cfg.arStyle == i, () -> cfg.arStyle = f);
			if (i > 0) Ui.glowDot(c, bx + TW / 2, by + 38, 86, Ui.alpha(col, 0x60));
		}
		int sx = x + COLS * (TW + GAP) + 9, sw = pw - 28 - COLS * (TW + GAP) - 9, sh = 150;
		stage(c, sx, y, sw, sh, "Mondnacht am Meer", 0x60000008);
		if (cfg.arStyle > 0) Ui.glowDot(c, sx + sw / 2, y + sh / 2, 190, Ui.alpha(cfg.arStyle < GlowArmor.RAINBOW ? GlowArmor.STYLES[cfg.arStyle].mid() : GlowArmor.tint(cfg.arStyle), Math.round(0x30 + 0x70 * cfg.arGlow)));
		c.disableScissor();
		int y2 = y + sh + 10;
		slider(c, "arg", sx, y2, sw, "Lichtschein", 0f, 1f, cfg.arGlow, v -> cfg.arGlow = v, BaseScreen::pct);
		toggle(c, sx, y2 + 27, sw, 19, "Pulsieren", cfg.arPulse, () -> cfg.arPulse = !cfg.arPulse);
		toggle(c, sx, y2 + 50, sw, 19, "Auch bei anderen Spielern", cfg.arOthers, () -> cfg.arOthers = !cfg.arOthers);
		if (cfg.arStyle == GlowArmor.OWN) colorPick(c, sx, y2 + 76, sw, cfg.arColor, v -> cfg.arColor = v & 0xFFFFFF);
		else {
			int ly = y2 + 78;
			for (var line : textRenderer.wrapLines(tx(net.henrysmod.Lang.t("Leuchtet auch nachts. Nur du siehst das, andere sehen deine normale Rüstung.")), sw - 4)) {
				c.drawTextWithShadow(textRenderer, line, sx + 2, ly, 0xFF9C9CB0);
				ly += 10;
			}
		}
	}

	/** Ohne eigene Rüstung zeigt die Vorschau eine aus Diamant. */
	static void dress(PlayerEntityRenderState st, int style) {
		if (st.equippedHeadStack.isEmpty()) st.equippedHeadStack = new ItemStack(Items.DIAMOND_HELMET);
		if (st.equippedChestStack.isEmpty() || st.equippedChestStack.isOf(Items.ELYTRA)) st.equippedChestStack = new ItemStack(Items.DIAMOND_CHESTPLATE);
		if (st.equippedLegsStack.isEmpty()) st.equippedLegsStack = new ItemStack(Items.DIAMOND_LEGGINGS);
		if (st.equippedFeetStack.isEmpty()) st.equippedFeetStack = new ItemStack(Items.DIAMOND_BOOTS);
		GlowArmor.PREVIEW.put(st, style);
	}

	@Override
	protected void afterDraw(DrawContext c, int mouseX, int mouseY, float delta) {
		int x = px + 14, y = py + 44;
		double t = time();
		for (int i = 0; i < GlowArmor.STYLES.length; i++) {
			final int f = i;
			int bx = x + i % COLS * (TW + GAP), by = y + i / COLS * (TH + GAP);
			figure(c, real(bx + 3), real(by + 3), real(bx + TW - 3), real(by + TH - 15), 34 * s, (float) (24 * Math.sin(t * 0.8 + i * 0.7)), 8, 0.97f, st -> dress(st, f));
		}
		int sx = x + COLS * (TW + GAP) + 9, sw = pw - 28 - COLS * (TW + GAP) - 9;
		figure(c, real(sx + 4), real(y + 2), real(sx + sw - 4), real(y + 148), 66 * s, (float) (t * 40 % 360), 8, 0.97f, st -> dress(st, cfg.arStyle));
	}
}
