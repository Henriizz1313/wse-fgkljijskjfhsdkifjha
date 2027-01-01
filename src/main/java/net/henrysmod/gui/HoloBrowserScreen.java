package net.henrysmod.gui;

import net.henrysmod.Browsers;
import net.henrysmod.Config;
import net.henrysmod.Holo;
import net.henrysmod.HoloWeb;
import net.henrysmod.Lang;
import net.henrysmod.Together;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.CharInput;
import net.minecraft.client.input.KeyInput;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;

/** Holo-TV: der Browser im Menü. Oben die Adresse, in der Mitte die Seite, unten Pause, Lautstärke und Pop-out. */
public class HoloBrowserScreen extends BaseScreen {
	private static final String[][] SITES = {{"Twitch", "https://www.twitch.tv/directory/all", "9146FF"}, {"YouTube", "https://www.youtube.com/", "FF2D3D"}, {"TikTok", "https://www.tiktok.com/foryou", "25E0DC"}, {"Google", "https://www.google.com/", "4285F4"}};
	private boolean account;
	private static final int VW = 640, VH = 360;
	private boolean home, inPage;
	private int picX, picY, picW, picH, lastX = -1, lastY = -1;

	public HoloBrowserScreen(Screen parent) {
		super("Holo-TV", parent);
		pw = VW + 24;
		ph = 458;
		home = HoloWeb.state == HoloWeb.State.OFF;
	}

	@Override
	protected void setup() {
		String t = field == null ? "" : field.getText();
		field = makeField(px + 100, py + 39, pw - 236, 18, Lang.t("Link einfügen oder suchen, z. B. twitch.tv/name"));
		field.setMaxLength(2000);
		field.setText(t);
		field.setFocused(home);
		setFocused(home ? field : null);
	}

	private static String host(String u) {
		return u.replaceFirst("^https?://(www\\.)?", "").replaceFirst("[?#].*$", "").replaceFirst("/$", "");
	}

	private void go(String u) {
		if (u.isEmpty()) return;
		HoloWeb.open(u);
		home = false;
		field.setFocused(false);
		setFocused(null);
		inPage = true;
	}

	private boolean live() {
		return !home && !Together.guest() && HoloWeb.state == HoloWeb.State.ON;
	}

	@Override
	protected void draw(DrawContext c, float delta) {
		header(c, "Holo-TV");
		if (Together.guest()) {
			int cx = px + pw / 2, cy = py + ph / 2;
			centeredFit(c, Lang.t("Du guckst bei") + " " + Together.host(), cx, cy - 40, pw - 40, 0xFFFFFFFF);
			centeredFit(c, "Solange steuert nur der Besitzer, was läuft.", cx, cy - 24, pw - 40, 0xFFA0A0B4);
			primary(c, cx - 80, cy, 160, 20, "Nicht mehr mitgucken", Together::leave);
			return;
		}
		int x = px + 12, y = py + 39;
		btn(c, x, y, 18, 18, "‹", HoloWeb::back);
		btn(c, x + 21, y, 18, 18, "›", HoloWeb::forward);
		btn(c, x + 42, y, 40, 18, "Start", () -> home = true);
		if (!field.isFocused() && !field.getText().equals(home ? "" : HoloWeb.url)) {
			field.setText(home ? "" : HoloWeb.url);
			field.setCursorToStart(false);
		}
		field.render(c, mx, my, delta);
		btn(c, px + pw - 130, y, 42, 18, "Los", () -> go(HoloWeb.parse(field.getText())));
		boolean fav = cfg.hoFavs.contains(HoloWeb.url);
		btn(c, px + pw - 85, y, 73, 18, fav ? "★ Gemerkt" : "☆ Merken", () -> {
			if (home || HoloWeb.url.isEmpty()) return;
			if (!cfg.hoFavs.remove(HoloWeb.url)) cfg.hoFavs.add(0, HoloWeb.url);
			while (cfg.hoFavs.size() > 8) cfg.hoFavs.remove(cfg.hoFavs.size() - 1);
			Config.save();
		});
		view(c, px + 12, py + 63);
		bottom(c, py + 63 + VH + 8);
	}

	private void view(DrawContext c, int x, int y) {
		Ui.rrad(c, x - 1, y - 1, VW + 2, VH + 2, 6, 0x50FFFFFF);
		c.fill(x, y, x + VW, y + VH, 0xF008080E);
		picW = 0;
		if (account && HoloWeb.state == HoloWeb.State.OFF) home = true;
		if (home) {
			start(c, x, y);
			return;
		}
		int cx = x + VW / 2, cy = y + VH / 2;
		switch (HoloWeb.state) {
			case ON -> {
				Identifier id = HoloWeb.texture();
				if (id == null) {
					centered(c, Lang.t("Seite lädt") + dots(), cx, cy - 4, 0xFFB8B8CC);
					return;
				}
				float r = HoloWeb.ratio();
				picW = Math.min(VW, Math.round(VH * r));
				picH = Math.round(picW / r);
				picX = x + (VW - picW) / 2;
				picY = y + (VH - picH) / 2;
				c.drawTexture(net.minecraft.client.gl.RenderPipelines.GUI_TEXTURED, id, picX, picY, 0f, 0f, picW, picH, picW, picH);
				if (HoloWeb.robot()) {
					Ui.rrad(c, x + 8, y + VH - 26, VW - 16, 18, 8, 0xE610121C);
					centeredFit(c, "Google fragt, ob du ein Mensch bist: Häkchen anklicken. „Anmelden“ öffnet ein normales Browser-Fenster.", cx, y + VH - 21, VW - 30, 0xFFFFD46B);
				}
				if ((mx != lastX || my != lastY) && (hit(picX, picY, picW, picH) || held >= 0)) send("mouseMoved", mx, my, 0, 0, 0);
				lastX = mx;
				lastY = my;
			}
			case STARTING -> centered(c, Lang.t("Browser startet") + dots(), cx, cy - 4, 0xFFB8B8CC);
			case LOGIN -> {
				centered(c, "Das Anmelde-Fenster ist offen", cx, cy - 34, 0xFFFFFFFF);
				centeredFit(c, account && google() ? "Wechsle mit Alt+Tab dorthin und melde dich bei Google an. Fragt Chrome nach dem Konto: Ja." : "Wechsle mit Alt+Tab dorthin und melde dich an.", cx, cy - 14, VW - 40, 0xFFB8B8CC);
				if (account) centeredFit(c, google() ? "Danach in den anderen Tabs bei Twitch und TikTok anmelden: Chrome füllt deine Passwörter ein." : "Passwörter und Lesezeichen kommen mit, wenn du im Fenster die Synchronisierung einschaltest.", cx, cy, VW - 40, 0xFFB8B8CC);
				centeredFit(c, "Mach das Fenster danach zu, dann geht es hier angemeldet weiter.", cx, account ? cy + 14 : cy, VW - 40, 0xFFB8B8CC);
			}
			default -> {
				centeredFit(c, HoloWeb.note.isEmpty() ? "Der Browser ist aus" : HoloWeb.note, cx, cy - 24, VW - 40, 0xFFFFC04A);
				btn(c, cx - 75, cy + 26, 150, 18, "Browser aussuchen", () -> client.setScreen(new HoloPickScreen(this)));
				primary(c, cx - 60, cy, 120, 20, "Neu starten", () -> HoloWeb.open(HoloWeb.url.isEmpty() ? cfg.hoUrl : HoloWeb.url));
			}
		}
	}

	private static boolean google() {
		return Browsers.current().equals("chrome");
	}

	private static String dots() {
		return ".".repeat(1 + (int) (Util.getMeasuringTimeMs() / 300 % 3));
	}

	private void start(DrawContext c, int x, int y) {
		centered(c, "Was willst du gucken?", x + VW / 2, y + 26, 0xFFFFFFFF);
		int w = 140, h = 78, gap = 12, sx = x + (VW - 4 * w - 3 * gap) / 2;
		for (int i = 0; i < SITES.length; i++) {
			String[] s = SITES[i];
			int bx = sx + i * (w + gap), by = y + 50, col = 0xFF000000 | Integer.parseInt(s[2], 16);
			float k = hover(bx, by, w, h);
			Ui.shadow(c, bx, by, w, h, 8, Ui.alpha(col, Math.round(0x30 + 0x70 * k)));
			Ui.card(c, bx, by, w, h, 10, k);
			Ui.rgrad(c, bx + 3, by + 3, w - 6, h - 6, 8, Ui.alpha(col, Math.round(0x50 + 0x40 * k)), Ui.alpha(col, 0x18));
			bigCentered(c, s[0], bx + w / 2, by + h / 2 - 6, 1.6f, 0xFFFFFFFF);
			addSelf(bx, by, w, h, () -> go(s[1]));
		}
		String id = Browsers.current();
		if (!id.isEmpty()) {
			boolean mine = Browsers.mine(id);
			centeredFit(c, mine ? "Weitere Seiten anmelden oder das Google-Konto ändern:" : google() ? "Einmal mit Google anmelden, dann holt Chrome deine Passwörter und Lesezeichen hierher." : "Einmal anmelden, dann bleibst du hier angemeldet.", x + VW / 2, y + VH - 48, VW - 40, 0xFFA0A0B4);
			Runnable r = () -> {
				home = false;
				account = true;
				Browsers.setMine(id);
				HoloWeb.account();
			};
			if (mine) btn(c, x + VW / 2 - 205, y + VH - 32, 200, 20, "Konten verwalten", r);
			else primary(c, x + VW / 2 - 205, y + VH - 32, 200, 20, Browsers.name(id) + " " + Lang.t("übernehmen"), r);
		}
		btn(c, id.isEmpty() ? x + VW / 2 - 100 : x + VW / 2 + 5, y + VH - 32, 200, 20, id.isEmpty() ? "Browser aussuchen" : Lang.t("Browser:") + " " + Browsers.name(id), () -> client.setScreen(new HoloPickScreen(this)));
		int ly = y + 150;
		if (!cfg.hoUrl.isEmpty()) {
			primary(c, x + VW / 2 - 150, ly, 300, 20, Lang.t("Weiter gucken:") + " " + cut(host(cfg.hoUrl), 34), () -> {
				if (HoloWeb.state == HoloWeb.State.ON) home = false;
				else go(cfg.hoUrl);
			});
			ly += 34;
		}
		if (cfg.hoFavs.isEmpty()) {
			centeredFit(c, "Mit „Merken“ kommen deine Lieblingsseiten hierher.", x + VW / 2, ly + 10, VW - 40, 0xFF8C8CA2);
			return;
		}
		text(c, "Gemerkt", sx, ly, 0xFFB8B8CC);
		for (int i = 0; i < cfg.hoFavs.size(); i++) {
			String f = cfg.hoFavs.get(i);
			int bw = (4 * w + 3 * gap - 10) / 2, bx = sx + i % 2 * (bw + 10), by = ly + 13 + i / 2 * 25;
			btn(c, bx, by, bw - 22, 20, cut(host(f), 44), () -> go(f));
			btn(c, bx + bw - 19, by, 19, 20, "×", () -> {
				cfg.hoFavs.remove(f);
				Config.save();
			});
		}
	}

	private static String cut(String s, int n) {
		return s.length() > n ? s.substring(0, n - 1) + "…" : s;
	}

	private void bottom(DrawContext c, int y) {
		int x = px + 12;
		btn(c, x, y, 74, 18, "Play / Pause", HoloWeb::pause);
		btn(c, x + 78, y, 66, 18, "Nur Video", HoloWeb::onlyVideo);
		btn(c, x + 148, y, 60, 18, "Neu laden", HoloWeb::reload);
		slider(c, "vol", x + 218, y - 2, 98, "Lautstärke", 0, 1, cfg.hoVolume, v -> {
			cfg.hoVolume = v;
			HoloWeb.applyVolume();
		}, BaseScreen::pct);
		btn(c, x + 326, y, 68, 18, "Anmelden", () -> {
			home = false;
			account = false;
			HoloWeb.login();
		});
		btn(c, x + 398, y, 84, 18, "Einstellungen", () -> client.setScreen(new HoloSettingsScreen(this)));
		btn(c, x + 486, y, 60, 18, "Vollbild", () -> {
			if (!live()) return;
			client.setScreen(new HoloFullScreen(this));
		});
		if (client.world == null) {
			Ui.rrad(c, x + 550, y, 90, 18, 8, 0x60202030);
			centeredFit(c, "Pop-out nur in einer Welt", x + 595, y + 5, 84, 0xFF9C9CB0);
		} else primary(c, x + 550, y, 90, 18, Holo.shown ? "Zum Hologramm" : "Als Hologramm", () -> {
			Holo.show(true);
			client.setScreen(new HoloScreen());
		});
	}

	// ------------------------------------------------------------ Eingaben an die Seite

	private int held = -1;

	private void send(String type, double x, double y, int button, int clicks, int mods) {
		HoloWeb.mouse(type, (float) Math.max(0, Math.min(1, (x - picX) / picW)), (float) Math.max(0, Math.min(1, (y - picY) / picH)), button, clicks, mods);
	}

	@Override
	public boolean mouseClicked(Click click, boolean doubled) {
		if (live() && picW > 0 && hit(picX, picY, picW, picH)) {
			if (click.button() > 2) {
				if (click.button() == 3) HoloWeb.back();
				else HoloWeb.forward();
				return true;
			}
			field.setFocused(false);
			setFocused(null);
			inPage = true;
			held = click.button();
			send("mousePressed", click.x() / s, click.y() / s, held, doubled ? 2 : 1, click.modifiers());
			return true;
		}
		inPage = false;
		return super.mouseClicked(click, doubled);
	}

	@Override
	public boolean mouseReleased(Click click) {
		if (held == click.button() && picW > 0) {
			held = -1;
			send("mouseReleased", click.x() / s, click.y() / s, click.button(), 1, click.modifiers());
			return true;
		}
		return super.mouseReleased(click);
	}

	@Override
	public boolean mouseScrolled(double x, double y, double h, double v) {
		if (live() && picW > 0 && hit(picX, picY, picW, picH)) HoloWeb.wheel((float) (x / s - picX) / picW, (float) (y / s - picY) / picH, h, v);
		return true;
	}

	@Override
	public boolean keyPressed(KeyInput in) {
		if (in.key() != 256 && !field.isFocused() && inPage && live()) {
			HoloWeb.key(true, in.key(), in.scancode(), in.modifiers());
			return true;
		}
		if ((in.key() == 257 || in.key() == 335) && field.isFocused()) {
			go(HoloWeb.parse(field.getText()));
			return true;
		}
		return super.keyPressed(in);
	}

	@Override
	public boolean keyReleased(KeyInput in) {
		if (!field.isFocused() && inPage && live()) HoloWeb.key(false, in.key(), in.scancode(), in.modifiers());
		return super.keyReleased(in);
	}

	@Override
	public boolean charTyped(CharInput in) {
		if (!field.isFocused() && inPage && live()) {
			HoloWeb.type(in.asString());
			return true;
		}
		return super.charTyped(in);
	}
}
