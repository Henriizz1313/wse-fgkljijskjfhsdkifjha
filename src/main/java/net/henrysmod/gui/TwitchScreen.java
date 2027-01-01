package net.henrysmod.gui;

import net.henrysmod.Config;
import net.henrysmod.Twitch;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;

/** Twitch-Glück: eigener Kanal und wie viel mehr Chance jede Rolle beim Giveaway hat. */
public class TwitchScreen extends BaseScreen {
	private static final int GREY = 0xFFA6A6B8, GREEN = 0xFF7CF08C;
	private TextFieldWidget channel;

	public TwitchScreen(Screen parent) {
		super("Twitch-Glück", parent);
		pw = 520;
		ph = 300;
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

	@Override
	protected void draw(DrawContext c, float delta) {
		header(c, "Twitch-Glück");
		int y0 = py + 40, h = ph - 88, x = px + 28, w = 212;
		Ui.card(c, px + 14, y0, 240, h, 10, 0f);
		text(c, "Dein Twitch-Kanal", x, y0 + 9, 0xFFDDDDEE);
		channel.render(c, mx, my, delta);
		String nm = Twitch.name(cfg.gaTwitch);
		int col = GREY;
		String st;
		if (cfg.gaTwitch.isBlank()) st = "Noch kein Kanal eingetragen";
		else if (nm.isEmpty()) {
			st = "Das ist kein Twitch-Name";
			col = 0xFFFF6A6A;
		} else if (client.world == null) st = "Verbindet sich, sobald du spielst";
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
		Ui.dot(c, x + 4, y0 + 53, 6, col);
		textFit(c, st, x + 12, y0 + 49, w - 12, col);
		Ui.hline(c, x, y0 + 66, w, cfg.accent(), cfg.accent(), 0x70);
		text(c, "Zuschauer schreiben im Twitch-Chat:", x, y0 + 76, GREY);
		text(c, "!mc Minecraft-Name", x, y0 + 89, GREEN);
		textFit(c, "Dann kennt die Mod ihre Rolle.", x, y0 + 102, w, GREY);
		textFit(c, "Verknüpft: " + cfg.gaLinks.size() + (Twitch.last.isEmpty() ? "" : "  ·  zuletzt " + Twitch.last), x, y0 + 120, w, 0xFFFFFFFF);
		textFit(c, "Follower erkennt Twitch nur, wenn dein", x, y0 + 142, w, GREY);
		textFit(c, "Chat auf \"Nur Follower\" steht" + (Twitch.state() == Twitch.State.ON ? Twitch.followersOnly() ? " (ist an)." : " (ist aus)." : "."), x, y0 + 154, w, Twitch.followersOnly() ? GREEN : GREY);
		textFit(c, "Sonst beim Giveaway: Rechtsklick auf", x, y0 + 172, w, GREY);
		textFit(c, "einen Namen gibt ihm eine Rolle.", x, y0 + 184, w, GREY);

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

		int by = py + ph - 38, bw = (pw - 36) / 2;
		btn(c, px + 14, by, bw, 24, "Alle auf 1x", () -> java.util.Arrays.fill(cfg.gaLuck, 1f));
		primary(c, px + 22 + bw, by, bw, 24, "Fertig", () -> {
			Config.save();
			close();
		});
	}
}
