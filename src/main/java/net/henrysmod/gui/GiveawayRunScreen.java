package net.henrysmod.gui;

import net.henrysmod.Giveaway;
import net.henrysmod.Skins;
import net.henrysmod.Themes;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Util;

import java.util.List;

/** Großes Fenster für das laufende Giveaway: Zeit-Ring, Preis und alle Teilnehmer mit Kopf. */
public class GiveawayRunScreen extends BaseScreen {
	private static final int GREEN = 0xFF7CF08C, GREY = 0xFFA6A6B8, ROWS = 8;
	private int scroll;
	private float anim;
	private String copied = "";
	private long copiedAt, armStop;
	/** Liste der Gesperrten statt der Teilnehmer. */
	private boolean banned;
	/** Twitch-Name des Spielers unter der Maus. */
	private String tip;

	public GiveawayRunScreen() {
		super("Giveaway", null);
		pw = 520;
		ph = 316;
	}

	public GiveawayRunScreen(boolean banned) {
		this();
		this.banned = banned;
	}

	@Override
	protected void onScroll(double v) {
		scroll = Math.max(0, scroll - (int) Math.signum(v));
	}

	private void copy(String n) {
		client.keyboard.setClipboard(n);
		copied = n;
		copiedAt = Util.getMeasuringTimeMs();
	}

	@Override
	protected void draw(DrawContext c, float delta) {
		header(c, Giveaway.active ? "Giveaway läuft" : "Giveaway");
		textFit(c, net.henrysmod.Pay.ign(), px + 82, py + 13, 110, 0xFFFFFFFF);
		Themes.Theme th = Themes.get(cfg.theme);
		boolean on = Giveaway.active, pause = Giveaway.paused(), free = Giveaway.timeless();
		int n = Giveaway.entrants.size(), min = Math.max(1, cfg.gaMin);
		int y0 = py + 44, h = ph - 96, lw = 178;
		// ---- Zeit ----
		Ui.card(c, px + 14, y0, lw, h, 10, 0f);
		int cx = px + 14 + lw / 2, cy = y0 + 72;
		long ms = on ? Giveaway.remainingMs() : 0, sec = (long) Math.ceil(ms / 1000.0);
		int col = !on ? GREY : pause ? 0xFFFFB04A : !free && sec <= 10 ? 0xFFFF5A5A : th.accent();
		AuctionHud.ring(c, cx, cy, 54, !on ? 0f : free ? Math.min(1f, n / (float) min) : Math.min(1f, ms / (cfg.gaDuration * 1000f)), col);
		bigCentered(c, on && free ? n + "/" + min : on ? sec / 60 + ":" + String.format("%02d", sec % 60) : "Ende", cx, cy - 12, on ? 2.6f : 2f, Ui.lerp(col, 0xFFFFFFFF, 0.35f));
		centered(c, pause ? "Pausiert" : on && free ? "Ohne Timer" : on ? "Restzeit" : "Beendet", cx, cy + 16, GREY);
		int bx = px + 28, bw = lw - 28;
		text(c, "Teilnehmer", bx, y0 + 142, 0xFFDDDDEE);
		String cnt = n + " / " + min;
		text(c, cnt, bx + bw - textRenderer.getWidth(cnt), y0 + 142, n >= min ? GREEN : 0xFFFFFFFF);
		anim = glide(anim, Math.min(1f, n / (float) min));
		Ui.rgrad(c, bx, y0 + 155, bw, 8, 4, 0xFF0E0E16, 0xFF1C1C28);
		int fw = Math.max(8, Math.round(bw * anim)), fc = n >= min ? 0xFF4AD87A : th.accent();
		if (n > 0) {
			Ui.shadow(c, bx, y0 + 156, fw, 6, 5, Ui.alpha(fc, 0x70));
			Ui.rgrad(c, bx, y0 + 155, fw, 8, 4, Ui.lerp(fc, 0xFFFFFFFF, 0.35f), Ui.lerp(fc, 0xFF000000, 0.15f));
		}
		textFit(c, n >= min ? "Genug dabei, es wird ausgelost!" : "Noch " + (min - n) + " fehlen zum Auslosen", bx, y0 + 168, bw, n >= min ? GREEN : GREY);
		if (on && free && n > 0) btn(c, bx, y0 + 180, bw, 16, "Jetzt schon auslosen", Giveaway::drawNow);
		int fy = on && free ? 203 : 192;
		text(c, "Gebühr", bx, y0 + fy, GREY);
		String fee = net.henrysmod.Pay.show(Giveaway.active ? Giveaway.fee : net.henrysmod.Config.parseAmount(cfg.gaFee));
		text(c, fee, bx + bw - textRenderer.getWidth(fee), y0 + fy, 0xFFFFD24A);

		// ---- Preis ----
		int x2 = px + 200, w2 = pw - 214;
		ItemStack prize = Giveaway.prize();
		Ui.card(c, x2, y0, w2, 48, 10, 0f);
		Ui.glowDot(c, x2 + 28, y0 + 24, 60, Ui.alpha(th.accent(), 0x80));
		c.getMatrices().pushMatrix();
		c.getMatrices().translate(x2 + 28, y0 + 24 + (float) Math.sin(Util.getMeasuringTimeMs() / 500.0) * 1.5f);
		c.getMatrices().scale(2.1f, 2.1f);
		c.drawItem(prize, -8, -8);
		c.drawStackOverlay(textRenderer, prize, -8, -8);
		c.getMatrices().popMatrix();
		if (hit(x2 + 8, y0 + 4, 40, 40)) tooltipStack = prize;
		text(c, "PREIS", x2 + 56, y0 + 11, th.accent());
		textFit(c, (cfg.gaCount > 1 ? cfg.gaCount + "x " : "") + prize.getName().getString(), x2 + 56, y0 + 25, w2 - 156, 0xFFFFFFFF);
		btn(c, x2 + w2 - 94, y0 + 14, 84, 20, "Twitch-Glück", () -> client.setScreen(new TwitchScreen(this)));

		// ---- Teilnehmer: zwei Spalten, neueste zuerst ----
		int y1 = y0 + 56, h1 = h - 56;
		Ui.card(c, x2, y1, w2, h1, 10, 0f);
		boolean ok = Util.getMeasuringTimeMs() - copiedAt < 1600;
		int bw0 = 92;
		textFit(c, banned ? "Klick auf einen Namen entsperrt ihn" : ok ? "Kopiert: " + copied : tip != null ? tip : "Klick = kopieren · Rechtsklick = Rolle · × = sperren", x2 + 12, y1 + 8, w2 - 30 - bw0, ok && !banned ? GREEN : GREY);
		btn(c, x2 + w2 - bw0 - 8, y1 + 4, bw0, 15, banned ? "‹ Teilnehmer" : "Gesperrt: " + cfg.gaBanned.size(), () -> {
			banned = !banned;
			scroll = 0;
		});
		Ui.hline(c, x2 + 10, y1 + 22, w2 - 20, th.accent(), th.accent2(), 0x90);
		tip = null;
		List<String> names = banned ? cfg.gaBanned : Giveaway.entrants;
		int cw = (w2 - 30) / 2, rh = 16, rows = Math.max(1, (h1 - 30) / rh);
		scroll = Math.max(0, Math.min(scroll, (names.size() + 1) / 2 - rows));
		for (int i = 0; i < rows * 2; i++) {
			int idx = names.size() - 1 - i - scroll * 2;
			if (idx < 0) break;
			String nm = names.get(idx);
			int x = x2 + 10 + i % 2 * (cw + 6), y = y1 + 26 + i / 2 * rh;
			float k = hover(x, y, cw, rh - 1);
			Ui.rrad(c, x, y, cw, rh - 1, 5, Ui.lerpA(0x18FFFFFF, Ui.alpha(th.accent(), 0x70), k));
			Skins.head(c, nm, x + 3, y + 2, 11);
			if (banned) {
				textFit(c, k > 0.5f ? "Entsperren" : nm, x + 18, y + 4, cw - 22, k > 0.5f ? GREEN : 0xFFFF9A9A);
				addSelf(x, y, cw, rh - 1, () -> Giveaway.unban(nm));
				continue;
			}
			int role = net.henrysmod.Twitch.role(nm), lw2 = 0;
			boolean again = Giveaway.recent(nm);
			if (role >= 0 || again) {
				String lk = (k <= 0.5f ? "" : again ? "gewonnen " : net.henrysmod.Twitch.ROLES[role] + " ") + net.henrysmod.Twitch.times(Giveaway.luck(nm));
				lw2 = textRenderer.getWidth(tx(lk)) + 4;
				text(c, lk, x + cw - 16 - lw2, y + 4, again ? 0xFFFF9A6A : net.henrysmod.Twitch.COLORS[role]);
			}
			textFit(c, nm, x + 18, y + 4, cw - 36 - lw2, role >= 0 ? Ui.lerp(net.henrysmod.Twitch.COLORS[role], 0xFFFFFFFF, 0.6f) : 0xFFFFFFFF);
			if (hit(x, y, cw - 16, rh - 1)) {
				String v = net.henrysmod.Twitch.viewer(nm);
				tip = cfg.gaRoles.containsKey(nm.toLowerCase(java.util.Locale.ROOT)) ? "Rolle von Hand gesetzt" : v == null ? null : "Twitch: " + v;
			}
			addR(x, y, cw - 16, rh - 1, () -> net.henrysmod.Twitch.cycle(nm));
			addSelf(x, y, cw, rh - 1, () -> copy(nm));
			float q = hover(x + cw - 16, y, 16, rh - 1);
			Ui.rrad(c, x + cw - 15, y + 1, 14, rh - 3, 4, Ui.lerpA(0x30FF5A5A, 0xFFD83A4A, q));
			centered(c, "×", x + cw - 8, y + 4, 0xFFFFFFFF);
			addSelf(x + cw - 16, y, 16, rh - 1, () -> Giveaway.ban(nm));
		}
		if (names.isEmpty() && banned) centered(c, "Niemand ist gesperrt", x2 + w2 / 2, y1 + h1 / 2 - 2, 0xFFFFFFFF);
		else if (names.isEmpty()) {
			centered(c, "Noch niemand dabei", x2 + w2 / 2, y1 + h1 / 2 - 2, 0xFFFFFFFF);
			centeredFit(c, "/pay " + client.getSession().getUsername() + " " + cfg.gaFee, x2 + w2 / 2, y1 + h1 / 2 + 12, w2 - 20, GREEN);
		} else if ((names.size() + 1) / 2 > rows) {
			int total = (names.size() + 1) / 2, th2 = rows * rh, bh = Math.max(14, th2 * rows / total);
			Ui.rrad(c, x2 + w2 - 7, y1 + 26, 3, th2, 1, 0x38FFFFFF);
			Ui.rrad(c, x2 + w2 - 7, y1 + 26 + (th2 - bh) * scroll / (total - rows), 3, bh, 1, th.accent());
		}

		int by = py + ph - 42, x = px + 14;
		if (!on) {
			int b2 = (pw - 28 - 8) / 2;
			primary(c, x, by, b2, 24, "Neues Giveaway", () -> client.setScreen(new GiveawayScreen(null)));
			btn(c, x + b2 + 8, by, b2, 24, "Schließen", () -> client.setScreen(null));
			return;
		}
		int bw5 = (pw - 28 - 32 - 24) / 5;
		advert(c, x, by, bw5 + 24, 24, false);
		primary(c, x + bw5 + 32, by, bw5, 24, pause ? "Fortsetzen" : "Pausieren", Giveaway::togglePause);
		btn(c, x + bw5 * 2 + 40, by, bw5, 24, "Verschieben", () -> client.setScreen(new PositionScreen(this)));
		boolean arm = Util.getMeasuringTimeMs() - armStop < 3000;
		primary(c, x + bw5 * 3 + 48, by, bw5, 24, arm ? "Wirklich?" : "Stoppen", arm ? 0xFFD83A4A : 0xFF7A2430, () -> {
			if (Util.getMeasuringTimeMs() - armStop < 3000) Giveaway.stop();
			else armStop = Util.getMeasuringTimeMs();
		});
		btn(c, x + bw5 * 4 + 56, by, bw5, 24, "Schließen", () -> client.setScreen(null));
	}
}
