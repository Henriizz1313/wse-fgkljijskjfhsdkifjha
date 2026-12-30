package net.henrysmod.gui;

import net.henrysmod.Config;
import net.henrysmod.Lang;
import net.henrysmod.Skins;
import net.henrysmod.Tel;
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
		if (tab != 1 || Tel.state != Tel.State.IDLE) {
			setFocused(null);
			return;
		}
		num = makeField(px + 14, py + 120, pw - 28, 18, Lang.t("Nummer, 555 …"));
		num.setText(b);
		name = makeField(px + 14, py + 98, pw - 28, 18, Lang.t("Name"));
		name.setMaxLength(16);
		name.setText(a);
	}

	private Tel.State shown = Tel.state;

	@Override
	protected void onScroll(double amount) {
		scroll -= (int) Math.signum(amount);
	}

	@Override
	protected void draw(DrawContext c, float delta) {
		if ((shown == Tel.State.IDLE) != (Tel.state == Tel.State.IDLE)) {
			shown = Tel.state;
			clearAndInit();
		}
		shown = Tel.state;
		header(c, "Telefon");
		if (Tel.state != Tel.State.IDLE) {
			call(c);
			return;
		}
		int cx = px + pw / 2;
		centered(c, "Deine Nummer", cx, py + 38, GREY);
		bigCentered(c, Tel.pretty(Tel.number()), cx, py + 50, 1.5f, GREEN);
		addSelf(px + 20, py + 36, pw - 40, 28, () -> {
			client.keyboard.setClipboard(Tel.number());
			copied = System.currentTimeMillis();
		});
		String said = Tel.said();
		centeredFit(c, !said.isEmpty() ? said : System.currentTimeMillis() - copied < 2000 ? "Kopiert" : Tel.online() ? "Klick kopiert deine Nummer" : "Verbinde mit dem Telefonnetz", cx, py + 66, pw - 24, said.isEmpty() ? 0xFF8C8CA2 : 0xFFFFD46B);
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
			case 1 -> contacts(c);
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
		primary(c, cx - 56, y, 112, 22, "Anrufen", GREEN, () -> Tel.dial(dial));
		if (who.isEmpty() && dial.length() == 10) btn(c, cx - 56, y + 26, 112, 16, "Als Kontakt speichern", () -> {
			tab = 1;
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
		textFit(c, n.isEmpty() ? Tel.pretty(number) : n, x + 27, y + 5, w - 108, 0xFFFFFFFF);
		textFit(c, info, x + 27, y + 17, w - 108, col);
		primary(c, x + w - 76, y + 7, 46, 16, b1, GREEN, r1);
		btn(c, x + w - 26, y + 7, 20, 16, b2, r2);
	}

	private void contacts(DrawContext c) {
		name.render(c, mx, my, 0);
		num.render(c, mx, my, 0);
		String nr = Tel.digits(num.getText()), nm = name.getText().strip();
		primary(c, px + 14, py + 142, pw - 28, 18, "Kontakt speichern", () -> {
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
			centeredFit(c, "Noch keine Kontakte", px + pw / 2, py + 210, pw - 30, 0xFFFFFFFF);
			centeredFit(c, "Speichert euch gegenseitig, dann klingelt es.", px + pw / 2, py + 224, pw - 30, GREY);
		}
		int max = Math.max(0, l.size() - 6);
		scroll = Math.max(0, Math.min(max, scroll));
		for (int i = 0; i < Math.min(6, l.size()); i++) {
			Tel.Contact o = l.get(i + scroll);
			row(c, py + 168 + i * 34, o.name, o.number, Tel.pretty(o.number), GREY, "Anrufen", () -> Tel.dial(o.number), "×", () -> {
				cfg.telContacts.remove(o);
				Config.save();
			});
		}
		if (max > 0) scrollbar(c, px + pw - 9, py + 168, 200, scroll, max);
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
			row(c, py + 102 + i * 34, k ? Tel.who(p.number) : "", p.number, info, p.missed ? 0xFFFF7A70 : GREY, "Anrufen", () -> Tel.dial(p.number), k ? "–" : bl ? "✔" : "+", () -> {
				if (k) return;
				if (bl) {
					cfg.telBlocked.remove(p.number);
					Config.save();
					return;
				}
				dial = p.number;
				tab = 1;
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
		String[] t = {"Keiner sieht die IP-Adresse des anderen:", "Der Ton geht über einen Zwischen-Server", "und ist verschlüsselt."};
		for (int i = 0; i < t.length; i++) centeredFit(c, t[i], px + pw / 2, y + 176 + i * 12, w, i == 0 ? GREEN : GREY);
		centeredFit(c, "Das Mikrofon ist nur im Gespräch an.", px + pw / 2, y + 220, w, GREY);
	}

	private void call(DrawContext c) {
		int cx = px + pw / 2;
		boolean in = Tel.state == Tel.State.INCOMING;
		if (Tel.known()) Skins.head(c, Tel.name(), cx - 32, py + 60, 64);
		else {
			Ui.dot(c, cx, py + 92, 64, 0xFF3A3A48);
			bigCentered(c, "?", cx, py + 80, 3, 0xFFFFFFFF);
		}
		bigCentered(c, Tel.name(), cx, py + 136, 1.6f, 0xFFFFFFFF);
		centered(c, Tel.pretty(Tel.callNumber()), cx, py + 156, GREY);
		centeredFit(c, Tel.info(), cx, py + 172, pw - 30, GREEN);
		if (in) {
			if (!Tel.known()) centeredFit(c, "Unbekannte Nummer, Name nicht geprüft", cx, py + 190, pw - 24, 0xFFFFC04A);
			primary(c, px + 18, py + ph - 90, 88, 26, "Ablehnen", RED, Tel::hang);
			primary(c, px + pw - 106, py + ph - 90, 88, 26, "Annehmen", GREEN, Tel::accept);
			return;
		}
		toggle(c, px + 14, py + 192, (pw - 34) / 2, 20, "Stumm", Tel.muted, Tel::mute);
		toggle(c, px + 20 + (pw - 34) / 2, py + 192, (pw - 34) / 2, 20, "Laut", Tel.loud, () -> {
			Tel.loud = !Tel.loud;
			Tel.volume();
		});
		vol(c, py + 222);
		if (Tel.state == Tel.State.TALK) {
			if (Tel.devices == null) btn(c, px + 14, py + 254, pw - 28, 18, "Kopfhörer wechseln", Tel::findDevices);
			else device(c, py + 252, "Kopfhörer / Lautsprecher", false);
		}
		primary(c, cx - 56, py + ph - 90, 112, 26, "Auflegen", RED, Tel::hang);
	}

	@Override
	public boolean charTyped(CharInput in) {
		if (tab == 0 && Tel.state == Tel.State.IDLE && in.asString().matches("[0-9]")) {
			press(in.asString().charAt(0));
			return true;
		}
		return super.charTyped(in);
	}

	@Override
	public boolean keyPressed(KeyInput in) {
		if (tab == 0 && Tel.state == Tel.State.IDLE) {
			if (in.key() == 259) press('<');
			else if (in.key() == 257 || in.key() == 335) Tel.dial(dial);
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
