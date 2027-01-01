package net.henrysmod.gui;

import net.henrysmod.Config;
import net.henrysmod.Holo;
import net.henrysmod.HoloWeb;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;

/** Einstellungen von Holo-TV; steht links, damit man das Hologramm dabei sieht. */
public class HoloSettingsScreen extends BaseScreen {
	public HoloSettingsScreen(Screen parent) {
		super("Holo-TV", parent);
		pw = 372;
		ph = 414;
	}

	@Override
	protected void setup() {
		if (Holo.shown && client.world != null && !cfg.phone) px = 8;
	}

	@Override
	protected void draw(DrawContext c, float delta) {
		header(c, "Holo-TV");
		int x = px + 14, w = pw - 28, y = py + 42;
		text(c, "Wo soll es schweben?", x, y, 0xFFFFFFFF);
		tabPad = 26;
		center(c, y + 14, Holo.MODES, cfg.hoMode, i -> {
			Holo.mode(i);
			Config.save();
		});
		String[] names = {"Vor mir", "Über mir", "Links", "Rechts", "Ecke"};
		int bw = (w - 4 * 5) / 5;
		for (int i = 0; i < names.length; i++) {
			int n = i;
			btn(c, x + i * (bw + 5), y + 40, bw, 18, names[i], () -> {
				Holo.preset(n);
				Config.save();
			});
		}
		int sw = (w - 16) / 2, r = x + sw + 16, sy = y + 70;
		if (cfg.hoMode == Holo.WINDOW) {
			slider(c, "win", x, sy, sw, "Größe", 0.12f, 0.95f, cfg.hoWin, v -> cfg.hoWin = v, BaseScreen::pct);
			slider(c, "al", r, sy, sw, "Deckkraft", 0.2f, 1, cfg.hoAlpha, v -> cfg.hoAlpha = v, BaseScreen::pct);
			slider(c, "wx", x, sy + 28, sw, "Links / Rechts", 0, 1, cfg.hoX, v -> cfg.hoX = v, BaseScreen::pct);
			slider(c, "wy", r, sy + 28, sw, "Oben / Unten", 0, 1, cfg.hoY, v -> cfg.hoY = v, BaseScreen::pct);
		} else {
			slider(c, "size", x, sy, sw, "Größe", 0.4f, 8, cfg.hoSize, v -> cfg.hoSize = v, HoloSettingsScreen::blocks);
			slider(c, "al", r, sy, sw, "Deckkraft", 0.2f, 1, cfg.hoAlpha, v -> cfg.hoAlpha = v, BaseScreen::pct);
			if (cfg.hoMode == Holo.FIXED) textFit(c, "Zum Verschieben am Rand vom Bild anfassen.", x, sy + 34, w, 0xFFA0A0B4);
			else {
				slider(c, "side", x, sy + 28, sw, "Links / Rechts", -4, 4, cfg.hoSide, v -> cfg.hoSide = v, HoloSettingsScreen::blocks);
				slider(c, "up", r, sy + 28, sw, "Höhe", -2, 4, cfg.hoUp, v -> cfg.hoUp = v, HoloSettingsScreen::blocks);
			}
		}
		if (cfg.hoMode == Holo.NOSE || cfg.hoMode == Holo.FOLLOW) slider(c, "dist", x, sy + 56, sw, "Abstand", 0.5f, 8, cfg.hoDist, v -> cfg.hoDist = v, HoloSettingsScreen::blocks);
		slider(c, "vol", r, sy + 56, sw, "Lautstärke", 0, 1, cfg.hoVolume, v -> {
			cfg.hoVolume = v;
			HoloWeb.applyVolume();
		}, BaseScreen::pct);
		toggle(c, r, sy + 86, sw, 20, "Autoscroller", cfg.hoAuto, Holo::auto);
		toggle(c, x, sy + 86, sw, 20, "Hologramm-Leuchten", cfg.hoFx, () -> {
			cfg.hoFx = !cfg.hoFx;
			Config.save();
		});
		toggle(c, r, sy + 110, sw, 20, "Inventar-Taste = Steuerung", cfg.hoInv, () -> {
			cfg.hoInv = !cfg.hoInv;
			Config.save();
		});
		toggle(c, x, sy + 110, sw, 20, "Crosshair ausblenden", cfg.hoNoCross, () -> {
			cfg.hoNoCross = !cfg.hoNoCross;
			Config.save();
		});
		colorPick(c, x, sy + 138, w, cfg.hoColor, v -> cfg.hoColor = v);
		text(c, "Bild", x, sy + 196, 0xFFFFFFFF);
		tabPad = 18;
		String[] f = {"Scharf", "Flüssig", "Hochkant"};
		int tw = 0;
		for (String n : f) tw += textRenderer.getWidth(tx(n)) + tabPad;
		tabs(c, x + w - tw, sy + 192, 17, f, cfg.hoFormat, i -> {
			cfg.hoFormat = i;
			HoloWeb.resize();
			Config.save();
		});
		btn(c, x, sy + 220, w, 18, "Tasten aussuchen (Scrollen, Like, Vollbild …)", () -> client.setScreen(new HoloKeysScreen(this)));
		btn(c, x, sy + 244, sw, 18, net.henrysmod.Lang.t("Browser:") + " " + net.henrysmod.Browsers.name(net.henrysmod.Browsers.current()), () -> client.setScreen(new HoloPickScreen(this)));
		btn(c, r, sy + 244, sw, 18, HoloWeb.state == HoloWeb.State.OFF ? "Browser ist aus" : "Browser ganz beenden", () -> {
			Holo.show(false);
			HoloWeb.stop();
		});
		textFit(c, "Andere sehen nur das Video, und nur wenn du sie einlädst.", x, sy + 274, w, 0xFF8C8CA2);
	}

	private void center(DrawContext c, int y, String[] n, int sel, java.util.function.IntConsumer pick) {
		int tw = 0;
		for (String s : n) tw += textRenderer.getWidth(tx(s)) + tabPad;
		tabs(c, px + (pw - tw) / 2, y, 18, n, sel, pick);
	}

	private static String blocks(float v) {
		return String.format(java.util.Locale.GERMANY, "%.1f", v);
	}
}
