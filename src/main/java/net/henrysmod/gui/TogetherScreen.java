package net.henrysmod.gui;

import net.henrysmod.Config;
import net.henrysmod.Lang;
import net.henrysmod.Skins;
import net.henrysmod.Together;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.network.PlayerListEntry;

import java.util.ArrayList;
import java.util.List;

/** Holo-TV zusammen gucken: Leute einladen und sehen, wer dabei ist. */
public class TogetherScreen extends BaseScreen {
	private static final int ROW = 24, ROWS = 7;
	private int scroll;

	public TogetherScreen(Screen parent) {
		super("Zusammen gucken", parent);
		pw = 340;
		ph = 330;
	}

	@Override
	protected void setup() {
		String t = field == null ? "" : field.getText();
		field = makeField(px + 14, py + 78, pw - 28, 18, Lang.t("Spieler suchen"));
		field.setText(t);
	}

	@Override
	protected void onScroll(double amount) {
		scroll -= (int) Math.signum(amount);
	}

	@Override
	protected void draw(DrawContext c, float delta) {
		header(c, "Zusammen gucken");
		int x = px + 14, w = pw - 28, cx = px + pw / 2;
		if (Together.guest()) {
			Skins.head(c, Together.host(), cx - 20, py + 60, 40);
			centeredFit(c, Lang.t("Du guckst bei") + " " + Together.host(), cx, py + 112, w, 0xFFFFFFFF);
			centeredFit(c, Together.info(), cx, py + 130, w, 0xFF9FE8B8);
			centeredFit(c, "Pause, Spulen und das Video bestimmt nur der Besitzer.", cx, py + 150, w, 0xFFA0A0B4);
			primary(c, cx - 80, py + 176, 160, 22, "Nicht mehr mitgucken", () -> {
				Together.leave();
				close();
			});
			return;
		}
		centeredFit(c, "Nur du steuerst dein Hologramm. Die anderen gucken zu.", cx, py + 40, w, 0xFFFFFFFF);
		centeredFit(c, "Sie sehen nur das YouTube-Video, nie deine Seite, dein Konto oder E-Mails.", cx, py + 54, w, 0xFF9FE8B8);
		field.render(c, mx, my, delta);
		String q = field.getText().strip().toLowerCase();
		List<String> names = new ArrayList<>(Together.GUESTS.keySet());
		if (client.getNetworkHandler() != null) client.getNetworkHandler().getPlayerList().stream().map(PlayerListEntry::getProfile).map(p -> p.name())
			.filter(n -> n.matches("\\w{2,16}") && !n.equalsIgnoreCase(client.getSession().getUsername()) && !names.contains(n)).sorted(String.CASE_INSENSITIVE_ORDER).forEach(names::add);
		names.removeIf(n -> !n.toLowerCase().contains(q));
		int max = Math.max(0, names.size() - ROWS), y = py + 104;
		scroll = Math.max(0, Math.min(max, scroll));
		if (!Together.online()) centeredFit(c, Together.problem().isEmpty() ? "Verbinde" : Together.problem(), cx, y + 60, w, 0xFFFFC04A);
		else if (names.isEmpty()) centeredFit(c, "Hier ist gerade niemand zum Einladen.", cx, y + 60, w, 0xFFA0A0B4);
		else for (int i = 0; i < Math.min(ROWS, names.size()); i++) {
			String n = names.get(i + scroll);
			Together.Status st = Together.GUESTS.get(n);
			int ry = y + i * ROW;
			Ui.card(c, x, ry, w - 8, ROW - 3, 7, st == Together.Status.WATCHING ? 1 : 0);
			Skins.head(c, n, x + 5, ry + 4, 13);
			textFit(c, n, x + 24, ry + 7, 120, 0xFFFFFFFF);
			if (st == null) primary(c, x + w - 100, ry + 2, 88, ROW - 7, "Einladen", () -> Together.invite(n));
			else {
				textFit(c, st == Together.Status.WATCHING ? "guckt mit" : "eingeladen", x + w - 158, ry + 7, 58, st == Together.Status.WATCHING ? 0xFF6BE38A : 0xFFFFD46B);
				btn(c, x + w - 96, ry + 2, 84, ROW - 7, "Entfernen", () -> Together.remove(n));
			}
		}
		if (max > 0) scrollbar(c, px + pw - 16, y, ROWS * ROW, scroll, max);
		int by = py + ph - 48;
		toggle(c, x, by, w / 2 - 4, 20, "Einladungen bekommen", cfg.hoInvites, () -> {
			cfg.hoInvites = !cfg.hoInvites;
			Config.save();
		});
		btn(c, x + w / 2 + 4, by, w / 2 - 4, 20, "Für alle beenden", Together::stopSharing);
		centeredFit(c, "Die anderen brauchen auch die Mod. Es geht mit YouTube.", cx, py + ph - 18, w, 0xFF8C8CA2);
	}
}
