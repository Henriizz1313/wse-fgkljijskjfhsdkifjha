package net.henrysmod.gui;

import net.henrysmod.Config;
import net.henrysmod.Giveaway;
import net.henrysmod.Pay;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Util;

import java.util.List;

/** Giveaway vorbereiten: links der Preis auf der Bühne, rechts die Regeln. */
public class GiveawayScreen extends BaseScreen {
	private static final int GREY = 0xFFA6A6B8, LW = 196;
	private TextFieldWidget fee;
	/** Zuerst den Server aussuchen, außer es läuft schon ein Giveaway. */
	private boolean pick = !Giveaway.active;

	public GiveawayScreen(Screen parent) {
		super("Giveaways", parent);
		pw = 520;
		ph = 324;
	}

	@Override
	protected void setup() {
		if (!pick && !cfg.gaItem.isEmpty()) {
			fee = makeField(px + 238, py + 150, pw - 268, 18, "Gebühr, z.B. 5k oder 2.5m");
			fee.setText(cfg.gaFee);
			fee.setChangedListener(t -> cfg.gaFee = t);
			fee.setFocused(false);
			setFocused(null);
		} else fee = null;
	}

	private void choose(boolean p) {
		pick = p;
		Config.save();
		clearAndInit();
	}

	private void pick() {
		client.setScreen(new InvItemPickerScreen(this));
	}

	@Override
	protected void draw(DrawContext c, float delta) {
		if (pick) {
			navButtons(c);
			serverCards(c, () -> choose(false));
			return;
		}
		header(c, "Giveaways");
		btn(c, px + pw - 142, py + 8, 108, 17, "Server: " + Pay.server(), () -> choose(true));
		if (!cfg.gaBanned.isEmpty()) btn(c, px + 78, py + 8, 84, 17, "Gesperrt: " + cfg.gaBanned.size(), () -> client.setScreen(new GiveawayRunScreen(true)));
		double t = Util.getMeasuringTimeMs() / 1000.0;
		if (cfg.gaItem.isEmpty()) {
			empty(c, t);
			return;
		}
		int y0 = py + 44, ch = 214;
		stage(c, px + 14, y0, LW, ch, t);

		int x = px + 222, w = pw - 236, ix = x + 16, iw = w - 32;
		Ui.card(c, x, y0, w, ch, 10, 0f);
		if (cfg.gaNoTimer) people(c, ix, y0, iw);
		else {
			slider(c, "dur", ix, y0 + 12, iw, "Zeit zum Bezahlen", 10f, 900f, cfg.gaDuration,
				v -> cfg.gaDuration = Math.round(v / 5f) * 5, v -> Math.round(v) / 60 + ":" + String.format("%02d", Math.round(v) % 60) + " min");
			int[] quick = {60, 120, 300, 600};
			String[] ql = {"1 min", "2 min", "5 min", "10 min"};
			int qw = (iw - 24 - 66) / 4;
			for (int i = 0; i < 4; i++) {
				final int q = quick[i];
				btn(c, ix + i * (qw + 6), y0 + 38, qw, 16, ql[i], () -> cfg.gaDuration = q);
			}
			btn(c, ix + iw - 66, y0 + 38, 66, 16, "Ohne Timer", () -> cfg.gaNoTimer = true);
			slider(c, "min", ix, y0 + 64, iw, "So viele müssen mitmachen", 1f, 50f, cfg.gaMin, v -> cfg.gaMin = Math.round(v), v -> String.valueOf(Math.round(v)));
		}
		text(c, "Gebühr zum Mitmachen", ix, y0 + 94, 0xFFDDDDEE);
		double f = Config.parseAmount(cfg.gaFee);
		String fs = Pay.show(f);
		text(c, fs, ix + iw - textRenderer.getWidth(fs), y0 + 94, 0xFFFFD24A);
		fee.render(c, mx, my, delta);
		toggle(c, ix, y0 + 134, iw, 20, "Name bei Klick kopieren", cfg.gaCopy, () -> cfg.gaCopy = !cfg.gaCopy);
		int hw = (iw - 12 - 92) / 2;
		toggle(c, ix, y0 + 160, iw, 20, "Kleines Fenster im Spiel", cfg.gaHud, () -> cfg.gaHud = !cfg.gaHud);
		btn(c, ix, y0 + 186, hw, 20, "Verschieben", () -> client.setScreen(new PositionScreen(this)));
		btn(c, ix + hw + 6, y0 + 186, hw, 20, "Werbung ✎", () -> client.setScreen(new AdvertScreen(this, false)));
		btn(c, ix + hw * 2 + 12, y0 + 186, 92, 20, "Auslosung testen", this::simulate);

		int by = py + ph - 58;
		if (Giveaway.active) {
			primary(c, px + 14, by, 222, 28, "Zum laufenden Giveaway", () -> client.setScreen(new GiveawayRunScreen()));
			primary(c, px + 244, by, 140, 28, "Giveaway stoppen", 0xFF9A2A38, Giveaway::stop);
			twitch(c, by);
		} else if (net.henrysmod.Auction.live()) {
			centered(c, "Erst die laufende Auktion beenden.", px + pw / 2, by + 9, 0xFFFFB060);
		} else {
			twitch(c, by);
			primary(c, px + 14, by, 370, 28, "Giveaway starten", () -> {
				Config.save();
				Giveaway.start();
				client.setScreen(new GiveawayRunScreen());
			});
		}
		centeredFit(c, Pay.server() + ": Zahlungen werden an \"" + Pay.example(Pay.index()) + "\" erkannt.", px + pw / 2, py + ph - 20, pw - 30, 0xFF80809A);
	}

	/** Ohne Timer: nur die Zahl der Leute zählt. */
	private void people(DrawContext c, int x, int y0, int w) {
		slider(c, "min", x, y0 + 12, w, "Auslosen, sobald so viele mitmachen", 1f, 100f, cfg.gaMin, v -> cfg.gaMin = Math.round(v), v -> Math.round(v) + " Leute");
		int[] quick = {5, 10, 20, 30, 50};
		int qw = (w - 24) / 5;
		for (int i = 0; i < 5; i++) {
			final int q = quick[i];
			if (cfg.gaMin == q) primary(c, x + i * (qw + 6), y0 + 38, qw, 16, String.valueOf(q), () -> cfg.gaMin = q);
			else btn(c, x + i * (qw + 6), y0 + 38, qw, 16, String.valueOf(q), () -> cfg.gaMin = q);
		}
		textFit(c, "Kein Timer: Es läuft, bis genug da sind.", x, y0 + 69, w - 74, GREY);
		btn(c, x + w - 66, y0 + 65, 66, 16, "Mit Timer", () -> cfg.gaNoTimer = false);
	}

	private void twitch(DrawContext c, int y) {
		primary(c, px + 392, y, pw - 406, 28, "Twitch-Glück", 0xFF7A4AE0, () -> client.setScreen(new TwitchScreen(this)));
	}

	private void rays(DrawContext c, int x, int y, int w, int h, int cx, int cy, double t, int a) {
		c.enableScissor(x + 1, y + 1, x + w - 1, y + h - 1);
		c.getMatrices().pushMatrix();
		c.getMatrices().translate(cx, cy);
		c.getMatrices().rotate((float) (t * 0.14));
		int d = Math.max(w, h) + 60;
		Ui.tex(c, Ui.RAYS, -d / 2, -d / 2, d, d, 256, 256, Ui.alpha(cfg.accent(), a));
		c.getMatrices().popMatrix();
		c.disableScissor();
		Ui.glowDot(c, cx, cy, 150, Ui.alpha(cfg.accent(), 0x60));
	}

	private void stage(DrawContext c, int x, int y, int w, int h, double t) {
		Ui.card(c, x, y, w, h, 10, 0f);
		int cx = x + w / 2, cy = y + 78;
		rays(c, x, y, w, h, cx, cy, t, 0x68);
		ItemStack prize = Giveaway.prize();
		float k = hover(cx - 38, cy - 38, 76, 76);
		Ui.card(c, cx - 38, cy - 38, 76, 76, 17, k);
		c.getMatrices().pushMatrix();
		c.getMatrices().translate(cx, cy + (float) Math.sin(t * 2) * 2);
		c.getMatrices().scale(3.6f, 3.6f);
		c.drawItem(prize, -8, -8);
		c.drawStackOverlay(textRenderer, prize, -8, -8);
		c.getMatrices().popMatrix();
		for (int i = 0; i < 4; i++) {
			double p = (t * 0.6 + i * 0.27) % 1;
			WinScene.sparkle(c, cx + (int) (Math.cos(i * 1.9) * 52), cy + (int) (Math.sin(i * 1.9) * 44), (float) Math.sin(p * Math.PI) * 6, 0xD0FFFFFF);
		}
		if (hit(cx - 38, cy - 38, 76, 76)) tooltipStack = prize;
		addSelf(cx - 38, cy - 38, 76, 76, this::pick);
		centeredFit(c, Pay.ign(), cx, y + 12, w - 20, 0xFFFFFFFF);
		centered(c, "PREIS", cx, y + 128, cfg.accent());
		String nm = prize.getName().getString();
		bigCentered(c, nm, cx, y + 141, Math.min(1.3f, (w - 20f) / Math.max(1, textRenderer.getWidth(tx(nm)))), 0xFFFFFFFF);
		centered(c, "Menge: " + cfg.gaCount, cx, y + 157, GREY);
		btn(c, x + 12, y + h - 34, w - 24, 22, "Anderen Preis wählen", this::pick);
	}

	private void empty(DrawContext c, double t) {
		int x = px + 14, y = py + 44, w = pw - 28, h = ph - 96, cx = px + pw / 2, cy = y + 92;
		Ui.card(c, x, y, w, h, 12, 0f);
		rays(c, x, y, w, h, cx, cy, t, 0x60);
		float k = hover(cx - 60, cy - 60, 120, 120);
		c.getMatrices().pushMatrix();
		c.getMatrices().translate(cx, cy + (float) Math.sin(t * 2) * 3);
		c.getMatrices().rotate((float) Math.sin(t * 5) * 0.06f * k);
		float sc = 5.4f + 0.5f * k;
		c.getMatrices().scale(sc, sc);
		Ui.gift(c, -8, -8);
		c.getMatrices().popMatrix();
		addSelf(cx - 60, cy - 60, 120, 120, this::pick);
		bigCentered(c, "Was gibt es zu gewinnen?", cx, y + 164, 1.4f, 0xFFFFFFFF);
		centered(c, "Klicke auf das Geschenk und wähle ein Item aus deinem Inventar", cx, y + 184, GREY);
		int by = py + ph - 42;
		primary(c, px + 14, by, 300, 26, "Preis wählen", this::pick);
		btn(c, px + 322, by, pw - 336, 26, "Auslosung testen", this::simulate);
	}

	private void simulate() {
		List<String> names = new java.util.ArrayList<>(List.of("Steve", "Alex", "Notch", "Dream", "Technoblade", "jeb_", "Dinnerbone", "Grumm"));
		if (client.player != null) names.add(client.player.getName().getString());
		client.setScreen(new WinnerScreen(names, this));
	}
}
