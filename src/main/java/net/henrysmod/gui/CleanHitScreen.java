package net.henrysmod.gui;

import net.henrysmod.CleanHit;
import net.henrysmod.Config;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.Util;

/** Clean Hit: fertige Schläge, Regler und eine Vorschau, die in Dauerschleife schlägt. */
public class CleanHitScreen extends BaseScreen {
	private static final net.minecraft.item.Item[] SHOW = {Items.DIAMOND_SWORD, Items.NETHERITE_AXE, Items.MACE, Items.OBSIDIAN, Items.END_CRYSTAL};
	private int show;
	private boolean slow;

	public CleanHitScreen(Screen parent) {
		super("Clean Hit", parent);
		pw = 500;
		ph = 316;
	}

	private static boolean near(float a, float b) {
		return Math.abs(a - b) < 0.011f;
	}

	@Override
	protected void draw(DrawContext c, float delta) {
		header(c, "Clean Hit");
		stage(c, px + 14, py + 44, 220, 180);
		int x = px + 248, w = pw - 262;
		// fertige Schläge
		int n = CleanHit.PRESETS.length, bw = (w - (n - 1) * 4) / n;
		for (int i = 0; i < n; i++) {
			CleanHit.Preset p = CleanHit.PRESETS[i];
			int bx = x + i * (bw + 4);
			Runnable r = () -> {
				cfg.chPush = p.push();
				cfg.chSwing = p.swing();
				cfg.chDip = p.dip();
				cfg.chMs = p.ms();
				Config.save();
			};
			if (near(cfg.chPush, p.push()) && near(cfg.chSwing, p.swing()) && near(cfg.chDip, p.dip()) && cfg.chMs == p.ms()) primary(c, bx, py + 44, bw, 20, p.name(), r);
			else btn(c, bx, py + 44, bw, 20, p.name(), r);
		}
		panel(c, x, py + 72, w, 152, "Selber einstellen");
		int sx = x + 14, sw = w - 28;
		slider(c, "push", sx, py + 96, sw, "Nach vorne stoßen", 0f, 2f, cfg.chPush, v -> cfg.chPush = v, BaseScreen::pct);
		slider(c, "swing", sx, py + 127, sw, "Nach vorne schwingen", 0f, 2f, cfg.chSwing, v -> cfg.chSwing = v, BaseScreen::pct);
		slider(c, "dip", sx, py + 158, sw, "Kurz nach unten", 0f, 2f, cfg.chDip, v -> cfg.chDip = v, BaseScreen::pct);
		slider(c, "ms", sx, py + 189, sw, "Dauer", 100f, 450f, cfg.chMs, v -> cfg.chMs = Math.round(v / 10f) * 10, v -> Math.round(v) + " ms");

		int hw = (pw - 28 - 12) / 2, y = py + 234;
		toggle(c, px + 14, y, hw, 22, "Ohne Nachsinken nach dem Schlag", cfg.chNoSink, () -> cfg.chNoSink = !cfg.chNoSink);
		toggle(c, px + 26 + hw, y, hw, 22, "Für alle Items", cfg.cleanAll, () -> cfg.cleanAll = !cfg.cleanAll);
		if (!cfg.cleanAll) btn(c, px + 26 + hw, y + 28, hw, 20, "Items auswählen (" + cfg.cleanHit.size() + ")", () -> client.setScreen(new ItemPickerScreen(this, ItemPickerScreen.Mode.CLEAN)));
		else textFit(c, "Gilt für alles, was du in der Hand hältst.", px + 32 + hw, y + 34, hw - 8, 0xFF9090A6);
		btn(c, px + 14, y + 28, hw, 20, slow ? "Vorschau: Zeitlupe" : "Vorschau: normal", () -> slow = !slow);
		centeredFit(c, "Nur du siehst die Bewegung. Schaden und Reichweite bleiben gleich.", px + pw / 2, py + ph - 20, pw - 30, 0xFF8080A0);
	}

	/** Vorschau: links Minecraft, rechts Clean Hit, beide schlagen gleichzeitig. */
	private void stage(DrawContext c, int x, int y, int w, int h) {
		Ui.card(c, x, y, w, h, 12, 0f);
		int half = w / 2;
		Ui.glowDot(c, x + half + half / 2, y + 96, 130, Ui.alpha(cfg.accent(), 0x58));
		Ui.rgrad(c, x + half, y + 14, 1, h - 48, 0, 0x08FFFFFF, 0x38FFFFFF);
		centered(c, "Minecraft", x + half / 2, y + 10, 0xFF9A9AAE);
		centered(c, "Clean Hit", x + half + half / 2, y + 10, 0xFFFFFFFF);
		float speed = slow ? 0.22f : 1f;
		float t = (Util.getMeasuringTimeMs() * speed) % 820f;
		ItemStack st = client.player != null && !client.player.getMainHandStack().isEmpty() && show < 0 ? client.player.getMainHandStack() : new ItemStack(SHOW[Math.max(0, show)]);
		boolean block = st.getItem() instanceof BlockItem;
		c.enableScissor(x + 2, y + 22, x + w - 2, y + h - 30);
		// Minecraft: Bogen quer durchs Bild
		float mp = Math.min(1f, t / 300f), arc = (float) Math.sin(Math.sqrt(mp) * Math.PI), sq = (float) Math.sin(mp * mp * Math.PI);
		hand(c, st, x + half / 2f + 14 - arc * 34, y + 100 - (float) Math.sin(Math.sqrt(mp) * Math.PI * 2) * 12 + sq * 8, 1 - 0.12f * sq, -arc * 1.25f, 0xC0);
		float p = t / Math.max(60, cfg.chMs), r = CleanHit.reach(p, 0), d = CleanHit.dip(p), turn = r * cfg.chSwing * (block ? 0.35f : 1f);
		if (r > 0.25f) Ui.glowDot(c, x + half + half / 2 - 14, y + 74, Math.round(90 * r), Ui.alpha(0xFFFFFF, Math.round(0x38 * r)));
		hand(c, st, x + half + half / 2f + 8 - 10 * r * cfg.chPush, y + 98 - 11 * r * cfg.chPush + 13 * d * cfg.chDip, 1 - 0.17f * r * cfg.chPush, -0.62f * turn, 0xFF);
		c.disableScissor();
		int bs = 20, bx = x + (w - (SHOW.length * (bs + 4) - 4)) / 2, by = y + h - 27;
		for (int i = 0; i < SHOW.length; i++) {
			final int f = i;
			float hk = hover(bx, by, bs, bs);
			Ui.card(c, bx, by, bs, bs, 6, i == show ? 1f : hk);
			c.drawItem(new ItemStack(SHOW[i]), bx + 2, by + 2);
			addSelf(bx, by, bs, bs, () -> show = f);
			bx += bs + 4;
		}
	}

	private void hand(DrawContext c, ItemStack st, float cx, float cy, float k, float rot, int alpha) {
		c.getMatrices().pushMatrix();
		c.getMatrices().translate(cx, cy);
		c.getMatrices().scale(4.6f * k, 4.6f * k);
		// Drehpunkt am Griff (unten rechts vom Item gesehen)
		c.getMatrices().translate(-5f, 5f);
		c.getMatrices().rotate(rot);
		c.getMatrices().translate(5f, -5f);
		c.drawItem(st, -8, -8);
		c.getMatrices().popMatrix();
	}
}
