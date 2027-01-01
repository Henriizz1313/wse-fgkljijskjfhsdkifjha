package net.henrysmod.gui;

import net.henrysmod.Config;
import net.henrysmod.Lang;
import net.henrysmod.Skins;
import net.henrysmod.Tel;
import net.henrysmod.TelShare;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.input.CharInput;
import net.minecraft.client.input.KeyInput;

import java.util.List;

/** Telefon-App: eigene Nummer, Tastenfeld, Kontakte, Verlauf, Geräte. Während eines Anrufs der Gesprächs-Bildschirm. */
public class TelScreen extends BaseScreen {
	private static final String[] TABS = {"Tasten", "Kontakte", "Verlauf", "Optionen"};
	private static final int GREEN = 0xFF34C759, RED = 0xFFFF3B30, GREY = 0xFFA0A0B4;
	private static int tab;
	private static String dial = "";
	private static boolean groups;
	private static Tel.Group open;
	private int scroll;
	private TextFieldWidget name, num;
	private long copied;

	public TelScreen(Screen parent) {
		super("Telefon", parent);
		pw = 224;
		ph = 404;
	}

	@Override
	protected void setup() {
		String a = name == null ? "" : name.getText(), b = num == null ? dial : num.getText();
		name = num = null;
		if (tab != 1 || calling()) {
			setFocused(null);
			return;
		}
		if (groups) {
			if (open != null) return;
			name = makeField(px + 14, py + 120, pw - 28, 18, Lang.t("Name der Gruppe"));
			name.setMaxLength(18);
			name.setText(a);
			return;
		}
		num = makeField(px + 14, py + 142, pw - 28, 18, Lang.t("Nummer, 555 …"));
		num.setText(b);
		name = makeField(px + 14, py + 120, pw - 28, 18, Lang.t("Name"));
		name.setMaxLength(16);
		name.setText(a);
	}

	/** Im Anruf auf „Zurück“ geklickt: Kontakte und Tasten zeigen, der Anruf läuft weiter. */
	private boolean home;
	private boolean shown = calling();

	/** Ist gerade der Gesprächs-Bildschirm zu sehen? */
	private boolean calling() {
		return Tel.state == Tel.State.INCOMING || Tel.state != Tel.State.IDLE && !home;
	}

	private void back() {
		if (!calling() || Tel.state == Tel.State.INCOMING) {
			close();
			return;
		}
		home = true;
		tab = 1;
		groups = false;
		open = null;
		pop = null;
		scroll = 0;
		if (cfg.phone) net.henrysmod.PhoneSound.back();
	}

	@Override
	protected void navButtons(DrawContext c) {
		btn(c, px + 10, py + 8, 20, 17, "‹", this::back);
		btn(c, px + pw - 28, py + 8, 18, 17, "×", this::leave);
	}

	/** Anrufen; läuft schon ein Gespräch, wird die Nummer dazugeholt. */
	private void ring(List<String> l) {
		home = !Tel.invite(l);
	}

	private void ring(String n) {
		if (Tel.state == Tel.State.IDLE) Tel.dial(n);
		else ring(List.of(Tel.digits(n)));
	}

	private void ring(Tel.Group g) {
		if (Tel.state == Tel.State.IDLE) Tel.dial(g);
		else ring(g.numbers.stream().filter(n -> Tel.contact(n) != null).toList());
	}

	private static String verb(String n) {
		return Tel.state != Tel.State.IDLE && Tel.people().stream().anyMatch(p -> p.number().equals(n)) ? "Im Anruf" : verb();
	}

	private static String verb() {
		return Tel.state == Tel.State.IDLE ? "Anrufen" : "Dazuholen";
	}

	@Override
	protected void onScroll(double amount) {
		scroll -= (int) Math.signum(amount);
	}

	@Override
	protected void draw(DrawContext c, float delta) {
		if (Tel.state == Tel.State.IDLE) home = false;
		if (shown != calling()) {
			shown = calling();
			clearAndInit();
		}
		header(c, "Telefon");
		if (calling()) {
			call(c);
			return;
		}
		int cx = px + pw / 2;
		if (home) {
			// der Anruf läuft weiter: grüner Balken führt zurück
			int x = px + 14, w = pw - 28;
			Ui.rrad(c, x, py + 33, w, 29, 9, Ui.lerp(GREEN, 0xFFFFFFFF, 0.18f * hover(x, py + 33, w, 29)));
			centeredFit(c, Tel.name() + "  ·  " + Lang.t(Tel.info()), cx, py + 38, w - 12, 0xFFFFFFFF);
			centeredFit(c, "Zurück zum Anruf", cx, py + 50, w - 12, 0xFFFFFFFF);
			addSelf(x, py + 33, w, 29, () -> home = false);
		} else {
			centered(c, "Deine Nummer", cx, py + 38, GREY);
			bigCentered(c, Tel.pretty(Tel.number()), cx, py + 50, 1.5f, GREEN);
			addSelf(px + 20, py + 36, pw - 40, 28, () -> {
				client.keyboard.setClipboard(Tel.number());
				copied = System.currentTimeMillis();
			});
		}
		String said = Tel.said();
		centeredFit(c, !said.isEmpty() ? said : System.currentTimeMillis() - copied < 2000 ? "Kopiert" : home ? "" : Tel.online() ? "Klick kopiert deine Nummer" : "Verbinde mit dem Telefonnetz", cx, py + 66, pw - 24, said.isEmpty() ? 0xFF8C8CA2 : 0xFFFFD46B);
		tabPad = 9;
		int tw = 0;
		for (String t : TABS) tw += textRenderer.getWidth(tx(t)) + tabPad;
		tabs(c, px + (pw - tw) / 2, py + 78, 16, TABS, tab, i -> {
			tab = i;
			scroll = 0;
			if (i == 3) Tel.findDevices();
			clearAndInit();
		});
		switch (tab) {
			case 0 -> keys(c, cx);
			case 1 -> {
				int w = (pw - 34) / 2;
				if (groups) {
					btn(c, px + 14, py + 99, w, 16, "Kontakte", () -> sub(false));
					primary(c, px + 20 + w, py + 99, w, 16, "Gruppen", GREEN, () -> sub(true));
					if (open == null) groups(c);
					else group(c, open);
				} else {
					primary(c, px + 14, py + 99, w, 16, "Kontakte", GREEN, () -> sub(false));
					btn(c, px + 20 + w, py + 99, w, 16, "Gruppen", () -> sub(true));
					contacts(c);
				}
			}
			case 2 -> past(c);
			default -> options(c);
		}
	}

	private void keys(DrawContext c, int cx) {
		String who = Tel.who(dial);
		bigCentered(c, dial.isEmpty() ? "–" : Tel.pretty(dial), cx, py + 112, 1.7f, 0xFFFFFFFF);
		centeredFit(c, who, cx, py + 130, pw - 30, GREEN);
		String k = "123456789 0<";
		int d = 42, gap = 12, x0 = cx - (3 * d + 2 * gap) / 2, y0 = py + 146;
		for (int i = 0; i < 12; i++) {
			char ch = k.charAt(i);
			if (ch == ' ') continue;
			int x = x0 + i % 3 * (d + gap), y = y0 + i / 3 * (d + 6);
			float h = hover(x, y, d, d);
			Ui.dot(c, x + d / 2, y + d / 2, d, Ui.lerp(0xFF2C2C38, 0xFF56566A, h));
			bigCentered(c, ch == '<' ? "‹" : String.valueOf(ch), x + d / 2, y + d / 2 - 7, 1.8f, 0xFFFFFFFF);
			addSelf(x, y, d, d, () -> press(ch));
		}
		int y = y0 + 4 * (d + 6) + 2;
		primary(c, cx - 56, y, 112, 22, verb(), GREEN, () -> ring(dial));
		if (who.isEmpty() && dial.length() == 10) btn(c, cx - 56, y + 26, 112, 16, "Als Kontakt speichern", () -> {
			tab = 1;
			groups = false;
			num = null;
			clearAndInit();
		});
	}

	private void press(char ch) {
		if (ch == '<') dial = dial.isEmpty() ? "" : dial.substring(0, dial.length() - 1);
		else if (dial.length() < 10) dial += ch;
	}

	private void row(DrawContext c, int y, String n, String number, String info, int col, String b1, Runnable r1, String b2, Runnable r2) {
		int x = px + 12, w = pw - 24;
		Ui.card(c, x, y, w, 30, 8, 0);
		if (!n.isEmpty()) Skins.head(c, n, x + 6, y + 7, 16);
		online(c, number, x + 21, y + 22);
		textFit(c, n.isEmpty() ? Tel.pretty(number) : n, x + 27, y + 5, w - 108, 0xFFFFFFFF);
		textFit(c, info, x + 27, y + 17, w - 108, col);
		primary(c, x + w - 76, y + 7, 46, 16, b1, GREEN, r1);
		btn(c, x + w - 26, y + 7, 20, 16, b2, r2);
	}

	private void contacts(DrawContext c) {
		name.render(c, mx, my, 0);
		num.render(c, mx, my, 0);
		String nr = Tel.digits(num.getText()), nm = name.getText().strip();
		primary(c, px + 14, py + 164, pw - 28, 18, "Kontakt speichern", () -> {
			if (nr.length() != 10 || nm.isEmpty()) return;
			Tel.Contact o = Tel.contact(nr);
			if (o == null) cfg.telContacts.add(o = new Tel.Contact());
			o.name = nm;
			o.number = nr;
			cfg.telBlocked.remove(nr);
			Config.save();
			name.setText("");
			num.setText("");
			dial = "";
		});
		List<Tel.Contact> l = cfg.telContacts;
		if (l.isEmpty()) {
			centeredFit(c, "Noch keine Kontakte", px + pw / 2, py + 226, pw - 30, 0xFFFFFFFF);
			centeredFit(c, "Speichert euch gegenseitig, dann klingelt es.", px + pw / 2, py + 240, pw - 30, GREY);
		}
		int max = Math.max(0, l.size() - 5);
		scroll = Math.max(0, Math.min(max, scroll));
		for (int i = 0; i < Math.min(5, l.size()); i++) {
			Tel.Contact o = l.get(i + scroll);
			row(c, py + 188 + i * 34, o.name, o.number, Tel.pretty(o.number), GREY, verb(o.number), () -> ring(o.number), "×", () -> {
				cfg.telContacts.remove(o);
				Config.save();
			});
		}
		if (max > 0) scrollbar(c, px + pw - 9, py + 188, 166, scroll, max);
	}

	private void sub(boolean g) {
		groups = g;
		open = null;
		scroll = 0;
		name = num = null;
		clearAndInit();
	}

	private void groups(DrawContext c) {
		name.render(c, mx, my, 0);
		primary(c, px + 14, py + 142, pw - 28, 18, "Neue Gruppe", () -> {
			String n = name.getText().strip();
			if (n.isEmpty()) return;
			Tel.Group g = new Tel.Group();
			g.name = n;
			cfg.telGroups.add(g);
			Config.save();
			name = null;
			open = g;
			scroll = 0;
			clearAndInit();
		});
		List<Tel.Group> l = cfg.telGroups;
		if (l.isEmpty()) centeredFit(c, "Noch keine Gruppen", px + pw / 2, py + 210, pw - 30, GREY);
		int max = Math.max(0, l.size() - 5), x = px + 12, w = pw - 24;
		scroll = Math.max(0, Math.min(max, scroll));
		for (int i = 0; i < Math.min(5, l.size()); i++) {
			Tel.Group g = l.get(i + scroll);
			int y = py + 170 + i * 34;
			long n = g.numbers.stream().filter(k -> Tel.contact(k) != null).count();
			Ui.card(c, x, y, w, 30, 8, hover(x, y, w, 30) * 0.5f);
			textFit(c, g.name, x + 8, y + 5, w - 70, 0xFFFFFFFF);
			textFit(c, n + " " + Lang.t(n == 1 ? "Person" : "Personen"), x + 8, y + 17, w - 70, GREY);
			addSelf(x, y, w - 56, 30, () -> {
				open = g;
				scroll = 0;
				clearAndInit();
			});
			primary(c, x + w - 54, y + 7, 48, 16, verb(), GREEN, () -> ring(g));
		}
		if (max > 0) scrollbar(c, px + pw - 9, py + 170, 166, scroll, max);
	}

	private void group(DrawContext c, Tel.Group g) {
		int cx = px + pw / 2;
		btn(c, px + 14, py + 120, 20, 16, "‹", () -> sub(true));
		centeredFit(c, g.name, cx, py + 124, pw - 130, 0xFFFFFFFF);
		btn(c, px + pw - 74, py + 120, 60, 16, "Löschen", () -> {
			cfg.telGroups.remove(g);
			Config.save();
			sub(true);
		});
		List<Tel.Contact> l = cfg.telContacts.stream().filter(k -> g.numbers.contains(k.number)).toList();
		if (l.isEmpty()) centeredFit(c, "In der Gruppe ist noch niemand", cx, py + 200, pw - 30, GREY);
		int max = Math.max(0, l.size() - 5);
		scroll = Math.max(0, Math.min(max, scroll));
		for (int i = 0; i < Math.min(5, l.size()); i++) {
			Tel.Contact o = l.get(i + scroll);
			row(c, py + 142 + i * 33, o.name, o.number, Tel.pretty(o.number), GREY, verb(o.number), () -> ring(o.number), "×", () -> {
				g.numbers.remove(o.number);
				Config.save();
			});
		}
		if (max > 0) scrollbar(c, px + pw - 9, py + 142, 160, scroll, max);
		btn(c, px + 14, py + 312, (pw - 34) / 2, 22, "+ Hinzufügen", () -> client.setScreen(new TelPickScreen(this, () -> cfg.telContacts.stream().filter(k -> !g.numbers.contains(k.number)).toList(), a -> {
			for (Tel.Contact k : a) if (g.numbers.size() < Tel.MAX - 1) g.numbers.add(k.number);
			Config.save();
		})));
		primary(c, px + 20 + (pw - 34) / 2, py + 312, (pw - 34) / 2, 22, Tel.state == Tel.State.IDLE ? "Alle anrufen" : "Alle dazuholen", GREEN, () -> ring(g));
	}

	private void past(DrawContext c) {
		List<Tel.Past> l = cfg.telPast;
		if (l.isEmpty()) centeredFit(c, "Noch keine Anrufe", px + pw / 2, py + 200, pw - 30, GREY);
		int max = Math.max(0, l.size() - 7);
		scroll = Math.max(0, Math.min(max, scroll));
		for (int i = 0; i < Math.min(7, l.size()); i++) {
			Tel.Past p = l.get(i + scroll);
			boolean k = Tel.contact(p.number) != null, bl = cfg.telBlocked.contains(p.number);
			String info = p.time + "  " + Lang.t(bl ? "blockiert" : p.missed ? "verpasst" : p.mine ? "angerufen" : "angenommen");
			row(c, py + 102 + i * 34, k ? Tel.who(p.number) : "", p.number, info, p.missed ? 0xFFFF7A70 : GREY, verb(p.number), () -> ring(p.number), k ? "–" : bl ? "✔" : "+", () -> {
				if (k) return;
				if (bl) {
					cfg.telBlocked.remove(p.number);
					Config.save();
					return;
				}
				dial = p.number;
				tab = 1;
				groups = false;
				num = null;
				clearAndInit();
			});
			if (!k && !bl) btn(c, px + 12, py + 102 + i * 34 + 7, 25, 16, "Blockieren", () -> {
				cfg.telBlocked.add(p.number);
				Config.save();
			});
		}
		if (max > 0) scrollbar(c, px + pw - 9, py + 102, 238, scroll, max);
		btn(c, px + 40, py + ph - 48, pw - 80, 18, "Verlauf leeren", () -> {
			l.clear();
			Config.save();
		});
	}

	private void device(DrawContext c, int y, String label, boolean mic) {
		int x = px + 14, w = pw - 28;
		text(c, label, x, y, 0xFFFFFFFF);
		String v = mic ? cfg.telMic : cfg.telOut;
		Ui.card(c, x + 20, y + 12, w - 40, 18, 7, 0);
		centeredFit(c, Tel.devices == null ? "Sucht Geräte" : v.isEmpty() ? "Standard von Windows" : v, x + w / 2, y + 17, w - 50, 0xFFFFFFFF);
		btn(c, x, y + 12, 17, 18, "‹", () -> Tel.device(mic, -1));
		btn(c, x + w - 17, y + 12, 17, 18, "›", () -> Tel.device(mic, 1));
	}

	private void vol(DrawContext c, int y) {
		slider(c, "vol", px + 14, y, pw - 28, "Lautstärke", 0, 1, cfg.telVol, v -> {
			cfg.telVol = v;
			Tel.volume();
		}, BaseScreen::pct);
	}

	private void options(DrawContext c) {
		int x = px + 14, w = pw - 28, y = py + 106;
		device(c, y, "Mikrofon", true);
		device(c, y + 40, "Kopfhörer / Lautsprecher", false);
		vol(c, y + 82);
		toggle(c, x, y + 112, w, 20, "Erreichbar", cfg.telOn, () -> {
			cfg.telOn = !cfg.telOn;
			Config.save();
		});
		toggle(c, x, y + 136, w, 20, "Auch Fremde dürfen anrufen", cfg.telAll, () -> {
			cfg.telAll = !cfg.telAll;
			Config.save();
		});
		toggle(c, x, y + 160, w, 20, "Hintergrundgeräusche aus", cfg.telNoise, Tel::noise);
		String[] t = {"Keiner sieht die IP-Adresse des anderen:", "Der Ton geht über einen Zwischen-Server", "und ist verschlüsselt."};
		for (int i = 0; i < t.length; i++) centeredFit(c, t[i], px + pw / 2, y + 190 + i * 12, w, i == 0 ? GREEN : GREY);
		centeredFit(c, "Das Mikrofon ist nur im Gespräch an.", px + pw / 2, y + 228, w, GREY);
		btn(c, x, y + 244, w, 20, "Klingelton und Auflegen", () -> client.setScreen(new TelToneScreen(this)));
	}

	private void call(DrawContext c) {
		int cx = px + pw / 2;
		boolean in = Tel.state == Tel.State.INCOMING, talk = Tel.state == Tel.State.TALK, live = talk && TelShare.live();
		List<Tel.Person> all = Tel.people();
		if (talk) {
			textFit(c, Tel.name() + "  " + Tel.info(), px + 14, py + 39, pw - 110, GREEN);
			btn(c, px + pw - 88, py + 34, 76, 16, "+ Hinzufügen", () -> client.setScreen(new TelPickScreen(this, Tel::free, Tel::add)));
		}
		if (live) {
			// wer teilt, steht oben, sein Bildschirm direkt darunter
			int w = pw - 28, h = w * 9 / 16, y = py + 74, hx = px + pw - 14;
			for (Tel.Person p : all) {
				if (p.number().equals(TelShare.from) || hx < px + 130) continue;
				hx -= 18;
				face(c, p, hx, py + 56, 15);
				if (!p.here()) c.fill(hx, py + 56, hx + 15, py + 71, 0xA0101018);
			}
			face(c, new Tel.Person(TelShare.who, TelShare.from, true), px + 14, py + 56, 15);
			textFit(c, TelShare.who, px + 34, py + 60, hx - px - 38, 0xFFFFFFFF);
			TelShare.draw(c, px + 14, y, w, h);
			if (hit(px + 14, y, w, h)) {
				c.fill(px + 14, y + h - 13, px + 14 + w, y + h, 0xB0000000);
				centeredFit(c, Lang.t("Groß ansehen") + "  ·  " + TelShare.sharp, cx, y + h - 10, w - 6, 0xFFFFFFFF);
			}
			addSelf(px + 14, y, w, h, () -> client.setScreen(new TelViewScreen(this)));
		} else if (Tel.multi() && !in) {
			int n = all.size(), cols = Math.min(4, Math.max(1, n)), cw = 48, x0 = cx - cols * cw / 2;
			for (int i = 0; i < n; i++) {
				Tel.Person p = all.get(i);
				int x = x0 + i % 4 * cw, y = py + 62 + i / 4 * 54;
				face(c, p, x + 10, y, 28);
				if (!p.here()) c.fill(x + 10, y, x + 38, y + 28, 0xA0101018);
				centeredFit(c, p.name(), x + cw / 2, y + 31, cw - 2, p.here() ? 0xFFFFFFFF : GREY);
				if (!p.here()) centeredFit(c, "klingelt", x + cw / 2, y + 41, cw - 2, GREY);
			}
			if (!talk) {
				bigCentered(c, Tel.name(), cx, py + 38, 1.4f, 0xFFFFFFFF);
				centeredFit(c, Tel.info(), cx, py + 172, pw - 30, GREEN);
			}
		} else {
			if (Tel.known()) {
				if (talk) face(c, new Tel.Person(Tel.name(), Tel.callNumber(), true), cx - 32, py + 60, 64);
				else Skins.head(c, Tel.name(), cx - 32, py + 60, 64);
			} else {
				Ui.dot(c, cx, py + 92, 64, 0xFF3A3A48);
				bigCentered(c, "?", cx, py + 80, 3, 0xFFFFFFFF);
				if (talk) addR(cx - 32, py + 60, 64, 64, () -> pop = new Tel.Person(Tel.name(), Tel.callNumber(), true));
			}
			bigCentered(c, Tel.name(), cx, py + 136, 1.6f, 0xFFFFFFFF);
			centered(c, Tel.pretty(Tel.callNumber()), cx, py + 156, GREY);
			centeredFit(c, talk ? "Rechtsklick auf den Kopf: Lautstärke" : Tel.info(), cx, py + 172, pw - 30, talk ? 0xFF7C7C90 : GREEN);
		}
		if (in) {
			if (!Tel.known()) centeredFit(c, "Unbekannte Nummer, Name nicht geprüft", cx, py + 190, pw - 24, 0xFFFFC04A);
			primary(c, px + 18, py + ph - 90, 88, 26, "Ablehnen", RED, Tel::hang);
			primary(c, px + pw - 106, py + ph - 90, 88, 26, "Annehmen", GREEN, Tel::accept);
			return;
		}
		int half = (pw - 34) / 2;
		toggle(c, px + 14, py + 192, half, 20, "Stumm", Tel.muted, Tel::mute);
		toggle(c, px + 20 + half, py + 192, half, 20, "Laut", Tel.loud, () -> {
			Tel.loud = !Tel.loud;
			Tel.volume();
		});
		toggle(c, px + 14, py + 215, pw - 28, 18, "Hintergrundgeräusche aus", cfg.telNoise, Tel::noise);
		vol(c, py + 239);
		if (talk) {
			if (Tel.devices == null) btn(c, px + 14, py + 263, pw - 28, 17, "Kopfhörer wechseln", Tel::findDevices);
			else device(c, py + 260, "Kopfhörer / Lautsprecher", false);
			if (live && !Tel.multi()) {
				// zu zweit können beide gleichzeitig teilen
				toggle(c, px + 14, py + 293, half, 18, "Stream-Ton", cfg.telScreen, Tel::screenSound);
				if (TelShare.sharing()) {
					primary(c, px + 20 + half, py + 293, half, 18, "Teilen beenden", RED, TelShare::stop);
					btn(c, cx - 56, py + ph - 61, 112, 16, Lang.t("Schärfe") + ": " + ShareScreen.sharpness(), () -> ShareScreen.next());
				} else btn(c, px + 20 + half, py + 293, half, 18, "Bildschirm teilen", () -> client.setScreen(new ShareScreen(this)));
			} else if (TelShare.sharing()) {
				primary(c, px + 14, py + 293, half, 18, "Teilen beenden", RED, TelShare::stop);
				btn(c, px + 20 + half, py + 293, half, 18, Lang.t("Schärfe") + ": " + ShareScreen.sharpness(), () -> ShareScreen.next());
			} else if (live) toggle(c, px + 14, py + 293, pw - 28, 18, "Ton vom Bildschirm", cfg.telScreen, Tel::screenSound);
			else btn(c, px + 14, py + 293, pw - 28, 18, "Bildschirm teilen", () -> client.setScreen(new ShareScreen(this)));
		}
		String said = Tel.said();
		if (talk && !said.isEmpty()) centeredFit(c, said, cx, live ? py + 184 : py + 180, pw - 24, 0xFFFFD46B);
		primary(c, cx - 56, py + ph - 87, 112, 22, "Auflegen", RED, Tel::hang);
		if (talk && pop != null) pop(c);
	}

	/** Für wen das Lautstärke-Menü offen ist (Rechtsklick auf den Kopf). */
	private Tel.Person pop;

	private void face(DrawContext c, Tel.Person p, int x, int y, int size) {
		Skins.head(c, p.name(), x, y, size);
		if (Tel.quiet(p.number())) {
			c.fill(x, y, x + size, y + size, 0x80FF3B30);
			centered(c, "×", x + size / 2 + 1, y + size / 2 - 4, 0xFFFFFFFF);
		}
		if (!p.number().isEmpty()) addR(x, y, size, size, () -> pop = p);
	}

	private void pop(DrawContext c) {
		int w = pw - 28, h = 92, x = px + 14, y = py + 88;
		c.createNewRootLayer();
		addSelf(px, py, pw, ph, () -> pop = null);
		addSelf(x, y, w, h, () -> {
		});
		Ui.shadow(c, x, y, w, h, 10, 0xA0000000);
		Ui.rrad(c, x - 1, y - 1, w + 2, h + 2, 11, 0x90FFFFFF);
		Ui.rrad(c, x, y, w, h, 10, 0xFF1C1C26);
		Skins.head(c, pop.name(), x + 8, y + 7, 14);
		textFit(c, pop.name(), x + 28, y + 10, w - 52, 0xFFFFFFFF);
		btn(c, x + w - 22, y + 6, 16, 16, "×", () -> pop = null);
		String n = pop.number();
		slider(c, "pvol", x + 10, y + 30, w - 20, "Lautstärke", 0, 2, Tel.volume(n), v -> Tel.volume(n, v), BaseScreen::pct);
		toggle(c, x + 8, y + 62, w - 16, 20, "Für mich stumm", Tel.quiet(n), () -> Tel.hush(n));
	}

	/** Grüner Punkt am Kopf: dieser Kontakt spielt gerade Minecraft. */
	static void online(DrawContext c, String number, int x, int y) {
		if (!Tel.playing(number)) return;
		Ui.dot(c, x, y, 9, 0xFF14141C);
		Ui.dot(c, x, y, 7, GREEN);
	}

	/** Mit laufender Übertragung wird beim Rausgehen gefragt, ob sie sichtbar bleibt. */
	@Override
	public void close() {
		if (!TelShare.ask()) super.close();
	}

	@Override
	protected void leave() {
		if (!TelShare.ask()) super.leave();
	}

	@Override
	public boolean charTyped(CharInput in) {
		if (tab == 0 && !calling() && in.asString().matches("[0-9]")) {
			press(in.asString().charAt(0));
			return true;
		}
		return super.charTyped(in);
	}

	@Override
	public boolean keyPressed(KeyInput in) {
		if (tab == 0 && !calling()) {
			if (in.key() == 259) press('<');
			else if (in.key() == 257 || in.key() == 335) ring(dial);
			else if (in.key() == 86 && (in.modifiers() & 2) != 0) {
				String t = Tel.digits(client.keyboard.getClipboard());
				if (t.length() == 10) dial = t;
			} else return super.keyPressed(in);
			return true;
		}
		return super.keyPressed(in);
	}

	@Override
	public void removed() {
		Config.save();
	}

	/** Weißer Telefonhörer als Symbol, 16 mal 16. */
	static void icon(DrawContext c) {
		String[] p = {"................", "..xxx...........", ".xxxxx..........", ".xxxxx..........", ".xxxxx..........", ".xxxx...........", "..xxx...........", "..xxxx..........", "...xxxx.........", "....xxxx..xx....", ".....xxxxxxxxx..", "......xxxxxxxxx.", ".......xxxxxxxx.", "........xxxxxx..", "..........xxx...", "................"};
		for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) if (p[y].charAt(x) == 'x') {
			int e = x;
			while (e < 16 && p[y].charAt(e) == 'x') e++;
			c.fill(x - 8, y - 8, e - 8, y - 7, 0xFFFFFFFF);
			x = e;
		}
	}
}
