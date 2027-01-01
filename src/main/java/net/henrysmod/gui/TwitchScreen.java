package net.henrysmod.gui;

import net.henrysmod.Config;
import net.henrysmod.Giveaway;
import net.henrysmod.Twitch;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.util.Util;

/** Twitch-Glück: eigener Kanal und wie viel mehr Chance jede Rolle beim Giveaway hat. */
public class TwitchScreen extends BaseScreen {
	private static final int GREY = 0xFFA6A6B8, GREEN = 0xFF7CF08C;
	private static final int ROWS = 9;
	private TextFieldWidget channel;
	private java.util.List<String> list = java.util.List.of();
	/** Twitch-Name -> Spielername. */
	private final java.util.Map<String, String> inGame = new java.util.HashMap<>();
	private long listAt = -5000;
	private int scroll;
	private String chosen;

	public TwitchScreen(Screen parent) {
		super("Twitch-Glück", parent);
		pw = 520;
		ph = 314;
	}

	@Override
	protected void onScroll(double v) {
		if (mx < px + 258) scroll = Math.max(0, scroll - (int) Math.signum(v));
	}

	/** Alle Zuschauer, die im Chat waren, mit ihren Rollen. */
	private void people(DrawContext c, int x, int y, int w) {
		if (Util.getMeasuringTimeMs() - listAt > 1000) {
			listAt = Util.getMeasuringTimeMs();
			list = Twitch.viewers();
			inGame.clear();
			for (String n : Giveaway.entrants) {
				String v = Twitch.viewer(n);
				if (v != null) inGame.put(v, n);
			}
			for (var e : cfg.gaLinks.entrySet()) inGame.putIfAbsent(e.getKey(), e.getValue().mc);
		}
		text(c, "Zuschauer im Chat", x, y, 0xFFDDDDEE);
		String n = String.valueOf(list.size());
		text(c, n, x + w - textRenderer.getWidth(n), y, cfg.accent());
		if (list.isEmpty()) {
			textFit(c, "Wer im Chat schreibt, steht gleich hier", x, y + 22, w, GREY);
			textFit(c, "mit seiner Rolle. Gleiche und ähnliche", x, y + 34, w, GREY);
			textFit(c, "Spielernamen erkennt die Mod selbst.", x, y + 46, w, GREY);
			return;
		}
		scroll = Math.max(0, Math.min(scroll, list.size() - ROWS));
		for (int i = 0; i < ROWS && i + scroll < list.size(); i++) {
			String who = list.get(i + scroll), mc = inGame.get(who);
			int r = Twitch.rolesOf(who), yy = y + 13 + i * 14, col = r == 0 ? GREY : Twitch.COLORS[31 - Integer.numberOfLeadingZeros(r)];
			float k = hover(x - 4, yy, w + 8, 13);
			Ui.rrad(c, x - 4, yy, w + 8, 13, 4, Ui.lerpA(0x12FFFFFF, Ui.alpha(cfg.accent(), 0x60), k));
			Ui.dot(c, x + 4, yy + 6, 5, col);
			String role = k > 0.5f ? "Spieler wählen" : r == 0 ? "ohne Rolle" : Twitch.names(r);
			int rw = Math.min(96, textRenderer.getWidth(tx(role)));
			textFit(c, role, x + w - rw, yy + 3, rw, k > 0.5f ? 0xFFFFFFFF : col);
			textFit(c, who + (mc == null || mc.equalsIgnoreCase(who) ? "" : " = " + mc), x + 11, yy + 3, w - rw - 17, mc == null ? 0xFFFFFFFF : GREEN);
			addSelf(x - 4, yy, w + 8, 13, () -> {
				chosen = who;
				scroll = 0;
			});
		}
		if (list.size() > ROWS) bar(c, x + w + 7, y + 13, list.size());
	}

	private void bar(DrawContext c, int x, int y, int size) {
		int th = ROWS * 14, bh = Math.max(12, th * ROWS / size);
		Ui.rrad(c, x, y, 3, th, 1, 0x38FFFFFF);
		Ui.rrad(c, x, y + (th - bh) * scroll / (size - ROWS), 3, bh, 1, cfg.accent());
	}

	/** Zuschauer von Hand mit einem Spieler aus dem Giveaway verbinden. */
	private void choose(DrawContext c, int x, int y, int w) {
		textFit(c, "Wer ist " + chosen + " im Spiel?", x, y, w, 0xFFDDDDEE);
		java.util.List<String> l = new java.util.ArrayList<>();
		l.add("‹ Zurück");
		boolean linked = cfg.gaLinks.containsKey(chosen);
		if (linked) l.add("Verbindung lösen");
		l.addAll(Giveaway.entrants);
		int top = linked ? 2 : 1;
		if (l.size() == top) textFit(c, "Hier stehen die Teilnehmer vom Giveaway.", x, y + 20 + top * 14, w, GREY);
		scroll = Math.max(0, Math.min(scroll, l.size() - ROWS));
		for (int i = 0; i < ROWS && i + scroll < l.size(); i++) {
			int idx = i + scroll, yy = y + 13 + i * 14;
			String n = l.get(idx);
			Ui.rrad(c, x - 4, yy, w + 8, 13, 4, Ui.lerpA(0x12FFFFFF, Ui.alpha(cfg.accent(), 0x60), hover(x - 4, yy, w + 8, 13)));
			if (idx >= top) net.henrysmod.Skins.head(c, n, x, yy + 1, 11);
			textFit(c, n, x + (idx >= top ? 16 : 2), yy + 3, w - 20, idx >= top ? 0xFFFFFFFF : GREY);
			addSelf(x - 4, yy, w + 8, 13, () -> {
				if (idx >= top) Twitch.link(chosen, n);
				else if (idx == 1) Twitch.unlink(chosen);
				chosen = null;
				listAt = 0;
				scroll = 0;
			});
		}
		if (l.size() > ROWS) bar(c, x + w + 7, y + 13, l.size());
	}

	@Override
	protected void setup() {
		channel = makeField(px + 28, py + 62, 212, 20, "Dein Twitch-Name");
		channel.setMaxLength(80);
		channel.setText(cfg.gaTwitch);
		channel.setChangedListener(t -> cfg.gaTwitch = t);
		channel.setFocused(false);
		setFocused(null);
	}

	/** Zeile unter dem Kanal: verbunden, falsch geschrieben, sucht noch ... */
	static void status(BaseScreen s, DrawContext c, int x, int y, int w, boolean on) {
		String nm = Twitch.name(s.cfg.gaTwitch);
		int col = GREY;
		String st;
		if (s.cfg.gaTwitch.isBlank()) st = "Noch kein Kanal eingetragen";
		else if (nm.isEmpty()) {
			st = "Das ist kein Twitch-Name";
			col = 0xFFFF6A6A;
		} else if (!on) st = "Schalter unten ist aus";
		else if (net.minecraft.client.MinecraftClient.getInstance().world == null) st = "Verbindet sich, sobald du spielst";
		else switch (Twitch.state()) {
			case ON -> {
				st = "Verbunden mit " + nm;
				col = GREEN;
			}
			case MISSING -> {
				st = "Kanal nicht gefunden";
				col = 0xFFFF6A6A;
			}
			default -> {
				st = "Verbinde ...";
				col = 0xFFFFB04A;
			}
		}
		Ui.dot(c, x + 4, y + 4, 6, col);
		s.textFit(c, st, x + 12, y, w - 12, col);
	}

	@Override
	protected void draw(DrawContext c, float delta) {
		header(c, "Twitch-Glück");
		int y0 = py + 40, h = ph - 102, x = px + 28, w = 212;
		Ui.card(c, px + 14, y0, 240, h, 10, 0f);
		text(c, "Dein Twitch-Kanal", x, y0 + 9, 0xFFDDDDEE);
		channel.render(c, mx, my, delta);
		status(this, c, x, y0 + 49, w, true);
		Ui.hline(c, x, y0 + 66, w, cfg.accent(), cfg.accent(), 0x70);
		if (chosen == null) people(c, x, y0 + 72, w);
		else choose(c, x, y0 + 72, w);

		int x2 = px + 262, w2 = pw - 276;
		Ui.card(c, x2, y0, w2, h, 10, 0f);
		for (int i = 0; i < Twitch.ROLES.length; i++) {
			final int n = i;
			int y = y0 + 10 + i * 30;
			Ui.dot(c, x2 + 15, y + 4, 6, Twitch.COLORS[i]);
			slider(c, "luck" + i, x2 + 24, y, w2 - 40, Twitch.ROLES[i], 0.5f, 10f, cfg.gaLuck[i], v -> cfg.gaLuck[n] = Math.round(v * 2) / 2f, v -> Twitch.times(Math.round(v * 2) / 2f) + " Glück");
		}
		int yr = y0 + 10 + 5 * 30;
		Ui.dot(c, x2 + 15, yr + 4, 6, 0xFFFF9A6A);
		slider(c, "recent", x2 + 24, yr, w2 - 40, "Schon gewonnen: halbes Glück", 0f, 10f, cfg.gaRecent, v -> cfg.gaRecent = Math.round(v), v -> Math.round(v) == 0 ? "aus" : "letzte " + Math.round(v));
		centeredFit(c, "1x = normal. Bei mehreren Rollen zählt die höchste.", x2 + w2 / 2, y0 + h - 15, w2 - 16, GREY);

		centeredFit(c, "Follower verrät Twitch nur, wenn dein Chat auf \"Nur Follower\" steht. Falsche Rolle? Beim Giveaway Rechtsklick auf den Namen.", px + pw / 2, py + ph - 17, pw - 110, GREY);
		int by = py + ph - 52, bw = (pw - 36) / 2;
		btn(c, px + 14, by, bw, 24, "Alle auf 1x", () -> java.util.Arrays.fill(cfg.gaLuck, 1f));
		primary(c, px + 22 + bw, by, bw, 24, "Fertig", () -> {
			Config.save();
			close();
		});
	}
}
