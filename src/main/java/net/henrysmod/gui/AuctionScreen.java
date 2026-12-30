package net.henrysmod.gui;

import net.henrysmod.Auction;
import net.henrysmod.Config;
import net.henrysmod.Giveaway;
import net.henrysmod.Pay;
import net.henrysmod.Skins;
import net.henrysmod.Themes;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Util;

import java.util.List;

/** Auktion: erstellen, laufende Auktion, Statistik und Einstellungen. */
public class AuctionScreen extends BaseScreen {
	private static final int GREEN = 0xFF6CF08C, GOLD = 0xFFFFD24A, GREY = 0xFFAAAAB8, DIM = 0xFF77778C;
	private static final String[] TABS = {"Auktion", "Statistik", "Einstellungen"};
	private int tab;
	private TextFieldWidget min;
	private int listOff, statOff;
	private long armCancel, armClear;
	/** Zuerst den Server aussuchen, außer es läuft schon eine Auktion. */
	private boolean pick = Auction.state() == Auction.State.NONE;

	public AuctionScreen(Screen parent) {
		super("Auktion", parent);
		pw = 540;
		ph = 324;
	}

	@Override
	protected void setup() {
		min = null;
		if (!pick && tab == 0 && Auction.state() == Auction.State.NONE) {
			min = makeField(px + 246, py + 154, pw - 272, 18, "Mindestgebot, z.B. 50k (leer = keins)");
			min.setText(cfg.auMin);
			min.setChangedListener(t -> cfg.auMin = t);
			min.setFocused(false);
			setFocused(null);
		}
	}

	private void go(Runnable r) {
		r.run();
		Config.save();
		listOff = 0;
		clearAndInit();
	}

	@Override
	protected void onScroll(double v) {
		int d = -(int) Math.signum(v);
		if (tab == 0) listOff = Math.max(0, listOff + d);
		if (tab == 1) statOff = Math.max(0, statOff + d);
	}

	private void card(DrawContext c, int x, int y, int w, int h) {
		Ui.card(c, x, y, w, h, 10, 0f);
	}

	private void big(DrawContext c, String t, int x, int y, float sc, int col) {
		c.getMatrices().pushMatrix();
		c.getMatrices().translate(x, y);
		c.getMatrices().scale(sc, sc);
		c.drawTextWithShadow(textRenderer, tx(t), 0, 0, col);
		c.getMatrices().popMatrix();
	}

	private void item(DrawContext c, ItemStack st, int x, int y, float sc) {
		c.getMatrices().pushMatrix();
		c.getMatrices().translate(x, y);
		c.getMatrices().scale(sc, sc);
		c.drawItem(st, 0, 0);
		c.drawStackOverlay(textRenderer, st, 0, 0);
		c.getMatrices().popMatrix();
		int d = Math.round(16 * sc);
		if (hit(x, y, d, d)) tooltipStack = st;
	}

	private String cut(String s, int w) {
		return AuctionHud.cut(textRenderer, s, w);
	}

	@Override
	protected void draw(DrawContext c, float delta) {
		navButtons(c);
		if (pick) {
			servers(c);
			return;
		}
		btn(c, px + pw - 142, py + 8, 108, 17, "Server: " + Pay.server(), () -> go(() -> pick = true));
		int tw = 0;
		for (String t : TABS) tw += textRenderer.getWidth(tx(t)) + 20;
		tabs(c, px + (pw - tw) / 2, py + 8, 17, TABS, tab, i -> go(() -> tab = i));
		if (tab == 1) stats(c);
		else if (tab == 2) settings(c);
		else if (Auction.state() == Auction.State.NONE) create(c, delta);
		else run(c);
	}

	// ------------------------------------------------------------ Server aussuchen
	private void servers(DrawContext c) {
		bigCentered(c, "Auf welchem Server bist du?", px + pw / 2, py + 40, 1.5f, 0xFFFFFFFF);
		centeredFit(c, "Danach weiß die Mod, wie dort die Geld-Nachrichten aussehen.", px + pw / 2, py + 60, pw - 40, GREY);
		int w = (pw - 28 - 14) / 2, h = 196, y = py + 80;
		ItemStack[] icon = {new ItemStack(net.minecraft.item.Items.SUNFLOWER), new ItemStack(net.minecraft.item.Items.EMERALD)};
		int[] col = {0xFFFFC83A, 0xFF4BE38A};
		for (int i = 0; i < 2; i++) {
			final int n = i;
			int x = px + 14 + i * (w + 14), cx = x + w / 2;
			boolean last = Pay.IDS[i].equals(cfg.auServer);
			float hk = hover(x, y, w, h);
			if (last) Ui.shadow(c, x, y, w, h, 12, Ui.alpha(col[i], 0x90));
			Ui.card(c, x, y, w, h, 14, last ? 1f : hk);
			Ui.glowDot(c, cx, y + 52, 110, Ui.alpha(col[i], Math.round(0x40 + 0x50 * hk)));
			float sc = 3.2f + 0.3f * hk;
			c.getMatrices().pushMatrix();
			c.getMatrices().translate(cx, y + 52);
			c.getMatrices().scale(sc, sc);
			c.drawItem(icon[i], -8, -8);
			c.getMatrices().popMatrix();
			bigCentered(c, Pay.SERVERS[i], cx, y + 94, 1.8f, 0xFFFFFFFF);
			Ui.hline(c, x + 20, y + 118, w - 40, col[i], col[i], 0x70);
			centeredFit(c, "Nachricht im Chat:", cx, y + 128, w - 20, GREY);
			centeredFit(c, Pay.example(i), cx, y + 141, w - 20, GREEN);
			centeredFit(c, i == 0 ? "Liest auch deinen Kontostand" : "Beträge wie $1.000.000", cx, y + 156, w - 20, GREY);
			centeredFit(c, last ? "Zuletzt gewählt" : "Klicken zum Auswählen", cx, y + 176, w - 20, last ? col[i] : 0xFFFFFFFF);
			addSelf(x, y, w, h, () -> {
				Pay.server(n);
				go(() -> pick = false);
			});
		}
		centered(c, "Gilt auch für Giveaways. Wechseln geht jederzeit oben rechts.", px + pw / 2, py + ph - 24, DIM);
	}

	// ------------------------------------------------------------ Auktion erstellen
	private void create(DrawContext c, float delta) {
		int y0 = py + 44, ch = 212, lw = 206;
		double t = Util.getMeasuringTimeMs() / 1000.0;
		// Bühne mit dem Item
		card(c, px + 14, y0, lw, ch);
		ItemStack st = Auction.item();
		int cx = px + 14 + lw / 2, cy = y0 + 82;
		float hk = hover(cx - 44, cy - 44, 88, 88);
		c.enableScissor(px + 15, y0 + 1, px + 13 + lw, y0 + ch - 1);
		c.getMatrices().pushMatrix();
		c.getMatrices().translate(cx, cy);
		c.getMatrices().rotate((float) (t * 0.14));
		Ui.tex(c, Ui.RAYS, -110, -110, 220, 220, 256, 256, Ui.alpha(cfg.accent(), st.isEmpty() ? 0x30 : 0x70));
		c.getMatrices().popMatrix();
		c.disableScissor();
		Ui.glowDot(c, cx, cy, 130, Ui.alpha(cfg.accent(), Math.round(0x50 + 0x50 * hk)));
		Ui.card(c, cx - 36, cy - 36, 72, 72, 16, hk);
		Runnable pick = () -> client.setScreen(new InvItemPickerScreen(this, "Item für die Auktion", Auction::setItem));
		if (st.isEmpty()) {
			bigCentered(c, "+", cx, cy - 12, 3f, Ui.lerp(GREY, 0xFFFFFFFF, hk));
			centeredFit(c, "Welches Item versteigerst du?", cx, y0 + 140, lw - 20, 0xFFFFFFFF);
			centeredFit(c, "Klicke hier und wähle es aus", cx, y0 + 153, lw - 20, GREY);
		} else {
			c.getMatrices().pushMatrix();
			c.getMatrices().translate(cx, cy + (float) Math.sin(t * 2) * 2f);
			c.getMatrices().scale(3.4f, 3.4f);
			c.drawItem(st, -8, -8);
			c.drawStackOverlay(textRenderer, st, -8, -8);
			c.getMatrices().popMatrix();
			if (hit(cx - 36, cy - 36, 72, 72)) tooltipStack = st;
			String nm = st.getName().getString();
			bigCentered(c, cut(nm, 140), cx, y0 + 136, Math.min(1.35f, (lw - 20f) / textRenderer.getWidth(cut(nm, 140))), 0xFFFFFFFF);
			centered(c, "Menge: " + st.getCount(), cx, y0 + 153, GREY);
		}
		addSelf(cx - 36, cy - 36, 72, 72, pick);
		btn(c, px + 26, y0 + ch - 34, lw - 24, 22, st.isEmpty() ? "Item wählen" : "Anderes Item wählen", pick);

		// Regeln
		int x = px + 230, w = pw - 244, ix = x + 16, iw = w - 32;
		card(c, x, y0, w, ch);
		slider(c, "dur", ix, y0 + 12, iw, "Dauer", 10, 600, cfg.auDuration,
			v -> cfg.auDuration = Math.round(v / 5f) * 5, v -> time(Math.round(v)));
		int[] quick = {30, 60, 120, 300};
		String[] ql = {"30 s", "1 min", "2 min", "5 min"};
		int qw = (iw - 18) / 4;
		for (int i = 0; i < 4; i++) {
			final int q = quick[i];
			btn(c, ix + i * (qw + 6), y0 + 38, qw, 16, ql[i], () -> cfg.auDuration = q);
		}
		text(c, "Anti-Snipe", ix, y0 + 66, 0xFFFFFFFF);
		text(c, cfg.auAnti ? "+" + cfg.auAntiSec + " s nach Ablauf" : "aus", ix + iw - 36 - textRenderer.getWidth(tx(cfg.auAnti ? "+" + cfg.auAntiSec + " s nach Ablauf" : "aus")), y0 + 66, cfg.auAnti ? cfg.accent() : DIM);
		antiK = glide(antiK, cfg.auAnti ? 1 : 0);
		Ui.sw(c, ix + iw - 28, y0 + 63, 28, 14, antiK);
		addSelf(ix, y0 + 60, iw, 20, () -> cfg.auAnti = !cfg.auAnti);
		Ui.hline(c, ix, y0 + 86, iw, 0xFFFFFFFF, 0xFFFFFFFF, 0x30);
		text(c, "Mindestgebot", ix, y0 + 95, 0xFFDDDDEE);
		if (min != null) min.render(c, mx, my, delta);
		double m = Auction.minBid();
		if (m > 0) {
			String mt = Pay.show(m);
			text(c, mt, ix + iw - textRenderer.getWidth(mt), y0 + 95, GOLD);
		}
		text(c, "Was zählt?", ix, y0 + 136, 0xFFDDDDEE);
		int hw = (iw - 6) / 2;
		choice(c, ix, y0 + 148, hw, "Summe pro Spieler", cfg.auSum, () -> cfg.auSum = true);
		choice(c, ix + hw + 6, y0 + 148, hw, "Höchste Zahlung", !cfg.auSum, () -> cfg.auSum = false);
		text(c, "Gebote kommen per:", ix, y0 + 178, GREY);
		if (Pay.balance() >= 0) {
			String b = Pay.show(Pay.balance());
			int bx = ix + iw - textRenderer.getWidth(tx(b));
			text(c, "Kontostand", ix + iw - textRenderer.getWidth(tx("Kontostand")), y0 + 178, GREY);
			text(c, b, bx, y0 + 191, GOLD);
		}
		textFit(c, "/pay " + client.getSession().getUsername() + " <Betrag>", ix, y0 + 191, Pay.balance() >= 0 ? iw - textRenderer.getWidth(tx(Pay.show(Pay.balance()))) - 8 : iw, GREEN);

		int by = py + ph - 56;
		if (Giveaway.active) centered(c, "Es läuft gerade ein Giveaway. Beende es zuerst, sonst zählen Zahlungen doppelt.", px + pw / 2, by + 8, 0xFFFF9A6A);
		else if (st.isEmpty()) centered(c, "Wähle zuerst ein Item aus deinem Inventar.", px + pw / 2, by + 8, GREY);
		else {
			primary(c, px + 14, by, 350, 28, "Auktion starten", () -> go(() -> Auction.start(false)));
			btn(c, px + 374, by, pw - 388, 28, "Test-Auktion", () -> go(() -> Auction.start(true)));
		}
		centered(c, "Test-Auktion: erfundene Zahlungen zum Ausprobieren, zählt nicht in die Statistik.", px + pw / 2, py + ph - 19, DIM);
	}

	private float antiK = cfg.auAnti ? 1 : 0;

	/** Auswahl-Knopf: gewählt = gefüllt. */
	private void choice(DrawContext c, int x, int y, int w, String label, boolean sel, Runnable r) {
		if (sel) primary(c, x, y, w, 20, label, r);
		else btn(c, x, y, w, 20, label, r);
	}

	private static String time(long s) {
		return s / 60 + ":" + String.format("%02d", s % 60) + " min";
	}

	// ------------------------------------------------------------ laufende / beendete Auktion
	private static final int COL1 = 172, COL2 = 164;

	private void run(DrawContext c) {
		boolean done = Auction.state() == Auction.State.DONE, anti = Auction.anti();
		int y0 = py + 42, h = ph - 94;
		// ---- links: Item und Zeit ----
		card(c, px + 12, y0, COL1, h);
		int x = px + 22, cx = px + 12 + COL1 / 2;
		ItemStack st = Auction.item();
		String tag = done ? Auction.sold() ? "VERKAUFT" : "BEENDET" : Auction.paused() ? "PAUSE" : anti ? "ANTI-SNIPE" : Auction.test() ? "TEST" : "LIVE";
		int tc = done ? Auction.sold() ? GOLD : GREY : Auction.paused() ? 0xFFFFB04A : anti ? 0xFFFF6A6A : GREEN;
		int tw = textRenderer.getWidth(tx(tag)) + 20;
		Ui.rgrad(c, x, y0 + 9, tw, 14, 7, Ui.alpha(tc, 0x60), Ui.alpha(tc, 0x30));
		Ui.glowDot(c, x + 8, y0 + 16, 8 + Math.round(8 * AuctionHud.pulse()), Ui.alpha(tc, 0xC0));
		Ui.dot(c, x + 8, y0 + 16, 5, tc);
		text(c, tag, x + 14, y0 + 12, tc);
		if (!st.isEmpty()) item(c, st, px + 12 + COL1 - 30, y0 + 6, 1.3f);
		String nm = (st.getCount() > 1 ? st.getCount() + "x " : "") + st.getName().getString();
		textFit(c, cut(nm, 210), x, y0 + 30, COL1 - 20, 0xFFFFFFFF);

		int cy = y0 + 96;
		long sec = (long) Math.ceil(Auction.remainingMs() / 1000.0);
		int col = done ? GREY : anti || sec <= 5 ? 0xFFFF5555 : cfg.accent();
		AuctionHud.ring(c, cx, cy, 48, done ? 0f : Auction.progress(), col);
		String ts = sec >= 100 ? sec / 60 + ":" + String.format("%02d", sec % 60) : String.valueOf(sec);
		float beat = !done && !Auction.paused() && sec <= 5 ? 1 + 0.16f * (Auction.remainingMs() % 1000 / 1000f) : 1f;
		bigCentered(c, done ? "Ende" : ts, cx, Math.round(cy - (done ? 8 : sec >= 100 ? 9 : 14) * beat), (done ? 1.8f : sec >= 100 ? 2.2f : 3.4f) * beat, Ui.lerp(col, 0xFFFFFFFF, 0.35f));
		int ex = Auction.justExtended();
		String under = done ? "Auktion beendet" : Auction.paused() ? "Pausiert" : anti ? "Letzte Chance zu bieten!" : ex > 0 ? "Verlängert +" + ex + " s" : cfg.auAnti ? "danach +" + cfg.auAntiSec + " s Anti-Snipe" : "Restzeit";
		centeredFit(c, under, cx, y0 + 152, COL1 - 16, anti ? 0xFFFF8A8A : ex > 0 ? cfg.accent() : GREY);
		if (!done) {
			int[] add = {15, 30, 60};
			String[] lb = {"+15 s", "+30 s", "+1 min"};
			int bw = (COL1 - 32) / 3;
			for (int i = 0; i < 3; i++) {
				final int a = add[i];
				btn(c, x - 2 + i * (bw + 6), y0 + 168, bw, 17, lb[i], () -> Auction.addTime(a));
			}
		}
		if (Pay.balance() >= 0) {
			line(c, "Eingenommen", Pay.show(Auction.income()), x, y0 + h - 36, 0xFFFFFFFF);
			line(c, "Kontostand", Pay.show(Pay.balance()), x, y0 + h - 20, GOLD);
		} else {
			textFit(c, "Eingenommen", x, y0 + h - 34, COL1 - 20, GREY);
			textFit(c, Pay.show(Auction.income()), x, y0 + h - 21, COL1 - 20, 0xFFFFFFFF);
		}

		// ---- Mitte: wer führt (3D-Figur kommt in afterDraw) ----
		int x2 = px + 20 + COL1, c2 = x2 + COL2 / 2;
		card(c, x2, y0, COL2, h);
		Auction.Bidder lead = Auction.leader();
		Themes.Theme th = Themes.get(cfg.theme);
		if (lead != null) {
			WinScene.back(c, x2 + 1, y0 + 1, COL2 - 2, h - 66, y0 + h - 86, done ? GOLD : th.accent(), th.accent2());
			centered(c, done ? "GEWINNER" : "FÜHRT GERADE", c2, y0 + 9, done ? GOLD : 0xFFFFFFFF);
			int nw = Math.min(COL2 - 40, textRenderer.getWidth(lead.name));
			AuctionHud.crown(c, c2 - nw / 2 - 13, y0 + h - 57);
			textFit(c, lead.name, c2 - nw / 2, y0 + h - 58, COL2 - 40, GREEN);
			final String n = lead.name;
			add(c2 - nw / 2 - 16, y0 + h - 62, nw + 22, 16, () -> copy("/tpa " + n));
			String v = Pay.show(lead.value());
			bigCentered(c, v, c2, y0 + h - 42, Math.min(2f, (COL2 - 18f) / textRenderer.getWidth(v)), GOLD);
			centeredFit(c, cfg.auSum ? "Summe aus " + lead.count + (lead.count == 1 ? " Zahlung" : " Zahlungen") : "Höchste Zahlung", c2, y0 + h - 17, COL2 - 16, GREY);
		} else {
			Ui.glowDot(c, c2, y0 + 84, 130, Ui.alpha(cfg.accent(), 0x38));
			bigCentered(c, "?", c2, y0 + 58, 6f, 0x60FFFFFF);
			centered(c, done ? "Nicht verkauft" : "Noch kein Gebot", c2, y0 + 130, 0xFFFFFFFF);
			if (Auction.minBid() > 0) centeredFit(c, "Mindestens " + Pay.show(Auction.minBid()), c2, y0 + 145, COL2 - 16, GOLD);
			else centeredFit(c, cfg.auSum ? "Die höchste Summe gewinnt" : "Die größte Zahlung gewinnt", c2, y0 + 145, COL2 - 16, GREY);
		}

		int x3 = x2 + COL2 + 8;
		payments(c, Auction.ranking(), x3, y0, px + pw - 12 - x3, h);

		// Knöpfe unten
		int by = py + ph - 45, bw = (pw - 32) / 2;
		if (done) {
			primary(c, px + 12, by, bw, 24, "Neue Auktion", () -> go(Auction::reset));
			if (lead != null) btn(c, px + 20 + bw, by, bw, 24, "Gewinner zeigen", () -> client.setScreen(new AuctionWinnerScreen(this, lead.name, lead.value(), st, Auction.ranking().size(), Auction.PAYMENTS.size())));
			else btn(c, px + 20 + bw, by, bw, 24, "Statistik ansehen", () -> go(() -> tab = 1));
		} else {
			primary(c, px + 12, by, bw, 24, Auction.paused() ? "Fortsetzen" : "Pausieren", Auction::togglePause);
			boolean arm = Util.getMeasuringTimeMs() - armCancel < 3000;
			primary(c, px + 20 + bw, by, bw, 24, arm ? "Wirklich abbrechen?" : "Abbrechen – kein Verkauf", arm ? 0xFFD83A4A : 0xFF7A2430, () -> {
				if (Util.getMeasuringTimeMs() - armCancel < 3000) {
					armCancel = 0;
					go(Auction::cancel);
				} else armCancel = Util.getMeasuringTimeMs();
			});
		}
	}

	/** Beschriftung links, Betrag rechts. */
	private void line(DrawContext c, String l, String v, int x, int y, int col) {
		int lw = textRenderer.getWidth(tx(l)), w = COL1 - 20, vw = Math.min(textRenderer.getWidth(tx(v)), w - lw - 5);
		text(c, l, x, y, GREY);
		textFit(c, v, x + w - vw, y, vw, col);
	}

	@Override
	protected void afterDraw(DrawContext c, int mouseX, int mouseY, float delta) {
		if (pick || tab != 0 || Auction.state() == Auction.State.NONE) return;
		Auction.Bidder lead = Auction.leader();
		if (lead == null) return;
		int x2 = px + 20 + COL1, y0 = py + 42, h = ph - 94, size = Math.round(56 * s), half = Math.round(size * 1.35f);
		int mid = real(y0 + h - 86) - Math.round(size * 0.93f);
		WinScene.figure(c, lead.name, real(x2 + 4), mid - half, real(x2 + COL2 - 4), mid + half, size, (Util.getMeasuringTimeMs() % 9000L) * 0.04f, -9);
	}

	private void payments(DrawContext c, List<Auction.Bidder> rank, int x, int y, int w, int h) {
		card(c, x, y, w, h);
		Ui.card(c, x + 6, y + 6, w - 12, 28, 7, hover(x + 6, y + 6, w - 12, 28));
		text(c, cut("/pay " + client.getSession().getUsername(), w - 26), x + 12, y + 10, 0xFFFFFFFF);
		Auction.Bidder lead = Auction.leader();
		String need = "Platz 1 ab " + Pay.tiny(lead == null ? Math.max(1, Auction.minBid()) : lead.value() + 1);
		text(c, need, x + 12, y + 21, GOLD);
		addSelf(x + 6, y + 6, w - 12, 28, () -> copy("/pay " + client.getSession().getUsername() + " "));
		int n = Auction.PAYMENTS.size();
		text(c, n + (n == 1 ? " Zahlung" : " Zahlungen"), x + 10, y + 41, GREY);
		Ui.hline(c, x + 8, y + 53, w - 16, cfg.accent(), Themes.get(cfg.theme).accent2(), 0x90);

		int rowH = 16, ly = y + 58, vis = (h - 58 - 20) / rowH;
		int size = cfg.auGroup ? rank.size() : n;
		listOff = Math.min(listOff, Math.max(0, size - vis));
		if (size == 0) text(c, "Warte auf Zahlungen ...", x + 10, ly + 4, DIM);
		String tip = null;
		for (int i = 0; i < vis && i + listOff < size; i++) {
			int yy = ly + i * rowH, idx = i + listOff;
			String name, val, extra = "";
			if (cfg.auGroup) {
				Auction.Bidder b = rank.get(idx);
				name = b.name;
				val = Pay.tiny(b.value());
				if (b.count > 1) extra = "×" + b.count;
				if (hit(x + 6, yy, w - 14, rowH)) tip = b.name + ": " + Pay.show(b.sum) + " in " + b.count + (b.count == 1 ? " Zahlung" : " Zahlungen");
			} else {
				Auction.Payment p = Auction.PAYMENTS.get(n - 1 - idx);
				name = p.name();
				val = p.before() > 0 ? Pay.tiny(p.before()) + " → " + Pay.tiny(p.after()) : Pay.tiny(p.amount());
				if (hit(x + 6, yy, w - 14, rowH)) tip = p.name() + " hat " + Pay.show(p.amount()) + " gezahlt · zusammen " + Pay.show(p.after());
			}
			if (hit(x + 6, yy, w - 14, rowH)) Ui.rrad(c, x + 6, yy, w - 14, rowH - 1, 4, 0x28FFFFFF);
			Skins.head(c, name, x + 9, yy + 2, 11);
			int vw = textRenderer.getWidth(val);
			text(c, val, x + w - 12 - vw, yy + 3, GREEN);
			int ew = extra.isEmpty() ? 0 : textRenderer.getWidth(extra) + 3;
			String nm = cut(name, w - 40 - vw - ew);
			text(c, nm, x + 23, yy + 3, 0xFFFFFFFF);
			if (ew > 0) text(c, extra, x + 26 + textRenderer.getWidth(nm), yy + 3, DIM);
			addSelf(x + 6, yy, w - 14, rowH - 1, () -> copy(name));
		}
		if (size > vis) {
			int th = vis * rowH, bh = Math.max(12, th * vis / size);
			c.fill(x + w - 5, ly, x + w - 3, ly + th, 0x30FFFFFF);
			int by = ly + (th - bh) * listOff / (size - vis);
			c.fill(x + w - 5, by, x + w - 3, by + bh, cfg.accent());
		}
		// kleine Umschalter unter der Liste, neben dem Gesamt-Betrag wäre zu eng
		int byy = y + h - 19;
		btn(c, x + 7, byy, w / 2 - 10, 14, cfg.auGroup ? "Gruppiert" : "Einzeln", () -> {
			cfg.auGroup = !cfg.auGroup;
			listOff = 0;
		});
		if (Auction.live()) btn(c, x + w / 2 + 3, byy, w / 2 - 10, 14, "Rückgängig", Auction::undo);
		centered(c, tip != null ? tip : "Maus auf eine Zahlung zeigt Details · Klick = Name kopieren", px + pw / 2, py + ph - 14, tip != null ? 0xFFFFFFFF : DIM);
	}

	private void copy(String s) {
		client.keyboard.setClipboard(s);
	}

	// ------------------------------------------------------------ Statistik
	private void stats(DrawContext c) {
		List<Auction.Sale> hist = cfg.auHistory;
		double total = 0, best = 0;
		String bestItem = "–";
		for (Auction.Sale s : hist) {
			for (Double v : s.pays.values()) if (v != null) total += v;
			if (s.sum > best) {
				best = s.sum;
				bestItem = s.item;
			}
		}
		String[][] boxes = {{"Auktionen", String.valueOf(hist.size())}, {"Einnahmen", Pay.tiny(total)},
			{"Ø pro Auktion", hist.isEmpty() ? "–" : Pay.tiny(total / hist.size())}, {"Rekord", best > 0 ? Pay.tiny(best) : "–"}};
		int bw = (pw - 28 - 24) / 4, y0 = py + 40;
		for (int i = 0; i < 4; i++) {
			int x = px + 14 + i * (bw + 8);
			card(c, x, y0, bw, 38);
			centered(c, boxes[i][0], x + bw / 2, y0 + 7, GREY);
			bigCentered(c, boxes[i][1], x + bw / 2, y0 + 20, 1.3f, i == 0 ? 0xFFFFFFFF : GOLD);
			if (i == 3 && best > 0 && hit(x, y0, bw, 38)) centered(c, "Rekord: " + bestItem, px + pw / 2, py + ph - 13, 0xFFFFFFFF);
		}
		int ly = y0 + 48, lh = ph - 48 - 40 - 20;
		card(c, px + 14, ly, 262, lh);
		card(c, px + 284, ly, pw - 298, lh);
		text(c, "Wer hat am meisten ausgegeben?", px + 24, ly + 8, cfg.accent());
		text(c, "Letzte Verkäufe", px + 294, ly + 8, cfg.accent());
		List<Auction.Stat> top = Auction.topSpenders();
		if (top.isEmpty()) {
			text(c, "Noch keine verkaufte Auktion.", px + 24, ly + 26, DIM);
			text(c, "Noch nichts verkauft.", px + 294, ly + 26, DIM);
			return;
		}
		int vis = Math.max(1, (lh - 26) / 20);
		statOff = Math.min(statOff, Math.max(0, top.size() - vis));
		double max = top.get(0).spent;
		for (int i = 0; i < vis && i + statOff < top.size(); i++) {
			Auction.Stat s = top.get(i + statOff);
			int y = ly + 22 + i * 20, rank = i + statOff;
			int rc = rank == 0 ? GOLD : rank == 1 ? 0xFFD0D6E4 : rank == 2 ? 0xFFE0A070 : DIM;
			text(c, String.valueOf(rank + 1), px + 22, y + 4, rc);
			Skins.head(c, s.name, px + 38, y + 1, 14);
			String v = Pay.show(s.spent);
			int vw = textRenderer.getWidth(v);
			text(c, cut(s.name, 150 - Math.max(0, vw - 60)), px + 57, y, 0xFFFFFFFF);
			text(c, v, px + 268 - vw, y, GREEN);
			int full = 211;
			c.fill(px + 57, y + 11, px + 57 + full, y + 13, 0x26FFFFFF);
			c.fill(px + 57, y + 11, px + 57 + Math.max(2, (int) (full * s.spent / max)), y + 13, rc == DIM ? cfg.accent() : rc);
			if (hit(px + 18, y - 1, 254, 19)) centered(c, s.name + ": " + s.wins + "x gewonnen, " + s.auctions + "x mitgeboten, höchste Summe " + Pay.show(s.biggest),
				px + pw / 2, py + ph - 13, 0xFFFFFFFF);
		}
		for (int i = 0; i < Math.min(vis, hist.size()); i++) {
			Auction.Sale s = hist.get(hist.size() - 1 - i);
			int y = ly + 22 + i * 20, w = pw - 318;
			String v = Pay.tiny(s.sum);
			int vw = textRenderer.getWidth(v);
			text(c, cut((s.count > 1 ? s.count + "x " : "") + s.item, w - vw - 4), px + 294, y, 0xFFFFFFFF);
			text(c, v, px + 294 + w - vw, y, GOLD);
			text(c, cut("an " + s.winner, w), px + 294, y + 9, GREY);
		}
	}

	// ------------------------------------------------------------ Einstellungen
	private void settings(DrawContext c) {
		int w = (pw - 40) / 2, x1 = px + 14, x2 = px + 26 + w, y = py + 44, i1 = x1 + 14, i2 = x2 + 14, iw = w - 28;
		panel(c, x1, y, w, 142, "Anti-Snipe");
		toggle(c, i1, y + 26, iw, 20, "Zusatz-Timer nach Ablauf", cfg.auAnti, () -> cfg.auAnti = !cfg.auAnti);
		slider(c, "anti", i1, y + 54, iw, "Wie lange?", 3, 60, cfg.auAntiSec, v -> cfg.auAntiSec = Math.round(v), v -> Math.round(v) + " s");
		toggle(c, i1, y + 82, iw, 20, "Neues Gebot startet ihn neu", cfg.auAntiReset, () -> cfg.auAntiReset = !cfg.auAntiReset);
		textFit(c, "Beispiel: Nach " + cfg.auDuration + " s laufen noch einmal " + cfg.auAntiSec + " s.", i1, y + 110, iw, cfg.auAnti ? GREEN : DIM);
		textFit(c, cfg.auAntiReset ? "Bietet da jemand, geht es wieder bei " + cfg.auAntiSec + " s los." : "Danach ist Schluss, egal wer noch bietet.", i1, y + 122, iw, GREY);

		panel(c, x1, y + 150, w, 78, "Sieger");
		int hw = (iw - 6) / 2;
		choice(c, i1, y + 174, hw, "Summe pro Spieler", cfg.auSum, () -> cfg.auSum = true);
		choice(c, i1 + hw + 6, y + 174, hw, "Höchste Zahlung", !cfg.auSum, () -> cfg.auSum = false);
		toggle(c, i1, y + 200, iw, 20, "Gewinner-Fenster am Ende", cfg.auWinner, () -> cfg.auWinner = !cfg.auWinner);

		panel(c, x2, y, w, 142, "Anzeige");
		toggle(c, i2, y + 26, iw, 20, "Kleines Fenster im Spiel", cfg.auHud, () -> cfg.auHud = !cfg.auHud);
		btn(c, i2, y + 52, iw, 20, "Kleines Fenster verschieben", () -> client.setScreen(new PositionScreen(this, true)));
		btn(c, i2, y + 78, iw, 20, "Wieder oben rechts", () -> {
			cfg.auX = -1;
			cfg.auY = 6;
		});
		toggle(c, i2, y + 104, iw, 20, "Töne", cfg.auSound, () -> cfg.auSound = !cfg.auSound);

		panel(c, x2, y + 150, w, 78, "Statistik");
		boolean arm = Util.getMeasuringTimeMs() - armClear < 3000;
		btn(c, i2, y + 174, iw, 20, arm ? "Wirklich alles löschen?" : "Statistik löschen", () -> {
			if (Util.getMeasuringTimeMs() - armClear < 3000) {
				armClear = 0;
				cfg.auHistory.clear();
				Config.save();
			} else armClear = Util.getMeasuringTimeMs();
		});
		textFit(c, "Abgebrochene und Test-Auktionen zählen nicht mit.", i2, y + 204, iw, DIM);
		centeredFit(c, Pay.server() + ": Zahlungen werden an \"" + Pay.example(Pay.solia() ? 0 : 1) + "\" erkannt.", px + pw / 2, py + ph - 38, pw - 30, GREY);
		centeredFit(c, "Das kleine Fenster kannst du bei offenem Chat anklicken, um hierher zu kommen.", px + pw / 2, py + ph - 24, pw - 30, DIM);
	}
}
