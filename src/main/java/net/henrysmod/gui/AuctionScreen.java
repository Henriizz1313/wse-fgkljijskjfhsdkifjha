package net.henrysmod.gui;

import net.henrysmod.Auction;
import net.henrysmod.Config;
import net.henrysmod.Giveaway;
import net.henrysmod.Pay;
import net.henrysmod.Skins;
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

	public AuctionScreen(Screen parent) {
		super("Auktion", parent);
		pw = 480;
		ph = 292;
	}

	@Override
	protected void setup() {
		min = null;
		if (tab == 0 && Auction.state() == Auction.State.NONE) {
			min = makeField(px + 240, py + 118, 200, 18, "Mindestgebot, z.B. 50k (leer = keins)");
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
		Ui.rrad(c, x - 1, y - 1, w + 2, h + 2, 9, Ui.alpha(cfg.accent(), 0x44));
		Ui.rrad(c, x, y, w, h, 8, 0xD0101018);
	}

	/** Farbiger Knopf (gefüllt mit einer Farbe). */
	private void solid(DrawContext c, int x, int y, int w, int h, String label, int col, Runnable r) {
		boolean hv = hit(x, y, w, h);
		Ui.rrad(c, x, y, w, h, 7, hv ? Ui.lerp(col, 0xFFFFFFFF, 0.18f) : col);
		c.fillGradient(x + 4, y + 1, x + w - 4, y + h / 2, 0x30FFFFFF, 0);
		centered(c, label, x + w / 2, y + (h - 8) / 2, 0xFFFFFFFF);
		add(x, y, w, h, r);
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
		btn(c, px + 10, py + 8, 62, 18, "‹ Zurück", this::close);
		btn(c, px + pw - 28, py + 8, 18, 18, "×", () -> client.setScreen(null));
		int x = px + 84;
		for (int i = 0; i < TABS.length; i++) {
			int w = textRenderer.getWidth(tx(TABS[i])) + 22;
			final int t = i;
			if (tab == i) {
				Ui.rrad(c, x, py + 8, w, 18, 7, cfg.accent());
				centered(c, TABS[i], x + w / 2, py + 13, 0xFFFFFFFF);
			} else btn(c, x, py + 8, w, 18, TABS[i], () -> go(() -> tab = t));
			x += w + 6;
		}
		if (tab == 1) stats(c);
		else if (tab == 2) settings(c);
		else if (Auction.state() == Auction.State.NONE) create(c, delta);
		else run(c);
	}

	// ------------------------------------------------------------ Auktion erstellen
	private void create(DrawContext c, float delta) {
		int y0 = py + 42;
		card(c, px + 14, y0, 206, 172);
		card(c, px + 230, y0, pw - 244, 172);
		text(c, "Auktion erstellen", px + 26, y0 + 10, cfg.accent());
		ItemStack st = Auction.item();
		int ix = px + 14 + 103 - 36, iy = y0 + 30;
		boolean hv = hit(ix, iy, 72, 72);
		Ui.rrad(c, ix - 1, iy - 1, 74, 74, 10, hv ? cfg.accent() : 0x40FFFFFF);
		Ui.rrad(c, ix, iy, 72, 72, 9, hv ? 0xFF242434 : 0xFF181824);
		Runnable pick = () -> client.setScreen(new InvItemPickerScreen(this, "Item für die Auktion", Auction::setItem));
		if (st.isEmpty()) {
			bigCentered(c, "+", ix + 36, iy + 22, 3f, hv ? 0xFFFFFFFF : GREY);
			centered(c, "Item aus dem Inventar wählen", px + 117, iy + 84, GREY);
		} else {
			item(c, st, ix + 8, iy + 8, 3.5f);
			centered(c, cut(st.getName().getString(), 190), px + 117, iy + 82, 0xFFFFFFFF);
			centered(c, "Menge: " + st.getCount(), px + 117, iy + 94, GREY);
		}
		add(ix, iy, 72, 72, pick);
		btn(c, px + 34, y0 + 144, 166, 18, st.isEmpty() ? "Item wählen" : "Anderes Item wählen", pick);

		slider(c, "dur", px + 240, y0 + 10, 200, "Dauer", 10, 600, cfg.auDuration,
			v -> cfg.auDuration = Math.round(v / 5f) * 5, v -> time(Math.round(v)));
		text(c, "Mindestgebot", px + 240, y0 + 64, 0xFFDDDDEE);
		if (min != null) min.render(c, mx, my, delta);
		double m = Auction.minBid();
		if (m > 0) {
			String t = Pay.full(m);
			text(c, t, px + 440 - textRenderer.getWidth(t), y0 + 64, GOLD);
		}
		btn(c, px + 240, y0 + 106, 200, 18, cfg.auSum ? "Es zählt: Summe pro Spieler" : "Es zählt: höchste Einzelzahlung", () -> cfg.auSum = !cfg.auSum);
		text(c, "Gebote kommen per:", px + 240, y0 + 134, GREY);
		text(c, "/pay " + client.getSession().getUsername() + " <Betrag>", px + 240, y0 + 147, GREEN);

		int by = py + ph - 62;
		if (Giveaway.active) centered(c, "Es läuft gerade ein Giveaway. Beende es zuerst, sonst zählen Zahlungen doppelt.", px + pw / 2, by + 8, 0xFFFF9A6A);
		else if (st.isEmpty()) centered(c, "Wähle zuerst ein Item aus deinem Inventar.", px + pw / 2, by + 8, DIM);
		else {
			solid(c, px + 14, by, 300, 26, "Auktion starten", Ui.lerp(cfg.accent(), 0xFF000000, 0.25f), () -> go(() -> Auction.start(false)));
			btn(c, px + 322, by, pw - 336, 26, "Test-Auktion", () -> go(() -> Auction.start(true)));
		}
		centered(c, "Test-Auktion: erfundene Zahlungen zum Ausprobieren, zählt nicht in die Statistik.", px + pw / 2, py + ph - 24, DIM);
	}

	private static String time(long s) {
		return s / 60 + ":" + String.format("%02d", s % 60) + " min";
	}

	// ------------------------------------------------------------ laufende / beendete Auktion
	private void run(DrawContext c) {
		boolean done = Auction.state() == Auction.State.DONE;
		int y0 = py + 40, lw = 268, h = 202;
		card(c, px + 12, y0, lw, h);
		int x = px + 22;
		ItemStack st = Auction.item();

		String tag = done ? Auction.sold() ? "VERKAUFT" : "BEENDET" : Auction.paused() ? "PAUSE" : Auction.test() ? "TEST" : "LIVE";
		int tc = done ? Auction.sold() ? GOLD : GREY : Auction.paused() ? 0xFFFFB04A : GREEN;
		int tw = textRenderer.getWidth(tx(tag)) + 10;
		Ui.rrad(c, x, y0 + 12, tw, 14, 4, Ui.alpha(tc, done || Auction.paused() ? 0x50 : 0x30 + (int) (AuctionHud.pulse() * 0x40)));
		text(c, tag, x + 5, y0 + 15, tc);
		if (!st.isEmpty()) item(c, st, x + tw + 6, y0 + 8, 1.4f);
		String nm = (st.getCount() > 1 ? st.getCount() + "x " : "") + st.getName().getString();
		int nx = x + tw + 34, nw = px + 12 + lw - 8 - nx;
		float ns = Math.max(1f, Math.min(1.5f, nw / (float) textRenderer.getWidth(nm)));
		big(c, cut(nm, Math.round(nw / ns)), nx, y0 + 13, ns, 0xFFFFFFFF);

		// Zeit-Ring
		int cx = x + 32, cy = y0 + 70;
		long sec = (long) Math.ceil(Auction.remainingMs() / 1000.0);
		int col = done ? GREY : sec <= 5 ? 0xFFFF5555 : cfg.accent();
		AuctionHud.ring(c, cx, cy, 31, done ? 0f : Auction.progress(), col);
		String ts = sec >= 100 ? sec / 60 + ":" + String.format("%02d", sec % 60) : String.valueOf(sec);
		bigCentered(c, ts, cx, cy - (sec >= 100 ? 6 : 10), sec >= 100 ? 1.6f : 2.6f, col);
		int ex = Auction.justExtended();
		if (done) text(c, "Auktion beendet", x + 74, cy - 4, GREY);
		else {
			text(c, Auction.paused() ? "Pausiert" : ex > 0 ? "Verlängert +" + ex + " s" : "Restzeit", x + 74, cy - 16, ex > 0 || Auction.paused() ? cfg.accent() : GREY);
			int bx = x + 74;
			int[] add = {15, 30, 60};
			String[] lb = {"+15 s", "+30 s", "+1 min"};
			for (int i = 0; i < 3; i++) {
				final int a = add[i];
				btn(c, bx, cy, 50, 16, lb[i], () -> Auction.addTime(a));
				bx += 55;
			}
		}

		// höchste Summe
		List<Auction.Bidder> rank = Auction.ranking();
		Auction.Bidder lead = Auction.leader();
		text(c, cfg.auSum ? "HÖCHSTE SUMME" : "HÖCHSTES GEBOT", x, y0 + 112, GREY);
		if (lead != null) {
			String v = Pay.full(lead.value());
			float vs = Math.min(2.2f, 180f / textRenderer.getWidth(v));
			big(c, v, x, y0 + 125, vs, GOLD);
			text(c, "(" + Pay.brief(lead.value()) + ")", x + Math.round(textRenderer.getWidth(v) * vs) + 6, y0 + 132, GREY);
			AuctionHud.crown(c, x, y0 + 152);
			Skins.head(c, lead.name, x + 13, y0 + 148, 14);
			text(c, lead.name, x + 32, y0 + 151, GREEN);
			final String n = lead.name;
			add(x + 11, y0 + 146, textRenderer.getWidth(n) + 26, 18, () -> copy(n));
		} else {
			big(c, "Noch kein Gebot", x, y0 + 127, 1.4f, GREY);
			if (Auction.minBid() > 0) text(c, "Mindestens " + Pay.full(Auction.minBid()), x, y0 + 150, DIM);
		}
		text(c, cfg.auSum ? "Summe pro Spieler" : "Höchste Einzelzahlung", x, y0 + 173, cfg.accent());
		text(c, cfg.auSum ? "Die höchste Summe gewinnt" : "Die größte Zahlung gewinnt", x, y0 + 185, GREY);

		payments(c, rank, px + 12 + lw + 8, y0, pw - lw - 32, h);

		// Knöpfe unten
		int by = py + ph - 42;
		if (done) {
			solid(c, px + 12, by, 226, 26, "Neue Auktion", Ui.lerp(cfg.accent(), 0xFF000000, 0.25f), () -> go(Auction::reset));
			btn(c, px + 246, by, pw - 258, 26, "Statistik ansehen", () -> go(() -> tab = 1));
		} else {
			solid(c, px + 12, by, 226, 26, Auction.paused() ? "Fortsetzen" : "Pausieren", Ui.lerp(cfg.accent(), 0xFF000000, 0.25f), Auction::togglePause);
			boolean arm = Util.getMeasuringTimeMs() - armCancel < 3000;
			solid(c, px + 246, by, pw - 258, 26, arm ? "Wirklich abbrechen?" : "Abbrechen – kein Verkauf", arm ? 0xFFC02A3A : 0xFF5A1A24, () -> {
				if (Util.getMeasuringTimeMs() - armCancel < 3000) {
					armCancel = 0;
					go(Auction::cancel);
				} else armCancel = Util.getMeasuringTimeMs();
			});
		}
	}

	private void payments(DrawContext c, List<Auction.Bidder> rank, int x, int y, int w, int h) {
		card(c, x, y, w, h);
		Ui.rrad(c, x + 6, y + 6, w - 12, 28, 6, Ui.alpha(cfg.accent(), 0x44));
		text(c, cut("/pay " + client.getSession().getUsername(), w - 26), x + 12, y + 10, 0xFFFFFFFF);
		Auction.Bidder lead = Auction.leader();
		String need = "Platz 1 ab " + Pay.brief(lead == null ? Math.max(1, Auction.minBid()) : lead.value() + 1);
		text(c, need, x + 12, y + 21, GOLD);
		add(x + 6, y + 6, w - 12, 28, () -> copy("/pay " + client.getSession().getUsername() + " "));
		text(c, "Gesamt " + Pay.full(Auction.income()), x + 10, y + 40, 0xFFDDDDEE);
		int n = Auction.PAYMENTS.size();
		text(c, n + (n == 1 ? " Zahlung" : " Zahlungen"), x + 10, y + 51, GREY);
		c.fill(x + 8, y + 62, x + w - 8, y + 63, 0x30FFFFFF);

		int rowH = 15, vis = 8, ly = y + 66;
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
				val = Pay.brief(b.value());
				if (b.count > 1) extra = "×" + b.count;
				if (hit(x + 6, yy, w - 14, rowH)) tip = b.name + ": " + Pay.full(b.sum) + " in " + b.count + (b.count == 1 ? " Zahlung" : " Zahlungen");
			} else {
				Auction.Payment p = Auction.PAYMENTS.get(n - 1 - idx);
				name = p.name();
				val = p.before() > 0 ? Pay.brief(p.before()) + " → " + Pay.brief(p.after()) : Pay.brief(p.amount());
				if (hit(x + 6, yy, w - 14, rowH)) tip = p.name() + " hat " + Pay.full(p.amount()) + " gezahlt · zusammen " + Pay.full(p.after());
			}
			if (hit(x + 6, yy, w - 14, rowH)) Ui.rrad(c, x + 6, yy, w - 14, rowH - 1, 4, 0x28FFFFFF);
			Skins.head(c, name, x + 9, yy + 2, 10);
			int vw = textRenderer.getWidth(val);
			text(c, val, x + w - 12 - vw, yy + 3, GREEN);
			int ew = extra.isEmpty() ? 0 : textRenderer.getWidth(extra) + 3;
			String nm = cut(name, w - 40 - vw - ew);
			text(c, nm, x + 23, yy + 3, 0xFFFFFFFF);
			if (ew > 0) text(c, extra, x + 26 + textRenderer.getWidth(nm), yy + 3, DIM);
			add(x + 6, yy, w - 14, rowH - 1, () -> copy(name));
		}
		if (size > vis) {
			int th = vis * rowH, bh = Math.max(12, th * vis / size);
			c.fill(x + w - 5, ly, x + w - 3, ly + th, 0x30FFFFFF);
			int by = ly + (th - bh) * listOff / (size - vis);
			c.fill(x + w - 5, by, x + w - 3, by + bh, cfg.accent());
		}
		// kleine Umschalter unter der Liste, neben dem Gesamt-Betrag wäre zu eng
		int byy = y + h - 15;
		btn(c, x + 7, byy, w / 2 - 10, 12, cfg.auGroup ? "Gruppiert" : "Einzeln", () -> {
			cfg.auGroup = !cfg.auGroup;
			listOff = 0;
		});
		if (Auction.live()) btn(c, x + w / 2 + 3, byy, w / 2 - 10, 12, "Rückgängig", Auction::undo);
		centered(c, tip != null ? tip : "Maus auf eine Zahlung zeigt Details · Klick = Name kopieren", px + pw / 2, py + ph - 12, tip != null ? 0xFFFFFFFF : DIM);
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
		String[][] boxes = {{"Auktionen", String.valueOf(hist.size())}, {"Einnahmen", Pay.brief(total)},
			{"Ø pro Auktion", hist.isEmpty() ? "–" : Pay.brief(total / hist.size())}, {"Rekord", best > 0 ? Pay.brief(best) : "–"}};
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
			String v = Pay.full(s.spent);
			int vw = textRenderer.getWidth(v);
			text(c, cut(s.name, 150 - Math.max(0, vw - 60)), px + 57, y, 0xFFFFFFFF);
			text(c, v, px + 268 - vw, y, GREEN);
			int full = 211;
			c.fill(px + 57, y + 11, px + 57 + full, y + 13, 0x26FFFFFF);
			c.fill(px + 57, y + 11, px + 57 + Math.max(2, (int) (full * s.spent / max)), y + 13, rc == DIM ? cfg.accent() : rc);
			if (hit(px + 18, y - 1, 254, 19)) centered(c, s.name + ": " + s.wins + "x gewonnen, " + s.auctions + "x mitgeboten, höchste Summe " + Pay.full(s.biggest),
				px + pw / 2, py + ph - 13, 0xFFFFFFFF);
		}
		for (int i = 0; i < Math.min(vis, hist.size()); i++) {
			Auction.Sale s = hist.get(hist.size() - 1 - i);
			int y = ly + 22 + i * 20, w = pw - 318;
			String v = Pay.brief(s.sum);
			int vw = textRenderer.getWidth(v);
			text(c, cut((s.count > 1 ? s.count + "x " : "") + s.item, w - vw - 4), px + 294, y, 0xFFFFFFFF);
			text(c, v, px + 294 + w - vw, y, GOLD);
			text(c, cut("an " + s.winner, w), px + 294, y + 9, GREY);
		}
	}

	// ------------------------------------------------------------ Einstellungen
	private void settings(DrawContext c) {
		int x1 = px + 20, x2 = px + pw / 2 + 6, w = pw / 2 - 26, y = py + 46;
		text(c, "Zeit", x1, y, cfg.accent());
		toggle(c, x1, y + 14, w, 18, "Bei späten Geboten verlängern", cfg.auExtend, () -> cfg.auExtend = !cfg.auExtend);
		slider(c, "snipe", x1, y + 42, w, "Verlängern, wenn weniger übrig ist als", 3, 60, cfg.auSnipe, v -> cfg.auSnipe = Math.round(v), v -> Math.round(v) + " s");
		slider(c, "ext", x1, y + 72, w, "Verlängern um", 5, 60, cfg.auExtendSec, v -> cfg.auExtendSec = Math.round(v), v -> Math.round(v) + " s");
		text(c, "Sieger", x1, y + 104, cfg.accent());
		btn(c, x1, y + 118, w, 18, cfg.auSum ? "Summe pro Spieler zählt" : "Höchste Einzelzahlung zählt", () -> cfg.auSum = !cfg.auSum);

		text(c, "Anzeige", x2, y, cfg.accent());
		toggle(c, x2, y + 14, w, 18, "Kleines Fenster im Spiel", cfg.auHud, () -> cfg.auHud = !cfg.auHud);
		btn(c, x2, y + 38, w, 18, "Kleines Fenster verschieben", () -> client.setScreen(new PositionScreen(this, true)));
		btn(c, x2, y + 62, w, 18, "Wieder oben rechts", () -> {
			cfg.auX = -1;
			cfg.auY = 6;
		});
		toggle(c, x2, y + 86, w, 18, "Töne", cfg.auSound, () -> cfg.auSound = !cfg.auSound);
		boolean arm = Util.getMeasuringTimeMs() - armClear < 3000;
		btn(c, x2, y + 118, w, 18, arm ? "Wirklich alles löschen?" : "Statistik löschen", () -> {
			if (Util.getMeasuringTimeMs() - armClear < 3000) {
				armClear = 0;
				cfg.auHistory.clear();
				Config.save();
			} else armClear = Util.getMeasuringTimeMs();
		});
		int yy = py + 206;
		text(c, "Zahlungen werden im Chat erkannt: \"Du hast $1 von Name erhalten.\"", x1, yy, GREY);
		text(c, "Anderes Format? Das Muster 'gaRegex' steht in config/henrysmod.json.", x1, yy + 13, DIM);
		text(c, "Das kleine Fenster kannst du bei offenem Chat anklicken, um hierher zu kommen.", x1, yy + 26, DIM);
		text(c, "Abgebrochene Auktionen und Test-Auktionen zählen nicht in die Statistik.", x1, yy + 39, DIM);
	}
}
